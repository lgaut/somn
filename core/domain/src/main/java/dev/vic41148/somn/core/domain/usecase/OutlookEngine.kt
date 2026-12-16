package dev.vic41148.somn.core.domain.usecase

import dev.vic41148.somn.core.domain.model.DebtTrend
import dev.vic41148.somn.core.domain.model.SleepDebt
import java.util.Locale

/**
 * Daily Outlook sentence engine, WHOOP-Daily-Outlook voice, zero LLM. One short
 * template-built paragraph, different morning vs evening, from numbers already in the
 * DB. Pure function so the copy variants stay unit-tested.
 *
 * Copy guardrails (orthosomnia row): trend framing over nightly judgment, never a
 * verdict on the person, "perfection is not the goal" tone. Never blank, every
 * null combination falls back to a generic line rather than crashing or emptying
 * the widget.
 */
fun buildOutlook(
    readiness: ReadinessResult?,
    debt: SleepDebt?,
    /** Strongest settled correlation insight, or null when the engine has none yet. */
    correlationInsight: String?,
    /** Extra sleep minutes/night from the debt recovery plan, when one exists. */
    recoveryMinutesHint: Int? = null,
    isMorning: Boolean = true,
    /** Rest Mode: the math stays honest, the voice switches to recovery framing. */
    restMode: Boolean = false,
    /** R5 luteal coaching sentence, appended when the cycle is in its luteal window. */
    cycleCoaching: String? = null,
    /** R6: prior-day movement, adds an activity sentence in the morning when present. */
    activity: ActivityDeviation? = null,
    locale: Locale = Locale.ENGLISH
): String {
    val language = locale.language
    val russian = language == "ru"
    if (readiness == null) {
        return if (isMorning) {
            analysisText(
                language,
                "Track tonight and tomorrow starts with a plan.",
                "Отследите сон сегодня ночью, и завтра появится план.",
                "Suivez votre sommeil cette nuit pour obtenir un bilan demain."
            )
        } else analysisText(
            language,
            "Wind down early tonight for a better morning.",
            "Начните готовиться ко сну пораньше, чтобы утро было лучше.",
            "Préparez-vous à dormir un peu plus tôt ce soir pour faciliter le réveil de demain."
        )
    }
    if (restMode && isMorning) {
        return analysisText(
            language,
            "Rest Mode is on. Only rest counts today. Nights logged now will not move the streak or baselines.",
            "Включён режим отдыха. Сегодня важен только отдых. Ночи, записанные сейчас, не изменят серию и базовые показатели.",
            "Le mode repos est activé. Les nuits enregistrées pendant cette période sont exclues des séries et des valeurs de référence."
        )
    }
    val debtWord = when {
        debt == null -> null
        debt.totalDebtMinutes < 30 -> analysisText(language, "no sleep debt", "нет дефицита сна", "aucune dette de sommeil")
        language == "fr" -> {
            val trend = when (debt.trend) {
                DebtTrend.IMPROVING -> "en baisse"
                DebtTrend.STABLE -> "stable"
                DebtTrend.WORSENING -> "en hausse"
            }
            "dette de sommeil de ${formatFrenchDuration(debt.totalDebtMinutes)} ($trend)"
        }
        russian -> {
            val hours = debt.totalDebtMinutes / 60
            val minutes = debt.totalDebtMinutes % 60
            val duration = if (hours > 0) "$hours ч $minutes мин" else "$minutes мин"
            val trend = when (debt.trend) {
                DebtTrend.IMPROVING -> "снижается"
                DebtTrend.STABLE -> "стабилен"
                DebtTrend.WORSENING -> "растёт"
            }
            "дефицит сна $duration ($trend)"
        }
        else -> "${formatDurationShort(debt.totalDebtMinutes)} of sleep debt (${debt.trend.displayName.lowercase()})"
    }
    return if (isMorning) {
        val lead = when (readiness.zone) {
            ReadinessZone.READY -> analysisText(language, "You are primed today", "Сегодня вы готовы", "Vous êtes en forme")
            ReadinessZone.STEADY -> analysisText(language, "A steady day ahead", "Впереди стабильный день", "Une journée stable s’annonce")
            ReadinessZone.REST -> analysisText(language, "Recovery day", "День восстановления", "Journée de récupération")
        }
        val advice = when (readiness.zone) {
            ReadinessZone.READY -> analysisText(
                language,
                "a good day to push.",
                "можно взять хороший темп.",
                "vous pouvez augmenter l’intensité."
            )
            ReadinessZone.STEADY -> analysisText(
                language,
                "normal load is fine.",
                "обычная нагрузка подойдёт.",
                "gardez votre rythme habituel."
            )
            ReadinessZone.REST -> analysisText(language, "keep it light.", "снизьте нагрузку.", "privilégiez une activité légère.")
        }
        val first = buildString {
            append(lead)
            if (debtWord != null) append(if (russian || language == "fr") " · $debtWord" else " with $debtWord")
            append(": $advice")
        }
        val second = if (correlationInsight != null) "$first $correlationInsight" else first
        val activitySentence = activitySentence(activity, language)
        val third = if (activitySentence != null) "$second $activitySentence" else second
        return if (cycleCoaching != null) "$third $cycleCoaching" else third
    } else {
        val parts = mutableListOf<String>()
        when (readiness.zone) {
            ReadinessZone.REST -> parts.add(analysisText(
                language,
                "Today took its toll. Protect tonight.",
                "День потребовал много сил. Берегите сегодняшний сон.",
                "Si la journée a été fatigante, prenez le temps de vous détendre avant de dormir."
            ))
            else -> parts.add(analysisText(
                language,
                "Close out the day well.",
                "Завершите день спокойно.",
                "Terminez la journée en douceur."
            ))
        }
        if (recoveryMinutesHint != null && recoveryMinutesHint > 0) {
            parts.add(analysisText(
                language,
                "About $recoveryMinutesHint extra minutes would keep the debt plan on track.",
                "Дополнительные $recoveryMinutesHint минут сна помогут придерживаться плана восстановления.",
                "Dormir environ $recoveryMinutesHint min de plus cette nuit vous aidera à suivre votre plan de récupération."
            ))
        } else {
            parts.add(analysisText(
                language,
                "A consistent bedtime matters more than a perfect one.",
                "Постоянное время отхода ко сну важнее идеального.",
                "Essayez de garder une heure de coucher régulière."
            ))
        }
        parts.joinToString(" ")
    }
}

/**
 * R6 morning-only activity copy. Movement framing, never a verdict on the person,
 * a quiet yesterday gets a nudge ("a short walk"), a busy one gets a "backs readiness".
 */
private fun activitySentence(activity: ActivityDeviation?, language: String): String? {
    if (activity == null || activity.priorDaySteps == null) return null
    return when {
        activity.priorDaySteps >= 10_000 -> analysisText(
            language,
            "Yesterday's movement backs readiness. Keep the pace.",
            "Вчерашняя активность поддерживает готовность. Продолжайте в том же темпе.",
            "Vous avez beaucoup bougé hier. Vous pouvez garder ce rythme."
        )
        activity.priorDaySteps >= 5_000 -> analysisText(
            language,
            "Yesterday's movement feeds today's outlook.",
            "Вчерашняя активность помогла вам восстановиться.",
            "Votre activité d’hier contribue à votre forme aujourd’hui."
        )
        else -> analysisText(
            language,
            "Yesterday was quiet. A short walk pays back tonight.",
            "Вчера было мало движения. Небольшая прогулка поможет сегодня.",
            "Vous avez peu bougé hier. Une courte promenade aujourd’hui peut vous faire du bien."
        )
    }
}
