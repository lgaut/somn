package dev.vic41148.somn.core.domain.usecase

import dev.vic41148.somn.core.domain.model.SleepSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * R3 Reports: fixed reporting windows over the local session history.
 * YEAR doubles as the 12-month anniversary report, same engine, all-time data.
 */
enum class ReportWindow(val days: Int, val title: String) {
    WEEK(7, "Weekly Report"),
    MONTH(30, "Monthly Report"),
    YEAR(365, "Year in Review")
}

data class PeriodReport(
    val window: ReportWindow,
    /** Completed main-sleep nights inside the window, after the Rest Mode cut. */
    val nightsTracked: Int,
    /** "1 Sep – 5 Sep 2026" style label for headers and the PDF. */
    val windowLabel: String,
    /** "5/30 nights" calibration, every baseline-derived number shows its sample. */
    val calibration: String,
    /** Null when the window holds no usable nights, callers render the empty state. */
    val summary: ReportSummary?,
    /** Oldest→newest scores inside the window (cap applied by caller need), for PDF bars. */
    val scoreTrend: List<Int>
)

/**
 * Pure builder: filters to completed sessions inside [window] ending at [nowMillis],
 * then reuses [summarizeSessions] so report math can never drift from History math.
 */
fun buildPeriodReport(
    sessions: List<SleepSession>,
    window: ReportWindow,
    excludeSinceMillis: Long? = null,
    nowMillis: Long = System.currentTimeMillis(),
    // Defaults stay English so the pure-domain tests and PDF copy are deterministic;
    // the UI passes the active app locale explicitly.
    locale: Locale = Locale.US
): PeriodReport {
    val cutoff = nowMillis - window.days * 24 * 60 * 60 * 1000L
    val inWindow = sessions.filter { it.isCompleted && it.startTimeMillis >= cutoff }
    val summary = summarizeSessions(inWindow, excludeSinceMillis)
    val nights = summary?.nights ?: 0
    return PeriodReport(
        window = window,
        nightsTracked = nights,
        windowLabel = formatPeriodLabel(cutoff, nowMillis, locale),
        calibration = when (locale.language) {
            "fr" -> "$nights/${window.days} nuits"
            "ru" -> "$nights/${window.days} ночей"
            else -> "$nights/${window.days} nights"
        },
        summary = summary,
        scoreTrend = inWindow
            .filter { excludeSinceMillis == null || it.startTimeMillis < excludeSinceMillis }
            .sortedBy { it.startTimeMillis }
            .map { it.sleepScore }
    )
}

fun formatPeriodLabel(
    startMillis: Long,
    endMillis: Long,
    locale: Locale = Locale.US
): String {
    // Formatters take the app locale explicitly: the JVM default locale is not
    // guaranteed to follow the in-app language picker.
    val dayMonth = DateTimeFormatter.ofPattern("d MMM", locale)
    val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    val zone = ZoneId.systemDefault()
    val start: LocalDate = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
    val end: LocalDate = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()
    return "${start.format(dayMonth)} – ${end.format(dayMonthYear)}"
}

/** Pure PDF content model, the framework renderer draws this, so the words stay unit-tested. */
data class ReportPdfSection(
    val heading: String,
    val rows: List<Pair<String, String>>
)

data class ReportPdfModel(
    val title: String,
    val subtitle: String,
    val sections: List<ReportPdfSection>
)

/** Wellness framing only: the strongest claim the PDF ever makes is "mention to a doctor". */
const val REPORT_PDF_DISCLAIMER =
    "Wellness information only, not medical advice. " +
        "If anything here concerns you, it is worth mentioning to a doctor."

fun toReportPdfModel(
    report: PeriodReport,
    tagNames: List<String>,
    /** Spec §6.6: off drops every score-derived row, raw sleep numbers stay. */
    includeScores: Boolean = true,
    locale: Locale = Locale.US
): ReportPdfModel {
    val ru = locale.language == "ru"
    val fr = locale.language == "fr"
    fun t(en: String, ruText: String, frText: String) = when {
        fr -> frText
        ru -> ruText
        else -> en
    }
    fun reportDuration(minutes: Int) =
        if (fr) "${minutes / 60} h ${minutes % 60} min" else formatDurationShort(minutes)
    val s = report.summary
    val statsRows = if (s == null) {
        listOf(t("Nights tracked", "Ночей с отслеживанием", "Nuits suivies") to "0")
    } else {
        buildList {
            add(t("Nights tracked", "Ночей с отслеживанием", "Nuits suivies") to "${s.nights}")
            if (includeScores) add(t("Average score", "Средняя оценка", "Score moyen") to "${s.avgScore}")
            add(t("Average sleep", "Средняя длительность сна", "Durée moyenne du sommeil") to reportDuration(s.avgDurationMinutes))
            add(t("Average efficiency", "Средняя эффективность", "Efficacité moyenne") to "${s.avgEfficiencyPercent}%")
            add(t("Total sleep", "Всего сна", "Durée totale de sommeil") to reportDuration(s.totalSleepMinutes))
            if (includeScores) {
                add(t("Best night", "Лучшая ночь", "Meilleure nuit") to "${s.bestScore}")
                add(
                    t("Trend", "Тенденция", "Tendance") to when {
                        s.scoreDelta > 0 -> t("Improving (+${s.scoreDelta})", "Растёт (+${s.scoreDelta})", "En hausse (+${s.scoreDelta})")
                        s.scoreDelta < 0 -> t("Declining (${s.scoreDelta})", "Снижается (${s.scoreDelta})", "En baisse (${s.scoreDelta})")
                        else -> t("Steady", "Стабильно", "Stable")
                    }
                )
                add(
                    t("Streak", "Серия", "Nuits consécutives") to if (ru) {
                        russianNights(s.streakNights)
                    } else if (fr) {
                        "${s.streakNights} nuit" + if (s.streakNights < 2) "" else "s"
                    } else {
                        "${s.streakNights} night" + if (s.streakNights == 1) "" else "s"
                    }
                )
            }
        }
    }
    val title = if (fr) {
        "Somn · " + when (report.window) {
            ReportWindow.WEEK -> "rapport hebdomadaire"
            ReportWindow.MONTH -> "rapport mensuel"
            ReportWindow.YEAR -> "bilan annuel"
        }
    } else if (ru) {
        "Somn · " + when (report.window) {
            ReportWindow.WEEK -> "недельный отчёт"
            ReportWindow.MONTH -> "месячный отчёт"
            ReportWindow.YEAR -> "итоги года"
        }
    } else {
        "Somn ${report.window.title}"
    }
    return ReportPdfModel(
        title = title,
        subtitle = "${report.windowLabel} · ${report.calibration}",
        sections = listOf(
            ReportPdfSection(t("Sleep summary", "Сводка сна", "Bilan du sommeil"), statsRows),
            ReportPdfSection(
                t("Tags", "Метки", "Étiquettes"),
                if (tagNames.isEmpty()) {
                    listOf(t("Logged tags", "Записанные метки", "Étiquettes enregistrées") to t("None this period", "Нет за этот период", "Aucune sur cette période"))
                } else {
                    listOf(t("Logged tags", "Записанные метки", "Étiquettes enregistrées") to tagNames.sorted().joinToString(", "))
                }
            ),
            ReportPdfSection(
                t("About this report", "Об этом отчёте", "À propos de ce rapport"),
                listOf(t("Note", "Примечание", "Remarque") to t(REPORT_PDF_DISCLAIMER, REPORT_PDF_DISCLAIMER_RU, REPORT_PDF_DISCLAIMER_FR))
            )
        )
    )
}

private fun russianNights(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "$n ночь"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "$n ночи"
    else -> "$n ночей"
}

const val REPORT_PDF_DISCLAIMER_RU =
    "Информация о самочувствии, а не медицинская рекомендация. " +
        "Если что-то здесь вас беспокоит, об этом стоит рассказать врачу."

private const val REPORT_PDF_DISCLAIMER_FR =
    "Ce bilan présente des informations sur votre bien-être. " +
        "Si un résultat vous préoccupe, vous pouvez en parler à votre médecin."
