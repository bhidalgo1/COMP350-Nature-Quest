package com.example.naturequesthomescreen

import com.example.natureobservation.feature.posts.PostIdentificationInfo

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.naturequesthomescreen.ui.components.AppBackButton
import com.example.naturequesthomescreen.nature.AnimalTaxon
import com.example.naturequesthomescreen.nature.AnimalDetailsDialog
import com.example.naturequesthomescreen.nature.AnimalResultCard
import com.example.naturequesthomescreen.nature.AnimalSearchStatus
import com.example.naturequesthomescreen.nature.rememberAnimalSearch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.natureobservation.feature.posts.ObservationPost
import com.example.natureobservation.feature.posts.ObservationRepository
import com.example.useraccount.PublicProfile
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

enum class SearchTab { ALL, ANIMALS, POSTS, USERS }

data class UserSearchResult(
    val userId: String,
    val username: String,
    val photoPath: String = ""
)

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onMapClick: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { ObservationRepository(context) }
    val db = remember { FirebaseFirestore.getInstance() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(SearchTab.ALL) }
    var animalRetry by remember { mutableStateOf(0) }
    var selectedAnimal by remember { mutableStateOf<AnimalTaxon?>(null) }
    val animalState = rememberAnimalSearch(searchQuery, selectedTab == SearchTab.ALL || selectedTab == SearchTab.ANIMALS, animalRetry)
    selectedAnimal?.let { AnimalDetailsDialog(it, onDismiss = { selectedAnimal = null }) }

    var allPosts by remember { mutableStateOf<List<ObservationPost>>(emptyList()) }
    var allUsers by remember { mutableStateOf<List<UserSearchResult>>(emptyList()) }
    var isLoadingPosts by remember { mutableStateOf(true) }
    var isLoadingUsers by remember { mutableStateOf(true) }

    // Fetch observation posts
    DisposableEffect(Unit) {
        val listener = repository.observeFeed(
            onUpdate = { posts ->
                allPosts = posts
                isLoadingPosts = false
            },
            onError = {
                isLoadingPosts = false
            }
        )
        onDispose {
            listener.remove()
        }
    }

    // Fetch public profile users
    DisposableEffect(db) {
        val listener = db.collection("publicProfiles").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                allUsers = snapshot.documents.mapNotNull { doc ->
                    val name = doc.getString("username")
                    if (!name.isNullOrBlank()) {
                        UserSearchResult(
                            userId = doc.id,
                            username = name,
                            photoPath = doc.getString("photoPath").orEmpty()
                        )
                    } else null
                }
            }
            isLoadingUsers = false
        }
        onDispose { listener.remove() }
    }

    // Filter results based on search query
    val queryTrimmed = searchQuery.trim().lowercase(Locale.getDefault())

    val filteredPosts = remember(allPosts, queryTrimmed) {
        if (queryTrimmed.isEmpty()) emptyList()
        else allPosts.filter { post ->
            post.title.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    post.description.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    post.organism.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    post.animalCommonName.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    post.animalScientificName.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    post.authorId.lowercase(Locale.getDefault()).contains(queryTrimmed)
        }
    }

    val filteredUsers = remember(allUsers, queryTrimmed) {
        if (queryTrimmed.isEmpty()) emptyList()
        else allUsers.filter { user ->
            user.username.lowercase(Locale.getDefault()).contains(queryTrimmed) ||
                    user.userId.lowercase(Locale.getDefault()).contains(queryTrimmed)
        }
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Top Bar with Back Button and Search Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppBackButton(onClick = onBack)

                Spacer(modifier = Modifier.width(4.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    placeholder = { Text("Search animals, posts, users…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Category Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == SearchTab.ALL,
                    onClick = { selectedTab = SearchTab.ALL },
                    label = { Text("All (${filteredPosts.size + filteredUsers.size + animalState.animals.size})") }
                )
                FilterChip(
                    selected = selectedTab == SearchTab.ANIMALS,
                    onClick = { selectedTab = SearchTab.ANIMALS },
                    label = { Text("Animals") }
                )
                FilterChip(
                    selected = selectedTab == SearchTab.POSTS,
                    onClick = { selectedTab = SearchTab.POSTS },
                    label = { Text("Posts (${filteredPosts.size})") }
                )
                FilterChip(
                    selected = selectedTab == SearchTab.USERS,
                    onClick = { selectedTab = SearchTab.USERS },
                    label = { Text("Users (${filteredUsers.size})") }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Results Content Area
            if (queryTrimmed.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Search animals by common or scientific name, observation posts, or nature explorers",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedTab == SearchTab.ALL || selectedTab == SearchTab.ANIMALS) {
                        item {
                            Text("Animals · iNaturalist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            AnimalSearchStatus(animalState, searchQuery, onRetry = { animalRetry++ })
                        }
                        items(animalState.animals, key = { "animal-${it.id}" }) { animal ->
                            AnimalResultCard(animal) { selectedAnimal = animal }
                        }
                        if (animalState.animals.size == 20) {
                            item { Text("Showing the first 20 matches. Refine your search for a specific animal.") }
                        }
                    }
                    if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.POSTS) && filteredPosts.isEmpty()) {
                        item { Text(if (isLoadingPosts) "Loading posts…" else "No matching posts.") }
                    }
                    if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.USERS) && filteredUsers.isEmpty()) {
                        item { Text(if (isLoadingUsers) "Loading users…" else "No matching users.") }
                    }

                    // Show Users section
                    if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.USERS) && filteredUsers.isNotEmpty()) {
                        item {
                            Text(
                                text = "Users",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(filteredUsers, key = { "user-${it.userId}" }) { user ->
                            UserResultCard(
                                user = user,
                                onClick = {
                                    SocialActivity.open(context, "profile", user.userId)
                                }
                            )
                        }
                    }

                    // Show Posts section
                    if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.POSTS) && filteredPosts.isNotEmpty()) {
                        item {
                            Text(
                                text = "Observation Posts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(filteredPosts, key = { "post-${it.id}" }) { post ->
                            PostResultCard(
                                post = post,
                                onClick = {
                                    val postIntent = Intent(context, PhotoUploadActivity::class.java).apply {
                                        putExtra(PhotoUploadActivity.EXTRA_FEED_POST_ID, post.id)
                                    }
                                    context.startActivity(postIntent)
                                },
                                onViewOnMap = {
                                    val lat = post.latitude
                                    val lng = post.longitude
                                    if (lat != null && lng != null) {
                                        val mapIntent = Intent(context, MapActivity::class.java).apply {
                                            MapActivity.putLocation(this, LatLng(lat, lng))
                                            putExtra("pin_title", post.title)
                                            putExtra("pin_description", post.description)
                                            putExtra("pin_id", post.id)
                                        }
                                        context.startActivity(mapIntent)
                                    } else {
                                        onMapClick()
                                    }
                                },
                                onAuthorClick = {
                                    SocialActivity.open(context, "profile", post.authorId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserResultCard(
    user: UserSearchResult,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.username,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap to view profile · User ID: ${user.userId.take(8)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PostResultCard(
    post: ObservationPost,
    onClick: () -> Unit,
    onViewOnMap: () -> Unit,
    onAuthorClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.title.ifBlank { "Observation Post" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (post.organism.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = post.organism,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            PostIdentificationInfo(post)

            if (post.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = post.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (post.latitude != null && post.longitude != null) {
                    TextButton(onClick = onViewOnMap) {
                        Text("📍 View on map")
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                TextButton(onClick = onAuthorClick) {
                    Text(
                        text = "Posted by ${post.authorId.take(8)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
