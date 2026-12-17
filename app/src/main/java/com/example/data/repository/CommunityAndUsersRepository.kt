package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.CommentRecord
import com.example.domain.model.CommunityPost
import com.example.domain.model.EndUserRecord
import com.example.domain.model.ModerationReport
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityAndUsersRepository(
    private val db: FirebaseFirestore,
    private val auditRepo: AdminAuthRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in before moderating users or community.")

    private fun <T> observeList(
        collection: String,
        clazz: Class<T>,
        sortBySeconds: (T) -> Long
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        db.collection(collection)
            .snapshots()
            .map { snap ->
                snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending(sortBySeconds)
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

    fun observeUsers(): Flow<List<EndUserRecord>> =
        observeList("users", EndUserRecord::class.java) { it.updatedAt?.seconds ?: 0L }

    fun observePosts(): Flow<List<CommunityPost>> =
        observeList("community_posts", CommunityPost::class.java) { it.createdAt?.seconds ?: 0L }

    fun observeComments(): Flow<List<CommentRecord>> =
        observeList("comments", CommentRecord::class.java) { it.createdAt?.seconds ?: 0L }

    fun observeReports(): Flow<List<ModerationReport>> =
        observeList("reports", ModerationReport::class.java) { it.createdAt?.seconds ?: 0L }

    suspend fun saveUser(user: EndUserRecord): Result<String> {
        val docRef = if (user.id.isBlank()) db.collection("users").document(user.userId.ifBlank { db.collection("users").document().id }) else db.collection("users").document(user.id)
        return try {
            requireUid()
            require(user.displayName.isNotBlank()) { "Display name is required." }
            val resolvedUid = user.userId.ifBlank { docRef.id }
            if (user.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to resolvedUid,
                        "displayName" to user.displayName.trim(),
                        "email" to user.email.trim(),
                        "accountStatus" to user.accountStatus,
                        "verified" to user.verified,
                        "watchCount" to user.watchCount,
                        "downloadCount" to user.downloadCount,
                        "savedCount" to user.savedCount,
                        "reportsCount" to user.reportsCount,
                        "adminNotes" to user.adminNotes.trim(),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_USER_RECORD", "users", docRef.id, newSummary = user.displayName)
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to user.displayName.trim(),
                        "email" to user.email.trim(),
                        "accountStatus" to user.accountStatus,
                        "verified" to user.verified,
                        "adminNotes" to user.adminNotes.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_USER", "users", docRef.id, newSummary = "status=${user.accountStatus}")
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountAction(
        userId: String,
        newStatus: String? = null,
        verified: Boolean? = null,
        forceLogout: Boolean = false,
        adminNotes: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (newStatus != null) updates["accountStatus"] = newStatus
            if (verified != null) updates["verified"] = verified
            if (forceLogout) updates["forceLogoutAt"] = FieldValue.serverTimestamp()
            if (adminNotes != null) updates["adminNotes"] = adminNotes.take(2000)
            db.document(path).update(updates).await()
            auditRepo.recordAuditLog(
                action = if (forceLogout) "USER_FORCE_LOGOUT" else "USER_MODERATION_${newStatus ?: "UPDATED"}",
                targetCollection = "users",
                targetId = userId,
                newSummary = updates.keys.joinToString()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUser(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUid()
            db.document(path).delete().await()
            auditRepo.recordAuditLog("DELETE_USER", "users", userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePost(post: CommunityPost): Result<String> {
        val docRef = if (post.id.isBlank()) db.collection("community_posts").document() else db.collection("community_posts").document(post.id)
        return try {
            val uid = requireUid()
            require(post.body.isNotBlank()) { "Post body is required." }
            if (post.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "authorUid" to (post.authorUid.ifBlank { uid }),
                        "authorName" to (post.authorName.ifBlank { "MovieGhor Official" }),
                        "anonymous" to post.anonymous,
                        "title" to post.title.trim(),
                        "body" to post.body.trim(),
                        "moderationStatus" to post.moderationStatus,
                        "pinned" to post.pinned,
                        "featured" to post.featured,
                        "commentsLocked" to post.commentsLocked,
                        "reactionsDisabled" to post.reactionsDisabled,
                        "likesCount" to post.likesCount,
                        "careCount" to post.careCount,
                        "loveCount" to post.loveCount,
                        "hahaCount" to post.hahaCount,
                        "angryCount" to post.angryCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_COMMUNITY_POST", "community_posts", docRef.id, newSummary = post.title.ifBlank { post.body.take(40) })
            } else {
                docRef.update(
                    mapOf(
                        "title" to post.title.trim(),
                        "body" to post.body.trim(),
                        "moderationStatus" to post.moderationStatus,
                        "pinned" to post.pinned,
                        "featured" to post.featured,
                        "commentsLocked" to post.commentsLocked,
                        "reactionsDisabled" to post.reactionsDisabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("MODERATE_POST", "community_posts", docRef.id, newSummary = post.moderationStatus)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCommentStatus(commentId: String, status: String, newBody: String? = null): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>(
                "moderationStatus" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newBody != null) updates["body"] = newBody
            db.document(path).update(updates).await()
            auditRepo.recordAuditLog("MODERATE_COMMENT_$status", "comments", commentId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReport(report: ModerationReport): Result<String> {
        val docRef = if (report.id.isBlank()) db.collection("reports").document() else db.collection("reports").document(report.id)
        return try {
            val uid = requireUid()
            require(report.targetId.isNotBlank() && report.reason.isNotBlank()) { "Target ID and reason are required." }
            if (report.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "reportType" to report.reportType,
                        "targetId" to report.targetId.trim(),
                        "targetTitle" to report.targetTitle.trim(),
                        "reporterUid" to (report.reporterUid.ifBlank { uid }),
                        "reason" to report.reason.trim(),
                        "priority" to report.priority,
                        "status" to report.status,
                        "assignedModeratorUid" to report.assignedModeratorUid,
                        "investigationNotes" to report.investigationNotes,
                        "resolutionSummary" to report.resolutionSummary,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("CREATE_REPORT", "reports", docRef.id, newSummary = report.reportType)
            } else {
                docRef.update(
                    mapOf(
                        "priority" to report.priority,
                        "status" to report.status,
                        "assignedModeratorUid" to report.assignedModeratorUid,
                        "investigationNotes" to report.investigationNotes,
                        "resolutionSummary" to report.resolutionSummary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                auditRepo.recordAuditLog("UPDATE_REPORT", "reports", docRef.id, newSummary = "status=${report.status}")
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }
}
