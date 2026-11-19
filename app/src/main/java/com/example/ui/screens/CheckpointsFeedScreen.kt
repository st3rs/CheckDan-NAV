package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertSource
import com.example.data.model.CheckpointAlert
import com.example.data.model.CheckpointCategory
import com.example.data.model.ThailandMapData
import com.example.viewmodel.CheckDanViewModel
import com.example.viewmodel.VisionAnalyzeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckpointsFeedScreen(
    viewModel: CheckDanViewModel,
    openReportSheetInitially: Boolean,
    onConsumedInitialSheet: () -> Unit,
    onJumpToMapDetour: (CheckpointAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val checkpoints by viewModel.activeCheckpoints.collectAsStateWithLifecycle()
    val selectedProvince by viewModel.selectedProvinceFilter.collectAsStateWithLifecycle()
    val visionState by viewModel.visionAnalyzeState.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()

    var showReportSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openReportSheetInitially) {
        if (openReportSheetInitially) {
            showReportSheet = true
            onConsumedInitialSheet()
        }
    }

    val filteredCheckpoints = remember(checkpoints, selectedProvince) {
        if (selectedProvince == "ทั้งหมด") checkpoints
        else checkpoints.filter { it.province == selectedProvince }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        // Header + CheckDan Facebook Quick Link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "แจ้งเตือนด่านตรวจสด",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ข้อมูลจากชุมชน CheckDan และผู้เดินทางจริง (${filteredCheckpoints.size} จุด)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showReportSheet = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_report_sheet_button")
            ) {
                Icon(Icons.Filled.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("แจ้งด่าน", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(12.dp))

        // CheckDan Community Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ชุมชน facebook.com/checkdan",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ดูอัปเดตจากเพจ หรือแคปภาพโพสต์มาให้ Gemini AI ช่วยวิเคราะห์ลงแผนที่ได้ทันที",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ThailandMapData.CHECKDAN_FACEBOOK_URL))
                        context.startActivity(intent)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("open_checkdan_facebook_button")
                ) {
                    Text("เปิดเพจ", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "เปิดเพจ CheckDan", modifier = Modifier.size(14.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Province Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val provinces = listOf("ทั้งหมด") + ThailandMapData.thaiProvinces
            provinces.forEach { prov ->
                FilterChip(
                    selected = selectedProvince == prov,
                    onClick = { viewModel.setProvinceFilter(prov) },
                    label = { Text(prov, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Checkpoints Feed List
        if (filteredCheckpoints.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "เส้นทางในจังหวัด$selectedProvince ปลอดโปร่ง",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "หากพบจุดตั้งด่าน สามารถกด 'แจ้งด่าน' เพื่อช่วยผู้เดินทางคนอื่นได้เลยครับ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredCheckpoints, key = { it.id }) { alert ->
                    CheckpointFeedCard(
                        alert = alert,
                        onConfirm = { viewModel.confirmCheckpointStillActive(alert) },
                        onVoteCleared = { viewModel.voteCheckpointCleared(alert) },
                        onShowDetour = { onJumpToMapDetour(alert) }
                    )
                }
            }
        }
    }

    if (showReportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showReportSheet = false
                viewModel.resetVisionAnalysis()
            },
            sheetState = sheetState
        ) {
            ReportCheckpointSheetContent(
                visionState = visionState,
                isOffline = isOffline,
                onPickImageForAi = { bitmap ->
                    viewModel.analyzeCheckpointPhoto(bitmap)
                },
                onSubmit = { title, road, province, category, severity, source, desc, detour ->
                    viewModel.submitCheckpointReport(
                        title = title,
                        roadName = road,
                        province = province,
                        category = category,
                        severity = severity,
                        source = source,
                        description = desc,
                        detourHint = detour,
                        onSuccess = { showReportSheet = false }
                    )
                }
            )
        }
    }
}

@Composable
private fun CheckpointFeedCard(
    alert: CheckpointAlert,
    onConfirm: () -> Unit,
    onVoteCleared: () -> Unit,
    onShowDetour: () -> Unit
) {
    val severityColor = when (alert.severityEnum()) {
        AlertSeverity.HIGH -> MaterialTheme.colorScheme.error
        AlertSeverity.MEDIUM -> MaterialTheme.colorScheme.secondary
        AlertSeverity.LOW -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = severityColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = alert.categoryEnum().shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = severityColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = alert.sourceEnum().labelTh,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = alert.province,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = alert.roadName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!alert.description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = alert.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!alert.detourHint.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.AltRoute,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ทางเลี่ยง: ${alert.detourHint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onConfirm,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ยังตั้ง (${alert.confirmCount})", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onVoteCleared,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Text("เลิกด่าน (${alert.clearVotes}/3)", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onShowDetour,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Text("ดูทางเลี่ยง", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ReportCheckpointSheetContent(
    visionState: VisionAnalyzeUiState,
    isOffline: Boolean,
    onPickImageForAi: (android.graphics.Bitmap) -> Unit,
    onSubmit: (
        title: String,
        roadName: String,
        province: String,
        category: CheckpointCategory,
        severity: AlertSeverity,
        source: AlertSource,
        description: String?,
        detourHint: String?
    ) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var roadName by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("กรุงเทพมหานคร") }
    var category by remember { mutableStateOf(CheckpointCategory.TRAFFIC_LAW) }
    var severity by remember { mutableStateOf(AlertSeverity.MEDIUM) }
    var source by remember { mutableStateOf(AlertSource.CROWDSOURCED) }
    var description by remember { mutableStateOf("") }
    var detourHint by remember { mutableStateOf("") }

    // Auto-fill form when Gemini Vision finishes analyzing a road photo or CheckDan screenshot
    LaunchedEffect(visionState) {
        if (visionState is VisionAnalyzeUiState.Success) {
            val draft = visionState.draft
            title = draft.title
            roadName = draft.roadName
            province = draft.province
            category = draft.category
            severity = draft.severity
            description = draft.description
            detourHint = draft.detourHint
            source = AlertSource.CHECKDAN_COMMUNITY
        }
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bitmap = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
            if (bitmap != null) {
                onPickImageForAi(bitmap)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "รายงานจุดตั้งด่าน / จราจร",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isOffline) {
                "ขณะนี้ออฟไลน์ รายงานจะถูกบันทึกไว้ในเครื่องและซิงก์อัตโนมัติเมื่อมีสัญญาณ"
            } else {
                "แบ่งปันตำแหน่งด่านตรวจให้ผู้เดินทางรอบข้างทราบแบบเรียลไทม์"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        // Gemini Vision Auto-Fill Card using Android Photo Picker
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "วิเคราะห์ภาพถนน / แคปหน้าจอ CheckDan ด้วย Gemini",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "เลือกรูปถ่ายด่านตรวจ สภาพจราจร หรือภาพโพสต์จาก CheckDan เพื่อให้ AI กรอกข้อมูลและแนะนำทางเลี่ยงให้อัตโนมัติ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(Modifier.height(10.dp))

                when (visionState) {
                    is VisionAnalyzeUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "กำลังวิเคราะห์ภาพด้วย Gemini Vision...",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    is VisionAnalyzeUiState.Error -> {
                        Text(
                            text = visionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    is VisionAnalyzeUiState.Success -> {
                        Text(
                            text = "วิเคราะห์ภาพสำเร็จ! กรอกรายละเอียดด้านล่างให้แล้ว ตรวจสอบก่อนกดส่งได้เลย",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    VisionAnalyzeUiState.Idle -> {}
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = visionState !is VisionAnalyzeUiState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_photo_vision_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("เลือกรูปถ่าย / ภาพแคป CheckDan เพื่อวิเคราะห์", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("หัวข้อจุดตรวจ *") },
            placeholder = { Text("เช่น ด่านตรวจแอลกอฮอล์ แยกอโศก") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_title_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = roadName,
            onValueChange = { roadName = it },
            label = { Text("ชื่อถนนและทิศทาง *") },
            placeholder = { Text("เช่น ถนนรัชดาภิเษก ขาออก หน้าศาลอาญา") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_road_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = province,
            onValueChange = { province = it },
            label = { Text("จังหวัด") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        Text("ประเภทจุดตรวจ", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CheckpointCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.shortLabel) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("ระดับความหนาแน่น", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlertSeverity.entries.forEach { sev ->
                FilterChip(
                    selected = severity == sev,
                    onClick = { severity = sev },
                    label = { Text(sev.labelTh) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("รายละเอียดเพิ่มเติม (ไม่บังคับ)") },
            placeholder = { Text("ตั้งกรวยกี่เลน รถติดสะสมยาวแค่ไหน") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = detourHint,
            onValueChange = { detourHint = it },
            label = { Text("คำแนะนำทางเลี่ยง (ไม่บังคับ)") },
            placeholder = { Text("เช่น ใช้ซอยลัดหรือขึ้นทางด่วน") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                onSubmit(title, roadName, province, category, severity, source, description, detourHint)
            },
            enabled = title.trim().length >= 2 && roadName.trim().length >= 2,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_checkpoint_report_button")
        ) {
            Text(
                text = if (isOffline) "บันทึกลงคิวออฟไลน์" else "ส่งรายงานแจ้งเตือนด่านทันที",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
