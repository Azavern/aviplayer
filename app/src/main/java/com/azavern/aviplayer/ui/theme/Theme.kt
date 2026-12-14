package com.azavern.aviplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.ThemeMode

/** Skema tema untuk seluruh layar: palet kustom, Material You, atau mode bawaan AviPlayer. */
@Composable
fun AppTheme(
    themeConfig: ThemeConfig = ThemeConfig.Default,
    content: @Composable () -> Unit
) {
    val isDarkSystem = isSystemInDarkTheme()
    val isDark = when (themeConfig.themeMode) {
        ThemeMode.SYSTEM -> isDarkSystem
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val context = LocalContext.current
    val useAmoled = themeConfig.themeMode == ThemeMode.AMOLED
    val custom = themeConfig.activePalette
    val colorScheme = when {
        custom != null -> customColorScheme(custom)
        themeConfig.useSystemAccent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val system = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useAmoled) AmoledColorScheme.withThemeAccent(system.primary) else system
        }
        else -> {
            val base = when {
                useAmoled -> AmoledColorScheme
                isDark -> DarkColorScheme
                else -> LightColorScheme
            }
            themeConfig.accentColor?.let { base.withThemeAccent(Color(it)) } ?: base
        }
    }

    MaterialTheme(colorScheme = colorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) { content() }
    }
}
