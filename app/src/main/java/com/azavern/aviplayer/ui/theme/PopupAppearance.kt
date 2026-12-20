package com.azavern.aviplayer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Shared surface levels for the playlist dialogs and their menus, including AMOLED. */
object PopupAppearance {
    val DialogShape = RoundedCornerShape(24.dp)
    val MenuShape = RoundedCornerShape(16.dp)
    val FieldShape = RoundedCornerShape(12.dp)
    val DialogShadow = 12.dp
    val MenuShadow = 8.dp

    val dialogColor @Composable get() = MaterialTheme.colorScheme.let {
        it.onSurface.copy(alpha = if (it.surface.luminance() < 0.5f) 0.12f else 0.04f).compositeOver(it.surface)
    }
    val menuColor @Composable get() = MaterialTheme.colorScheme.let {
        it.onSurface.copy(alpha = if (it.surface.luminance() < 0.5f) 0.18f else 0.08f).compositeOver(it.surface)
    }
    val fieldColor @Composable get() = MaterialTheme.colorScheme.surface
}
