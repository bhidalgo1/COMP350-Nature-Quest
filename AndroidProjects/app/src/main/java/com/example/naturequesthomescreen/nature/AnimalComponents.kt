package com.example.naturequesthomescreen.nature

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.natureobservation.feature.posts.IdentificationConfidence
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.io.ByteArrayOutputStream

data class AnimalSearchState(
    val animals: List<AnimalTaxon> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

@Composable
fun rememberAnimalSearch(query: String, enabled: Boolean = true, retry: Int = 0): AnimalSearchState {
    val clean = query.trim().take(100)
    var state by remember(clean, enabled, retry) { mutableStateOf(AnimalSearchState()) }
    LaunchedEffect(clean, enabled, retry) {
        if (!enabled || clean.length < 2) return@LaunchedEffect
        state = AnimalSearchState(loading = true)
        delay(550) // Wait for a pause in typing before sending a request.
        try {
            state = AnimalSearchState(animals = INaturalistRepository.searchAnimals(clean))
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            state = AnimalSearchState(error = "Couldn't load animals. Check your connection and try again.")
        }
    }
    return state
}

@Composable
fun AnimalResultCard(animal: AnimalTaxon, onClick: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(animal.displayName, style = MaterialTheme.typography.titleMedium)
            if (animal.commonName.isNotBlank()) Text(animal.scientificName, style = MaterialTheme.typography.bodyMedium)
            Text("${animal.rank.replace('_', ' ')} · View animal details", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun AnimalSearchStatus(state: AnimalSearchState, query: String, onRetry: () -> Unit) {
    when {
        query.trim().length < 2 -> Text("Type at least two letters to search animals.")
        state.loading -> {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Searching animals…")
        }
        state.error != null -> {
            Text(state.error, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text("Try again") }
        }
        state.animals.isEmpty() -> Text("No matching animals. Try another common or scientific name.")
    }
}

/** Optional identification; confidence is only requested when an animal is selected. */
@Composable
fun AnimalIdentificationPicker(
    animal: AnimalTaxon?,
    confidence: String,
    enabled: Boolean,
    onAnimalSelected: (AnimalTaxon?) -> Unit,
    onConfidenceChanged: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var details by remember { mutableStateOf<AnimalTaxon?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    val state = rememberAnimalSearch(query, enabled && animal == null, retry)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Animal identification (optional)", style = MaterialTheme.typography.titleMedium)
        if (animal == null) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(100) },
                label = { Text("Search animals on iNaturalist") },
                supportingText = { Text("Search by common or scientific name") },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            )
            if (query.isNotBlank()) {
                AnimalSearchStatus(state, query, onRetry = { retry++ })
                // A bounded list keeps the post form manageable; refine the query for more matches.
                state.animals.take(8).forEach { result ->
                    AnimalResultCard(result) { if (enabled) details = result }
                }
                if (state.animals.size > 8) Text("Showing 8 matches. Type a more specific name to narrow the results.")
            }
        } else {
            AnimalResultCard(animal) { details = animal }
            TextButton(onClick = { onAnimalSelected(null); query = "" }, enabled = enabled) { Text("Change or remove animal") }
            Text("How confident are you?", style = MaterialTheme.typography.titleSmall)
            IdentificationConfidence.entries.forEach { level ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { onConfidenceChanged(level.value) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    RadioButton(selected = confidence == level.value, onClick = { onConfidenceChanged(level.value) }, enabled = enabled)
                    Text(level.label)
                }
            }
        }
    }
    details?.let { taxon ->
        AnimalDetailsDialog(
            animal = taxon,
            onDismiss = { details = null },
            onSelect = if (enabled) { { selected -> onAnimalSelected(selected); details = null; query = "" } } else null
        )
    }
}

@Composable
fun AnimalDetailsDialog(animal: AnimalTaxon, onDismiss: () -> Unit, onSelect: ((AnimalTaxon) -> Unit)? = null) {
    var taxon by remember(animal.id) { mutableStateOf(animal) }
    var loading by remember(animal.id) { mutableStateOf(true) }
    var detailError by remember(animal.id) { mutableStateOf(false) }
    var descriptionError by remember(animal.id) { mutableStateOf(false) }
    var description by remember(animal.id) { mutableStateOf("") }
    var retry by remember(animal.id) { mutableIntStateOf(0) }
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(animal.id, retry) {
        loading = true
        detailError = false
        descriptionError = false
        try { taxon = INaturalistRepository.getAnimal(animal.id) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { detailError = true }
        try { description = INaturalistRepository.getDescription(taxon) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { descriptionError = true }
        loading = false
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(taxon.displayName) },
        text = {
            Column(
                Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(taxon.scientificName, fontWeight = FontWeight.SemiBold)
                AnimalDetailPhoto(taxon)
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Rank: ${taxon.rank.replace('_', ' ')}")
                Text("iNaturalist observations: ${NumberFormat.getIntegerInstance().format(taxon.observationsCount)}")
                if (taxon.conservationStatus.isNotBlank()) Text("Conservation status: ${taxon.conservationStatus}")
                if (taxon.taxonomy.isNotEmpty()) {
                    Text("Classification", fontWeight = FontWeight.Bold)
                    Text(taxon.taxonomy.joinToString("\n"))
                }
                Text("About", fontWeight = FontWeight.Bold)
                when {
                    description.isNotBlank() -> {
                        Text(description)
                        Text("Description from Wikipedia · CC BY-SA", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { uriHandler.openUri("https://creativecommons.org/licenses/by-sa/4.0/") }) { Text("Text license") }
                    }
                    !loading && descriptionError -> Text("The description couldn't be loaded. You can try again or open the source below.")
                    !loading -> Text("No description is available for this animal.")
                }
                if (!loading && (detailError || descriptionError)) {
                    if (detailError) Text("Some animal details couldn't be loaded.")
                    TextButton(onClick = { retry++ }) { Text("Try again") }
                }
                TextButton(onClick = { uriHandler.openUri(taxon.sourceUrl) }) { Text("View on iNaturalist") }
                if (taxon.wikipediaUrl.startsWith("https://en.wikipedia.org/wiki/")) {
                    TextButton(onClick = { uriHandler.openUri(taxon.wikipediaUrl) }) { Text("Read more on Wikipedia") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (onSelect == null) onDismiss() else onSelect(taxon) }) {
                Text(if (onSelect == null) "Done" else "Select this animal")
            }
        },
        dismissButton = { if (onSelect != null) TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AnimalDetailPhoto(taxon: AnimalTaxon) {
    val bitmap by produceState<Bitmap?>(null, taxon.photoUrl) {
        value = null
        if (taxon.photoUrl.startsWith("https://")) {
            value = try {
                withContext(Dispatchers.IO) {
                    val connection = URL(taxon.photoUrl).openConnection() as HttpURLConnection
                    try {
                        connection.connectTimeout = 10000
                        connection.readTimeout = 10000
                        connection.setRequestProperty("User-Agent", "NatureQuest/1.0 (Android; educational animal lookup)")
                        connection.inputStream.use { stream ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = stream.read(buffer)
                                if (count < 0) break
                                if (output.size() + count > 4 * 1024 * 1024) return@withContext null
                                output.write(buffer, 0, count)
                            }
                            val bytes = output.toByteArray()
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                    } finally { connection.disconnect() }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
        }
    }
    val uriHandler = LocalUriHandler.current
    bitmap?.let {
        Image(it.asImageBitmap(), taxon.displayName, Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Fit)
        if (taxon.photoAttribution.isNotBlank()) Text(taxon.photoAttribution, style = MaterialTheme.typography.labelSmall)
        if (taxon.photoPageUrl.startsWith("https://")) {
            TextButton(onClick = { uriHandler.openUri(taxon.photoPageUrl) }) { Text("Photo source and license") }
        }
    }
}
