package com.example.naturequesthomescreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.natureobservation.feature.posts.PhotoFeedScreen
import com.example.naturequesthomescreen.ui.theme.hasCustomAppearanceBackground
import com.example.notification.NotificationRepository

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
    val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }
    val notificationRepository = remember(context) { NotificationRepository() }
    var unreadCount by remember { mutableStateOf(0)}

    DisposableEffect(currentUserId) {
        if (currentUserId == null) return@DisposableEffect onDispose { }
        val listener = notificationRepository.listenForNotifications(currentUserId) { list ->
            unreadCount = list.count { !it.wasSeen }
        }
        onDispose { listener.remove() }
    }

    // These font changes apply to the home screen and its feed.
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

        val hasCustomBackground =
            hasCustomAppearanceBackground()

        // Use readable heading text on a custom background.
        val headingColor = if (hasCustomBackground) {
            colors.onBackground
        } else {
            colors.onPrimaryContainer
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentColor = colors.onBackground,

            // These actions stay visible while the feed scrolls.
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
                        TextButton(
                            onClick = onCameraClick,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "Camera",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = onMapClick,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "Map",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = onUploadClick,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "New Post",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = { SocialActivity.open(context, "Messages") },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("Messages", fontWeight = FontWeight.SemiBold)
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
                            colors = if (hasCustomBackground) {
                                // Keep the exact background color selected.
                                listOf(
                                    colors.background,
                                    colors.background
                                )
                            } else {
                                // Use the original gradient by default.
                                listOf(
                                    colors.primaryContainer,
                                    colors.background
                                )
                            }
                        )
                    )
                    .padding(innerPadding)
            ) {
                // App heading and existing liked-posts menu.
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
                                    Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString())}
                                }
                            }
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = headingColor
                            )
                        }
                    }

                    HomeMenu(
                        onLikedPostsClick = onLikedPostsClick,
                        onProfileClick = onProfileClick,
                        onFiltersClick = onFiltersClick,
                        onNotificationsClick = onNotificationsClick
                    )
                }

                // Light/dark switch and background color picker.
                AppearanceControls()

                // Give the feed the remaining screen height.
                // Its own LazyColumn handles scrolling.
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