package com.azavern.aviplayer.di

import android.content.Context
import com.azavern.aviplayer.player.core.VideoPlayerManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

/**
 * Satu manager untuk PlaybackSession milik aplikasi, dipakai bergantian
 * layar penuh, PiP, dan layanan audio latar. Singleton hanya mempertahankan
 * pemiliknya: decoder tetap dilepas ketika sesi dihentikan.
 */
@Module
@InstallIn(SingletonComponent::class)
object PlayerModule {

    @Provides
    @Singleton
    fun provideVideoPlayerManager(
        @ApplicationContext context: Context
    ): VideoPlayerManager = VideoPlayerManager(context)
}
