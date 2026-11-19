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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.auth.performGoogleSignOut
import com.example.viewmodel.CheckDanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun OfflineMapsScreen(
    viewModel: CheckDanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()
    val regions by viewModel.offlineRegions.collectAsStateWithLifecycle()
    val pendingReports by viewModel.pendingOfflineReports.collectAsStateWithLifecycle()
    val savedRoutes by viewModel.savedRoutes.collectAsStateWithLifecycle()

    val downloadedMb = remember(regions) { regions.filter { it.downloaded }.sumOf { it.sizeMb } }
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
                            text = if (isOffline) "โหมดจุดอับสัญญาณทำงานอยู่" else "พร้อมใช้งานออฟไลน์ $downloadedCount ภูมิภาค ($downloadedMb MB)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF062119),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "แผนที่ออฟไลน์และการตั้งค่า",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "นำทางเสถียรแม้ไม่มีสัญญาณมือถือในป่าเขาหรือทางหลวงต่างจังหวัด",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE7F7)
                        )
                    }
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
                        title = "เปิดโหมดออฟไลน์ (พื้นที่อับสัญญาณ)",
                        subtitle = "ใช้แผนที่เวกเตอร์ออฟไลน์ แคชด่านตรวจ และเสียงนำทางไทยในเครื่อง",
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
                            "พร้อมแสดงแผนที่และจราจรสดจาก Google Maps"
                        } else {
                            "ใช้แผนที่เวกเตอร์ออฟไลน์เสถียรสูง (เพิ่ม MAPS_API_KEY ใน Secrets เพื่อเปิดไทล์ Google Maps)"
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

        // Pending Offline Sync Queue Banner (if any reports were queued while offline)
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
                            text = "ระบบจะส่งข้อมูลทั้งหมดขึ้น Cloud Firestore อัตโนมัติทันทีที่กลับสู่ออนไลน์",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Offline Regional Map Packs Header
        item {
            Text(
                text = "ชุดแผนที่ออฟไลน์รายภูมิภาค (ประเทศไทย)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(regions, key = { it.regionId }) { region ->
            OfflineRegionPackCard(
                region = region,
                onToggleDownload = { viewModel.toggleOfflineRegionDownload(region) }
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
                            .height(44.dp)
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
    onToggleDownload: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (region.downloaded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = region.nameTh,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${region.sizeMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = region.provincesSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ครอบคลุมจุดอับสัญญาณ: ${region.deadZoneCoverage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onToggleDownload,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (region.downloaded) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (region.downloaded) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("download_region_${region.regionId}")
            ) {
                Icon(
                    imageVector = if (region.downloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (region.downloaded) "พร้อมใช้" else "โหลด",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
