package dev.vic41148.somn.feature.alarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale

/** Localizes alarm event names that live in the domain enum as English display names. */
@Composable
internal fun String.localized(): String {
    if (Locale.current.language == "fr") return localizedFrench()
    if (Locale.current.language != "ru") return this
    russian[this]?.let { return it }
    if (startsWith("Remove ")) return "Убрать " + removePrefix("Remove ")
    if (startsWith("Repeat on ")) return "Повторять: " + removePrefix("Repeat on ")
    Regex("""^(\d+) missed alarms this week$""").find(this)?.let {
        return "Пропущено будильников за неделю: ${it.groupValues[1]}"
    }
    return this
}

private val russian = mapOf(
    "Rang" to "Сработал",
    "Snoozed" to "Отложен",
    "Dismissed" to "Отключён",
    "Confirmed awake" to "Пробуждение подтверждено",
    "Missed" to "Пропущен",
    "1 missed alarm this week" to "1 пропущенный будильник за неделю",
    "No missed alarms this week" to "Пропущенных будильников нет"
)

private fun String.localizedFrench(): String {
    french[this]?.let { return it }
    if (startsWith("Remove ")) return "Retirer " + removePrefix("Remove ")
    if (startsWith("Repeat on ")) return "Répéter le " + removePrefix("Repeat on ")
    Regex("""^(\d+) missed alarms this week$""").matchEntire(this)?.let {
        return "${it.groupValues[1]} alarmes manquées cette semaine"
    }
    return this
}

private val french = mapOf(
    "Rang" to "A sonné",
    "Snoozed" to "Reportée",
    "Dismissed" to "Arrêtée",
    "Confirmed awake" to "Réveil confirmé",
    "Missed" to "Manquée",
    "1 missed alarm this week" to "1 alarme manquée cette semaine",
    "No missed alarms this week" to "Aucune alarme manquée cette semaine",
)
