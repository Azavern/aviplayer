package com.azavern.aviplayer.ui.customization.components

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.ThemeMode
import com.azavern.aviplayer.data.model.ThemePalette
import com.azavern.aviplayer.ui.components.SolidColorPickerDialog
import com.azavern.aviplayer.ui.components.solidArgb
import com.azavern.aviplayer.ui.components.solidColorHex
import com.azavern.aviplayer.ui.theme.themePaletteHasLowContrast
import com.azavern.aviplayer.ui.theme.withTabularNumbers

private val AccentPresets = listOf(
    0xFF6655F5, 0xFF7FB4F5, 0xFF009688, 0xFF4CAF50, 0xFFFFB74D, 0xFFE91E63
)

private enum class PaletteRole(@StringRes val label: Int) {
    ACCENT(R.string.theme_preview_accent),
    BACKGROUND(R.string.theme_preview_background),
    SURFACE(R.string.theme_preview_surface);

    fun read(palette: ThemePalette): Long = when (this) {
        ACCENT -> palette.accent
        BACKGROUND -> palette.background
        SURFACE -> palette.surface
    }

    fun update(palette: ThemePalette, color: Long): ThemePalette = when (this) {
        ACCENT -> palette.copy(accent = color)
        BACKGROUND -> palette.copy(background = color)
        SURFACE -> palette.copy(surface = color)
    }
}

@Composable
fun ThemeEditor(
    themeConfig: ThemeConfig,
    onThemeConfigChanged: ((ThemeConfig) -> ThemeConfig) -> Unit,
    saveFailed: Boolean,
    onRetrySave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val displayed = ThemePalette(
        accent = solidArgb(colors.primary),
        background = solidArgb(colors.background),
        surface = solidArgb(colors.surface)
    )
    val custom = themeConfig.activePalette != null
    val saved = themeConfig.customPalette
    val editable = saved ?: displayed
    val systemColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val system = systemColorsAvailable && themeConfig.useSystemAccent
    val warning = if ((custom || (!system && themeConfig.accentColor != null)) &&
        themePaletteHasLowContrast(displayed)
    ) stringResource(R.string.theme_color_contrast_warning) else null
    var editing by rememberSaveable { mutableStateOf<PaletteRole?>(null) }
    var resetOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.theme_editor_mode), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = !custom && themeConfig.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onThemeConfigChanged { it.copy(themeMode = mode, useCustomPalette = false) }
                            },
                            label = { Text(stringResource(themeModeLabel(mode))) },
                            trailingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                }
                if (systemColorsAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(system, role = Role.Switch) { enabled ->
                                onThemeConfigChanged {
                                    it.copy(useSystemAccent = enabled, useCustomPalette = false)
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.theme_editor_dynamic), Modifier.weight(1f))
                        Switch(checked = system, onCheckedChange = null)
                    }
                }
            }
        }

        Column {
            Text(stringResource(R.string.theme_editor_accent), style = MaterialTheme.typography.titleMedium)
            val presets = AccentPresets + listOfNotNull(themeConfig.accentColor?.takeUnless { it in AccentPresets })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val defaultAccent = !custom && !system && themeConfig.accentColor == null
                FilterChip(
                    selected = defaultAccent,
                    onClick = {
                        onThemeConfigChanged { it.copy(accentColor = null, useSystemAccent = false, useCustomPalette = false) }
                    },
                    label = { Text(stringResource(R.string.theme_accent_default)) },
                    trailingIcon = if (defaultAccent) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null
                )
                presets.forEach { preset ->
                    val selected = !custom && !system && themeConfig.accentColor == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onThemeConfigChanged {
                                it.copy(accentColor = preset, useSystemAccent = false, useCustomPalette = false)
                            }
                        },
                        label = {
                            Text(
                                solidColorHex(preset),
                                style = MaterialTheme.typography.labelMedium.withTabularNumbers()
                            )
                        },
                        leadingIcon = { ThemeSwatch(preset, 16.dp) },
                        trailingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else null
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(if (custom) R.string.theme_custom_active else R.string.theme_custom_palette),
                    style = MaterialTheme.typography.titleMedium
                )
                if (!custom) {
                    Button(
                        onClick = {
                            onThemeConfigChanged {
                                it.copy(
                                    customPalette = it.customPalette ?: displayed,
                                    useCustomPalette = true,
                                    useSystemAccent = false
                                )
                            }
                        }
                    ) {
                        Text(stringResource(
                            if (saved != null) R.string.theme_custom_restore else R.string.theme_custom_use
                        ))
                    }
                }
                PaletteRole.entries.forEach { role ->
                    OutlinedCard(
                        onClick = { editing = role },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val color = role.read(editable)
                            ThemeSwatch(color, 28.dp)
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(role.label))
                                Text(solidColorHex(color), style = MaterialTheme.typography.bodySmall.withTabularNumbers())
                            }
                        }
                    }
                }
                if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (saveFailed) {
            Text(
                stringResource(R.string.theme_save_failed),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            TextButton(onClick = onRetrySave) { Text(stringResource(R.string.audio_retry)) }
        }
        TextButton(onClick = { resetOpen = true }) {
            Text(stringResource(R.string.theme_reset))
        }
    }

    editing?.let { role ->
        SolidColorPickerDialog(
            title = stringResource(R.string.theme_edit_role, stringResource(role.label)),
            argb = role.read(editable),
            onColorChange = { color ->
                onThemeConfigChanged {
                    it.copy(
                        customPalette = role.update(it.customPalette ?: displayed, color),
                        useCustomPalette = true,
                        useSystemAccent = false
                    )
                }
            },
            onDismiss = { editing = null },
            warning = warning
        )
    }

    if (resetOpen) {
        AlertDialog(
            onDismissRequest = { resetOpen = false },
            title = { Text(stringResource(R.string.theme_reset)) },
            text = { Text(stringResource(R.string.theme_reset_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onThemeConfigChanged { ThemeConfig.Default }
                    resetOpen = false
                }) { Text(stringResource(R.string.theme_reset)) }
            },
            dismissButton = {
                TextButton(onClick = { resetOpen = false }) { Text(stringResource(R.string.home_dialog_cancel)) }
            }
        )
    }
}

@Composable
private fun ThemeSwatch(value: Long, size: Dp) {
    Box(
        Modifier.size(size).background(Color(value), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
    )
}

@StringRes
private fun themeModeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
    ThemeMode.AMOLED -> R.string.theme_mode_amoled
}
