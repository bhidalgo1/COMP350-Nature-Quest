package com.example.naturequesthomescreen

import com.example.natureobservation.feature.posts.PostIdentificationInfo

import com.example.naturequesthomescreen.ui.components.AppBackButton

import com.example.naturequesthomescreen.ui.components.AuthorHeader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.natureobservation.feature.posts.ObservationPost
import com.example.natureobservation.feature.posts.ObservationRepository
import com.example.natureobservation.feature.posts.PostInteractions
import com.example.natureobservation.feature.posts.rememberRemotePhotoBitmap
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable
fun LikedPostsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val repository = remember(context) {
        ObservationRepository(context)
    }

    var posts by remember {
        mutableStateOf<List<ObservationPost>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }

    var visible by remember { mutableStateOf<List<ObservationPost>?>(null) }
    val scope = rememberCoroutineScope()
    DisposableEffect(repository, reloadKey) {
        visible = null
        posts = emptyList()
        loading = true
        error = null
        var registration: com.google.firebase.firestore.ListenerRegistration? = null
        val job = scope.launch {
            try {
                repository.ensureSignedIn()
                registration = repository.observeFeed(onUpdate = { current ->
                    val ids = current.mapTo(mutableSetOf()) { it.id }
                    posts = posts.filter { it.id in ids }
                    visible = current
                }, onError = { error = it.localizedMessage; loading = false }, allPosts = true)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.localizedMessage; loading = false }
        }
        onDispose { job.cancel(); registration?.remove() }
    }
    LaunchedEffect(visible, reloadKey) {
        val candidates = visible ?: return@LaunchedEffect
        try {
            val uid = repository.ensureSignedIn()
            posts = candidates.filter { repository.isLiked(it.id, uid) }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.localizedMessage }
        finally { loading = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AppBackButton(onClick = onBack)

            TextButton(
                enabled = !loading,
                onClick = { reloadKey++ }
            ) {
                Text("Refresh")
            }
        }

        Text(
            text = "Liked posts",
            style = MaterialTheme.typography.headlineMedium
        )

        when {
            loading -> {
                CircularProgressIndicator()
            }

            error != null -> {
                Text(
                    text = "Couldn't load liked posts: $error",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = { reloadKey++ }) {
                    Text("Try again")
                }
            }

            posts.isEmpty() -> {
                Text("You haven't liked any posts yet.")
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = posts,
                        key = { it.id }
                    ) { post ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (post.storagePath.isNotBlank()) {
                                    val photo by rememberRemotePhotoBitmap(
                                        repository,
                                        post.storagePath
                                    )

                                    val bitmap = photo
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = "Photo for ${post.title}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp)
                                        )
                                    } else {
                                        Text("Loading photo...")
                                    }
                                }

                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                PostIdentificationInfo(post)

                                if (post.description.isNotBlank()) {
                                    Text(post.description)
                                }

                                AuthorHeader(authorId = post.authorId)

                                PostInteractions(
                                    observation = post,
                                    onDeleted = {
                                        posts = posts.filterNot { it.id == post.id }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}