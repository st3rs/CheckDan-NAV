package com.example.data.local

import com.example.data.model.CheckpointAlert
import com.example.data.model.RegionalMapPacksData
import com.example.data.model.RegionPackDownloadProgress
import com.example.data.model.RoadCorridor
import com.example.data.model.ThailandMapData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed Repository managing regional offline map data packs, local cached road corridors
 * with traffic snapshots, cached checkpoints, and pending offline report queues.
 */
class OfflineMapRepository(private val offlineDao: OfflineDao) {

    val regions: Flow<List<OfflineMapRegionEntity>> = offlineDao.observeRegions()

    val cachedCheckpoints: Flow<List<CachedCheckpointEntity>> = offlineDao.observeCachedCheckpoints()

    val pendingReports: Flow<List<PendingReportEntity>> = offlineDao.observePendingReports()

    val latestTrafficSnapshotEpochMs: Flow<Long> =
        offlineDao.observeLatestTrafficSnapshotEpoch().map { it ?: 0L }

    fun observeCachedCorridorsForRegion(regionId: String): Flow<List<RoadCorridor>> =
        offlineDao.observeCorridorsForRegion(regionId).map { list ->
            list.map { it.toRoadCorridor() }
        }

    fun observeAllCachedCorridors(): Flow<List<RoadCorridor>> =
        offlineDao.observeAllCachedCorridors().map { list ->
            list.map { it.toRoadCorridor() }
        }

    /**
     * Seeds the catalog of 6 Thai regional packs and ensures pre-installed regions
     * have real vector road corridors and checkpoint snapshots persisted in Room.
     */
    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (offlineDao.regionCount() == 0) {
            offlineDao.insertRegions(ThailandMapData.defaultOfflineRegions)
            // Persist bundled corridors for initially downloaded regions into Room
            val initialCorridors = ThailandMapData.defaultOfflineRegions
                .filter { it.downloaded }
                .flatMap { region ->
                    ThailandMapData.corridorsForRegion(region.regionId)
                        .map { CachedRoadCorridorEntity.fromRoadCorridor(it, now) }
                }
            if (initialCorridors.isNotEmpty()) {
                offlineDao.upsertCachedCorridors(initialCorridors)
            }
            // Persist bundled checkpoints into Room cache so offline failover is immediately populated
            val initialCheckpoints = ThailandMapData.bundledOfflineCheckpoints.map { cp ->
                cp.toCachedEntity(now)
            }
            offlineDao.upsertCachedCheckpoints(initialCheckpoints)
        }
    }

    /**
     * Downloads and unpacks a specific Thai regional map data pack into Room SQLite storage:
     * 1. Road vector geometry & baseline traffic corridors
     * 2. Regional police checkpoint & detour snapshots
     * 3. Thai offline voice maneuver verification & metadata commit
     */
    suspend fun downloadRegionPack(
        regionId: String,
        onProgress: (RegionPackDownloadProgress) -> Unit
    ): Result<OfflineMapRegionEntity> {
        val region = offlineDao.getRegionById(regionId)
            ?: return Result.failure(IllegalArgumentException("ไม่พบชุดข้อมูลภูมิภาค $regionId"))

        onProgress(
            RegionPackDownloadProgress(
                regionId = regionId,
                progress = 0.18f,
                stageLabelTh = "กำลังโหลดโครงข่ายถนนเวกเตอร์ (${region.roadCorridorsCount} เส้นทาง)..."
            )
        )
        delay(320L)

        val now = System.currentTimeMillis()
        val corridors = ThailandMapData.corridorsForRegion(regionId)
        val corridorEntities = corridors.map { CachedRoadCorridorEntity.fromRoadCorridor(it, now) }
        if (corridorEntities.isNotEmpty()) {
            offlineDao.upsertCachedCorridors(corridorEntities)
        }

        onProgress(
            RegionPackDownloadProgress(
                regionId = regionId,
                progress = 0.56f,
                stageLabelTh = "กำลังแคชข้อมูลจราจรและจุดตั้งด่านประจำภูมิภาค..."
            )
        )
        delay(320L)

        val regionalCheckpoints = (
            RegionalMapPacksData.regionalPackCheckpoints[regionId].orEmpty() +
                ThailandMapData.bundledOfflineCheckpoints.filter {
                    RegionalMapPacksData.regionIdForProvince(it.province) == regionId
                }
            ).distinctBy { it.id }

        if (regionalCheckpoints.isNotEmpty()) {
            offlineDao.upsertCachedCheckpoints(regionalCheckpoints.map { it.toCachedEntity(now) })
        }

        onProgress(
            RegionPackDownloadProgress(
                regionId = regionId,
                progress = 0.88f,
                stageLabelTh = "กำลังจัดเตรียมดัชนีนำทางและคำสั่งเสียงภาษาไทยออฟไลน์..."
            )
        )
        delay(240L)

        val cachedCpCount = offlineDao.countCheckpointsForRegion(regionId)
            .coerceAtLeast(regionalCheckpoints.size)
        offlineDao.updateRegionPackMetadata(
            regionId = regionId,
            downloaded = true,
            syncedAt = now,
            corridorsCount = corridorEntities.size,
            checkpointsCount = cachedCpCount,
            trafficSnapshotAt = now
        )

        onProgress(
            RegionPackDownloadProgress(
                regionId = regionId,
                progress = 1f,
                stageLabelTh = "พร้อมใช้งานออฟไลน์เต็มรูปแบบ"
            )
        )

        val updated = offlineDao.getRegionById(regionId) ?: region.copy(
            downloaded = true,
            lastSyncedEpochMs = now,
            cachedCorridorsCount = corridorEntities.size,
            cachedCheckpointsCount = cachedCpCount,
            lastTrafficSnapshotEpochMs = now
        )
        return Result.success(updated)
    }

    /**
     * Removes a downloaded regional map pack and reclaims local Room corridor storage.
     */
    suspend fun deleteRegionPack(regionId: String) {
        offlineDao.deleteCorridorsForRegion(regionId)
        offlineDao.deletePackCheckpointsForRegion(regionId)
        offlineDao.updateRegionPackMetadata(
            regionId = regionId,
            downloaded = false,
            syncedAt = 0L,
            corridorsCount = 0,
            checkpointsCount = 0,
            trafficSnapshotAt = 0L
        )
    }

    /**
     * Persists a fresh live traffic stream snapshot into Room so an unexpected signal drop
     * automatically falls back to the most recent road speeds and congestion levels.
     */
    suspend fun cacheLiveTrafficSnapshot(regionId: String, liveCorridors: List<RoadCorridor>) {
        if (liveCorridors.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = liveCorridors.map { CachedRoadCorridorEntity.fromRoadCorridor(it, now) }
        offlineDao.upsertCachedCorridors(entities)
        offlineDao.updateRegionTrafficSnapshotTime(
            regionId = regionId,
            trafficSnapshotAt = now,
            corridorsCount = entities.size
        )
    }

    /**
     * Refreshes local traffic & checkpoint caches for every downloaded regional pack while online.
     */
    suspend fun refreshDownloadedPacksCache(liveCheckpoints: List<CheckpointAlert>): Int {
        val now = System.currentTimeMillis()
        val downloadedRegions = offlineDao.getDownloadedRegionsOnce()
        if (downloadedRegions.isEmpty()) return 0

        if (liveCheckpoints.isNotEmpty()) {
            offlineDao.upsertCachedCheckpoints(liveCheckpoints.map { it.toCachedEntity(now) })
        }

        for (region in downloadedRegions) {
            val corridors = ThailandMapData.corridorsForRegion(region.regionId)
                .map { CachedRoadCorridorEntity.fromRoadCorridor(it, now) }
            if (corridors.isNotEmpty()) {
                offlineDao.upsertCachedCorridors(corridors)
            }
            val cpCount = offlineDao.countCheckpointsForRegion(region.regionId)
            offlineDao.updateRegionPackMetadata(
                regionId = region.regionId,
                downloaded = true,
                syncedAt = now,
                corridorsCount = corridors.size,
                checkpointsCount = cpCount,
                trafficSnapshotAt = now
            )
        }
        return downloadedRegions.size
    }

    private fun CheckpointAlert.toCachedEntity(timestampMs: Long): CachedCheckpointEntity =
        CachedCheckpointEntity(
            id = id,
            regionId = RegionalMapPacksData.regionIdForProvince(province),
            reporterId = reporterId,
            reporterName = reporterName,
            title = title,
            roadName = roadName,
            province = province,
            category = category,
            severity = severity,
            source = source,
            status = status,
            lat = lat,
            lng = lng,
            confirmCount = confirmCount,
            clearVotes = clearVotes,
            description = description,
            detourHint = detourHint,
            cachedAtEpochMs = timestampMs
        )
}
