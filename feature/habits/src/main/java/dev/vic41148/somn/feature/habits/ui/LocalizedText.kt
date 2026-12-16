package dev.vic41148.somn.feature.habits.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale

/** Localizes domain labels the habits screens render directly. */
@Composable
internal fun String.localized(): String {
    if (Locale.current.language == "fr") return localizedFrench()
    if (Locale.current.language != "ru") return this
    return russian[this] ?: this
}

private val russian = mapOf(
    // Sleep debt
    "None" to "Нет дефицита",
    "Mild" to "Небольшой",
    "Moderate" to "Умеренный",
    "Severe" to "Выраженный",
    "Improving" to "Снижается",
    "Stable" to "Стабильно",
    "Worsening" to "Растёт",
    // Habit correlations
    "No link" to "Связи нет",
    "Mild link" to "Слабая связь",
    "Moderate link" to "Умеренная связь",
    "Strong link" to "Сильная связь",
    "Low confidence" to "Низкая достоверность",
    "Medium confidence" to "Средняя достоверность",
    "High confidence" to "Высокая достоверность"
)

private fun String.localizedFrench(): String = french[this] ?: this

private val french = mapOf(
    "None" to "Aucun",
    "Mild" to "Léger",
    "Moderate" to "Modéré",
    "Severe" to "Sévère",
    "Improving" to "En amélioration",
    "Stable" to "Stable",
    "Worsening" to "En baisse",
    "No link" to "Aucun lien",
    "Mild link" to "Lien faible",
    "Moderate link" to "Lien modéré",
    "Strong link" to "Lien fort",
    "Low confidence" to "Confiance faible",
    "Medium confidence" to "Confiance moyenne",
    "High confidence" to "Confiance élevée",
)
