package com.example.natureobservation.feature.posts

/** Stable stored values; the label can change without migrating old posts. */
enum class IdentificationConfidence(val value: String, val label: String) {
    NOT_CONFIDENT("not_confident", "Not Confident"),
    SOMEWHAT_CONFIDENT("somewhat_confident", "Somewhat Confident"),
    MOSTLY_CONFIDENT("mostly_confident", "Mostly Confident"),
    CERTAIN("certain", "Certain");

    companion object {
        fun fromValue(value: String?): IdentificationConfidence? = entries.firstOrNull { it.value == value }
    }
}
