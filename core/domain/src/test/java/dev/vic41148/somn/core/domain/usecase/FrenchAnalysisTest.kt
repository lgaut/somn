package dev.vic41148.somn.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import dev.vic41148.somn.core.domain.model.DebtLevel
import dev.vic41148.somn.core.domain.model.DebtTrend
import dev.vic41148.somn.core.domain.model.SleepDebt
import dev.vic41148.somn.core.domain.model.SleepSession
import org.junit.Test
import java.util.Locale

class FrenchAnalysisTest {
    @Test
    fun sleepScoreExplanationUsesTheSelectedLocale() {
        val session = SleepSession(
            startTimeMillis = 0L,
            sleepDurationMinutes = 480,
            sleepEfficiency = 95f,
            deepSleepPercent = 20f,
            wakeEvents = 0,
            isCompleted = true
        )
        val score = CalculateSleepScoreUseCase()(session, averageBedtimeVarianceMinutes = 10f)

        assertThat(score.explanationFor(Locale.FRANCE)).startsWith("Très bonne nuit")
        assertThat(score.explanationFor(Locale.ENGLISH)).startsWith("Great night")
        assertThat(score.explanationFor(Locale.forLanguageTag("ru"))).startsWith("Отличная ночь")
        assertThat(score.totalScore).isEqualTo(99)
    }

    @Test
    fun dailyOutlookUsesLocalizedDebtAndRecoveryDurations() {
        val readiness = ReadinessResult(
            score = 80, zone = ReadinessZone.READY, contributors = emptyList(),
            nightsUsed = 7, isCalibrated = true
        )
        val debt = SleepDebt(
            totalDebtMinutes = 90, trend = DebtTrend.IMPROVING,
            level = DebtLevel.MILD, dailyBreakdown = emptyList()
        )

        val morning = buildOutlook(readiness, debt, null, locale = Locale.FRANCE)
        val evening = buildOutlook(
            readiness, debt, null, recoveryMinutesHint = 30,
            isMorning = false, locale = Locale.FRANCE
        )
        assertThat(morning).contains("dette de sommeil de 1 h 30 min (en baisse)")
        assertThat(evening).contains("Dormir environ 30 min de plus")
        assertThat(buildOutlook(readiness, debt, null)).contains("of sleep debt")
    }

    @Test
    fun habitShiftAndTagComparisonUseFrenchWithTheSameCounts() {
        val flag = requireNotNull(frequencyShift("Alcohol", 8, 3, frenchLabel = "alcool"))
        val nights = List(5) { TaggedNight(true, 78) } + List(5) { TaggedNight(false, 85) }
        val impact = requireNotNull(tagImpact("Lecture", nights))

        assertThat(flag.titleFor(Locale.FRANCE)).contains("alcool")
        assertThat(flag.detailFor(Locale.FRANCE)).contains("8 fois")
        assertThat(impact.insightFor(Locale.FRANCE)).contains("plus faible de 7 points")
        assertThat(impact.insightFor(Locale.ENGLISH)).contains("7 pts lower")
    }
}
