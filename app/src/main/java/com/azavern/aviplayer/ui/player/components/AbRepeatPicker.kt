package com.azavern.aviplayer.ui.player.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.player.core.AbRepeatRange
import com.azavern.aviplayer.utils.TimeUtils

@Composable
internal fun AbRepeatPicker(
    range: AbRepeatRange, invalidEnd: Boolean, focus: FocusRequester,
    onStart: () -> Unit, onEnd: () -> Unit, onToggle: () -> Unit, onClear: () -> Unit
) {
    Column(Modifier.padding(20.dp)) {
        Text(stringResource(R.string.player_ab_repeat), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.player_ab_points,
            range.startMs?.let(TimeUtils::msToTimestamp) ?: "—",
            range.endMs?.let(TimeUtils::msToTimestamp) ?: "—"))
        Text(stringResource(if (range.enabled) R.string.player_ab_active else R.string.player_ab_inactive))
        if (invalidEnd) Text(stringResource(R.string.player_ab_invalid), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onStart, modifier = Modifier.focusRequester(focus)) { Text(stringResource(R.string.player_ab_set_a)) }
        TextButton(onClick = onEnd, enabled = range.startMs != null) { Text(stringResource(R.string.player_ab_set_b)) }
        TextButton(onClick = onToggle, enabled = range.startMs != null && range.endMs != null) {
            Text(stringResource(if (range.enabled) R.string.player_ab_disable else R.string.player_ab_enable))
        }
        TextButton(onClick = onClear, enabled = range.startMs != null) { Text(stringResource(R.string.player_ab_clear)) }
    }
}
