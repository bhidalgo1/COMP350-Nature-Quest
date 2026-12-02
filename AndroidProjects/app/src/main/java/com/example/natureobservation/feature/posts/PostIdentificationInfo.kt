package com.example.natureobservation.feature.posts

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import com.example.naturequesthomescreen.nature.AnimalDetailsDialog
import com.example.naturequesthomescreen.nature.AnimalTaxon

@Composable
fun PostIdentificationInfo(post: ObservationPost) {
    val id = post.animalTaxonId ?: return
    var showDetails by remember(post.id) { mutableStateOf(false) }
    val animal = AnimalTaxon(id, post.animalScientificName, post.animalCommonName)
    TextButton(onClick = { showDetails = true }) { Text("Animal: ${animal.displayName}") }
    IdentificationConfidence.fromValue(post.identificationConfidence)?.let {
        Text("Identification confidence: ${it.label}", style = MaterialTheme.typography.bodySmall)
    }
    if (showDetails) AnimalDetailsDialog(animal, onDismiss = { showDetails = false })
}
