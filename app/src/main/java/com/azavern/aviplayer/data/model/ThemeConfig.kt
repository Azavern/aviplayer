package com.azavern.aviplayer.data.model

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

data class ThemePalette(
    val accent: Long,
    val background: Long,
    val surface: Long
)

data class ThemeConfig(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: Long? = null,
    val useSystemAccent: Boolean = false,
    val customPalette: ThemePalette? = null,
    val useCustomPalette: Boolean = false
) {
    val activePalette: ThemePalette?
        get() = customPalette.takeIf { useCustomPalette }

    companion object { val Default = ThemeConfig() }
}
