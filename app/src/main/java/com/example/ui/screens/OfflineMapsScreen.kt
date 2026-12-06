package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.OfflineMapRegionEntity
import com.example.data.model.MapEngineMode
import com.example.data.model.NavigationDataMode
import com.example.data.model.RegionPackDownloadProgress
import com.example.service.OfflineNavigationEngine
import com.example.ui.auth.performGoogleSignOut
import com.example.viewmodel.CheckDanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun OfflineMapsScreen(
    viewModel: CheckDanViewModel,
    onOpenRegionOnMap: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()
    val failoverStatus by viewModel.offlineFailoverStatus.collectAsStateWithLifecycle()
    val regions by viewModel.offlineRegions.collectAsStateWithLifecycle()
    val downloadProgressMap by viewModel.regionDownloadProgress.collectAsStateWithLifecycle()
    val isRefreshingCaches by viewModel.isRefreshingCaches.collectAsStateWithLifecycle()
    val isOfflineThaiVoiceReady by viewModel.isOfflineThaiVoiceReady.collectAsStateWithLifecycle()
    val voiceStatusLabel by viewModel.voiceEngineStatusLabel.collectAsStateWithLifecycle()
    val pendingReports by viewModel.pendingOfflineReports.collectAsStateWithLifecycle()
    val savedRoutes by viewModel.savedRoutes.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.warmUpOfflineThaiVoice()
    }

    val downloadedMb = remember(regions) { regions.filter { it.downloaded }.sumOf { it.sizeMb } }
    val totalAvailableMb = remember(regions) { regions.sumOf { it.sizeMb }.coerceAtLeast(1) }
    val downloadedCount = remember(regions) { regions.count { it.downloaded } }
    val userEmail = Firebase.auth.currentUser?.email ?: ""
    val userName = Firebase.auth.currentUser?.displayName ?: "นักเดินทางไทย"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Hero Offline Resilience Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_offline_map_mountain_1795094073627),
                    contentDescription = "แผนที่ออฟไลน์สำหรับพื้นที่ห่างไกลและภูเขาในประเทศไทย",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x550B132B), Color(0xDD0B132B))
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Surface(
                        color = if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${failoverStatus.dataMode.badgeTh} • พร้อม $downloadedCount/${regions.size} ภูมิภาค ($downloadedMb MB)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF062119),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "แผนที่ออฟไลน์และการสลับแคชอัตโนมัติ",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "สลับจากสตรีมจราจรสดเป็นข้อมูลแคชในเครื่องทันทีเมื่อสัญญาณหลุด พร้อมเสียงนำทางไทยต่อเนื่อง",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE7F7)
                        )
                    }
                }
            }
        }

        // Failover Telemetry & Offline Thai Voice Readiness Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isOffline) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (failoverStatus.dataMode == NavigationDataMode.LIVE_STREAMING) {
                                    Icons.Filled.CloudDone
                                } else {
                                    Icons.Filled.CloudOff
                                },
                                contentDescription = null,
                                tint = if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = failoverStatus.dataMode.badgeTh,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "แคชจราจรล่าสุด: ${OfflineNavigationEngine.formatRelativeCacheAgeTh(failoverStatus.lastTrafficSnapshotEpochMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.refreshAllOfflineCaches() },
                            enabled = !isOffline && !isRefreshingCaches,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("refresh_offline_caches_button")
                        ) {
                            if (isRefreshingCaches) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("อัปเดตแคช", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // On-Device Thai Voice Readiness Row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (isOfflineThaiVoiceReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ระบบเสียงนำทางภาษาไทยออฟไลน์",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = voiceStatusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Storage Utilization Bar
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "พื้นที่เก็บแพ็กแผนที่ภูมิภาคในเครื่อง",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$downloadedMb / $totalAvailableMb MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadedMb.toFloat() / totalAvailableMb.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Core Switches Card: Offline Dead-Zone Mode, Dark Mode, Map Engine, Alert Radius
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Filled.CloudOff,
                        title = "บังคับใช้โหมดออฟไลน์ (ทดสอบสลับแคชทันที)",
                        subtitle = "จำลองพื้นที่อับสัญญาณเพื่อใช้แพ็กแผนที่ภูมิภาคและเสียงนำทางไทยในเครื่อง",
                        checked = prefs.offlineModeForced,
                        onCheckedChange = { viewModel.setOfflineModeForced(it) },
                        testTag = "switch_offline_mode"
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingSwitchRow(
                        icon = Icons.Filled.DarkMode,
                        title = "โหมดมืดถนอมสายตา (Dark Mode)",
                        subtitle = "ลดแสงจ้าสำหรับการขับขี่ยามค่ำคืนและสภาพแสงน้อย",
                        checked = prefs.darkModeEnabled,
                        onCheckedChange = { viewModel.setDarkMode(it) },
                        testTag = "switch_dark_mode"
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingSwitchRow(
                        icon = Icons.Filled.Map,
                        title = "ใช้ไทล์ Google Maps สด (เมื่อออนไลน์)",
                        subtitle = if (viewModel.isGoogleMapsKeyConfigured) {
                            "สลับกลับเป็นแผนที่เวกเตอร์ออฟไลน์อัตโนมัติทันทีที่สัญญาณขาดหาย"
                        } else {
                            "กำลังใช้แผนที่เวกเตอร์ออฟไลน์เสถียรสูง (เพิ่ม MAPS_API_KEY ใน Secrets เพื่อเปิด Google Maps)"
                        },
                        checked = prefs.mapEngineMode == MapEngineMode.GOOGLE_MAPS && viewModel.isGoogleMapsKeyConfigured,
                        onCheckedChange = { useGoogle ->
                            viewModel.setMapEngineMode(
                                if (useGoogle) MapEngineMode.GOOGLE_MAPS else MapEngineMode.VECTOR_OFFLINE
                            )
                        },
                        testTag = "switch_google_maps_engine"
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ระยะแจ้งเตือนด่านล่วงหน้า",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "${prefs.alertRadiusMeters} เมตร",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = prefs.alertRadiusMeters.toFloat(),
                        onValueChange = { viewModel.setAlertRadius(it.toInt()) },
                        valueRange = 300f..3000f,
                        steps = 8,
                        modifier = Modifier.testTag("alert_radius_slider")
                    )

                    OutlinedButton(
                        onClick = { viewModel.triggerTestProximityAlert() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_push_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ทดสอบแจ้งเตือน Push + เสียงไทยล่วงหน้า")
                    }
                }
            }
        }

        // Pending Offline Sync Queue Banner
        if (pendingReports.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "คิวรายงานด่านตรวจรอซิงก์ (${pendingReports.size} รายการ)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ระบบจะส่งข้อมูลทั้งหมดขึ้น Cloud Firestore อัตโนมัติทันทีที่สัญญาณอินเทอร์เน็ตกลับมา",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Offline Regional Map Packs Header
        item {
            Column {
                Text(
                    text = "ชุดข้อมูลแผนที่ออฟไลน์รายภูมิภาค (ประเทศไทย)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ดาวน์โหลดเฉพาะภูมิภาคที่จะเดินทาง เพื่อเก็บโครงข่ายถนน จราจรแคช และด่านตรวจไว้ในฐานข้อมูลเครื่อง",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(regions, key = { it.regionId }) { region ->
            OfflineRegionPackCard(
                region = region,
                downloadProgress = downloadProgressMap[region.regionId],
                isOffline = isOffline,
                onDownload = { viewModel.downloadOfflineRegionPack(region) },
                onCancelDownload = { viewModel.cancelRegionDownload(region.regionId) },
                onDelete = { viewModel.deleteOfflineRegionPack(region) },
                onOpenOnMap = { onOpenRegionOnMap(region.regionId) }
            )
        }

        // Cloud Saved Routes Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "เส้นทางโปรดที่บันทึกบน Cloud (${savedRoutes.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (savedRoutes.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ยังไม่มีเส้นทางโปรดที่บันทึกไว้ คุณสามารถกดปุ่มบุ๊กมาร์กในหน้าแผนที่เพื่อบันทึกเส้นทางเลี่ยงด่านประจำของคุณได้เลยครับ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(savedRoutes, key = { it.id }) { route ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Route,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = route.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${route.originName} → ${route.destinationName} • ${route.distanceKm} กม. (${route.estimatedMinutes} นาที)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteSavedRoute(route.id) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "ลบเส้นทางโปรด",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Account & Sign Out Card
        item {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.stopNavigation()
                            performGoogleSignOut(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ออกจากระบบ")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun OfflineRegionPackCard(
    region: OfflineMapRegionEntity,
    downloadProgress: RegionPackDownloadProgress?,
    isOffline: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDelete: () -> Unit,
    onOpenOnMap: () -> Unit
) {
    val isDownloading = downloadProgress != null
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                when {
                    isDownloading -> MaterialTheme.colorScheme.secondary
                    region.downloaded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = region.nameTh,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${region.sizeMb} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = region.provincesSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "จุดอับสัญญาณที่รองรับ: ${region.deadZoneCoverage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (isDownloading && downloadProgress != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = downloadProgress.stageLabelTh,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(downloadProgress.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onCancelDownload) {
                        Text("ยกเลิกการโหลด")
                    }
                }
            } else if (region.downloaded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ติดตั้งแล้ว (v${region.packVersion}) • ถนนหลัก ${region.cachedCorridorsCount.coerceAtLeast(1)} สาย • ด่านในแคช ${region.cachedCheckpointsCount} จุด • อัปเดต${OfflineNavigationEngine.formatRelativeCacheAgeTh(region.lastTrafficSnapshotEpochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onOpenOnMap,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("open_region_${region.regionId}")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("เปิดนำทาง", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDownload,
                        enabled = !isOffline,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("update_region_${region.regionId}")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "อัปเดตแพ็ก", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("อัปเดต", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("delete_region_${region.regionId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "ลบแพ็กแผนที่ภูมิภาคนี้",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onDownload,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_region_${region.regionId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ดาวน์โหลดแพ็กแผนที่ภูมิภาคนี้ (${region.sizeMb} MB)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
