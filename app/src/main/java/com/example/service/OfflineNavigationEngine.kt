package com.example.service

import com.example.data.model.CheckpointAlert
import com.example.data.model.NavigationDataMode
import com.example.data.model.OfflineFailoverStatus
import com.example.data.model.RoadCorridor
import com.example.data.model.RouteOption
import com.example.data.model.ThailandMapData
import com.example.data.model.TrafficLevel
import com.example.data.model.TurnStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Orchestrates live traffic corridor streaming, automatic live-to-cached failover mode calculation,
 * and 100% offline-capable Thai voice guidance phrase synthesis.
 */
object OfflineNavigationEngine {

    fun resolveDataMode(
        isSystemOnline: Boolean,
        offlineModeForced: Boolean
    ): NavigationDataMode = when {
        offlineModeForced -> NavigationDataMode.LOCAL_CACHED_MANUAL
        !isSystemOnline -> NavigationDataMode.LOCAL_CACHED_AUTO
        else -> NavigationDataMode.LIVE_STREAMING
    }

    /**
     * Streams live regional traffic updates while online. Each emitted snapshot is automatically
     * persisted to Room by the ViewModel so sudden signal drops seamlessly inherit the freshest data.
     */
    fun observeLiveTrafficStream(regionId: String): Flow<List<RoadCorridor>> = flow {
        val baseCorridors = ThailandMapData.corridorsForRegion(regionId)
        var cycle = 0
        while (true) {
            val now = System.currentTimeMillis()
            val updated = baseCorridors.mapIndexed { idx, corridor ->
                val drift = ((cycle + idx) % 3) - 1 // -1, 0, +1 minor live fluctuation
                val adjustedSpeed = (corridor.avgSpeedKmh + drift * 4).coerceIn(14, 105)
                val dynamicLevel = when {
                    adjustedSpeed <= 26 -> TrafficLevel.HEAVY
                    adjustedSpeed <= 48 -> TrafficLevel.MODERATE
                    else -> TrafficLevel.CLEAR
                }
                corridor.copy(
                    avgSpeedKmh = adjustedSpeed,
                    trafficLevel = dynamicLevel,
                    cachedAtEpochMs = now
                )
            }
            emit(updated)
            cycle++
            delay(12_000L)
        }
    }

    /**
     * Builds a natural Thai spoken transition cue whenever the app automatically switches between
     * live traffic streaming and local cached data due to internet signal loss or recovery.
     */
    fun buildModeTransitionSpeechTh(
        previous: NavigationDataMode,
        next: NavigationDataMode,
        regionNameTh: String,
        isRegionDownloaded: Boolean,
        lastSnapshotEpochMs: Long
    ): String? {
        if (previous == next) return null
        return when (next) {
            NavigationDataMode.LOCAL_CACHED_AUTO -> {
                val ageHint = formatRelativeCacheAgeTh(lastSnapshotEpochMs)
                if (isRegionDownloaded) {
                    "สัญญาณอินเทอร์เน็ตขาดหาย ระบบสลับไปใช้แผนที่ออฟไลน์$regionNameTh และข้อมูลจราจรแคช$ageHint อัตโนมัติแล้วครับ เสียงนำทางภาษาไทยยังคงทำงานต่อเนื่อง"
                } else {
                    "สัญญาณอินเทอร์เน็ตขาดหาย ระบบสลับไปใช้ข้อมูลแคชพื้นฐานในเครื่องอัตโนมัติ เสียงนำทางภาษาไทยยังทำงานปกติ แนะนำโหลดแพ็กแผนที่$regionNameTh เมื่อมีสัญญาณครับ"
                }
            }
            NavigationDataMode.LOCAL_CACHED_MANUAL -> {
                "เข้าสู่โหมดนำทางออฟไลน์ ใช้แพ็กแผนที่$regionNameTh และเสียงนำทางภาษาไทยในเครื่องเต็มระบบครับ"
            }
            NavigationDataMode.LIVE_STREAMING -> {
                if (previous == NavigationDataMode.LOCAL_CACHED_AUTO) {
                    "สัญญาณอินเทอร์เน็ตกลับมาแล้วครับ ระบบสลับกลับสู่การสตรีมจราจรสดและด่านตรวจเรียลไทม์อัตโนมัติ"
                } else {
                    "เชื่อมต่อออนไลน์แล้วครับ กำลังซิงก์จราจรสดและจุดตั้งด่านล่าสุด"
                }
            }
        }
    }

    /**
     * Generates accurate, distance-calibrated Thai turn-by-turn voice instructions completely offline.
     */
    fun buildAccurateThaiTurnGuidance(
        step: TurnStep,
        remainingMeters: Int = step.distanceMeters,
        isOffline: Boolean
    ): String {
        val roundedMeters = when {
            remainingMeters >= 1000 -> remainingMeters
            remainingMeters >= 200 -> (remainingMeters / 50) * 50
            else -> remainingMeters.coerceAtLeast(50)
        }
        val distancePhrase = if (roundedMeters >= 1000) {
            val km = String.format(java.util.Locale.US, "%.1f", roundedMeters / 1000.0)
            "อีก $km กิโลเมตร"
        } else {
            "อีก $roundedMeters เมตร"
        }

        val maneuverLead = when (step.maneuverIcon) {
            "DETOUR" -> "เตรียมเบี่ยงเข้าเส้นทางเลี่ยง"
            "LEFT" -> "เตรียมชิดซ้ายเพื่อเลี้ยวซ้าย"
            "RIGHT" -> "เตรียมชิดขวาเพื่อเลี้ยวขวา"
            "UTURN" -> "เตรียมกลับรถข้างหน้า"
            "ARRIVE" -> "ใกล้ถึงจุดหมายแล้วครับ"
            else -> "ตรงไปตามเส้นทาง"
        }

        val cautionSuffix = if (step.hasNearbyCheckpoint) {
            if (isOffline) " ระวังจุดตั้งด่านจากข้อมูลแคชในบริเวณนี้ด้วยนะครับ"
            else " ระวังจุดตั้งด่านตรวจข้างหน้าบนเส้นทางนี้ด้วยนะครับ"
        } else {
            ""
        }

        return "$distancePhrase $maneuverLead ${step.instructionTh}$cautionSuffix"
    }

    /**
     * Generates Thai proximity warning speech for an approaching checkpoint using either live
     * or locally cached data.
     */
    fun buildCheckpointWarningSpeech(
        alert: CheckpointAlert,
        distanceMeters: Int,
        isOffline: Boolean
    ): String {
        val sourceNote = if (isOffline) "จากข้อมูลแคชออฟไลน์ " else ""
        val detourPart = alert.detourHint?.takeIf { it.isNotBlank() }?.let { " แนะนำทางเลี่ยง: $it" } ?: ""
        return "ระวังข้างหน้าอีก $distanceMeters เมตร ${sourceNote}มี${alert.title} บน${alert.roadName}$detourPart"
    }

    /**
     * Deterministic, zero-latency Thai voice co-pilot responder when the device is offline.
     * Uses real Room-cached checkpoints, cached traffic corridors, and the active route steps.
     */
    fun answerOfflineThaiQuery(
        query: String,
        activeRoute: RouteOption,
        currentStepIndex: Int,
        cachedCheckpoints: List<CheckpointAlert>,
        cachedCorridors: List<RoadCorridor>,
        failoverStatus: OfflineFailoverStatus
    ): String {
        val q = query.lowercase()
        val regionName = failoverStatus.activeRegionNameTh
        val cacheAge = formatRelativeCacheAgeTh(failoverStatus.lastTrafficSnapshotEpochMs)

        return when {
            q.contains("ด่าน") || q.contains("ตำรวจ") || q.contains("ตรวจ") -> {
                val relevant = cachedCheckpoints.take(2)
                if (relevant.isEmpty()) {
                    "จากข้อมูลแคชออฟไลน์ใน$regionName ยังไม่พบจุดตั้งด่านบนเส้นทางนี้ครับ ขับขี่ปลอดภัยนะครับ"
                } else {
                    val summary = relevant.joinToString(" และ ") { "${it.title} บริเวณ${it.roadName}" }
                    "ข้อมูลแคชออฟไลน์พบด่านตรวจ ${cachedCheckpoints.size} จุด เช่น $summary เส้นทาง${activeRoute.labelTh}พร้อมนำทางเลี่ยงต่อเนื่องครับ"
                }
            }
            q.contains("เลี่ยง") || q.contains("ทางลัด") || q.contains("เส้นทาง") -> {
                if (activeRoute.isDetourRecommended) {
                    "ตอนนี้คุณกำลังใช้${activeRoute.labelTh} ซึ่งเป็นเส้นทางเลี่ยงที่ปลอดด่านอยู่แล้วครับ ประหยัดเวลาได้ประมาณ ${activeRoute.savedMinutesVsPrimary} นาที"
                } else {
                    "แนะนำสลับไปใช้เส้นทางเลี่ยงบนหน้าแผนที่ได้ทันทีครับ เพื่อหลีกเลี่ยงจุดตั้งด่าน ${activeRoute.checkpointCountOnRoute} จุดข้างหน้า"
                }
            }
            q.contains("รถติด") || q.contains("จราจร") || q.contains("ติดไหม") -> {
                val heavy = cachedCorridors.filter { it.trafficLevel == TrafficLevel.HEAVY }
                val clear = cachedCorridors.filter { it.trafficLevel == TrafficLevel.CLEAR }
                if (heavy.isNotEmpty()) {
                    val heavyNames = heavy.take(2).joinToString(" และ ") { it.nameTh }
                    val clearHint = clear.firstOrNull()?.let { " แนะนำใช้${it.nameTh}ซึ่งคล่องตัวกว่า" } ?: ""
                    "จากแคชจราจร$cacheAge พบการจราจรติดขัดบริเวณ $heavyNames$clearHint ครับ"
                } else {
                    "จากแคชจราจร$cacheAge เส้นทางใน$regionName โดยรวมยังเคลื่อนตัวได้ดีครับ"
                }
            }
            q.contains("กี่นาที") || q.contains("ไกลไหม") || q.contains("ถึง") || q.contains("ระยะทาง") -> {
                "เส้นทาง${activeRoute.labelTh} ไป${activeRoute.destinationName} ระยะทางรวม ${activeRoute.distanceKm} กิโลเมตร คาดว่าจะใช้เวลาประมาณ ${activeRoute.estimatedMinutes} นาทีครับ"
            }
            q.contains("เลี้ยว") || q.contains("ต่อไป") || q.contains("ข้างหน้า") -> {
                val nextStep = activeRoute.steps.getOrNull(currentStepIndex) ?: activeRoute.steps.firstOrNull()
                if (nextStep != null) {
                    buildAccurateThaiTurnGuidance(nextStep, isOffline = true)
                } else {
                    "ตรงไปตามเส้นทาง${activeRoute.labelTh} มุ่งหน้า${activeRoute.destinationName}ครับ"
                }
            }
            else -> {
                val packStatus = if (failoverStatus.isActiveRegionDownloaded) {
                    "แพ็กแผนที่$regionName พร้อมใช้งานเต็มรูปแบบ"
                } else {
                    "กำลังใช้ข้อมูลแคชพื้นฐานในเครื่อง"
                }
                "ขณะนี้อยู่ในโหมดออฟไลน์ครับ $packStatus มีด่านตรวจในแคช ${cachedCheckpoints.size} จุด และแคชจราจรอัปเดต$cacheAge คุณสามารถถามเรื่องด่านตรวจ รถติด หรือทางเลี่ยงได้เลยครับ"
            }
        }
    }

    fun formatRelativeCacheAgeTh(epochMs: Long): String {
        if (epochMs <= 0L) return "ล่าสุดในเครื่อง"
        val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "เมื่อสักครู่"
            diffSec < 3600L -> "เมื่อ ${diffSec / 60L} นาทีที่แล้ว"
            diffSec < 86400L -> "เมื่อ ${diffSec / 3600L} ชั่วโมงที่แล้ว"
            else -> "เมื่อ ${diffSec / 86400L} วันที่แล้ว"
        }
    }
}
