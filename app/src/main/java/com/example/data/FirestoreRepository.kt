package com.example.data

import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_TASK_TYPES = setOf("REMINDER", "ALARM", "NOTE", "TIMER")
private val VALID_AUDIT_STATUSES = setOf("VERIFIED", "BLOCKED", "EXECUTED", "DRAFTED", "BRIDGE_REQUIRED", "CANCELLED")
private val VALID_SENDERS = setOf("USER", "BEAUTY", "SYSTEM")

class FirestoreRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // --- Real-time observation flows with two-tier CancellationException safety ---

    fun observeMemories(uid: String): Flow<List<FirestoreMemory>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/memories"
        emitAll(
            userRoot(uid).collection("memories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTasks(uid: String): Flow<List<FirestoreTask>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tasks"
        emitAll(
            userRoot(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.done }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAuditLogs(uid: String): Flow<List<FirestoreAuditLog>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/auditLogs"
        emitAll(
            userRoot(uid).collection("auditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(uid: String): Flow<List<FirestoreChatMessage>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/messages"
        emitAll(
            userRoot(uid).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile upsert ---

    suspend fun upsertUserProfile(displayName: String, email: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid)
            docPath = ref.path
            val safeName = displayName.trim().ifBlank { "Owner" }.take(120)
            val safeEmail = email?.trim()?.take(254)?.takeIf { it.isNotBlank() }
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Memories ---

    suspend fun getMemoriesSnapshot(): List<FirestoreMemory> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val path = "users/$uid/memories"
        return try {
            userRoot(uid).collection("memories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
                .toObjects(FirestoreMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun addMemory(title: String, content: String, category: String, tags: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().ifBlank { content.trim().take(30) }.ifBlank { "Memory" }.take(160)
            val safeContent = content.trim().ifBlank { safeTitle }.take(2000)
            val safeCategory = category.trim().ifBlank { "Personal" }.take(40)
            val safeTags = tags.trim().take(300)
            val docRef = userRoot(uid).collection("memories").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "content" to safeContent,
                "category" to safeCategory,
                "tags" to safeTags,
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

    suspend fun updateMemory(memory: FirestoreMemory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/${memory.id}"
        return try {
            val uid = requireUserId()
            require(memory.id.isNotBlank()) { "Memory ID must not be blank." }
            val docRef = userRoot(uid).collection("memories").document(memory.id)
            docPath = docRef.path
            val safeTitle = memory.title.trim().ifBlank { "Memory" }.take(160)
            val safeContent = memory.content.trim().ifBlank { safeTitle }.take(2000)
            val updates = mapOf(
                "title" to safeTitle,
                "content" to safeContent,
                "category" to memory.category.trim().ifBlank { "Personal" }.take(40),
                "tags" to memory.tags.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemoryById(id: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Memory ID must not be blank." }
            val docRef = userRoot(uid).collection("memories").document(id)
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

    // --- Tasks ---

    suspend fun addTask(
        type: String,
        title: String,
        detail: String = "",
        targetTimeLabel: String = "",
        durationSeconds: Int = 0,
        running: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val safeType = if (type in VALID_TASK_TYPES) type else "REMINDER"
            val safeTitle = title.trim().ifBlank { "Task" }.take(200)
            val safeDuration = durationSeconds.coerceIn(0, 604800)
            val docRef = userRoot(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "type" to safeType,
                "title" to safeTitle,
                "detail" to detail.trim().take(2000),
                "targetTimeLabel" to targetTimeLabel.trim().take(80),
                "durationSeconds" to safeDuration.toLong(),
                "remainingSeconds" to safeDuration.toLong(),
                "running" to running,
                "done" to false,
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

    suspend fun setTaskDone(id: String, done: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = userRoot(uid).collection("tasks").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "done" to done,
                    "running" to false,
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

    suspend fun updateTimerState(id: String, remaining: Int, running: Boolean, done: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = userRoot(uid).collection("tasks").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "remainingSeconds" to remaining.coerceIn(0, 604800).toLong(),
                    "running" to running,
                    "done" to done,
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

    suspend fun deleteTaskById(id: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = userRoot(uid).collection("tasks").document(id)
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

    // --- Audit Logs (immutable once created) ---

    suspend fun logAudit(
        command: String,
        status: String,
        voiceScorePercent: Int,
        tier: String,
        detail: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/auditLogs"
        return try {
            val uid = requireUserId()
            val safeStatus = if (status in VALID_AUDIT_STATUSES) status else "EXECUTED"
            val docRef = userRoot(uid).collection("auditLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "command" to command.trim().ifBlank { "Command" }.take(250),
                "status" to safeStatus,
                "voiceScorePercent" to voiceScorePercent.coerceIn(0, 100).toLong(),
                "tier" to tier.trim().ifBlank { "CORE" }.take(32),
                "detail" to detail.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun clearAuditLogs(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/auditLogs"
        return try {
            val uid = requireUserId()
            val snap = userRoot(uid).collection("auditLogs").limit(200).get().await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Chat Messages ---

    suspend fun addMessage(
        sender: String,
        text: String,
        tier: String? = null,
        actionType: String? = null,
        actionTitle: String? = null,
        actionRecipient: String? = null,
        actionPayload: String? = null,
        actionStatus: String? = null,
        voiceScorePercent: Int? = null
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val safeSender = if (sender in VALID_SENDERS) sender else "BEAUTY"
            val docRef = userRoot(uid).collection("messages").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "sender" to safeSender,
                "text" to text.trim().ifBlank { "…" }.take(8000),
                "tier" to tier?.take(32),
                "actionType" to actionType?.take(40),
                "actionTitle" to actionTitle?.take(200),
                "actionRecipient" to actionRecipient?.take(120),
                "actionPayload" to actionPayload?.take(2000),
                "actionStatus" to actionStatus?.take(40),
                "voiceScorePercent" to voiceScorePercent?.coerceIn(0, 100)?.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessageText(id: String, text: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages/$id"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) return Result.success(Unit)
            val docRef = userRoot(uid).collection("messages").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "text" to text.trim().ifBlank { "…" }.take(8000),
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

    suspend fun updateMessageAction(id: String, status: String, payload: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages/$id"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) return Result.success(Unit)
            val docRef = userRoot(uid).collection("messages").document(id)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any?>(
                "actionStatus" to status.take(40),
                "actionPayload" to payload?.take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
