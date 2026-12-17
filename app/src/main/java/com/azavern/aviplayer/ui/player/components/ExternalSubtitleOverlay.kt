package com.azavern.aviplayer.ui.player.components

import android.graphics.Color
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.azavern.aviplayer.data.model.SubtitleOutline

@OptIn(UnstableApi::class)
@Composable
internal fun ExternalSubtitleOverlay(
    cues: List<Cue>,
    outline: SubtitleOutline,
    modifier: Modifier = Modifier
) {
    val textSizePx = with(LocalDensity.current) { 18.sp.toPx() }
    val edge = if (outline == SubtitleOutline.OFF) CaptionStyleCompat.EDGE_TYPE_NONE
        else CaptionStyleCompat.EDGE_TYPE_OUTLINE
    val style = CaptionStyleCompat(Color.WHITE, Color.TRANSPARENT, Color.TRANSPARENT, edge, Color.BLACK, null)
    AndroidView(
        factory = { context ->
            SubtitleView(context).apply { setApplyEmbeddedStyles(false) }
        },
        update = { view ->
            view.setFixedTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
            view.setStyle(style)
            view.setCues(cues)
        },
        modifier = modifier
    )
}
