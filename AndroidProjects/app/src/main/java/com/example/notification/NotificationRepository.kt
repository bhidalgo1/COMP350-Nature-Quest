package com.example.notification

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await

class NotificationRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val notificationsCollection = db.collection("notifications")

    suspend fun sendNotification(
        receiverId: String,
        type: String,
        postTitle: String = "",
        postId: String = "",
        text: String = ""
    ) {
        val currentUserId = auth.currentUser?.uid ?: return

        if (currentUserId == receiverId) return

        val notification = notificationsCollection.document()
        val data = mapOf(
            "receiverId" to receiverId,
            "senderId" to currentUserId,
            "type" to type,
            "postTitle" to postTitle,
            "postId" to postId,
            "text" to text,
            "createdAt" to FieldValue.serverTimestamp(),
            "wasSeen" to false
        )
        notification.set(data).await()
    }

    suspend fun notifyFollowers(
        authorId: String,
        postId: String,
        postTitle: String
    ) {
        if (authorId.isBlank()) return

        try {
            val followersSnapshot = db.collectionGroup("following")
                .whereEqualTo("target", authorId)
                .get()
                .await()

            val followerIds = followersSnapshot.documents
                .mapNotNull { it.getString("source") }
                .filter { it.isNotBlank() && it != authorId}
                .toSet()

            if (followerIds.isEmpty()) return

            val batch = db.batch()
            for (followerId in followerIds) {
                val docRef = notificationsCollection.document()
                val data = mapOf(
                    "receiverId" to followerId,
                    "senderId" to authorId,
                    "type" to "post",
                    "postId" to postId,
                    "postTitle" to postTitle,
                    "text" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "wasSeen" to false
                )
                batch.set(docRef, data)
            }
            batch.commit().await()
        } catch (e: Exception) {
            throw e
        }
    }

    fun listenForNotifications(
        userId: String,
        onUpdate: (List<Notification>) -> Unit
    ): ListenerRegistration {
        return notificationsCollection
            .whereEqualTo("receiverId", userId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        val rawTimestamp = try {
                            doc.getTimestamp("createdAt")
                        } catch (_: Exception) {
                            doc.getLong("createdAt")?.let { millis ->
                                Timestamp(millis / 1000, ((millis % 1000) * 1_000_000).toInt())
                            }
                        }
                        Notification(
                            notificationId = doc.id,
                            receiverId = doc.getString("receiverId").orEmpty(),
                            senderId = doc.getString("senderId").orEmpty(),
                            type = doc.getString("type").orEmpty(),
                            postId = doc.getString("postId").orEmpty(),
                            postTitle = doc.getString("postTitle").orEmpty(),
                            text = doc.getString("text").orEmpty(),
                            createdAt = rawTimestamp,
                            wasSeen = doc.getBoolean("wasSeen") ?: false
                        )
                    }.sortedByDescending { it.createdAt }
                    onUpdate(list)
                }
            }
    }

    fun clearAllNotifications(userId: String) {
        notificationsCollection.whereEqualTo("receiverId", userId).get().addOnSuccessListener { querySnapshot ->
            for (document in querySnapshot.documents) {
                document.reference.delete()
            }
        }
    }

    suspend fun markAsRead(notificationId: String) {
        if (notificationId.isBlank()) return
        try {
            notificationsCollection.document(notificationId).update("wasSeen", true).await()
        } catch (_: Exception) { }
    }

    suspend fun markAllAsRead(userId: String) {
        if (userId.isBlank()) return
        try {
            val unreadSnapshot = notificationsCollection
                .whereEqualTo("receiverId", userId)
                .get()
                .await()

            if (unreadSnapshot.isEmpty) return

            val batch = db.batch()
            var updated = false
            for (doc in unreadSnapshot.documents) {
                if (doc.getBoolean("wasSeen") == false) {
                    batch.update(doc.reference, "wasSeen", true)
                    updated = true
                }
            }
            if (updated) batch.commit().await()
        } catch (_: Exception) { }
    }
}