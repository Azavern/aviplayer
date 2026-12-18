package com.azavern.aviplayer.ui.player.components

import android.view.View
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.azavern.aviplayer.ui.player.ScreenRatioMode

/**
 * [PlayerView] menampilkan video dengan kontrol Compose. FIT memuat seluruh
 * gambar. FILL memakai ZOOM Media3 agar gambar memenuhi layar dengan crop
 * tengah. RESIZE_MODE_FILL Media3 mengabaikan rasio asli.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: ExoPlayer,
    screenRatioMode: ScreenRatioMode,
    modifier: Modifier = Modifier,
    hideEmbeddedSubtitles: Boolean = false,
    onVideoBounds: (android.graphics.Rect) -> Unit = {}
) {
    val resizeMode = when (screenRatioMode) {
        ScreenRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        ScreenRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                this.resizeMode = resizeMode
            }
        },
        update = { view ->
            view.resizeMode = resizeMode
            view.subtitleView?.visibility = if (hideEmbeddedSubtitles) View.GONE else View.VISIBLE
            view.player = player
            view.post {
                val bounds = android.graphics.Rect()
                val surface = view.videoSurfaceView ?: view
                if (surface.getGlobalVisibleRect(bounds)) onVideoBounds(bounds)
            }
        },
        modifier = modifier
    )
}
