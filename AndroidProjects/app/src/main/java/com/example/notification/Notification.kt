package com.example.notification

import com.google.firebase.Timestamp

data class Notification(
    val notificationId: String = "",
    val receiverId: String = "",
    val senderId: String = "",
    val type: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val text: String = "",
    val createdAt: Timestamp? = null,
    val wasSeen: Boolean = false
)
