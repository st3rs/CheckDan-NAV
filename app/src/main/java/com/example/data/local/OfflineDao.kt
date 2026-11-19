package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineDao {
    @Query("SELECT * FROM offline_map_regions ORDER BY downloaded DESC, sizeMb ASC")
    fun observeRegions(): Flow<List<OfflineMapRegionEntity>>

    @Query("SELECT COUNT(*) FROM offline_map_regions")
    suspend fun regionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRegions(regions: List<OfflineMapRegionEntity>)

    @Query("UPDATE offline_map_regions SET downloaded = :downloaded, lastSyncedEpochMs = :syncedAt WHERE regionId = :regionId")
    suspend fun updateRegionDownloadStatus(regionId: String, downloaded: Boolean, syncedAt: Long)

    @Query("SELECT * FROM cached_checkpoints WHERE status = 'active' ORDER BY cachedAtEpochMs DESC")
    fun observeCachedCheckpoints(): Flow<List<CachedCheckpointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedCheckpoints(items: List<CachedCheckpointEntity>)

    @Query("DELETE FROM cached_checkpoints WHERE id = :id")
    suspend fun deleteCachedCheckpoint(id: String)

    @Query("SELECT * FROM pending_reports ORDER BY createdAtEpochMs ASC")
    fun observePendingReports(): Flow<List<PendingReportEntity>>

    @Query("SELECT * FROM pending_reports ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingReportsOnce(): List<PendingReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingReport(report: PendingReportEntity): Long

    @Query("DELETE FROM pending_reports WHERE localId = :localId")
    suspend fun deletePendingReport(localId: Long)
}
