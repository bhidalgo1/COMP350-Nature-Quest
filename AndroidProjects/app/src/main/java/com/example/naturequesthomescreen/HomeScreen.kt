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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.natureobservation.feature.posts.PhotoFeedScreen
import com.example.notification.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material.icons.filled.Email

@Composable
fun HomeScreen(
    onCameraClick: () -> Unit,
    onMapClick: () -> Unit,
    onUploadClick: () -> Unit,
    onLikedPostsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    val context = LocalContext.current

    val currentUserId = remember {
        FirebaseAuth.getInstance().currentUser?.uid
    }

    val notificationRepository = remember(context) {
        NotificationRepository()
    }

    var unreadCount by remember { mutableStateOf(0) }

    DisposableEffect(currentUserId) {
        if (currentUserId == null) {
            return@DisposableEffect onDispose { }
        }

        val listener =
            notificationRepository.listenForNotifications(currentUserId) { list ->
                unreadCount = list.count { !it.wasSeen }
            }

        onDispose {
            listener.remove()
        }
    }

    val homeTypography = MaterialTheme.typography.copy(
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold
        ),
        headlineSmall = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold
        ),
        titleMedium = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold
        ),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = FontFamily.SansSerif
        ),
        bodyMedium = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.SansSerif
        )
    )

    MaterialTheme(typography = homeTypography) {
        val colors = MaterialTheme.colorScheme
        val headingColor = colors.onPrimaryContainer

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentColor = colors.onBackground,
            bottomBar = {
                BottomAppBar(
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.onSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HomeActionButton(
                            label = "Camera",
                            icon = Icons.Default.CameraAlt,
                            onClick = onCameraClick,
                            modifier = Modifier.weight(1f)
                        )

                        HomeActionButton(
                            label = "Map",
                            icon = Icons.Default.Map,
                            onClick = onMapClick,
                            modifier = Modifier.weight(1f)
                        )

                        HomeActionButton(
                            label = "New Post",
                            icon = Icons.Default.AddPhotoAlternate,
                            onClick = onUploadClick,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = {
                                SocialActivity.open(context, "Messages")
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            HomeActionButton(
                                label = "Messages",
                                icon = Icons.Default.Email,
                                onClick = {
                                    SocialActivity.open(context, "Messages")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.primaryContainer,
                                colors.background
                            )
                        )
                    )
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 12.dp,
                            top = 20.dp,
                            bottom = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Nature Quest",
                            style = MaterialTheme.typography.headlineLarge,
                            color = headingColor
                        )

                        Text(
                            text = "Explore. Capture. Share.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = headingColor
                        )
                    }

                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = headingColor
                        )
                    }

                    IconButton(onClick = onNotificationsClick) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge {
                                        Text(
                                            text = if (unreadCount > 99) {
                                                "99+"
                                            } else {
                                                unreadCount.toString()
                                            }
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = headingColor
                            )
                        }
                    }

                    HomeMenu(
                        onLikedPostsClick = onLikedPostsClick,
                        onProfileClick = onProfileClick,
                        onNotificationsClick = onNotificationsClick,
                        iconTint = headingColor
                    )
                }

                // Filter posts replaces the old appearance controls.
                OutlinedButton(
                    onClick = onFiltersClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text("Filter posts")
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    PhotoFeedScreen()
                }
            }
        }
    }
}

@Composable
private fun HomeActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = 4.dp,
            vertical = 4.dp
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}