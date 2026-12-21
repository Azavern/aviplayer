package com.azavern.aviplayer

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.video.VideoFrameDecoder
import com.azavern.aviplayer.audio.AppAudioLifecycle
import com.azavern.aviplayer.audio.AppAudioManager
import com.azavern.aviplayer.thumbnail.LocalVideoThumbnailDecoder
import com.azavern.aviplayer.thumbnail.LocalVideoThumbnailKeys
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Entry point global aplikasi. Anotasi [HiltAndroidApp] memicu pembuatan
 * component DI tingkat aplikasi (Blueprint Milestone 0 butir 4).
 *
 * Thumbnail lokal memakai pemilihan frame nonblank dan cache bersama Coil.
 */
@HiltAndroidApp
class MainApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var audio: AppAudioManager

    @Inject
    lateinit var playlistExpiry: com.azavern.aviplayer.data.repository.PlaylistExpiryMonitor

    override fun onCreate() {
        super.onCreate()
        playlistExpiry.register(this)
        AppAudioLifecycle(audio).register(this)
        audio.start()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(LocalVideoThumbnailKeys())
                add(LocalVideoThumbnailDecoder.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }
}
