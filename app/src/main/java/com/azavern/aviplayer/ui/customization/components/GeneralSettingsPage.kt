package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.GeneralSettings

@Composable
internal fun GeneralSettingsPage(
    settings: GeneralSettings?,
    failed: Boolean,
    onShowDetailHeadingChanged: (Boolean) -> Unit,
    onIgnorePhoneChanged: (Boolean) -> Unit,
    phonePermissionGranted: Boolean,
    phonePermissionDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRetry: () -> Unit
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (settings != null) {
            Row(Modifier.fillMaxWidth().toggleable(settings.showDetailHeading, role = Role.Switch,
                onValueChange = onShowDetailHeadingChanged).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.general_detail_heading), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.general_detail_heading_description), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.showDetailHeading, onCheckedChange = null)
            }
        }
        Text(stringResource(R.string.general_ignore_interruptions), style = MaterialTheme.typography.titleMedium)
        if (failed) {
            Text(stringResource(R.string.general_settings_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.general_settings_retry)) }
        }
        Text(stringResource(R.string.general_phone_permission_reason), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!phonePermissionGranted && (phonePermissionDenied || settings?.ignorePhoneInterruption == false)) {
            Text(stringResource(R.string.general_phone_permission_missing), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRequestPermission) { Text(stringResource(R.string.general_phone_permission_allow)) }
            TextButton(onClick = onOpenPermissionSettings) { Text(stringResource(R.string.general_phone_permission_settings)) }
        }
        if (settings == null) {
            if (!failed) CircularProgressIndicator()
        } else {
            Row(Modifier.fillMaxWidth().toggleable(settings.ignorePhoneInterruption, role = Role.Switch,
                onValueChange = onIgnorePhoneChanged).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.general_phone), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.general_phone_description),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.ignorePhoneInterruption, onCheckedChange = null)
            }
        }
    }
}
