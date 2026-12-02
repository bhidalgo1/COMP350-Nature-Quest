package com.example.naturequesthomescreen

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.naturequesthomescreen.nature.AnimalTaxon
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on Android so org.json uses the real parser rather than the JVM Android stub. */
@RunWith(AndroidJUnit4::class)
class AnimalTaxonTest {
    @Test fun missingOptionalFieldsUseScientificNameAndEmptyDetails() {
        val animal = AnimalTaxon.fromJson(JSONObject("""{"id":41663,"name":"Procyon lotor"}"""))
        assertEquals("Procyon lotor", animal.displayName)
        assertEquals("", animal.photoUrl)
        assertTrue(animal.taxonomy.isEmpty())
        assertEquals("https://www.inaturalist.org/taxa/41663", animal.sourceUrl)
    }

    @Test fun explicitNullDoesNotBecomeTheTextNull() {
        val animal = AnimalTaxon.fromJson(JSONObject("""{
          "id":41663,"name":"Procyon lotor","preferred_common_name":null,
          "default_photo":null,"wikipedia_url":null,"conservation_status":null,"ancestors":null
        }"""))
        assertEquals("Procyon lotor", animal.displayName)
        assertEquals("", animal.wikipediaUrl)
        assertEquals("", animal.photoAttribution)
        assertEquals("", animal.conservationStatus)
    }

    @Test fun parsesClassificationStatusAndPhotoCreditWithSquareFallback() {
        val animal = AnimalTaxon.fromJson(JSONObject("""{
          "id":41663,"name":"Procyon lotor","preferred_common_name":"Raccoon",
          "rank":"species","observations_count":200,
          "default_photo":{"medium_url":null,"square_url":"https://example.org/square.jpg",
            "attribution":"Photo by Example, CC BY","url":"https://www.inaturalist.org/photos/1"},
          "conservation_status":{"status_name":"Least Concern","status":"LC"},
          "ancestors":[{"rank":"kingdom","name":"Animalia"},{"rank":"class","name":"Mammalia"}]
        }"""))
        assertEquals("Raccoon", animal.displayName)
        assertEquals("Least Concern", animal.conservationStatus)
        assertEquals("https://example.org/square.jpg", animal.photoUrl)
        assertEquals("Photo by Example, CC BY", animal.photoAttribution)
        assertEquals(listOf("kingdom: Animalia", "class: Mammalia"), animal.taxonomy)
    }
}
