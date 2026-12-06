package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.LatLngPoint
import com.example.data.model.RoadCorridor
import com.example.data.model.TrafficLevel

@Entity(tableName = "offline_map_regions")
data class OfflineMapRegionEntity(
    @PrimaryKey val regionId: String,
    val nameTh: String,
    val provincesSummary: String,
    val sizeMb: Int,
    val roadCorridorsCount: Int,
    val deadZoneCoverage: String,
    val centerLat: Double,
    val centerLng: Double,
    val downloaded: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val packVersion: String = "2026.12",
    val cachedCorridorsCount: Int = 0,
    val cachedCheckpointsCount: Int = 0,
    val lastTrafficSnapshotEpochMs: Long = 0L
)

@Entity(tableName = "cached_road_corridors")
data class CachedRoadCorridorEntity(
    @PrimaryKey val corridorId: String,
    val regionId: String,
    val nameTh: String,
    val province: String,
    val trafficLevel: String,
    val avgSpeedKmh: Int,
    val encodedPoints: String,
    val cachedAtEpochMs: Long
) {
    fun toRoadCorridor(): RoadCorridor {
        val parsedPoints = encodedPoints
            .split(";")
            .mapNotNull { pair ->
                val parts = pair.split(",")
                if (parts.size == 2) {
                    val lat = parts[0].toDoubleOrNull()
                    val lng = parts[1].toDoubleOrNull()
                    if (lat != null && lng != null) LatLngPoint(lat, lng) else null
                } else null
            }
        val level = TrafficLevel.entries.firstOrNull { it.name == trafficLevel }
            ?: TrafficLevel.MODERATE
        return RoadCorridor(
            id = corridorId,
            regionId = regionId,
            nameTh = nameTh,
            province = province,
            trafficLevel = level,
            avgSpeedKmh = avgSpeedKmh,
            points = parsedPoints,
            cachedAtEpochMs = cachedAtEpochMs
        )
    }

    companion object {
        fun fromRoadCorridor(
            corridor: RoadCorridor,
            cachedAtEpochMs: Long = System.currentTimeMillis()
        ): CachedRoadCorridorEntity {
            val encoded = corridor.points.joinToString(";") { "${it.lat},${it.lng}" }
            val resolvedId = corridor.id.ifBlank { "${corridor.regionId}_${corridor.nameTh.hashCode()}" }
            return CachedRoadCorridorEntity(
                corridorId = resolvedId,
                regionId = corridor.regionId,
                nameTh = corridor.nameTh,
                province = corridor.province,
                trafficLevel = corridor.trafficLevel.name,
                avgSpeedKmh = corridor.avgSpeedKmh,
                encodedPoints = encoded,
                cachedAtEpochMs = cachedAtEpochMs
            )
        }
    }
}

@Entity(tableName = "cached_checkpoints")
data class CachedCheckpointEntity(
    @PrimaryKey val id: String,
    val regionId: String = "bkk_metro",
    val reporterId: String,
    val reporterName: String,
    val title: String,
    val roadName: String,
    val province: String,
    val category: String,
    val severity: String,
    val source: String,
    val status: String,
    val lat: Double,
    val lng: Double,
    val confirmCount: Long,
    val clearVotes: Long,
    val description: String?,
    val detourHint: String?,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "pending_reports")
data class PendingReportEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val title: String,
    val roadName: String,
    val province: String,
    val category: String,
    val severity: String,
    val source: String,
    val lat: Double,
    val lng: Double,
    val description: String?,
    val detourHint: String?,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
