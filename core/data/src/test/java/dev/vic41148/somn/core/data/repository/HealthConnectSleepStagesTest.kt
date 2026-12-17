package dev.vic41148.somn.core.data.repository

import com.google.common.truth.Truth.assertThat
import dev.vic41148.somn.core.domain.model.SleepEpoch
import dev.vic41148.somn.core.domain.model.SleepStage
import org.junit.Test

class HealthConnectSleepStagesTest {
    private fun epoch(start: Long) =
        SleepEpoch(sessionId = 1, timestampMillis = start, stage = SleepStage.LIGHT, movementMagnitude = 0f)

    @Test
    fun clipsFirstAndFinalStagesToTheRecordedSession() {
        val stages = toHealthConnectStages(40_000L, 95_000L, listOf(epoch(30_000L), epoch(60_000L), epoch(90_000L)))

        assertThat(stages.map { it.startTime.toEpochMilli() to it.endTime.toEpochMilli() })
            .containsExactly(40_000L to 60_000L, 60_000L to 90_000L, 90_000L to 95_000L)
            .inOrder()
    }

    @Test
    fun handlesOverlappingAndDuplicateEpochsWithoutExportingInvalidStages() {
        val stages = toHealthConnectStages(
            30_000L, 90_000L, listOf(epoch(90_000L), epoch(45_000L), epoch(30_000L), epoch(45_000L))
        )

        assertThat(stages.map { it.startTime.toEpochMilli() to it.endTime.toEpochMilli() })
            .containsExactly(30_000L to 45_000L, 45_000L to 75_000L)
            .inOrder()
    }
}
