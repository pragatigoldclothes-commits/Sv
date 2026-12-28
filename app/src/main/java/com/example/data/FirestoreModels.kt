package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Personal",
    val tags: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "REMINDER",
    val title: String = "",
    val detail: String = "",
    val targetTimeLabel: String = "",
    val durationSeconds: Long = 0L,
    val remainingSeconds: Long = 0L,
    val running: Boolean = false,
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val command: String = "",
    val status: String = "EXECUTED",
    val voiceScorePercent: Long = 0L,
    val tier: String = "CORE",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "BEAUTY",
    val text: String = "",
    val tier: String? = null,
    val actionType: String? = null,
    val actionTitle: String? = null,
    val actionRecipient: String? = null,
    val actionPayload: String? = null,
    val actionStatus: String? = null,
    val voiceScorePercent: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
