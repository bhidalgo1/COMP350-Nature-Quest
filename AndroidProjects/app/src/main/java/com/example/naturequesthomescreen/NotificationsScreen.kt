package com.example.naturequesthomescreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.naturequesthomescreen.ui.components.ProfileAvatar
import com.example.naturequesthomescreen.ui.components.rememberAuthorProfile
import com.example.notification.Notification
import com.example.notification.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.DateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onNavigateToDm: (String) -> Unit,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToPost: (postId: String, authorId: String) -> Unit = { _, _ -> }
) {
    val currentUserId = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val repository = remember { NotificationRepository() }
    val scope = rememberCoroutineScope()
    var notifications by remember { mutableStateOf(emptyList<Notification>()) }
    var loading by remember { mutableStateOf(true) }

    DisposableEffect(currentUserId) {
        if (currentUserId == null) {
            loading = false
            return@DisposableEffect onDispose { }
        }
        val listener = repository.listenForNotifications(currentUserId) { list ->
            notifications = list
            loading = false
        }
        onDispose { listener.remove() }
    }

    ProfileLayout(
        onBack = onBack,
        scrollContent = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileHeading("Notifications")
            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = {
                    currentUserId?.let { uid ->
                    scope.launch { repository.markAllAsRead(uid) }}
                },
                enabled = !loading && notifications.any { !it.wasSeen },
            ) {
                Icon(
                    painter = painterResource(R.drawable.notification_multiple_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                    contentDescription = "Mark all as read"
                )
            }

            IconButton(
                onClick = {
                    currentUserId?.let { uid ->
                    scope.launch { repository.clearAllNotifications(uid) }}
                },
                enabled = !loading && notifications.isNotEmpty()
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                    contentDescription = "Clear all notifications"
                )
            }
        }

        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            currentUserId == null -> ProfileCard { Text("Log in to see notifications") }
            notifications.isEmpty() -> ProfileCard { Text("No notifications yet...") }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(notifications, key = { it.notificationId }) { item ->
                    NotificationItem(
                        notification = item,
                        onClick = {
                            scope.launch { repository.markAsRead(item.notificationId) }
                            if (item.senderId.isNotBlank()) {
                                when (item.type) {
                                    "message", "chat" -> {
                                        if (item.senderId.isNotBlank()) onNavigateToDm(item.senderId)
                                    }
                                    "follow" -> {
                                        if (item.senderId.isNotBlank()) onNavigateToProfile(item.senderId)
                                    }
                                    "like", "comment" -> {
                                        if (item.postId.isNotBlank()) {
                                            onNavigateToPost(item.postId, currentUserId)
                                        } else if (item.senderId.isNotBlank()) {
                                            onNavigateToProfile(item.senderId)
                                        }
                                    }
                                    "post" -> {
                                        if (item.postId.isNotBlank()) {
                                            onNavigateToPost(item.postId, item.senderId)
                                        } else if (item.senderId.isNotBlank()) {
                                            onNavigateToProfile(item.senderId)
                                        }
                                    }
                                    else -> {
                                        if (item.postId.isNotBlank()) {
                                            onNavigateToPost(item.postId, item.senderId)
                                        } else if (item.senderId.isNotBlank()) {
                                            onNavigateToProfile(item.senderId)
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationItem(
    notification: Notification,
    onClick: () -> Unit
) {
    val senderProfile by rememberAuthorProfile(notification.senderId)
    val actionText = remember(notification) {
        when(notification.type) {
            "like" -> "liked your post${if (notification.postTitle.isNotBlank()) " \"${notification.postTitle}\"" else ""}."
            "comment" -> "commented on your post${if (notification.postTitle.isNotBlank()) " \"${notification.postTitle}\"" else ""}: \"${notification.text}\""
            "message" -> "sent you a message: \"${notification.text}\""
            "follow" -> "started following you."
            "post" -> "just made an observation${if (notification.postTitle.isNotBlank()) " \"${notification.postTitle}\"" else ""}."
            else -> "sent you something."
        }
    }
    val time = remember(notification.createdAt) {
        notification.createdAt?.toDate()?.let {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it)
        }.orEmpty()
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (notification.wasSeen) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (notification.wasSeen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(photoPath = senderProfile.photoPath, size = 44.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = senderProfile.username,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (time.isNotEmpty()) {
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (!notification.wasSeen) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }
        }
    }
}