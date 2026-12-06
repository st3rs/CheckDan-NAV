package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CheckpointCategory(val labelTh: String, val shortLabel: String) {
    ALCOHOL("ด่านตรวจแอลกอฮอล์", "แอลกอฮอล์"),
    TRAFFIC_LAW("ด่านกวดขันวินัยจราจร", "วินัยจราจร"),
    SPEED_TRAP("ด่านตรวจจับความเร็ว", "ความเร็ว"),
    SECURITY("ด่านตรวจความมั่นคง", "ความมั่นคง"),
    CONGESTION("รถติดหนัก / อุบัติเหตุ", "รถติดหนัก");

    companion object {
        fun fromRaw(raw: String?): CheckpointCategory =
            entries.firstOrNull { it.name == raw } ?: TRAFFIC_LAW
    }
}

enum class AlertSeverity(val labelTh: String) {
    LOW("ชะลอตัวเล็กน้อย"),
    MEDIUM("ตรวจเข้ม / ชะลอตัว"),
    HIGH("ตรวจเข้มมาก / แนะนำเลี่ยง");

    companion object {
        fun fromRaw(raw: String?): AlertSeverity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class AlertSource(val labelTh: String) {
    CROWDSOURCED("ผู้ใช้รายงานสด"),
    CHECKDAN_COMMUNITY("ชุมชน CheckDan");

    companion object {
        fun fromRaw(raw: String?): AlertSource =
            entries.firstOrNull { it.name == raw } ?: CROWDSOURCED
    }
}

enum class AiImageSizeOption(val label: String, val resolutionHint: String) {
    SIZE_1K("1K", "1024px • เร็ว"),
    SIZE_2K("2K", "2048px • คมชัด"),
    SIZE_4K("4K", "4096px • ละเอียดสูง")
}

enum class MapEngineMode(val labelTh: String) {
    VECTOR_OFFLINE("แผนที่เวกเตอร์ออฟไลน์เสถียรสูง"),
    GOOGLE_MAPS("Google Maps สด")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "นักเดินทางไทย",
    val homeProvince: String = "กรุงเทพมหานคร",
    val darkModeEnabled: Boolean = true,
    val voiceGuidanceEnabled: Boolean = true,
    val alertRadiusMeters: Long = 1000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedRoute(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val originName: String = "",
    val destinationName: String = "",
    val originLat: Double = 13.7563,
    val originLng: Double = 100.5018,
    val destLat: Double = 13.7367,
    val destLng: Double = 100.5604,
    val avoidCheckpoints: Boolean = true,
    val distanceKm: Double = 0.0,
    val estimatedMinutes: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CheckpointAlert(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val title: String = "",
    val roadName: String = "",
    val province: String = "กรุงเทพมหานคร",
    val category: String = CheckpointCategory.TRAFFIC_LAW.name,
    val severity: String = AlertSeverity.MEDIUM.name,
    val source: String = AlertSource.CROWDSOURCED.name,
    val status: String = "active",
    val visibility: String = "public",
    val lat: Double = 13.7563,
    val lng: Double = 100.5018,
    val confirmCount: Long = 1L,
    val clearVotes: Long = 0L,
    val description: String? = null,
    val detourHint: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): CheckpointCategory = CheckpointCategory.fromRaw(category)
    fun severityEnum(): AlertSeverity = AlertSeverity.fromRaw(severity)
    fun sourceEnum(): AlertSource = AlertSource.fromRaw(source)
}

data class LatLngPoint(
    val lat: Double,
    val lng: Double
)

enum class TrafficLevel(val labelTh: String) {
    CLEAR("คล่องตัว"),
    MODERATE("ชะลอตัว"),
    HEAVY("ติดขัดหนัก")
}

data class TurnStep(
    val distanceMeters: Int,
    val instructionTh: String,
    val maneuverIcon: String, // STRAIGHT, LEFT, RIGHT, UTURN, DETOUR, ARRIVE
    val roadName: String,
    val hasNearbyCheckpoint: Boolean = false
)

data class RouteOption(
    val id: String,
    val labelTh: String,
    val summaryTh: String,
    val originName: String,
    val destinationName: String,
    val isDetourRecommended: Boolean,
    val distanceKm: Double,
    val estimatedMinutes: Int,
    val savedMinutesVsPrimary: Int,
    val checkpointCountOnRoute: Int,
    val trafficLevel: TrafficLevel,
    val waypoints: List<LatLngPoint>,
    val steps: List<TurnStep>,
    val offlineReady: Boolean = true
)

enum class NavigationDataMode(val badgeTh: String, val subtitleTh: String) {
    LIVE_STREAMING(
        badgeTh = "จราจรสดออนไลน์",
        subtitleTh = "สตรีมจราจรเรียลไทม์และแคชลงเครื่องอัตโนมัติ"
    ),
    LOCAL_CACHED_AUTO(
        badgeTh = "ออฟไลน์อัตโนมัติ • ข้อมูลแคช",
        subtitleTh = "สัญญาณขาดหาย ระบบสลับใช้แผนที่และจราจรแคชในเครื่องอัตโนมัติ"
    ),
    LOCAL_CACHED_MANUAL(
        badgeTh = "โหมดออฟไลน์ • จุดอับสัญญาณ",
        subtitleTh = "ใช้แพ็กแผนที่ภูมิภาคและเสียงนำทางภาษาไทยในเครื่อง 100%"
    )
}

data class RegionPackDownloadProgress(
    val regionId: String,
    val progress: Float,
    val stageLabelTh: String
)

data class OfflineFailoverStatus(
    val dataMode: NavigationDataMode = NavigationDataMode.LIVE_STREAMING,
    val isSystemOnline: Boolean = true,
    val activeRegionId: String = "bkk_metro",
    val activeRegionNameTh: String = "กรุงเทพฯ และปริมณฑล",
    val isActiveRegionDownloaded: Boolean = true,
    val lastTrafficSnapshotEpochMs: Long = 0L,
    val cachedCorridorsCount: Int = 0,
    val cachedCheckpointsCount: Int = 0,
    val transitionBannerTh: String? = null
)

data class RoadCorridor(
    val id: String = "",
    val regionId: String = "bkk_metro",
    val nameTh: String,
    val province: String,
    val trafficLevel: TrafficLevel,
    val avgSpeedKmh: Int = 45,
    val points: List<LatLngPoint>,
    val cachedAtEpochMs: Long = 0L
)

data class RoutePreset(
    val id: String,
    val titleTh: String,
    val regionId: String,
    val province: String,
    val primaryRoute: RouteOption,
    val detourRoute: RouteOption
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val modelBadge: String? = null,
    val isDeepThinking: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AnalyzedCheckpointDraft(
    val title: String,
    val roadName: String,
    val province: String,
    val category: CheckpointCategory,
    val severity: AlertSeverity,
    val description: String,
    val detourHint: String
)
