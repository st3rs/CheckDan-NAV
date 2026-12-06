package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import com.example.data.model.AlertSeverity
import com.example.data.model.CheckpointAlert
import com.example.data.model.MapEngineMode
import com.example.data.model.NavigationDataMode
import com.example.data.model.RouteOption
import com.example.data.model.ThailandMapData
import com.example.service.OfflineNavigationEngine
import com.example.ui.components.GoogleMapsLayer
import com.example.ui.components.TacticalVectorMap
import com.example.viewmodel.CheckDanViewModel

@Composable
fun MapNavigationScreen(
    viewModel: CheckDanViewModel,
    onOpenQuickReport: () -> Unit,
    onOpenVoiceCoPilot: () -> Unit,
    onOpenOfflinePacks: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()
    val failoverStatus by viewModel.offlineFailoverStatus.collectAsStateWithLifecycle()
    val roadCorridors by viewModel.activeRoadCorridors.collectAsStateWithLifecycle()
    val offlineRegions by viewModel.offlineRegions.collectAsStateWithLifecycle()
    val navState by viewModel.navState.collectAsStateWithLifecycle()
    val checkpoints by viewModel.activeCheckpoints.collectAsStateWithLifecycle()
    val selectedCheckpoint by viewModel.selectedCheckpoint.collectAsStateWithLifecycle()

    val downloadedRegionIds = remember(offlineRegions) {
        offlineRegions.filter { it.downloaded }.map { it.regionId }.toSet()
    }
    val allPresets = remember { ThailandMapData.allRoutePresets() }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) viewModel.startGpsTrackingIfPermitted()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.triggerTestProximityAlert()
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.startGpsTrackingIfPermitted()
        }
    }

    val useGoogleMaps = !isOffline &&
        prefs.mapEngineMode == MapEngineMode.GOOGLE_MAPS &&
        viewModel.isGoogleMapsKeyConfigured

    Box(modifier = modifier.fillMaxSize()) {
        // Map Engine Layer (Google Maps live when online + key configured, else High-Stability Vector Offline Map)
        if (useGoogleMaps) {
            GoogleMapsLayer(
                preset = navState.selectedPreset,
                useDetourRoute = navState.useDetourRoute,
                vehiclePosition = navState.activeVehiclePosition,
                checkpoints = checkpoints,
                showTrafficLayer = prefs.showTrafficLayer,
                isDarkTheme = prefs.darkModeEnabled,
                hasLocationPermission = hasLocationPermission,
                onCheckpointTapped = { viewModel.selectCheckpointOnMap(it) }
            )
        } else {
            TacticalVectorMap(
                preset = navState.selectedPreset,
                useDetourRoute = navState.useDetourRoute,
                vehiclePosition = navState.activeVehiclePosition,
                roadCorridors = roadCorridors,
                isUsingCachedTraffic = isOffline,
                checkpoints = checkpoints,
                selectedCheckpoint = selectedCheckpoint,
                showTrafficLayer = prefs.showTrafficLayer,
                isDarkTheme = prefs.darkModeEnabled,
                onCheckpointTapped = { viewModel.selectCheckpointOnMap(it) }
            )
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Status Pill Row + Quick Dark Mode & Voice Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusPillText = when (failoverStatus.dataMode) {
                    NavigationDataMode.LIVE_STREAMING ->
                        "จราจรสด • ${checkpoints.size} ด่าน"
                    NavigationDataMode.LOCAL_CACHED_AUTO ->
                        "ออฟไลน์อัตโนมัติ • แคช${OfflineNavigationEngine.formatRelativeCacheAgeTh(failoverStatus.lastTrafficSnapshotEpochMs)}"
                    NavigationDataMode.LOCAL_CACHED_MANUAL ->
                        "โหมดออฟไลน์ • แคช ${failoverStatus.cachedCorridorsCount} สายหลัก"
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOffline) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    },
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .border(
                            1.dp,
                            if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(50)
                        )
                        .clickable { viewModel.setOfflineModeForced(!prefs.offlineModeForced) }
                        .testTag("offline_status_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOffline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                            contentDescription = "สถานะการเชื่อมต่อ",
                            tint = if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(
                        onClick = { viewModel.setShowTrafficLayer(!prefs.showTrafficLayer) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (prefs.showTrafficLayer) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_traffic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Traffic,
                            contentDescription = "เปิดหรือปิดชั้นจราจรเรียลไทม์",
                            tint = if (prefs.showTrafficLayer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { viewModel.setVoiceGuidance(!prefs.voiceGuidanceEnabled) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_voice_button")
                    ) {
                        Icon(
                            imageVector = if (prefs.voiceGuidanceEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = "เปิดหรือปิดเสียงนำทางภาษาไทย",
                            tint = if (prefs.voiceGuidanceEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { viewModel.setDarkMode(!prefs.darkModeEnabled) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_dark_mode_button")
                    ) {
                        Icon(
                            imageVector = if (prefs.darkModeEnabled) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "สลับโหมดมืดหรือโหมดสว่าง",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Active Turn-by-Turn Navigation Banner OR Route Preset Selector Chips
            if (navState.isNavigating) {
                val activeRoute = navState.activeRoute
                val step = activeRoute.steps.getOrNull(navState.currentStepIndex)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = if (step?.maneuverIcon == "DETOUR") {
                                            Icons.AutoMirrored.Filled.AltRoute
                                        } else {
                                            Icons.Filled.Navigation
                                        },
                                        contentDescription = "ทิศทางถัดไป",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "อีก ${step?.distanceMeters ?: 200} ม. • ${step?.roadName ?: activeRoute.destinationName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = step?.instructionTh ?: "ตรงไปตามเส้นทางแนะนำ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${navState.currentSpeedKmh}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "กม./ชม.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { navState.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
                        )
                    }
                }
            } else {
                // Quick Multi-Region Thai Corridor Presets with Offline Pack Readiness Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allPresets.forEach { preset ->
                        val selected = preset.id == navState.selectedPreset.id
                        val isPackReady = preset.regionId in downloadedRegionIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            },
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.selectRoutePreset(preset) }
                                .testTag("preset_${preset.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPackReady) Icons.Filled.CheckCircle else Icons.Filled.Directions,
                                    contentDescription = if (isPackReady) "มีแพ็กแผนที่ออฟไลน์แล้ว" else null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = preset.titleTh,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Automatic Live-to-Cached Failover Transition Banner
            AnimatedVisibility(
                visible = failoverStatus.transitionBannerTh != null || (isOffline && !failoverStatus.isActiveRegionDownloaded),
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                val bannerText = failoverStatus.transitionBannerTh
                    ?: "ยังไม่ได้โหลดแพ็กออฟไลน์ '${failoverStatus.activeRegionNameTh}' กำลังใช้ข้อมูลแคชพื้นฐานและเสียงไทยในเครื่อง"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(14.dp))
                        .testTag("offline_failover_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOffline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                            contentDescription = "การสลับโหมดข้อมูลนำทาง",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!failoverStatus.isActiveRegionDownloaded) {
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = onOpenOfflinePacks,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = "ไปที่หน้าดาวน์โหลดแพ็กแผนที่ภูมิภาค",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (failoverStatus.transitionBannerTh != null) {
                            IconButton(
                                onClick = { viewModel.dismissTransitionBanner() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "ปิดแถบสถานะการสลับโหมด",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Approaching Checkpoint Proximity Alert Banner
            AnimatedVisibility(
                visible = navState.approachingAlert != null,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                navState.approachingAlert?.let { alert ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .border(1.5.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "แจ้งเตือนด่านใกล้เคียง",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ด่านตรวจข้างหน้า ${navState.approachingDistanceM ?: 500} ม. • ${alert.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!alert.detourHint.isNullOrBlank()) {
                                    Text(
                                        text = "ทางเลี่ยง: ${alert.detourHint}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            if (!navState.useDetourRoute) {
                                Button(
                                    onClick = { viewModel.setUseDetourRoute(true) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("switch_detour_alert_button")
                                ) {
                                    Text("ใช้ทางเลี่ยง", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right-side Floating Action Stack (Voice Co-Pilot, Report Checkpoint, Push Test, Map Engine)
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    if (!hasLocationPermission) {
                        locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.triggerTestProximityAlert()
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("test_push_alert_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "ทดสอบแจ้งเตือนด่านตรวจแบบพุช"
                )
            }

            SmallFloatingActionButton(
                onClick = onOpenQuickReport,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("fab_quick_report_checkpoint")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddAlert,
                    contentDescription = "แจ้งจุดตั้งด่านตรวจใหม่"
                )
            }

            FloatingActionButton(
                onClick = onOpenVoiceCoPilot,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("fab_gemini_voice")
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "คุยกับผู้ช่วยเสียงนำทาง Gemini ภาษาไทย",
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Bottom Sheet Card: Selected Checkpoint Inspector OR Detour Comparison & Start Nav Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            selectedCheckpoint?.let { cp ->
                SelectedCheckpointMiniCard(
                    checkpoint = cp,
                    onClose = { viewModel.selectCheckpointOnMap(null) },
                    onConfirm = { viewModel.confirmCheckpointStillActive(cp) },
                    onClearVote = { viewModel.voteCheckpointCleared(cp) },
                    onUseDetour = {
                        viewModel.setUseDetourRoute(true)
                        viewModel.selectCheckpointOnMap(null)
                    }
                )
                Spacer(Modifier.height(10.dp))
            }

            // Bottom Navigation Control Deck
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Primary vs Detour Switcher Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RouteComparisonChip(
                            route = navState.selectedPreset.detourRoute,
                            selected = navState.useDetourRoute,
                            accentColor = MaterialTheme.colorScheme.primary,
                            badgeText = "ทางเลี่ยง • 0 ด่าน",
                            onClick = { viewModel.setUseDetourRoute(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_detour_route_card")
                        )
                        RouteComparisonChip(
                            route = navState.selectedPreset.primaryRoute,
                            selected = !navState.useDetourRoute,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            badgeText = "สายหลัก • ${navState.selectedPreset.primaryRoute.checkpointCountOnRoute} ด่าน",
                            onClick = { viewModel.setUseDetourRoute(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_primary_route_card")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    val activeRoute = navState.activeRoute
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeRoute.estimatedMinutes} นาที • ${activeRoute.distanceKm} กม.",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeRoute.summaryTh,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        FilledTonalIconButton(
                            onClick = { viewModel.saveCurrentRouteToCloud() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("save_route_cloud_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "บันทึกเส้นทางนี้ขึ้นคลาวด์"
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Button(
                            onClick = {
                                if (navState.isNavigating) {
                                    viewModel.stopNavigation()
                                } else {
                                    viewModel.startNavigation()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (navState.isNavigating) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("start_stop_nav_button")
                        ) {
                            Icon(
                                imageVector = if (navState.isNavigating) Icons.Filled.Stop else Icons.Filled.Navigation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (navState.isNavigating) "หยุดนำทาง" else "เริ่มนำทาง",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteComparisonChip(
    route: RouteOption,
    selected: Boolean,
    accentColor: Color,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${route.estimatedMinutes} นาที (${route.distanceKm} กม.)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (route.savedMinutesVsPrimary > 0) {
                    "เร็วกว่า ${route.savedMinutesVsPrimary} นาที"
                } else {
                    route.trafficLevel.labelTh
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectedCheckpointMiniCard(
    checkpoint: CheckpointAlert,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
    onClearVote: () -> Unit,
    onUseDetour: () -> Unit
) {
    val badgeColor = when (checkpoint.severityEnum()) {
        AlertSeverity.HIGH -> MaterialTheme.colorScheme.error
        AlertSeverity.MEDIUM -> MaterialTheme.colorScheme.secondary
        AlertSeverity.LOW -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, badgeColor, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = checkpoint.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "ปิดรายละเอียดจุดตรวจ")
                }
            }
            Text(
                text = "${checkpoint.roadName} • ${checkpoint.sourceEnum().labelTh}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!checkpoint.detourHint.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "เส้นทางเลี่ยง: ${checkpoint.detourHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Text("ยังตั้ง (${checkpoint.confirmCount})", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onClearVote,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Text("เลิกด่าน (${checkpoint.clearVotes}/3)", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onUseDetour,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Text("ดูทางเลี่ยง", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
