package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CachedCheckpointEntity
import com.example.data.local.OfflineDao
import com.example.data.local.PendingReportEntity
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertSource
import com.example.data.model.CheckpointAlert
import com.example.data.model.CheckpointCategory
import com.example.data.model.RegionalMapPacksData
import com.example.data.model.SavedRoute
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CheckDanFirestoreRepository(
    private val db: FirebaseFirestore,
    private val offlineDao: OfflineDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, offlineDao: OfflineDao) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        offlineDao = offlineDao
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "กรุณาเข้าสู่ระบบด้วย Google ก่อนดำเนินการ" }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        homeProvince: String,
        darkModeEnabled: Boolean,
        voiceGuidanceEnabled: Boolean,
        alertRadiusMeters: Long
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeName = displayName.trim().ifBlank { "นักเดินทางไทย" }.take(60)
            val safeProvince = homeProvince.trim().ifBlank { "กรุงเทพมหานคร" }.take(60)
            val safeRadius = alertRadiusMeters.coerceIn(200L, 5000L)

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "homeProvince" to safeProvince,
                    "darkModeEnabled" to darkModeEnabled,
                    "voiceGuidanceEnabled" to voiceGuidanceEnabled,
                    "alertRadiusMeters" to safeRadius,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "darkModeEnabled" to darkModeEnabled,
                        "voiceGuidanceEnabled" to voiceGuidanceEnabled,
                        "alertRadiusMeters" to safeRadius,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedRoutes(userId: String): Flow<List<SavedRoute>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$uid/saved_routes"
        emitAll(
            db.collection("users").document(uid).collection("saved_routes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedRoute::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveRoute(route: SavedRoute): Result<String> {
        var docPath = "users/unauthenticated/saved_routes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("saved_routes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to route.name.trim().ifBlank { "เส้นทางโปรด" }.take(100),
                "originName" to route.originName.trim().ifBlank { "จุดเริ่มต้น" }.take(120),
                "destinationName" to route.destinationName.trim().ifBlank { "จุดหมาย" }.take(120),
                "originLat" to route.originLat.coerceIn(-90.0, 90.0),
                "originLng" to route.originLng.coerceIn(-180.0, 180.0),
                "destLat" to route.destLat.coerceIn(-90.0, 90.0),
                "destLng" to route.destLng.coerceIn(-180.0, 180.0),
                "avoidCheckpoints" to route.avoidCheckpoints,
                "distanceKm" to route.distanceKm.coerceIn(0.0, 5000.0),
                "estimatedMinutes" to route.estimatedMinutes.coerceIn(1L, 3000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedRoute(routeId: String): Result<Unit> {
        var docPath = "users/unauthenticated/saved_routes/$routeId"
        return try {
            val uid = requireUserId()
            require(routeId.isNotBlank()) { "Route ID is blank" }
            val docRef = db.collection("users").document(uid).collection("saved_routes").document(routeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // Matches firestore.rules allow list: visibility == 'public' && status == 'active'
    fun observeActiveCheckpoints(): Flow<List<CheckpointAlert>> = flow {
        val uid = requireUserId()
        val path = "checkpoints"
        emitAll(
            db.collection("checkpoints")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CheckpointAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun reportCheckpoint(
        title: String,
        roadName: String,
        province: String,
        category: CheckpointCategory,
        severity: AlertSeverity,
        source: AlertSource,
        lat: Double,
        lng: Double,
        description: String?,
        detourHint: String?,
        isOfflineMode: Boolean
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanRoad = roadName.trim().take(120)
        val cleanProvince = province.trim().ifBlank { "กรุงเทพมหานคร" }.take(60)
        val safeLat = lat.coerceIn(5.5, 20.5)
        val safeLng = lng.coerceIn(97.5, 105.5)
        val cleanDesc = description?.trim()?.take(400)?.takeIf { it.isNotEmpty() }
        val cleanDetour = detourHint?.trim()?.take(240)?.takeIf { it.isNotEmpty() }

        if (cleanTitle.length < 2 || cleanRoad.length < 2) {
            return Result.failure(IllegalArgumentException("กรุณาระบุชื่อจุดตรวจและชื่อถนนอย่างน้อย 2 ตัวอักษร"))
        }

        if (isOfflineMode) {
            val localId = offlineDao.insertPendingReport(
                PendingReportEntity(
                    title = cleanTitle,
                    roadName = cleanRoad,
                    province = cleanProvince,
                    category = category.name,
                    severity = severity.name,
                    source = source.name,
                    lat = safeLat,
                    lng = safeLng,
                    description = cleanDesc,
                    detourHint = cleanDetour
                )
            )
            // Also immediately mirror into local offline cache so user sees it on map while offline
            offlineDao.upsertCachedCheckpoints(
                listOf(
                    CachedCheckpointEntity(
                        id = "pending_$localId",
                        regionId = RegionalMapPacksData.regionIdForProvince(cleanProvince),
                        reporterId = auth.currentUser?.uid ?: "offline_user",
                        reporterName = auth.currentUser?.displayName ?: "ผู้ใช้ (รอซิงก์)",
                        title = cleanTitle,
                        roadName = cleanRoad,
                        province = cleanProvince,
                        category = category.name,
                        severity = severity.name,
                        source = source.name,
                        status = "active",
                        lat = safeLat,
                        lng = safeLng,
                        confirmCount = 1L,
                        clearVotes = 0L,
                        description = cleanDesc,
                        detourHint = cleanDetour,
                        cachedAtEpochMs = System.currentTimeMillis()
                    )
                )
            )
            return Result.success("offline_queued_$localId")
        }

        var docPath = "checkpoints"
        return try {
            val uid = requireUserId()
            val reporterName = auth.currentUser?.displayName?.trim()?.ifBlank { "นักเดินทางไทย" }?.take(60)
                ?: "นักเดินทางไทย"
            val docRef = db.collection("checkpoints").document()
            docPath = docRef.path

            val rawPayload: Map<String, Any?> = mapOf(
                "reporterId" to uid,
                "reporterName" to reporterName,
                "title" to cleanTitle,
                "roadName" to cleanRoad,
                "province" to cleanProvince,
                "category" to category.name,
                "severity" to severity.name,
                "source" to source.name,
                "status" to "active",
                "visibility" to "public",
                "lat" to safeLat,
                "lng" to safeLng,
                "confirmCount" to 1L,
                "clearVotes" to 0L,
                "description" to cleanDesc,
                "detourHint" to cleanDetour,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val filteredPayload: Map<String, Any> = rawPayload
                .filterValues { it != null }
                .mapValues { it.value!! }

            docRef.set(filteredPayload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmCheckpoint(checkpointId: String, currentConfirmCount: Long): Result<Unit> {
        if (checkpointId.startsWith("offline_") || checkpointId.startsWith("pending_")) {
            return Result.success(Unit)
        }
        val docPath = "checkpoints/$checkpointId"
        return try {
            requireUserId()
            require(checkpointId.isNotBlank()) { "Checkpoint ID is blank" }
            db.collection("checkpoints").document(checkpointId)
                .update(
                    mapOf(
                        "confirmCount" to (currentConfirmCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun voteCheckpointCleared(checkpointId: String, currentClearVotes: Long): Result<Unit> {
        if (checkpointId.startsWith("offline_") || checkpointId.startsWith("pending_")) {
            offlineDao.deleteCachedCheckpoint(checkpointId)
            return Result.success(Unit)
        }
        val docPath = "checkpoints/$checkpointId"
        return try {
            requireUserId()
            require(checkpointId.isNotBlank()) { "Checkpoint ID is blank" }
            val nextVotes = currentClearVotes + 1L
            val updates = if (nextVotes >= 3L) {
                mapOf(
                    "clearVotes" to nextVotes,
                    "status" to "cleared",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "clearVotes" to nextVotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("checkpoints").document(checkpointId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPendingOfflineReports(): Int {
        val pending = offlineDao.getPendingReportsOnce()
        if (pending.isEmpty()) return 0
        var syncedCount = 0
        for (item in pending) {
            val result = reportCheckpoint(
                title = item.title,
                roadName = item.roadName,
                province = item.province,
                category = CheckpointCategory.fromRaw(item.category),
                severity = AlertSeverity.fromRaw(item.severity),
                source = AlertSource.fromRaw(item.source),
                lat = item.lat,
                lng = item.lng,
                description = item.description,
                detourHint = item.detourHint,
                isOfflineMode = false
            )
            if (result.isSuccess) {
                offlineDao.deletePendingReport(item.localId)
                offlineDao.deleteCachedCheckpoint("pending_${item.localId}")
                syncedCount++
            }
        }
        return syncedCount
    }

    suspend fun cacheCheckpointsLocally(alerts: List<CheckpointAlert>) {
        val now = System.currentTimeMillis()
        val entities = alerts.map { cp ->
            CachedCheckpointEntity(
                id = cp.id,
                regionId = RegionalMapPacksData.regionIdForProvince(cp.province),
                reporterId = cp.reporterId,
                reporterName = cp.reporterName,
                title = cp.title,
                roadName = cp.roadName,
                province = cp.province,
                category = cp.category,
                severity = cp.severity,
                source = cp.source,
                status = cp.status,
                lat = cp.lat,
                lng = cp.lng,
                confirmCount = cp.confirmCount,
                clearVotes = cp.clearVotes,
                description = cp.description,
                detourHint = cp.detourHint,
                cachedAtEpochMs = now
            )
        }
        offlineDao.upsertCachedCheckpoints(entities)
    }
}
