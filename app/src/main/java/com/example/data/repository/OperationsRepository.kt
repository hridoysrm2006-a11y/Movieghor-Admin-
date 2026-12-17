package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.ManagedRecord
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ApiPingResult(
    val ok: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val detail: String
)

class OperationsRepository(
    private val db: FirebaseFirestore,
    private val auditRepo: AdminAuthRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in before performing operations.")

    fun observeRecords(collection: String, kindFilter: String? = null): Flow<List<ManagedRecord>> = flow {
        val uid = requireUid()
        db.collection(collection)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(
                    ManagedRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val filtered = if (kindFilter == null) list else list.filter { it.kind == kindFilter }
                filtered.sortedWith(compareBy<ManagedRecord> { it.orderIndex }.thenByDescending { it.updatedAt?.seconds ?: 0L })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, collection)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun saveRecord(
        collection: String,
        record: ManagedRecord,
        explicitId: String? = null
    ): Result<String> {
        val docRef = when {
            record.id.isNotBlank() -> db.collection(collection).document(record.id)
            !explicitId.isNullOrBlank() -> db.collection(collection).document(explicitId)
            else -> db.collection(collection).document()
        }
        return try {
            val uid = requireUid()
            require(record.kind.isNotBlank() && record.title.isNotBlank()) {
                "Kind and title are required."
            }
            val sanitizedPayload = record.payload.filterValues { it != null }
            val existingSnap = if (record.id.isBlank() && !explicitId.isNullOrBlank()) {
                docRef.get().await()
            } else null

            if (record.id.isBlank() && (existingSnap == null || !existingSnap.exists())) {
                docRef.set(
                    mapOf(
                        "kind" to record.kind.trim(),
                        "title" to record.title.trim(),
                        "subtitle" to record.subtitle.trim(),
                        "status" to record.status.trim().ifBlank { "active" },
                        "orderIndex" to record.orderIndex,
                        "enabled" to record.enabled,
                        "payload" to sanitizedPayload,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_${record.kind.uppercase()}", collection, docRef.id, newSummary = record.title)
            } else {
                docRef.update(
                    mapOf(
                        "kind" to record.kind.trim(),
                        "title" to record.title.trim(),
                        "subtitle" to record.subtitle.trim(),
                        "status" to record.status.trim().ifBlank { "active" },
                        "orderIndex" to record.orderIndex,
                        "enabled" to record.enabled,
                        "payload" to sanitizedPayload,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_${record.kind.uppercase()}", collection, docRef.id, newSummary = record.title)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecord(collection: String, docId: String, label: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireUid()
            db.document(path).delete().await()
            auditRepo.recordAuditLog("DELETE_$label", collection, docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun swapOrder(collection: String, first: ManagedRecord, second: ManagedRecord): Result<Unit> {
        return try {
            val uid = requireUid()
            val batch = db.batch()
            batch.update(
                db.collection(collection).document(first.id),
                mapOf("orderIndex" to second.orderIndex, "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection(collection).document(second.id),
                mapOf("orderIndex" to first.orderIndex, "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            auditRepo.recordAuditLog("REORDER_$collection", collection, "${first.id}_${second.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, collection)
            Result.failure(e)
        }
    }

    suspend fun fetchCollectionCounts(collections: List<String>): Result<Map<String, Int>> {
        return try {
            requireUid()
            val counts = mutableMapOf<String, Int>()
            for (col in collections) {
                val snap = db.collection(col).get().await()
                counts[col] = snap.size()
            }
            Result.success(counts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "database_overview")
            Result.failure(e)
        }
    }

    suspend fun exportCollectionJson(collection: String): Result<String> {
        return try {
            requireUid()
            val snap = db.collection(collection).get().await()
            val arr = JSONArray()
            snap.documents.forEach { doc ->
                val obj = JSONObject()
                obj.put("_id", doc.id)
                doc.data?.forEach { (k, v) ->
                    obj.put(k, v?.toString() ?: "")
                }
                arr.put(obj)
            }
            auditRepo.recordAuditLog("EXPORT_COLLECTION", collection, collection, newSummary = "${snap.size()} docs")
            Result.success(arr.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collection)
            Result.failure(e)
        }
    }

    suspend fun pingExternalEndpoint(url: String): ApiPingResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                ApiPingResult(
                    ok = resp.isSuccessful,
                    statusCode = resp.code,
                    latencyMs = latency,
                    detail = "HTTP ${resp.code} (${resp.message}) in ${latency}ms"
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            ApiPingResult(
                ok = false,
                statusCode = 0,
                latencyMs = latency,
                detail = e.localizedMessage ?: "Network request failed"
            )
        }
    }
}
