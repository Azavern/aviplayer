package com.azavern.aviplayer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.azavern.aviplayer.data.model.ThemePalette

/**
 * Token warna aplikasi untuk palet Terang, Gelap, dan AMOLED (UI.md §2).
 * Komponen tidak boleh menulis literal warna sendiri (AGENTS.md §6) —
 * semua lewat skema di file ini.
 */

// ---- Aksen bawaan ----
val AccentLight = Color(0xFF6655F5)
val AccentDark = Color(0xFF7FB4F5)

// ---- Palet Terang (UI.md §2.1) ----
val LightBackground = Color(0xFFE9EBF8)
val LightBackgroundSoft = Color(0xFFEFF0FA)
val LightSurface = Color(0xFFEAECF8)
val LightSurfaceLight = Color(0xFFF4F5FC)
val LightSurfaceDark = Color(0xFFDDE1F1)
val LightSurfacePressed = Color(0xFFE4E7F6)
val LightTextPrimary = Color(0xFF171A36)
val LightTextSecondary = Color(0xFF515A8C)
val LightTextDisabled = Color(0xFFAEB3CA)
val LightBorderSubtle = Color(0xFFDCE0F0)
val LightDivider = Color(0xFFD7DBED)

// ---- Palet Gelap (UI.md §2.2) ----
val DarkBackground = Color(0xFF1D1C24)
val DarkSurface = Color(0xFF262531)
val DarkSurfaceLight = Color(0xFF302F40)
val DarkSurfaceDark = Color(0xFF14131B)
val DarkSurfacePressed = Color(0xFF2D2C39)
val DarkTextPrimary = Color(0xFFF1F2FA)
val DarkTextSecondary = Color(0xFFB4B9D4)
val DarkBorderSubtle = Color(0xFF3A394A)
val DarkDivider = Color(0xFF343341)

// ---- AMOLED (UI.md §2.2): seperti Gelap, latar & permukaan hitam murni ----
val AmoledOutline = Color(0xFF1E1E28)

// ---- Semantik (UI.md §2.1; hanya isian/ikon, bukan teks — PT-32) ----
val InfoBlue = Color(0xFF438BFA)
val SuccessGreen = Color(0xFF25B993)
val WarningOrange = Color(0xFFF5A443)
val ErrorRed = Color(0xFFE76B82)

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceDark,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerHighest = LightSurfaceLight,
    outline = LightBorderSubtle,
    outlineVariant = LightDivider,
    error = ErrorRed,
    onError = Color.White
)

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color.Black,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceDark,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerHighest = DarkSurfaceLight,
    outline = DarkBorderSubtle,
    outlineVariant = DarkDivider,
    error = ErrorRed,
    onError = Color.White
)

/** Identik [DarkColorScheme] kecuali background & surface hitam murni (Blueprint Bagian 7). */
val AmoledColorScheme: ColorScheme = DarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    outlineVariant = AmoledOutline
)

internal fun ColorScheme.withThemeAccent(accent: Color): ColorScheme {
    val container = accent.copy(alpha = 0.18f).compositeOver(surface)
    return copy(
        primary = accent,
        onPrimary = readableInk(accent),
        primaryContainer = container,
        onPrimaryContainer = readableInk(container),
        surfaceTint = accent
    )
}

internal fun customColorScheme(palette: ThemePalette): ColorScheme {
    val surface = Color(palette.surface)
    val background = Color(palette.background)
    val accent = Color(palette.accent)
    val ink = readableInk(surface)
    val base = if (ink == Color.White) DarkColorScheme else LightColorScheme
    val inverseInk = if (ink == Color.White) Color.Black else Color.White
    val strongestTone = ink.copy(alpha = 0.12f).compositeOver(surface)
    val tonalInk = if (contrastRatio(ink, strongestTone) >= 4.5f) ink else inverseInk
    fun tone(amount: Float): Color = tonalInk.copy(alpha = amount).compositeOver(surface)
    val variant = tone(0.10f)
    val secondary = accent.copy(alpha = 0.18f).compositeOver(surface)
    return base.copy(
        background = background,
        onBackground = readableInk(background),
        surface = surface,
        onSurface = ink,
        surfaceVariant = variant,
        onSurfaceVariant = readableInk(variant),
        surfaceBright = tone(0.08f),
        surfaceDim = surface,
        surfaceContainerLowest = surface,
        surfaceContainerLow = tone(0.03f),
        surfaceContainer = tone(0.05f),
        surfaceContainerHigh = tone(0.08f),
        surfaceContainerHighest = tone(0.12f),
        secondaryContainer = secondary,
        onSecondaryContainer = readableInk(secondary),
        outline = ink.copy(alpha = 0.45f).compositeOver(surface),
        outlineVariant = ink.copy(alpha = 0.18f).compositeOver(surface)
    ).withThemeAccent(accent)
}

internal fun themePaletteHasLowContrast(palette: ThemePalette): Boolean {
    val accent = Color(palette.accent)
    val background = Color(palette.background)
    val surface = Color(palette.surface)
    return contrastRatio(accent, background) < 3f ||
        contrastRatio(accent, surface) < 3f ||
        contrastRatio(readableInk(surface), background) < 4.5f
}

private fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

private fun readableInk(color: Color): Color =
    if (color.luminance() > 0.179f) Color.Black else Color.White
