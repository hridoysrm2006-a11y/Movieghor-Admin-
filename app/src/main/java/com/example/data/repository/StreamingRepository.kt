package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.StreamSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class StreamCheckResult(
    val status: String,
    val httpCode: Int,
    val latencyMs: Long,
    val message: String
)

class StreamingRepository(
    private val db: FirebaseFirestore,
    private val auditRepo: AdminAuthRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in before managing stream sources.")

    fun observeStreamSources(): Flow<List<StreamSource>> = flow {
        val uid = requireUid()
        db.collection("stream_sources")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    StreamSource::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.priority }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "stream_sources")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun saveStreamSource(source: StreamSource): Result<String> {
        val docRef = if (source.id.isBlank()) db.collection("stream_sources").document() else db.collection("stream_sources").document(source.id)
        return try {
            requireUid()
            require(source.contentId.isNotBlank() && source.label.isNotBlank()) { "Content ID and label are required." }
            require(source.url.startsWith("http://") || source.url.startsWith("https://")) {
                "Stream URL must start with http:// or https://"
            }
            if (source.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "contentId" to source.contentId.trim(),
                        "contentTitle" to source.contentTitle.trim(),
                        "label" to source.label.trim(),
                        "url" to source.url.trim(),
                        "protocol" to source.protocol,
                        "qualities" to source.qualities.take(10),
                        "defaultQuality" to source.defaultQuality,
                        "priority" to source.priority.coerceIn(1, 100),
                        "primarySource" to source.primarySource,
                        "available" to source.available,
                        "healthStatus" to source.healthStatus,
                        "audioTracks" to source.audioTracks.take(10),
                        "subtitleTracks" to source.subtitleTracks.take(15),
                        "drmEnabled" to source.drmEnabled,
                        "allowedRegions" to source.allowedRegions.take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_STREAM_SOURCE", "stream_sources", docRef.id, newSummary = "${source.contentTitle} (${source.protocol})")
            } else {
                docRef.update(
                    mapOf(
                        "contentId" to source.contentId.trim(),
                        "contentTitle" to source.contentTitle.trim(),
                        "label" to source.label.trim(),
                        "url" to source.url.trim(),
                        "protocol" to source.protocol,
                        "qualities" to source.qualities.take(10),
                        "defaultQuality" to source.defaultQuality,
                        "priority" to source.priority.coerceIn(1, 100),
                        "primarySource" to source.primarySource,
                        "available" to source.available,
                        "healthStatus" to source.healthStatus,
                        "audioTracks" to source.audioTracks.take(10),
                        "subtitleTracks" to source.subtitleTracks.take(15),
                        "drmEnabled" to source.drmEnabled,
                        "allowedRegions" to source.allowedRegions.take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_STREAM_SOURCE", "stream_sources", docRef.id, newSummary = source.url)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStreamSource(sourceId: String): Result<Unit> {
        val path = "stream_sources/$sourceId"
        return try {
            requireUid()
            db.document(path).delete().await()
            auditRepo.recordAuditLog("DELETE_STREAM_SOURCE", "stream_sources", sourceId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun checkStreamHealth(source: StreamSource): Result<StreamCheckResult> {
        val path = "stream_sources/${source.id}"
        return try {
            requireUid()
            val startMs = System.currentTimeMillis()
            val result = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder().url(source.url).head().build()
                    httpClient.newCall(req).execute().use { resp ->
                        val latency = System.currentTimeMillis() - startMs
                        val code = resp.code
                        when {
                            code in 200..299 -> StreamCheckResult(
                                status = if (latency > 2500) "degraded" else "healthy",
                                httpCode = code,
                                latencyMs = latency,
                                message = "HTTP $code in ${latency}ms"
                            )
                            code == 405 -> {
                                val getReq = Request.Builder().url(source.url).addHeader("Range", "bytes=0-1024").get().build()
                                httpClient.newCall(getReq).execute().use { getResp ->
                                    val getLatency = System.currentTimeMillis() - startMs
                                    val gCode = getResp.code
                                    StreamCheckResult(
                                        status = if (gCode in 200..299) "healthy" else "broken",
                                        httpCode = gCode,
                                        latencyMs = getLatency,
                                        message = "HTTP $gCode in ${getLatency}ms"
                                    )
                                }
                            }
                            else -> StreamCheckResult("broken", code, latency, "HTTP $code")
                        }
                    }
                } catch (e: Exception) {
                    val latency = System.currentTimeMillis() - startMs
                    StreamCheckResult("broken", 0, latency, e.localizedMessage ?: "Connection failed")
                }
            }
            if (source.id.isNotBlank()) {
                db.document(path).update(
                    mapOf(
                        "healthStatus" to result.status,
                        "lastCheckedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
