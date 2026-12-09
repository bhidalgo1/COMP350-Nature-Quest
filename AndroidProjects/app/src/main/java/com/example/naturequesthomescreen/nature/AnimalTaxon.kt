package com.example.naturequesthomescreen.nature

import org.json.JSONObject

data class AnimalTaxon(
    val id: Long,
    val scientificName: String,
    val commonName: String = "",
    val rank: String = "",
    val iconicTaxonName: String = "",
    val photoUrl: String = "",
    val photoAttribution: String = "",
    val photoPageUrl: String = "",
    val wikipediaUrl: String = "",
    val observationsCount: Int = 0,
    val conservationStatus: String = "",
    val taxonomy: List<String> = emptyList()
) {
    val displayName: String get() = commonName.ifBlank { scientificName }
    val sourceUrl: String get() = "https://www.inaturalist.org/taxa/$id"

    companion object {
        fun fromJson(json: JSONObject): AnimalTaxon {
            val photo = json.optJSONObject("default_photo")
            val status = json.optJSONObject("conservation_status")
            val ancestors = json.optJSONArray("ancestors")
            return AnimalTaxon(
                id = json.getLong("id"),
                scientificName = json.getString("name"),
                commonName = json.text("preferred_common_name"),
                rank = json.text("rank"),
                iconicTaxonName = json.text("iconic_taxon_name"),
                photoUrl = photo?.text("medium_url").orEmpty().ifBlank { photo?.text("square_url").orEmpty() }.secureUrl(),
                photoAttribution = photo?.text("attribution").orEmpty(),
                photoPageUrl = photo?.text("url").orEmpty().secureUrl(),
                wikipediaUrl = json.text("wikipedia_url").secureUrl(),
                observationsCount = json.optInt("observations_count", 0),
                conservationStatus = status?.text("status_name").orEmpty().ifBlank { status?.text("status").orEmpty() },
                taxonomy = if (ancestors == null) emptyList() else (0 until ancestors.length()).mapNotNull { i ->
                    ancestors.optJSONObject(i)?.let { ancestor ->
                        val name = ancestor.text("name")
                        if (name.isBlank()) null else "${ancestor.text("rank")}: $name"
                    }
                }
            )
        }
    }
}

private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key, "")

private fun String.secureUrl(): String = when {
    startsWith("https://") -> this
    startsWith("http://") -> "https://" + removePrefix("http://")
    else -> ""
}
