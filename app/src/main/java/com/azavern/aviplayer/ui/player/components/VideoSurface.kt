package com.azavern.aviplayer.ui.player.components

import android.view.View
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    player: ExoPlayer?,
    screenRatioMode: ScreenRatioMode,
    modifier: Modifier = Modifier,
    hideEmbeddedSubtitles: Boolean = false,
    audioOnly: Boolean = false,
    onVideoBounds: (android.graphics.Rect) -> Unit = {}
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentPlayer by rememberUpdatedState(player)
    val currentAudioOnly by rememberUpdatedState(audioOnly)
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> playerView?.player = null
                Lifecycle.Event.ON_START -> playerView?.player = if (currentAudioOnly) null else currentPlayer
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            playerView?.player = null
        }
    }
    val resizeMode = when (screenRatioMode) {
        ScreenRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        ScreenRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                this.resizeMode = resizeMode
                playerView = this
            }
        },
        update = { view ->
            view.resizeMode = resizeMode
            view.subtitleView?.visibility = if (hideEmbeddedSubtitles) View.GONE else View.VISIBLE
            view.player = if (audioOnly || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) null else player
            view.post {
                val bounds = android.graphics.Rect()
                val surface = view.videoSurfaceView ?: view
                if (surface.getGlobalVisibleRect(bounds)) onVideoBounds(bounds)
            }
        },
        onRelease = { it.player = null; playerView = null },
        modifier = modifier
    )
}
