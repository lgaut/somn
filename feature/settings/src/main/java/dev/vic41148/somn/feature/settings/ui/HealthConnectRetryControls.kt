package dev.vic41148.somn.feature.settings.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vic41148.somn.feature.settings.R
import dev.vic41148.somn.feature.settings.SettingsViewModel

@Composable
internal fun HealthConnectRetryControls(
    pendingCount: Int,
    isRunning: Boolean,
    result: SettingsViewModel.HealthConnectRetryResult?,
    onRetry: () -> Unit
) {
    if (pendingCount > 0 || isRunning) {
        Spacer(modifier = Modifier.height(8.dp))
        if (pendingCount > 0 && result == null && !isRunning) {
            MaterialText(
                text = pluralStringResource(R.plurals.health_connect_pending_sessions, pendingCount, pendingCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = onRetry, enabled = !isRunning) {
            MaterialText(stringResource(
                if (isRunning) R.string.health_connect_retry_running else R.string.health_connect_retry
            ))
        }
    }
    if (result != null) {
        Spacer(modifier = Modifier.height(8.dp))
        MaterialText(
            text = stringResource(
                R.string.health_connect_retry_result, result.exported, result.overlapping, result.failed
            ),
            style = MaterialTheme.typography.bodySmall
        )
        if (result.unavailable) {
            MaterialText(
                text = stringResource(R.string.health_connect_retry_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
