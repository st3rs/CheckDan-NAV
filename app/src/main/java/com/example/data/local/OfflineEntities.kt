package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val lastSyncedEpochMs: Long = 0L
)

@Entity(tableName = "cached_checkpoints")
data class CachedCheckpointEntity(
    @PrimaryKey val id: String,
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
