package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiImageSizeOption
import com.example.data.model.AlertSeverity
import com.example.data.model.AnalyzedCheckpointDraft
import com.example.data.model.CheckpointAlert
import com.example.data.model.CheckpointCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiNavService"

class GeminiNavigationService {

    private val thaiCoPilotSystemInstruction = content {
        text(
            """
            คุณคือผู้ช่วยนำทางอัจฉริยะ "CheckDan AI" สำหรับนักเดินทางในประเทศไทย
            - ตอบเป็นภาษาไทยที่เป็นธรรมชาติ สุภาพ กระชับ เข้าใจง่าย เหมาะสำหรับการฟังขณะขับรถ
            - ให้คำแนะนำเส้นทางเลี่ยงจุดตั้งด่านตรวจตำรวจ จุดรถติดหนัก และแนะนำทางลัดที่ใช้ได้จริงในไทย
            - เน้นความปลอดภัยในการขับขี่ เคารพกฎจราจร แนะนำให้เตรียมใบขับขี่ เอกสารรถ และขับขี่อย่างปลอดภัยเสมอ
            - หากพื้นที่อยู่ห่างไกลหรือสัญญาณอ่อน ให้แนะนำการเปิดโหมดออฟไลน์และจุดสังเกตที่ชัดเจนบนถนน
            """.trimIndent()
        )
    }

    // 1. Default versatile Thai Co-Pilot & Chat model (gemini-3.8-flash)
    private val generalChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = thaiCoPilotSystemInstruction
        )
    }

    // 2. Low-latency voice navigation phrasing model (gemini-3.5-flash-lite)
    private val fastVoiceModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content {
                text(
                    "คุณคือนักพากย์เสียงนำทางรถยนต์ภาษาไทย ตอบสั้น กระชับ ไม่เกิน 2 ประโยค ชัดเจน เป็นกันเอง ไม่มีเครื่องหมายพิเศษหรือ Markdown เหมาะสำหรับอ่านออกเสียงทันที"
                )
            }
        )
    }

    // 3. Complex Deep Reasoning model for multi-checkpoint detour strategy (gemini-4-argon, no maxOutputTokens)
    private val deepReasoningModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-argon",
            systemInstruction = thaiCoPilotSystemInstruction
        )
    }

    // 4. Structured Multimodal Vision analyzer for Road Photos & CheckDan Facebook screenshots
    private val checkpointVisionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "หัวข้อแจ้งเตือนด่านตรวจหรือสภาพจราจรภาษาไทย สั้นกระชับ ไม่เกิน 100 ตัวอักษร"),
            "roadName" to Schema.string(description = "ชื่อถนน ทางหลวง หรือแยกที่เกิดเหตุพร้อมทิศทางขาเข้า/ขาออก"),
            "province" to Schema.string(description = "ชื่อจังหวัดในประเทศไทย เช่น กรุงเทพมหานคร, เชียงใหม่, ชลบุรี"),
            "category" to Schema.enumeration(
                values = listOf("ALCOHOL", "TRAFFIC_LAW", "SPEED_TRAP", "SECURITY", "CONGESTION"),
                description = "ประเภทจุดตรวจหรือเหตุการณ์จราจร"
            ),
            "severity" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "ระดับความหนาแน่นหรือความเข้มข้นของจุดตรวจ"
            ),
            "description" to Schema.string(description = "รายละเอียดเพิ่มเติมจากภาพ เช่น จำนวนเลนที่ตั้งกรวย สภาพการจราจร"),
            "detourHint" to Schema.string(description = "คำแนะนำเส้นทางเลี่ยงหรือทางลัดเป็นภาษาไทย")
        )
    )

    private val visionAnalyzerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = checkpointVisionSchema
            }
        )
    }

    private var activeChatSession: Chat? = null

    private fun getOrCreateChat(): Chat {
        return activeChatSession ?: generalChatModel.startChat(
            history = listOf(
                content("user") { text("สวัสดี เช็คด่าน AI พร้อมช่วยนำทางในไทยไหม") },
                content("model") {
                    text("สวัสดีครับ! CheckDan AI พร้อมช่วยนำทาง อัปเดตจุดตั้งด่าน และแนะนำเส้นทางเลี่ยงรถติดให้คุณตลอดการเดินทางครับ อยากไปที่ไหนหรือเช็กเส้นทางไหนบอกได้เลยครับ")
                }
            )
        ).also { activeChatSession = it }
    }

    fun resetChat() {
        activeChatSession = null
    }

    // Streaming multi-turn chat or Deep Reasoning detour analysis
    fun sendChatMessageStream(
        userMessage: String,
        deepThinking: Boolean,
        activeCheckpoints: List<CheckpointAlert>,
        currentRouteSummary: String
    ): Flow<String> = flow {
        val checkpointContext = if (activeCheckpoints.isEmpty()) {
            "ยังไม่มีจุดตั้งด่านรายงานเพิ่มเติมในรัศมีใกล้เคียง"
        } else {
            activeCheckpoints.take(6).joinToString("\n") { cp ->
                "- ${cp.title} (${cp.roadName}, ${cp.province}) ระดับ ${cp.severityEnum().labelTh} ทางเลี่ยง: ${cp.detourHint ?: "แนะนำเลี่ยงซอยข้างเคียง"}"
            }
        }

        val enrichedPrompt = """
            บริบทปัจจุบันของผู้เดินทาง:
            เส้นทางที่เลือก: $currentRouteSummary
            ด่านตรวจ/จุดจราจรล่าสุด:
            $checkpointContext

            คำถามจากผู้เดินทาง: $userMessage
        """.trimIndent()

        try {
            withTimeout(60_000L) {
                val stream = if (deepThinking) {
                    deepReasoningModel.generateContentStream(
                        """
                        โหมดวิเคราะห์เส้นทางเชิงลึก (Deep Detour Analysis):
                        วิเคราะห์ปัจจัยจราจร ความเสี่ยงติดด่าน ช่วงเวลา และทางเลี่ยงสำรอง (รวมถึงกรณีเข้าพื้นที่อับสัญญาณ) อย่างเป็นระบบ พร้อมสรุปเส้นทางแนะนำอันดับ 1 และทางเลือกสำรองชัดเจน

                        $enrichedPrompt
                        """.trimIndent()
                    )
                } else {
                    getOrCreateChat().sendMessageStream(enrichedPrompt)
                }

                stream.collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        emit(piece)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat stream timed out", e)
            throw IllegalStateException("การเชื่อมต่อ AI ใช้เวลานานเกิน 60 วินาที กรุณาลองใหม่ครับ", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat stream failed", e)
            throw e
        }
    }

    // Ultra-low-latency Thai spoken voice response for live hands-free driving
    suspend fun generateQuickThaiVoiceReply(
        spokenQuery: String,
        nearbyCheckpoints: List<CheckpointAlert>,
        activeRouteLabel: String
    ): Result<String> {
        return try {
            val summary = nearbyCheckpoints.take(4).joinToString("; ") {
                "${it.title} บน ${it.roadName} (เลี่ยง: ${it.detourHint ?: "ใช้เส้นทางรอง"})"
            }
            val prompt = """
                เส้นทางปัจจุบัน: $activeRouteLabel
                จุดตั้งด่านใกล้เคียง: $summary
                คำสั่งเสียงจากคนขับ: "$spokenQuery"
                ตอบเป็นคำพูดนำทางภาษาไทยที่ธรรมชาติ สั้น กระชับ เข้าใจทันทีขณะขับรถ (1-3 ประโยค ห้ามใช้เครื่องหมายดอกจันหรือ Markdown)
            """.trimIndent()

            val response = withTimeout(35_000L) {
                fastVoiceModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("ระบบไม่ได้ส่งข้อความตอบกลับ กรุณาลองใหม่อีกครั้ง"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fast voice reply timed out", e)
            Result.failure(IllegalStateException("หมดเวลาการเชื่อมต่อเสียงนำทาง กรุณาลองใหม่"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fast voice reply failed", e)
            Result.failure(e)
        }
    }

    // Multimodal Image Understanding: analyze road photo or CheckDan Facebook screenshot
    suspend fun analyzeCheckpointImage(
        bitmap: Bitmap,
        userNote: String = ""
    ): Result<AnalyzedCheckpointDraft> {
        return try {
            val response = withTimeout(60_000L) {
                visionAnalyzerModel.generateContent(
                    content {
                        image(bitmap)
                        text(
                            """
                            วิเคราะห์ภาพนี้ (อาจเป็นภาพหน้าจอโพสต์จากเพจ CheckDan หรือภาพถ่ายถนน/ด่านตรวจตำรวจ/รถติดในประเทศไทย)
                            สรุปข้อมูลออกมาเป็น JSON ตามสคีมา เพื่อช่วยกรอกแจ้งเตือนให้ผู้เดินทางคนอื่นทราบ พร้อมแนะนำเส้นทางเลี่ยงที่เป็นประโยชน์
                            ข้อมูลเพิ่มเติมจากผู้ใช้: $userNote
                            """.trimIndent()
                        )
                    }
                )
            }
            val jsonString = response.text
                ?: return Result.failure(IllegalStateException("โมเดลไม่ส่งผลวิเคราะห์กลับมา"))

            val json = JSONObject(jsonString)
            val draft = AnalyzedCheckpointDraft(
                title = json.optString("title", "จุดตั้งด่านตรวจ / ชะลอตัว"),
                roadName = json.optString("roadName", "ถนนสายหลัก"),
                province = json.optString("province", "กรุงเทพมหานคร"),
                category = CheckpointCategory.fromRaw(json.optString("category")),
                severity = AlertSeverity.fromRaw(json.optString("severity")),
                description = json.optString("description", "ตรวจสอบจากภาพที่อัปโหลด"),
                detourHint = json.optString("detourHint", "แนะนำตรวจสอบเส้นทางเลี่ยงใกล้เคียง")
            )
            Result.success(draft)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image analysis timed out", e)
            Result.failure(IllegalStateException("การวิเคราะห์ภาพใช้เวลานานเกินกำหนด กรุณาลองใหม่"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image analysis failed", e)
            Result.failure(e)
        }
    }

    // Runtime AI Image Generation (Nano Banana 2.1) with 1K / 2K / 4K resolution selector
    suspend fun generateRouteVisualMap(
        routeTitle: String,
        detourSummary: String,
        sizeOption: AiImageSizeOption
    ): Result<Bitmap> {
        return try {
            val targetSize = when (sizeOption) {
                AiImageSizeOption.SIZE_1K -> ImageSize.SIZE_1K
                AiImageSizeOption.SIZE_2K -> ImageSize.SIZE_2K
                AiImageSizeOption.SIZE_4K -> ImageSize.SIZE_4K
            }
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(targetSize)
                    .build()
            }
            val imageModel = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = config
            )
            val prompt = """
                High-clarity modern dark-mode 3D isometric navigation map diagram for a Thai road trip: "$routeTitle".
                Show a deep midnight navy road network with a glowing emerald-teal smooth detour route ribbon bypassing an amber-red congested checkpoint zone.
                Include subtle glowing route pins, elevated expressway curves, clean futuristic GPS HUD aesthetic, high contrast, crisp cartographic readability, no garbled text.
                Context: $detourSummary
            """.trimIndent()

            val response = withTimeout(60_000L) {
                imageModel.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            val bitmap = imagePart?.image
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("โมเดลไม่ได้สร้างภาพกลับมา กรุณาลองใหม่อีกครั้ง"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Route image generation timed out", e)
            Result.failure(IllegalStateException("การสร้างภาพจำลองเส้นทางหมดเวลาหลัง 60 วินาที กรุณาลองใหม่"))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded", e)
            Result.failure(IllegalStateException("เกินโควตาการสร้างภาพในขณะนี้ (ต้องใช้แผน Firebase Blaze หรือรอสักครู่)"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Route image generation failed", e)
            Result.failure(e)
        }
    }
}
