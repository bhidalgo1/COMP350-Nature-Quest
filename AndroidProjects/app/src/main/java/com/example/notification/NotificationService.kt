package com.example.notification

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.compose.runtime.mutableStateOf
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

class NotificationService : Service() {
    private var listenerRegistration: ListenerRegistration? = null
    private val notifiedIds = mutableSetOf<String>()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUserId != null && listenerRegistration == null) {
            startListening(currentUserId)
        }
        return START_STICKY
    }

    private fun startListening(userId: String) {
        val repository = NotificationRepository()
        listenerRegistration = repository.listenForNotifications(userId) { list ->
            val unread = list.filter { !it.wasSeen }
            for (notification in unread) {
                if (notifiedIds.add(notification.notificationId)) {
                    val title = "Nature Quest"
                    val text = when (notification.type) {
                        "like" -> "Someone liked your post${if (notification.postTitle.isNotBlank()) " \"${notification.postTitle}\"" else ""}"
                        "comment" -> "Someone commented: \"${notification.text}\""
                        "message" -> "New message: \"${notification.text}\""
                        "follow" -> "Someone started following you"
                        "post" -> "New observation post: \"${notification.postTitle}\""
                        else -> "You have a new notification"
                    }
                    NotificationHelper.showNotification(
                        applicationContext,
                        notification.notificationId.hashCode(),
                        title,
                        text
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    override fun onBind(intent: Intent?): IBinder? = null
}