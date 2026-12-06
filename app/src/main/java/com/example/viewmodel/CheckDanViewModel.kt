package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.OfflineMapRegionEntity
import com.example.data.local.OfflineMapRepository
import com.example.data.local.PendingReportEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UserNavPreferences
import com.example.data.model.AiImageSizeOption
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertSource
import com.example.data.model.AnalyzedCheckpointDraft
import com.example.data.model.ChatMessage
import com.example.data.model.CheckpointAlert
import com.example.data.model.CheckpointCategory
import com.example.data.model.LatLngPoint
import com.example.data.model.MapEngineMode
import com.example.data.model.NavigationDataMode
import com.example.data.model.OfflineFailoverStatus
import com.example.data.model.RegionPackDownloadProgress
import com.example.data.model.RoadCorridor
import com.example.data.model.RouteOption
import com.example.data.model.RoutePreset
import com.example.data.model.SavedRoute
import com.example.data.model.ThailandMapData
import com.example.data.remote.CheckDanFirestoreRepository
import com.example.data.remote.GeminiNavigationService
import com.example.service.LocationAndNetworkMonitor
import com.example.service.OfflineNavigationEngine
import com.example.service.ProximityNotificationHelper
import com.example.service.ThaiVoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "CheckDanVM"

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val sizeLabel: String, val routeTitle: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface VisionAnalyzeUiState {
    data object Idle : VisionAnalyzeUiState
    data object Loading : VisionAnalyzeUiState
    data class Success(val draft: AnalyzedCheckpointDraft) : VisionAnalyzeUiState
    data class Error(val message: String) : VisionAnalyzeUiState
}

data class NavigationHudState(
    val isNavigating: Boolean = false,
    val selectedPreset: RoutePreset = ThailandMapData.routePresets.first(),
    val useDetourRoute: Boolean = true,
    val currentStepIndex: Int = 0,
    val progressFraction: Float = 0f,
    val currentSpeedKmh: Int = 0,
    val activeVehiclePosition: LatLngPoint = ThailandMapData.routePresets.first().detourRoute.waypoints.first(),
    val approachingAlert: CheckpointAlert? = null,
    val approachingDistanceM: Int? = null,
    val lastVoiceBanner: String = ""
) {
    val activeRoute: RouteOption
        get() = if (useDetourRoute) selectedPreset.detourRoute else selectedPreset.primaryRoute
}

data class VoiceCoPilotState(
    val transcript: String = "",
    val aiReply: String = "แตะปุ่มไมโครโฟนแล้วถามได้เลยครับ เช่น \"ข้างหน้ามีด่านไหม\" หรือ \"แนะนำทางเลี่ยงพระราม 9\"",
    val isThinking: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CheckDanViewModel(
    private val currentUserId: String,
    private val firestoreRepository: CheckDanFirestoreRepository,
    private val offlineMapRepository: OfflineMapRepository,
    private val preferencesManager: PreferencesManager,
    private val geminiService: GeminiNavigationService,
    private val voiceEngine: ThaiVoiceEngine,
    private val notificationHelper: ProximityNotificationHelper,
    private val locationNetworkMonitor: LocationAndNetworkMonitor
) : ViewModel() {

    val preferences: StateFlow<UserNavPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserNavPreferences())

    val isSystemOnline: StateFlow<Boolean> = locationNetworkMonitor.observeNetworkOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val dataMode: StateFlow<NavigationDataMode> = combine(isSystemOnline, preferences) { online, prefs ->
        OfflineNavigationEngine.resolveDataMode(online, prefs.offlineModeForced)
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NavigationDataMode.LIVE_STREAMING)

    val isEffectiveOffline: StateFlow<Boolean> = dataMode
        .map { it != NavigationDataMode.LIVE_STREAMING }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val isGoogleMapsKeyConfigured: Boolean =
        BuildConfig.MAPS_API_KEY.isNotBlank() &&
            BuildConfig.MAPS_API_KEY != "YOUR_GOOGLE_MAPS_API_KEY"

    private val _firestoreError = MutableStateFlow<String?>(null)
    val firestoreError: StateFlow<String?> = _firestoreError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _transitionBanner = MutableStateFlow<String?>(null)
    private val _regionDownloadProgress = MutableStateFlow<Map<String, RegionPackDownloadProgress>>(emptyMap())
    val regionDownloadProgress: StateFlow<Map<String, RegionPackDownloadProgress>> =
        _regionDownloadProgress.asStateFlow()

    private val _isRefreshingCaches = MutableStateFlow(false)
    val isRefreshingCaches: StateFlow<Boolean> = _isRefreshingCaches.asStateFlow()

    // Live Firestore checkpoints with two-tier Flow error unwrapping
    private val liveCheckpointsFlow = firestoreRepository.observeActiveCheckpoints()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing live checkpoints", root)
            _firestoreError.value = root.message ?: "ไม่สามารถเชื่อมต่อรายการด่านตรวจสดได้ กำลังใช้ข้อมูลออฟไลน์"
            emit(emptyList())
        }

    private val cachedCheckpointsFlow = offlineMapRepository.cachedCheckpoints

    // Combined resilient checkpoint feed: live Firestore + offline Room cache + bundled Thai dead-zone seed
    val activeCheckpoints: StateFlow<List<CheckpointAlert>> = combine(
        liveCheckpointsFlow,
        cachedCheckpointsFlow
    ) { live, cached ->
        if (live.isNotEmpty()) {
            viewModelScope.launch { firestoreRepository.cacheCheckpointsLocally(live) }
        }
        val mergedById = LinkedHashMap<String, CheckpointAlert>()
        live.forEach { mergedById[it.id] = it }
        cached.forEach { entity ->
            if (!mergedById.containsKey(entity.id)) {
                mergedById[entity.id] = CheckpointAlert(
                    id = entity.id,
                    reporterId = entity.reporterId,
                    reporterName = entity.reporterName,
                    title = entity.title,
                    roadName = entity.roadName,
                    province = entity.province,
                    category = entity.category,
                    severity = entity.severity,
                    source = entity.source,
                    status = entity.status,
                    visibility = "public",
                    lat = entity.lat,
                    lng = entity.lng,
                    confirmCount = entity.confirmCount,
                    clearVotes = entity.clearVotes,
                    description = entity.description,
                    detourHint = entity.detourHint
                )
            }
        }
        ThailandMapData.bundledOfflineCheckpoints.forEach { seed ->
            if (!mergedById.containsKey(seed.id)) {
                mergedById[seed.id] = seed
            }
        }
        mergedById.values.toList()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        ThailandMapData.bundledOfflineCheckpoints
    )

    val savedRoutes: StateFlow<List<SavedRoute>> = firestoreRepository.observeSavedRoutes(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing saved routes", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineRegions: StateFlow<List<OfflineMapRegionEntity>> = offlineMapRepository.regions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThailandMapData.defaultOfflineRegions)

    val pendingOfflineReports: StateFlow<List<PendingReportEntity>> = offlineMapRepository.pendingReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isOfflineThaiVoiceReady: StateFlow<Boolean> = voiceEngine.isOfflineThaiVoiceReady
    val voiceEngineStatusLabel: StateFlow<String> = voiceEngine.voiceEngineStatusLabel

    private val _navState = MutableStateFlow(NavigationHudState())
    val navState: StateFlow<NavigationHudState> = _navState.asStateFlow()

    private val activeRegionIdFlow: StateFlow<String> = _navState
        .map { it.selectedPreset.regionId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "bkk_metro")

    /**
     * Automatically switches road traffic source between Live Streaming (persisting snapshots to Room)
     * and Local Cached Room Data whenever internet signal drops or offline mode is enabled.
     */
    val activeRoadCorridors: StateFlow<List<RoadCorridor>> = combine(
        dataMode,
        activeRegionIdFlow
    ) { mode, regionId -> mode to regionId }
        .flatMapLatest { (mode, regionId) ->
            if (mode == NavigationDataMode.LIVE_STREAMING) {
                OfflineNavigationEngine.observeLiveTrafficStream(regionId)
                    .onEach { liveSnapshot ->
                        offlineMapRepository.cacheLiveTrafficSnapshot(regionId, liveSnapshot)
                    }
            } else {
                offlineMapRepository.observeCachedCorridorsForRegion(regionId)
                    .map { cached ->
                        cached.ifEmpty { ThailandMapData.corridorsForRegion(regionId) }
                    }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            ThailandMapData.bangkokCorridors
        )

    val offlineFailoverStatus: StateFlow<OfflineFailoverStatus> = combine(
        dataMode,
        isSystemOnline,
        activeRegionIdFlow,
        offlineRegions,
        activeRoadCorridors,
        activeCheckpoints,
        offlineMapRepository.latestTrafficSnapshotEpochMs,
        _transitionBanner
    ) { values ->
        val mode = values[0] as NavigationDataMode
        val online = values[1] as Boolean
        val regionId = values[2] as String
        @Suppress("UNCHECKED_CAST")
        val regions = values[3] as List<OfflineMapRegionEntity>
        @Suppress("UNCHECKED_CAST")
        val corridors = values[4] as List<RoadCorridor>
        @Suppress("UNCHECKED_CAST")
        val checkpoints = values[5] as List<CheckpointAlert>
        val latestGlobalSnapshot = values[6] as Long
        val banner = values[7] as String?

        val region = regions.firstOrNull { it.regionId == regionId }
        val snapshotEpoch = maxOf(
            region?.lastTrafficSnapshotEpochMs ?: 0L,
            corridors.maxOfOrNull { it.cachedAtEpochMs } ?: 0L,
            latestGlobalSnapshot
        )
        OfflineFailoverStatus(
            dataMode = mode,
            isSystemOnline = online,
            activeRegionId = regionId,
            activeRegionNameTh = region?.nameTh ?: "กรุงเทพฯ และปริมณฑล",
            isActiveRegionDownloaded = region?.downloaded == true,
            lastTrafficSnapshotEpochMs = snapshotEpoch,
            cachedCorridorsCount = corridors.size,
            cachedCheckpointsCount = checkpoints.size,
            transitionBannerTh = banner
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OfflineFailoverStatus())

    private val _selectedCheckpoint = MutableStateFlow<CheckpointAlert?>(null)
    val selectedCheckpoint: StateFlow<CheckpointAlert?> = _selectedCheckpoint.asStateFlow()

    private val _voiceCoPilotState = MutableStateFlow(VoiceCoPilotState())
    val voiceCoPilotState: StateFlow<VoiceCoPilotState> = _voiceCoPilotState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_ai",
                isUser = false,
                text = "สวัสดีครับ! ผมคือ CheckDan AI ผู้ช่วยนำทางภาษาไทย พร้อมแนะนำเส้นทางเลี่ยงด่าน เช็กจราจร และวางแผนขับรถในพื้นที่อับสัญญาณ ถามมาได้เลยครับ",
                modelBadge = "Gemini 3.8 Flash"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _deepThinkingEnabled = MutableStateFlow(false)
    val deepThinkingEnabled: StateFlow<Boolean> = _deepThinkingEnabled.asStateFlow()

    private val _selectedImageSize = MutableStateFlow(AiImageSizeOption.SIZE_1K)
    val selectedImageSize: StateFlow<AiImageSizeOption> = _selectedImageSize.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _visionAnalyzeState = MutableStateFlow<VisionAnalyzeUiState>(VisionAnalyzeUiState.Idle)
    val visionAnalyzeState: StateFlow<VisionAnalyzeUiState> = _visionAnalyzeState.asStateFlow()

    private val _selectedProvinceFilter = MutableStateFlow("ทั้งหมด")
    val selectedProvinceFilter: StateFlow<String> = _selectedProvinceFilter.asStateFlow()

    private var navigationLoopJob: Job? = null
    private var locationJob: Job? = null
    private var bannerClearJob: Job? = null
    private val regionDownloadJobs = mutableMapOf<String, Job>()
    private val notifiedCheckpointIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            offlineMapRepository.ensureSeeded()
            val user = Firebase.auth.currentUser
            if (user != null) {
                val prefs = preferences.value
                firestoreRepository.ensureUserProfile(
                    displayName = user.displayName ?: "นักเดินทางไทย",
                    homeProvince = "กรุงเทพมหานคร",
                    darkModeEnabled = prefs.darkModeEnabled,
                    voiceGuidanceEnabled = prefs.voiceGuidanceEnabled,
                    alertRadiusMeters = prefs.alertRadiusMeters.toLong()
                )
            }
        }

        // Automatic Live-to-Cached Failover Watcher: announces transitions in Thai & syncs queued reports
        viewModelScope.launch {
            var previousMode: NavigationDataMode? = null
            dataMode.collect { nextMode ->
                val prev = previousMode
                previousMode = nextMode

                if (nextMode == NavigationDataMode.LIVE_STREAMING) {
                    val synced = firestoreRepository.syncPendingOfflineReports()
                    if (synced > 0) {
                        _snackbarMessage.value = "ซิงก์รายงานด่านตรวจออฟไลน์ $synced รายการขึ้นระบบเรียบร้อยแล้ว"
                    }
                }

                if (prev != null && prev != nextMode) {
                    val status = offlineFailoverStatus.value
                    val speech = OfflineNavigationEngine.buildModeTransitionSpeechTh(
                        previous = prev,
                        next = nextMode,
                        regionNameTh = status.activeRegionNameTh,
                        isRegionDownloaded = status.isActiveRegionDownloaded,
                        lastSnapshotEpochMs = status.lastTrafficSnapshotEpochMs
                    )
                    if (!speech.isNullOrBlank()) {
                        showTransitionBanner(speech)
                        _navState.update { it.copy(lastVoiceBanner = speech) }
                        if (preferences.value.voiceGuidanceEnabled) {
                            voiceEngine.speakThai(speech)
                        }
                    }
                }
            }
        }
    }

    private fun showTransitionBanner(message: String) {
        _transitionBanner.value = message
        bannerClearJob?.cancel()
        bannerClearJob = viewModelScope.launch {
            delay(7500L)
            _transitionBanner.value = null
        }
    }

    fun dismissTransitionBanner() {
        bannerClearJob?.cancel()
        _transitionBanner.value = null
    }

    fun warmUpOfflineThaiVoice() {
        voiceEngine.warmUpOfflineVoice()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissFirestoreError() {
        _firestoreError.value = null
    }

    fun startGpsTrackingIfPermitted() {
        if (!locationNetworkMonitor.hasLocationPermission() || locationJob != null) return
        locationJob = viewModelScope.launch {
            locationNetworkMonitor.observeDeviceLocation().collect { gpsPoint ->
                if (!_navState.value.isNavigating) {
                    evaluateProximityAlert(gpsPoint)
                }
            }
        }
    }

    fun selectRoutePreset(preset: RoutePreset) {
        stopNavigation()
        _navState.value = NavigationHudState(
            isNavigating = false,
            selectedPreset = preset,
            useDetourRoute = true,
            activeVehiclePosition = preset.detourRoute.waypoints.first()
        )
    }

    fun setUseDetourRoute(useDetour: Boolean) {
        val current = _navState.value
        val targetRoute = if (useDetour) current.selectedPreset.detourRoute else current.selectedPreset.primaryRoute
        _navState.update {
            it.copy(
                useDetourRoute = useDetour,
                currentStepIndex = 0,
                progressFraction = 0f,
                activeVehiclePosition = targetRoute.waypoints.first()
            )
        }
        val spoken = if (useDetour) {
            "เปลี่ยนไปใช้${targetRoute.labelTh} ประหยัดเวลา ${targetRoute.savedMinutesVsPrimary} นาที และหลีกเลี่ยงจุดตั้งด่านแล้วครับ"
        } else {
            "เลือก${targetRoute.labelTh} ระวังจุดตั้งด่านตรวจ ${targetRoute.checkpointCountOnRoute} จุดบนเส้นทางครับ"
        }
        if (preferences.value.voiceGuidanceEnabled) {
            voiceEngine.speakThai(spoken)
        }
        _navState.update { it.copy(lastVoiceBanner = spoken) }
    }

    fun selectCheckpointOnMap(alert: CheckpointAlert?) {
        _selectedCheckpoint.value = alert
    }

    fun focusDetourForCheckpoint(alert: CheckpointAlert) {
        val matchingPreset = ThailandMapData.allRoutePresets().firstOrNull {
            it.province == alert.province
        } ?: ThailandMapData.allRoutePresets().first()
        selectRoutePreset(matchingPreset)
        setUseDetourRoute(true)
        _selectedCheckpoint.value = alert
    }

    fun selectRegionOnMap(regionId: String) {
        val matchingPreset = ThailandMapData.allRoutePresets().firstOrNull {
            it.regionId == regionId
        } ?: ThailandMapData.allRoutePresets().first()
        selectRoutePreset(matchingPreset)
    }

    fun startNavigation() {
        val route = _navState.value.activeRoute
        notifiedCheckpointIds.clear()
        navigationLoopJob?.cancel()

        val isOfflineNow = isEffectiveOffline.value
        val initialStep = route.steps.firstOrNull()
        val openingMsg = buildString {
            if (isOfflineNow) {
                append("เริ่มนำทางออฟไลน์ไป${route.destinationName} ")
            } else {
                append("เริ่มนำทางไป${route.destinationName} ")
            }
            if (route.isDetourRecommended) {
                append("ใช้เส้นทางเลี่ยงด่าน ระยะทาง ${route.distanceKm} กิโลเมตร ใช้เวลาประมาณ ${route.estimatedMinutes} นาที ")
            } else {
                append("ระยะทาง ${route.distanceKm} กิโลเมตร ใช้เวลาประมาณ ${route.estimatedMinutes} นาที ")
            }
            if (initialStep != null) {
                append(OfflineNavigationEngine.buildAccurateThaiTurnGuidance(initialStep, isOffline = isOfflineNow))
            }
        }
        _navState.update {
            it.copy(
                isNavigating = true,
                currentStepIndex = 0,
                progressFraction = 0f,
                currentSpeedKmh = 48,
                activeVehiclePosition = route.waypoints.first(),
                lastVoiceBanner = openingMsg
            )
        }

        if (preferences.value.voiceGuidanceEnabled) {
            speakNavigationInstruction(openingMsg, useGeminiPolish = !isOfflineNow)
        }

        navigationLoopJob = viewModelScope.launch {
            val waypoints = route.waypoints
            val steps = route.steps
            val totalTicks = 40
            for (tick in 1..totalTicks) {
                delay(1500L)
                val fraction = tick.toFloat() / totalTicks.toFloat()
                val pos = interpolatePolyline(waypoints, fraction)
                val stepIdx = ((fraction * steps.size).toInt()).coerceIn(0, (steps.size - 1).coerceAtLeast(0))
                val prevStepIdx = _navState.value.currentStepIndex
                val speed = when {
                    fraction > 0.92f -> 18
                    !route.isDetourRecommended && fraction in 0.25f..0.65f -> 24
                    else -> 54 + (tick % 9)
                }

                _navState.update {
                    it.copy(
                        progressFraction = fraction,
                        currentStepIndex = stepIdx,
                        currentSpeedKmh = speed,
                        activeVehiclePosition = pos
                    )
                }

                evaluateProximityAlert(pos)

                if (stepIdx != prevStepIdx && stepIdx < steps.size) {
                    val step = steps[stepIdx]
                    val offlineStepGuide = OfflineNavigationEngine.buildAccurateThaiTurnGuidance(
                        step = step,
                        isOffline = isEffectiveOffline.value
                    )
                    _navState.update { it.copy(lastVoiceBanner = offlineStepGuide) }
                    if (preferences.value.voiceGuidanceEnabled) {
                        // Use deterministic low-latency Thai speech for turn cues so timing stays accurate even on weak signal
                        speakNavigationInstruction(offlineStepGuide, useGeminiPolish = false)
                    }
                }
            }
            val arrivalMsg = "เดินทางถึง${route.destinationName}เรียบร้อยแล้วครับ ขับขี่ปลอดภัยนะครับ"
            _navState.update {
                it.copy(
                    isNavigating = false,
                    progressFraction = 1f,
                    currentSpeedKmh = 0,
                    lastVoiceBanner = arrivalMsg
                )
            }
            if (preferences.value.voiceGuidanceEnabled) {
                voiceEngine.speakThai(arrivalMsg)
            }
        }
    }

    fun stopNavigation() {
        navigationLoopJob?.cancel()
        navigationLoopJob = null
        voiceEngine.stopSpeaking()
        _navState.update {
            it.copy(
                isNavigating = false,
                currentSpeedKmh = 0,
                approachingAlert = null,
                approachingDistanceM = null
            )
        }
    }

    private fun speakNavigationInstruction(text: String, useGeminiPolish: Boolean) {
        if (!useGeminiPolish) {
            voiceEngine.speakThai(text)
            return
        }
        viewModelScope.launch {
            val result = geminiService.generateQuickThaiVoiceReply(
                spokenQuery = "พูดแจ้งนำทางนี้ให้นุ่มนวลเป็นธรรมชาติ: $text",
                nearbyCheckpoints = activeCheckpoints.value,
                activeRouteLabel = _navState.value.activeRoute.labelTh
            )
            val spoken = result.getOrElse { text }
            _navState.update { it.copy(lastVoiceBanner = spoken) }
            voiceEngine.speakThai(spoken)
        }
    }

    private fun evaluateProximityAlert(position: LatLngPoint) {
        val radiusM = preferences.value.alertRadiusMeters
        val nearest = activeCheckpoints.value
            .map { cp -> cp to ThailandMapData.distanceMeters(position.lat, position.lng, cp.lat, cp.lng) }
            .filter { (_, dist) -> dist <= radiusM }
            .minByOrNull { (_, dist) -> dist }

        if (nearest != null) {
            val (cp, distM) = nearest
            _navState.update { it.copy(approachingAlert = cp, approachingDistanceM = distM) }
            if (notifiedCheckpointIds.add(cp.id)) {
                notificationHelper.sendCheckpointAlertNotification(cp, distM)
                val alertSpeech = OfflineNavigationEngine.buildCheckpointWarningSpeech(
                    alert = cp,
                    distanceMeters = distM,
                    isOffline = isEffectiveOffline.value
                )
                _navState.update { it.copy(lastVoiceBanner = alertSpeech) }
                if (preferences.value.voiceGuidanceEnabled) {
                    voiceEngine.speakThai(alertSpeech)
                }
            }
        } else {
            _navState.update { it.copy(approachingAlert = null, approachingDistanceM = null) }
        }
    }

    fun triggerTestProximityAlert() {
        val sample = activeCheckpoints.value.firstOrNull()
            ?: ThailandMapData.bundledOfflineCheckpoints.first()
        val posted = notificationHelper.sendCheckpointAlertNotification(sample, 650)
        val alertSpeech = "แจ้งเตือนด่านตรวจข้างหน้า 650 เมตร ${sample.title} ${sample.detourHint ?: "เตรียมเปลี่ยนเลนออกทางเลี่ยงครับ"}"
        _navState.update {
            it.copy(
                approachingAlert = sample,
                approachingDistanceM = 650,
                lastVoiceBanner = alertSpeech
            )
        }
        if (preferences.value.voiceGuidanceEnabled) {
            voiceEngine.speakThai(alertSpeech)
        }
        _snackbarMessage.value = if (posted) {
            "ส่งแจ้งเตือนแบบพุชและเสียงเตือนภาษาไทยเรียบร้อยแล้ว"
        } else {
            "แสดงแจ้งเตือนบนหน้าจอแล้ว (เปิดสิทธิ์แจ้งเตือนเพื่อรับ Push Notification)"
        }
    }

    fun saveCurrentRouteToCloud() {
        val route = _navState.value.activeRoute
        val origin = route.waypoints.first()
        val dest = route.waypoints.last()
        viewModelScope.launch {
            val res = firestoreRepository.saveRoute(
                SavedRoute(
                    userId = currentUserId,
                    name = route.labelTh,
                    originName = route.originName,
                    destinationName = route.destinationName,
                    originLat = origin.lat,
                    originLng = origin.lng,
                    destLat = dest.lat,
                    destLng = dest.lng,
                    avoidCheckpoints = route.isDetourRecommended,
                    distanceKm = route.distanceKm,
                    estimatedMinutes = route.estimatedMinutes.toLong()
                )
            )
            _snackbarMessage.value = if (res.isSuccess) {
                "บันทึกเส้นทางโปรดขึ้น Cloud เรียบร้อยแล้ว"
            } else {
                "ไม่สามารถบันทึกเส้นทางได้: ${res.exceptionOrNull()?.localizedMessage ?: "ตรวจสอบการเชื่อมต่อ"}"
            }
        }
    }

    fun deleteSavedRoute(routeId: String) {
        viewModelScope.launch {
            val res = firestoreRepository.deleteSavedRoute(routeId)
            if (res.isFailure) {
                _snackbarMessage.value = "ลบเส้นทางไม่สำเร็จ: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    // Crowdsourced Checkpoint Reporting & Community Votes
    fun setProvinceFilter(province: String) {
        _selectedProvinceFilter.value = province
    }

    fun submitCheckpointReport(
        title: String,
        roadName: String,
        province: String,
        category: CheckpointCategory,
        severity: AlertSeverity,
        source: AlertSource,
        description: String?,
        detourHint: String?,
        onSuccess: () -> Unit
    ) {
        val currentPos = _navState.value.activeVehiclePosition
        val offline = isEffectiveOffline.value
        viewModelScope.launch {
            val result = firestoreRepository.reportCheckpoint(
                title = title,
                roadName = roadName,
                province = province,
                category = category,
                severity = severity,
                source = source,
                lat = currentPos.lat,
                lng = currentPos.lng,
                description = description,
                detourHint = detourHint,
                isOfflineMode = offline
            )
            if (result.isSuccess) {
                _snackbarMessage.value = if (offline) {
                    "บันทึกด่านตรวจลงคิวออฟไลน์แล้ว จะซิงก์ขึ้นระบบทันทีเมื่อมีสัญญาณ"
                } else {
                    "รายงานด่านตรวจสำเร็จ! ขอบคุณที่ช่วยแจ้งเตือนนักเดินทางท่านอื่นครับ"
                }
                _visionAnalyzeState.value = VisionAnalyzeUiState.Idle
                onSuccess()
            } else {
                _snackbarMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "ไม่สามารถส่งรายงานได้ กรุณาตรวจสอบข้อมูล"
            }
        }
    }

    fun confirmCheckpointStillActive(alert: CheckpointAlert) {
        viewModelScope.launch {
            val res = firestoreRepository.confirmCheckpoint(alert.id, alert.confirmCount)
            _snackbarMessage.value = if (res.isSuccess) {
                "ยืนยันแล้วว่าจุดตรวจนี้ยังตั้งอยู่ (+1)"
            } else {
                "ยืนยันไม่สำเร็จ: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun voteCheckpointCleared(alert: CheckpointAlert) {
        viewModelScope.launch {
            val res = firestoreRepository.voteCheckpointCleared(alert.id, alert.clearVotes)
            _snackbarMessage.value = if (res.isSuccess) {
                if (alert.clearVotes + 1L >= 3L) {
                    "อัปเดตสถานะเป็น 'เลิกด่านแล้ว' เรียบร้อย"
                } else {
                    "โหวตแจ้ง 'เลิกด่านแล้ว' สำเร็จ (${alert.clearVotes + 1}/3)"
                }
            } else {
                "ไม่สามารถอัปเดตสถานะได้: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    // Gemini Multimodal Image Analysis (Road photo / CheckDan screenshot)
    fun analyzeCheckpointPhoto(bitmap: Bitmap, note: String = "") {
        if (isEffectiveOffline.value) {
            _visionAnalyzeState.value = VisionAnalyzeUiState.Error(
                "โหมดออฟไลน์เปิดอยู่ กรุณาเชื่อมต่ออินเทอร์เน็ตเพื่อใช้ Gemini วิเคราะห์ภาพครับ"
            )
            return
        }
        viewModelScope.launch {
            _visionAnalyzeState.value = VisionAnalyzeUiState.Loading
            val res = geminiService.analyzeCheckpointImage(bitmap, note)
            _visionAnalyzeState.value = res.fold(
                onSuccess = { VisionAnalyzeUiState.Success(it) },
                onFailure = {
                    VisionAnalyzeUiState.Error(
                        it.localizedMessage ?: "ไม่สามารถวิเคราะห์ภาพได้ กรุณาลองใหม่"
                    )
                }
            )
        }
    }

    fun resetVisionAnalysis() {
        _visionAnalyzeState.value = VisionAnalyzeUiState.Idle
    }

    // Gemini Interactive Voice Co-Pilot (Hands-Free Thai Live Guidance + Seamless Offline Fallback)
    fun startVoiceConversation() {
        val offlineNow = isEffectiveOffline.value
        _voiceCoPilotState.update {
            it.copy(
                errorMessage = null,
                transcript = if (offlineNow) "กำลังฟังเสียงภาษาไทย (โหมดออฟไลน์)..." else "กำลังฟังเสียงภาษาไทย..."
            )
        }
        voiceEngine.startListeningThai(
            preferOffline = offlineNow,
            onPartialResult = { partial ->
                _voiceCoPilotState.update { it.copy(transcript = partial) }
            },
            onFinalResult = { spokenText ->
                _voiceCoPilotState.update { it.copy(transcript = spokenText) }
                askVoiceCoPilot(spokenText)
            },
            onError = { err ->
                _voiceCoPilotState.update { it.copy(errorMessage = err, transcript = "") }
            }
        )
    }

    fun stopVoiceConversation() {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
    }

    fun askVoiceCoPilot(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return

        if (isEffectiveOffline.value) {
            val offlineReply = OfflineNavigationEngine.answerOfflineThaiQuery(
                query = clean,
                activeRoute = _navState.value.activeRoute,
                currentStepIndex = _navState.value.currentStepIndex,
                cachedCheckpoints = activeCheckpoints.value,
                cachedCorridors = activeRoadCorridors.value,
                failoverStatus = offlineFailoverStatus.value
            )
            _voiceCoPilotState.value = VoiceCoPilotState(
                transcript = clean,
                aiReply = offlineReply,
                isThinking = false
            )
            voiceEngine.speakThai(offlineReply)
            return
        }

        viewModelScope.launch {
            _voiceCoPilotState.update {
                it.copy(transcript = clean, isThinking = true, errorMessage = null)
            }
            val res = geminiService.generateQuickThaiVoiceReply(
                spokenQuery = clean,
                nearbyCheckpoints = activeCheckpoints.value,
                activeRouteLabel = _navState.value.activeRoute.labelTh
            )
            res.fold(
                onSuccess = { reply ->
                    _voiceCoPilotState.value = VoiceCoPilotState(
                        transcript = clean,
                        aiReply = reply,
                        isThinking = false
                    )
                    voiceEngine.speakThai(reply)
                },
                onFailure = {
                    // Seamless automatic failover to local offline Thai guidance if Gemini times out or signal drops
                    val fallbackReply = OfflineNavigationEngine.answerOfflineThaiQuery(
                        query = clean,
                        activeRoute = _navState.value.activeRoute,
                        currentStepIndex = _navState.value.currentStepIndex,
                        cachedCheckpoints = activeCheckpoints.value,
                        cachedCorridors = activeRoadCorridors.value,
                        failoverStatus = offlineFailoverStatus.value
                    )
                    _voiceCoPilotState.value = VoiceCoPilotState(
                        transcript = clean,
                        aiReply = fallbackReply,
                        isThinking = false,
                        errorMessage = "สัญญาณไม่เสถียร สลับตอบด้วยข้อมูลแคชออฟไลน์อัตโนมัติ"
                    )
                    voiceEngine.speakThai(fallbackReply)
                }
            )
        }
    }

    // Multi-turn Streaming Thai Chatbot + Deep Thinking Toggle
    fun toggleDeepThinking(enabled: Boolean) {
        _deepThinkingEnabled.value = enabled
    }

    fun sendChatPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _isChatStreaming.value) return

        val deepMode = _deepThinkingEnabled.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val badge = if (deepMode) "Gemini 4 Argon • คิดวิเคราะห์ลึก" else "Gemini 3.8 Flash • แชทนำทาง"

        _chatMessages.update {
            it + userMsg + ChatMessage(
                id = assistantMsgId,
                isUser = false,
                text = "",
                modelBadge = badge,
                isDeepThinking = deepMode
            )
        }

        if (isEffectiveOffline.value) {
            _chatMessages.update { list ->
                list.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(
                            text = "ขณะนี้อยู่ในโหมดออฟไลน์ จึงไม่สามารถเรียกใช้งานแชท Gemini Cloud ได้ แต่แผนที่นำทางออฟไลน์ ข้อมูลด่านที่แคชไว้ และเสียงนำทางภาษาไทยยังคงทำงานได้ปกติครับ"
                        )
                    } else msg
                }
            }
            return
        }

        viewModelScope.launch {
            _isChatStreaming.value = true
            val builder = StringBuilder()
            try {
                val route = _navState.value.activeRoute
                geminiService.sendChatMessageStream(
                    userMessage = clean,
                    deepThinking = deepMode,
                    activeCheckpoints = activeCheckpoints.value,
                    currentRouteSummary = "${route.labelTh} (${route.originName} -> ${route.destinationName}, ${route.distanceKm} กม., ${route.estimatedMinutes} นาที)"
                ).collect { chunk ->
                    builder.append(chunk)
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = builder.toString()) else msg
                        }
                    }
                }
                if (builder.isBlank()) {
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = "ระบบไม่ส่งข้อความตอบกลับ กรุณาลองถามอีกครั้งครับ")
                            } else msg
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat prompt error", e)
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = "เกิดข้อผิดพลาด: ${e.localizedMessage ?: "ไม่สามารถเชื่อมต่อ Gemini ได้"}")
                        } else msg
                    }
                }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun speakMessageAloud(text: String) {
        voiceEngine.speakThai(text)
    }

    // AI Route Visual Illustration Generator (1K / 2K / 4K)
    fun selectImageSize(size: AiImageSizeOption) {
        _selectedImageSize.value = size
    }

    fun generateRouteIllustration(customTopic: String = "") {
        if (isEffectiveOffline.value) {
            _imageGenState.value = ImageGenUiState.Error(
                "กรุณาปิดโหมดออฟไลน์และเชื่อมต่ออินเทอร์เน็ตเพื่อสร้างภาพจำลองเส้นทาง AI ครับ"
            )
            return
        }
        val route = _navState.value.activeRoute
        val title = customTopic.trim().ifBlank { "${route.originName} ไป ${route.destinationName}" }
        val sizeOption = _selectedImageSize.value
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            val res = geminiService.generateRouteVisualMap(
                routeTitle = title,
                detourSummary = route.summaryTh,
                sizeOption = sizeOption
            )
            _imageGenState.value = res.fold(
                onSuccess = { bmp ->
                    ImageGenUiState.Success(
                        bitmap = bmp,
                        sizeLabel = sizeOption.label,
                        routeTitle = title
                    )
                },
                onFailure = { err ->
                    ImageGenUiState.Error(
                        err.localizedMessage ?: "ไม่สามารถสร้างภาพจำลองเส้นทางได้"
                    )
                }
            )
        }
    }

    // Offline Map Region Pack Management (Staged Room Persistence, Update, Delete)
    fun downloadOfflineRegionPack(region: OfflineMapRegionEntity) {
        if (regionDownloadJobs[region.regionId]?.isActive == true) return
        val job = viewModelScope.launch {
            try {
                val res = offlineMapRepository.downloadRegionPack(region.regionId) { progress ->
                    _regionDownloadProgress.update { it + (region.regionId to progress) }
                }
                res.fold(
                    onSuccess = { updated ->
                        _snackbarMessage.value =
                            "ติดตั้งแพ็กออฟไลน์ '${updated.nameTh}' (${updated.sizeMb} MB • ${updated.cachedCorridorsCount} ถนนหลัก) เรียบร้อยแล้ว"
                    },
                    onFailure = { err ->
                        _snackbarMessage.value = err.localizedMessage ?: "ดาวน์โหลดแพ็กแผนที่ไม่สำเร็จ"
                    }
                )
            } finally {
                _regionDownloadProgress.update { it - region.regionId }
                regionDownloadJobs.remove(region.regionId)
            }
        }
        regionDownloadJobs[region.regionId] = job
    }

    fun cancelRegionDownload(regionId: String) {
        regionDownloadJobs.remove(regionId)?.cancel()
        _regionDownloadProgress.update { it - regionId }
    }

    fun deleteOfflineRegionPack(region: OfflineMapRegionEntity) {
        cancelRegionDownload(region.regionId)
        viewModelScope.launch {
            offlineMapRepository.deleteRegionPack(region.regionId)
            _snackbarMessage.value = "ลบแพ็กแผนที่ออฟไลน์ '${region.nameTh}' คืนพื้นที่ ${region.sizeMb} MB แล้ว"
        }
    }

    fun refreshAllOfflineCaches() {
        if (isEffectiveOffline.value) {
            _snackbarMessage.value = "กรุณาเชื่อมต่ออินเทอร์เน็ตเพื่ออัปเดตแคชจราจรและด่านตรวจล่าสุด"
            return
        }
        if (_isRefreshingCaches.value) return
        viewModelScope.launch {
            _isRefreshingCaches.value = true
            try {
                val count = offlineMapRepository.refreshDownloadedPacksCache(activeCheckpoints.value)
                _snackbarMessage.value = if (count > 0) {
                    "อัปเดตแคชจราจรและจุดตั้งด่านครบทั้ง $count ภูมิภาคที่ดาวน์โหลดแล้ว"
                } else {
                    "ยังไม่มีภูมิภาคที่ดาวน์โหลดไว้ กรุณาเลือกโหลดอย่างน้อย 1 ภูมิภาค"
                }
            } finally {
                _isRefreshingCaches.value = false
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
            syncPrefsToProfile()
        }
    }

    fun setVoiceGuidance(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setVoiceGuidance(enabled)
            if (!enabled) voiceEngine.stopSpeaking()
            syncPrefsToProfile()
        }
    }

    fun setAlertRadius(meters: Int) {
        viewModelScope.launch {
            preferencesManager.setAlertRadius(meters)
            syncPrefsToProfile()
        }
    }

    fun setOfflineModeForced(forced: Boolean) {
        viewModelScope.launch {
            preferencesManager.setOfflineModeForced(forced)
            _snackbarMessage.value = if (forced) {
                "เปิดโหมดออฟไลน์แล้ว แผนที่นำทางและเสียงภาษาไทยพร้อมทำงานในจุดอับสัญญาณ"
            } else {
                "กลับสู่โหมดออนไลน์ ซิงก์ด่านตรวจเรียลไทม์อัตโนมัติ"
            }
        }
    }

    fun setShowTrafficLayer(show: Boolean) {
        viewModelScope.launch { preferencesManager.setShowTrafficLayer(show) }
    }

    fun setMapEngineMode(mode: MapEngineMode) {
        viewModelScope.launch {
            if (mode == MapEngineMode.GOOGLE_MAPS && !isGoogleMapsKeyConfigured) {
                _snackbarMessage.value = "กรุณาเพิ่ม MAPS_API_KEY ในแผง Secrets เพื่อแสดงไทล์ Google Maps สด (กำลังใช้แผนที่เวกเตอร์ออฟไลน์เสถียรสูง)"
                preferencesManager.setMapEngineMode(MapEngineMode.VECTOR_OFFLINE)
            } else {
                preferencesManager.setMapEngineMode(mode)
            }
        }
    }

    private suspend fun syncPrefsToProfile() {
        if (isEffectiveOffline.value) return
        val prefs = preferences.value
        val name = Firebase.auth.currentUser?.displayName ?: "นักเดินทางไทย"
        firestoreRepository.ensureUserProfile(
            displayName = name,
            homeProvince = "กรุงเทพมหานคร",
            darkModeEnabled = prefs.darkModeEnabled,
            voiceGuidanceEnabled = prefs.voiceGuidanceEnabled,
            alertRadiusMeters = prefs.alertRadiusMeters.toLong()
        )
    }

    private fun interpolatePolyline(points: List<LatLngPoint>, fraction: Float): LatLngPoint {
        if (points.isEmpty()) return LatLngPoint(13.7563, 100.5018)
        if (points.size == 1) return points.first()
        val clamped = fraction.coerceIn(0f, 1f)
        val scaled = clamped * (points.size - 1)
        val idx = scaled.toInt().coerceIn(0, points.size - 2)
        val localT = scaled - idx
        val p1 = points[idx]
        val p2 = points[idx + 1]
        return LatLngPoint(
            lat = p1.lat + (p2.lat - p1.lat) * localT,
            lng = p1.lng + (p2.lng - p1.lng) * localT
        )
    }

    override fun onCleared() {
        super.onCleared()
        navigationLoopJob?.cancel()
        locationJob?.cancel()
        bannerClearJob?.cancel()
        regionDownloadJobs.values.forEach { it.cancel() }
        regionDownloadJobs.clear()
        voiceEngine.release()
    }

    companion object {
        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val roomDb = AppDatabase.getInstance(app)
                val offlineDao = roomDb.offlineDao()
                CheckDanViewModel(
                    currentUserId = currentUserId,
                    firestoreRepository = CheckDanFirestoreRepository(firestore, offlineDao),
                    offlineMapRepository = OfflineMapRepository(offlineDao),
                    preferencesManager = PreferencesManager(app),
                    geminiService = GeminiNavigationService(),
                    voiceEngine = ThaiVoiceEngine(app),
                    notificationHelper = ProximityNotificationHelper(app),
                    locationNetworkMonitor = LocationAndNetworkMonitor(app)
                )
            }
        }
    }
}
