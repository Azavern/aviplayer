package com.azavern.aviplayer.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.azavern.aviplayer.R

private fun variableFamily(@FontRes resource: Int): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold).map { weight ->
        Font(
            resId = resource,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
        )
    }
)

private val Manrope = variableFamily(R.font.manrope_variable)
internal val Inter = variableFamily(R.font.inter_variable)

internal fun TextStyle.withManrope(): TextStyle = copy(fontFamily = Manrope)

internal fun TextStyle.withInter(): TextStyle = copy(fontFamily = Inter)

internal fun TextStyle.withTabularNumbers(): TextStyle =
    copy(fontFamily = Inter, fontFeatureSettings = "tnum")

/** Keluarga bundel PT-27, dengan metrik skala Material yang sudah dipakai aplikasi. */
val AppTypography = with(Typography()) {
    copy(
        displayLarge = displayLarge.withManrope(),
        displayMedium = displayMedium.withManrope(),
        displaySmall = displaySmall.withManrope(),
        headlineLarge = headlineLarge.withManrope(),
        headlineMedium = headlineMedium.withManrope(),
        headlineSmall = headlineSmall.withManrope(),
        titleLarge = titleLarge.withManrope(),
        titleMedium = titleMedium.withManrope(),
        titleSmall = titleSmall.withManrope(),
        bodyLarge = bodyLarge.withInter(),
        bodyMedium = bodyMedium.withInter(),
        bodySmall = bodySmall.withInter(),
        labelLarge = labelLarge.withManrope(),
        labelMedium = labelMedium.withManrope(),
        labelSmall = labelSmall.withManrope()
    )
}
