package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineDao {
    // --- Regional Map Data Packs ---
    @Query("SELECT * FROM offline_map_regions ORDER BY downloaded DESC, sizeMb ASC")
    fun observeRegions(): Flow<List<OfflineMapRegionEntity>>

    @Query("SELECT * FROM offline_map_regions WHERE regionId = :regionId LIMIT 1")
    suspend fun getRegionById(regionId: String): OfflineMapRegionEntity?

    @Query("SELECT * FROM offline_map_regions WHERE downloaded = 1")
    suspend fun getDownloadedRegionsOnce(): List<OfflineMapRegionEntity>

    @Query("SELECT COUNT(*) FROM offline_map_regions")
    suspend fun regionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRegions(regions: List<OfflineMapRegionEntity>)

    @Query(
        """
        UPDATE offline_map_regions
        SET downloaded = :downloaded,
            lastSyncedEpochMs = :syncedAt,
            cachedCorridorsCount = :corridorsCount,
            cachedCheckpointsCount = :checkpointsCount,
            lastTrafficSnapshotEpochMs = :trafficSnapshotAt
        WHERE regionId = :regionId
        """
    )
    suspend fun updateRegionPackMetadata(
        regionId: String,
        downloaded: Boolean,
        syncedAt: Long,
        corridorsCount: Int,
        checkpointsCount: Int,
        trafficSnapshotAt: Long
    )

    @Query(
        """
        UPDATE offline_map_regions
        SET lastTrafficSnapshotEpochMs = :trafficSnapshotAt,
            cachedCorridorsCount = :corridorsCount
        WHERE regionId = :regionId AND downloaded = 1
        """
    )
    suspend fun updateRegionTrafficSnapshotTime(
        regionId: String,
        trafficSnapshotAt: Long,
        corridorsCount: Int
    )

    // --- Cached Regional Road Corridors & Local Traffic Snapshots ---
    @Query("SELECT * FROM cached_road_corridors WHERE regionId = :regionId ORDER BY corridorId ASC")
    fun observeCorridorsForRegion(regionId: String): Flow<List<CachedRoadCorridorEntity>>

    @Query("SELECT * FROM cached_road_corridors ORDER BY regionId ASC")
    fun observeAllCachedCorridors(): Flow<List<CachedRoadCorridorEntity>>

    @Query("SELECT MAX(cachedAtEpochMs) FROM cached_road_corridors")
    fun observeLatestTrafficSnapshotEpoch(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedCorridors(items: List<CachedRoadCorridorEntity>)

    @Query("DELETE FROM cached_road_corridors WHERE regionId = :regionId")
    suspend fun deleteCorridorsForRegion(regionId: String)

    // --- Cached Checkpoints ---
    @Query("SELECT * FROM cached_checkpoints WHERE status = 'active' ORDER BY cachedAtEpochMs DESC")
    fun observeCachedCheckpoints(): Flow<List<CachedCheckpointEntity>>

    @Query("SELECT COUNT(*) FROM cached_checkpoints WHERE regionId = :regionId AND status = 'active'")
    suspend fun countCheckpointsForRegion(regionId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedCheckpoints(items: List<CachedCheckpointEntity>)

    @Query("DELETE FROM cached_checkpoints WHERE id = :id")
    suspend fun deleteCachedCheckpoint(id: String)

    @Query("DELETE FROM cached_checkpoints WHERE regionId = :regionId AND id LIKE 'pack_%'")
    suspend fun deletePackCheckpointsForRegion(regionId: String)

    // --- Offline Queued Reports ---
    @Query("SELECT * FROM pending_reports ORDER BY createdAtEpochMs ASC")
    fun observePendingReports(): Flow<List<PendingReportEntity>>

    @Query("SELECT * FROM pending_reports ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingReportsOnce(): List<PendingReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingReport(report: PendingReportEntity): Long

    @Query("DELETE FROM pending_reports WHERE localId = :localId")
    suspend fun deletePendingReport(localId: Long)
}
