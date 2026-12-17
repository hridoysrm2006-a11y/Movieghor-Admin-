package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.AdminPermission
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminRoleType
import com.example.domain.model.AdminUser
import com.example.domain.model.AuditLog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminAuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must sign in with Google before accessing Firestore.")

    fun observeAdminProfile(uid: String): Flow<AdminUser?> =
        db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    AdminUser::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "admins/$uid")
                }
                throw error
            }

    fun observeAllAdmins(): Flow<List<AdminUser>> = flow {
        val uid = requireUid()
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminUser::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "admins")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeAdminRoles(): Flow<List<AdminRole>> = flow {
        val uid = requireUid()
        db.collection("admin_roles")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminRole::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "admin_roles")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeAuditLogs(limitCount: Long = 100L): Flow<List<AuditLog>> = flow {
        val uid = requireUid()
        db.collection("admin_audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "admin_audit_logs")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun bootstrapSuperAdmin(user: FirebaseUser): Result<Unit> {
        val path = "admins/${user.uid}"
        return try {
            val email = user.email.orEmpty().trim()
            require(email.isNotBlank()) { "Verified Google email is required." }
            val allPerms = AdminPermission.entries.map { it.key }
            val payload = mapOf(
                "uid" to user.uid,
                "email" to email,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")),
                "avatarUrl" to (user.photoUrl?.toString().orEmpty()),
                "role" to AdminRoleType.SUPER_ADMIN.wire,
                "status" to "active",
                "permissions" to allPerms,
                "twoFactorEnabled" to true,
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            recordAuditLog(
                action = "SUPER_ADMIN_BOOTSTRAPPED",
                targetCollection = "admins",
                targetId = user.uid,
                newSummary = "Bootstrapped Super Admin for $email"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminUser(admin: AdminUser, isNew: Boolean): Result<Unit> {
        val docId = admin.id.ifBlank { admin.uid.ifBlank { UUID.randomUUID().toString() } }
        val path = "admins/$docId"
        return try {
            requireUid()
            require(admin.email.isNotBlank() && admin.displayName.isNotBlank()) {
                "Email and display name are required."
            }
            if (isNew) {
                val payload = mapOf(
                    "uid" to docId,
                    "email" to admin.email.trim(),
                    "displayName" to admin.displayName.trim(),
                    "avatarUrl" to admin.avatarUrl,
                    "role" to admin.role,
                    "customRoleName" to admin.customRoleName.takeIf { it.isNotBlank() },
                    "status" to admin.status,
                    "permissions" to admin.permissions,
                    "twoFactorEnabled" to admin.twoFactorEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                db.document(path).set(payload).await()
                recordAuditLog("CREATE_ADMIN", "admins", docId, newSummary = "${admin.email} (${admin.role})")
            } else {
                val payload = mapOf(
                    "displayName" to admin.displayName.trim(),
                    "avatarUrl" to admin.avatarUrl,
                    "role" to admin.role,
                    "customRoleName" to admin.customRoleName,
                    "status" to admin.status,
                    "permissions" to admin.permissions,
                    "twoFactorEnabled" to admin.twoFactorEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.document(path).update(payload).await()
                recordAuditLog("UPDATE_ADMIN", "admins", docId, newSummary = "role=${admin.role}, status=${admin.status}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(uid: String, displayName: String, twoFactorEnabled: Boolean): Result<Unit> {
        val path = "admins/$uid"
        return try {
            val activeUid = requireUid()
            check(activeUid == uid) { "Cannot edit another admin's personal profile directly." }
            require(displayName.isNotBlank()) { "Display name cannot be blank." }
            db.document(path).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "twoFactorEnabled" to twoFactorEnabled,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminUser(adminId: String): Result<Unit> {
        val path = "admins/$adminId"
        return try {
            val uid = requireUid()
            require(adminId != uid) { "Cannot delete your own active Super Admin account." }
            db.document(path).delete().await()
            recordAuditLog("DELETE_ADMIN", "admins", adminId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminRole(role: AdminRole): Result<Unit> {
        val docId = role.id.ifBlank {
            role.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "role_${System.currentTimeMillis()}" }
        }
        val path = "admin_roles/$docId"
        return try {
            requireUid()
            require(role.name.length >= 2) { "Role name must be at least 2 characters." }
            if (role.id.isBlank()) {
                val payload = mapOf(
                    "name" to role.name.trim(),
                    "description" to role.description.trim(),
                    "permissions" to role.permissions,
                    "readOnly" to role.readOnly,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.document(path).set(payload).await()
                recordAuditLog("CREATE_ROLE", "admin_roles", docId, newSummary = role.name)
            } else {
                val payload = mapOf(
                    "name" to role.name.trim(),
                    "description" to role.description.trim(),
                    "permissions" to role.permissions,
                    "readOnly" to role.readOnly,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.document(path).update(payload).await()
                recordAuditLog("UPDATE_ROLE", "admin_roles", docId, newSummary = role.name)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminRole(roleId: String): Result<Unit> {
        val path = "admin_roles/$roleId"
        return try {
            requireUid()
            db.document(path).delete().await()
            recordAuditLog("DELETE_ROLE", "admin_roles", roleId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAuditLog(
        action: String,
        targetCollection: String,
        targetId: String,
        previousSummary: String = "",
        newSummary: String = ""
    ) {
        val user = auth.currentUser ?: return
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "admin_audit_logs/$logId"
        try {
            val payload = mapOf(
                "adminUid" to user.uid,
                "adminEmail" to (user.email ?: "unknown"),
                "action" to action.take(120),
                "targetCollection" to targetCollection.take(80),
                "targetId" to targetId.take(128),
                "previousSummary" to previousSummary.take(1000).takeIf { it.isNotBlank() },
                "newSummary" to newSummary.take(1000).takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }
}
