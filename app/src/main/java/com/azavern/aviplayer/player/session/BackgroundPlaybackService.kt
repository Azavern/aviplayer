package com.azavern.aviplayer.player.session

import android.annotation.SuppressLint
import android.graphics.drawable.Icon
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.player.PlayerActivity
import com.azavern.aviplayer.ui.player.PlayerUiState
import com.azavern.aviplayer.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The service and UI send commands to one application-owned playback session. */
@AndroidEntryPoint
class BackgroundPlaybackService : Service() {
    @Inject lateinit var playback: PlaybackSession
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var media: MediaSession
    private var generation = -1L

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.background_channel), NotificationManager.IMPORTANCE_LOW))
        media = MediaSession(this, "AviPlayer").apply {
            setSessionActivity(openPlayer())
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (valid()) playback.play() }
                override fun onPause() { if (valid()) playback.pause() }
                override fun onStop() { if (valid()) stopPlayback() }
                override fun onSkipToNext() { if (valid()) playback.onNext() }
                override fun onSkipToPrevious() { if (valid()) playback.onPrevious() }
                override fun onSeekTo(pos: Long) { if (valid()) playback.seekTo(pos) }
            }, Handler(Looper.getMainLooper()))
            isActive = true
        }
    }

    private fun valid(): Boolean = generation == playback.backgroundGeneration &&
        playback.uiState.value.backgroundServiceHeld

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val request = intent?.getLongExtra(GENERATION, -1L) ?: -1L
        if (request != playback.backgroundGeneration || !playback.uiState.value.backgroundServiceHeld) {
            if (!valid()) stopSelf(startId)
            return START_NOT_STICKY
        }
        generation = request
        when (intent?.action) {
            RETAIN -> {
                try {
                    startForeground(NOTIFICATION, notification(playback.uiState.value),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                } catch (_: SecurityException) {
                    stopPlayback()
                    return START_NOT_STICKY
                } catch (_: IllegalStateException) {
                    stopPlayback()
                    return START_NOT_STICKY
                }
                if (collectorStarted) return START_NOT_STICKY
                collectorStarted = true
                scope.launch {
                    playback.uiState.collect { state ->
                        if (!valid()) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        } else {
                            publishMediaState(state)
                            updateNotification(state)
                        }
                    }
                }
            }
            PLAY_PAUSE -> playback.togglePipPlayback()
            PREVIOUS -> playback.onPrevious()
            NEXT -> playback.onNext()
            STOP -> stopPlayback()
        }
        return START_NOT_STICKY
    }

    private var collectorStarted = false

    // Only a MediaStyle notification carrying our active MediaSession token is posted here.
    // Media-session notifications are exempt from POST_NOTIFICATIONS on Android 13+.
    @SuppressLint("NotificationPermission")
    private fun updateNotification(state: PlayerUiState) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(state))
    }

    private fun publishMediaState(state: PlayerUiState) {
        val editable = !state.isLocked && !state.isInPip
        var actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP
        if (editable) {
            actions = actions or PlaybackState.ACTION_SEEK_TO
            if (state.hasNext) actions = actions or PlaybackState.ACTION_SKIP_TO_NEXT
            if (state.hasPrevious) actions = actions or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        }
        media.setMetadata(MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, state.videoTitle)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs).build())
        media.setPlaybackState(PlaybackState.Builder().setActions(actions).setState(
            if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
            state.currentPositionMs, state.playbackSpeed, SystemClock.elapsedRealtime()).build())
    }

    private fun command(action: String, code: Int): PendingIntent = PendingIntent.getService(
        this, code, Intent(this, BackgroundPlaybackService::class.java).setAction(action).putExtra(GENERATION, generation),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openPlayer(): PendingIntent = PendingIntent.getActivity(this, 0,
        Intent(this, PlayerActivity::class.java).putExtra(Constants.KEY_RESUME_SESSION, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun notification(state: PlayerUiState): Notification {
        val playing = playback.pipPlayWhenReady
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(state.videoTitle)
            .setContentText(getString(R.string.background_notification))
            .setContentIntent(openPlayer()).setOnlyAlertOnce(true).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setCategory(Notification.CATEGORY_TRANSPORT)
        val compact = mutableListOf<Int>()
        var index = 0
        if (!state.isLocked && !state.isInPip && state.hasPrevious) {
            builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_previous),
                getString(R.string.player_background_previous), command(PREVIOUS, 1)).build())
            index++
        }
        compact.add(index)
        builder.addAction(Notification.Action.Builder(
            Icon.createWithResource(this, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
            getString(if (playing) R.string.player_pip_pause else R.string.player_pip_play), command(PLAY_PAUSE, 2)).build())
        index++
        if (!state.isLocked && !state.isInPip && state.hasNext) {
            builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_next),
                getString(R.string.player_background_next), command(NEXT, 3)).build())
            index++
        }
        compact.add(index)
        builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
            getString(R.string.player_background_stop), command(STOP, 4)).build())
        builder.setStyle(Notification.MediaStyle().setMediaSession(media.sessionToken)
            .setShowActionsInCompactView(*compact.toIntArray()))
        return builder.build()
    }

    private fun stopPlayback() {
        playback.stopSession()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) { stopPlayback() }

    override fun onDestroy() {
        if (valid()) playback.stopSession()
        scope.cancel()
        media.isActive = false
        media.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val RETAIN = "retain"
        const val GENERATION = "session_generation"
        private const val PLAY_PAUSE = "play_pause"
        private const val PREVIOUS = "previous"
        private const val NEXT = "next"
        private const val STOP = "stop"
        private const val CHANNEL = "video_playback"
        private const val NOTIFICATION = 201
    }
}
