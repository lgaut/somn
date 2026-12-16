package dev.vic41148.somn.core.domain.usecase

internal fun analysisText(language: String, english: String, russian: String, french: String): String =
    when (language) {
        "fr" -> french
        "ru" -> russian
        else -> english
    }

internal fun formatFrenchDuration(minutes: Int): String {
    val hours = minutes / 60
    val remainder = minutes % 60
    return when {
        hours == 0 -> "$remainder min"
        remainder == 0 -> "$hours h"
        else -> "$hours h $remainder min"
    }
}
