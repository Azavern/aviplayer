package com.azavern.aviplayer.player.core

import android.content.Context
import androidx.core.net.toUri
import com.azavern.aviplayer.data.model.AudioTrackRules
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener

/**
 * Jantung aplikasi (Blueprint Bagian 7): wrapper eksklusif untuk semua
 * interaksi ExoPlayer. Layer lain TIDAK boleh menyentuh ExoPlayer
 * langsung — hanya lewat manager ini (satu pemilik, AGENTS.md §5.3).
 *
 * Instance manager tunggal milik PlaybackSession lewat PlayerModule.
 * Sesi melepas decoder saat keluar biasa, Stop, atau recent dibuang;
 * layanan latar sah dapat mempertahankannya tanpa permukaan video.
 * [prepare] membuat ExoPlayer baru sesudah [release].
 */
@OptIn(UnstableApi::class)
class VideoPlayerManager(private val context: Context) {

    private var exoPlayer: ExoPlayer? = null
    private var audioOnly = false

    fun setAudioOnly(enabled: Boolean) {
        audioOnly = enabled
        val active = exoPlayer ?: return
        if (enabled) active.clearVideoSurface()
        active.setWakeMode(if (enabled) C.WAKE_MODE_LOCAL else C.WAKE_MODE_NONE)
        active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, enabled).build()
    }
    private var abRange = AbRepeatRange()
    private var abSeeking = false
    private var repeatOne = false
    private val abHandler = Handler(android.os.Looper.getMainLooper())
    private val abTick = object : Runnable {
        override fun run() {
            val active = exoPlayer ?: return
            if (abRange.enabled) {
                val end = requireNotNull(abRange.endMs)
                if (abSeeking && active.playbackState == Player.STATE_READY && active.currentPosition < end) abSeeking = false
                if (!abSeeking && active.playWhenReady &&
                    (active.currentPosition >= end || active.playbackState == Player.STATE_ENDED)) repeatAbAtEnd()
            }
            if (abRange.enabled) abHandler.postDelayed(this, 20)
        }
    }
    private var eventListener: PlayerEventListener? = null
    private var itemId: Long? = null
    private var mediaId: String? = null
    private var prepareCount = 0L
    private var selectedAudioOverride: TrackSelectionOverride? = null
    private var audioOptions = emptyList<AudioSelection>()
    private var pendingAudioFallback: AudioFallback? = null
    private var restoringAudio = false
    private var pendingAudioRules: AudioTrackRules? = null

    private data class AudioSelection(
        val option: AudioTrackOption,
        val format: Format,
        val override: TrackSelectionOverride
    )

    private data class AudioFallback(val targetFormat: Format, val previous: TrackSelectionOverride)

    /** Membaca sesi yang ada tidak boleh membuat decoder baru setelah Stop. */
    val currentPlayer: ExoPlayer? get() = exoPlayer

    /** Player aktif untuk prepare; dibuat saat pertama dibutuhkan atau setelah release. */
    val player: ExoPlayer
        get() = exoPlayer ?: buildPlayer()

    /** True setelah [release]; dipakai ViewModel untuk prepare ulang saat Activity kembali. */
    var isReleased: Boolean = false
        private set

    /** Daftarkan listener event (satu untuk seluruh sesi; menempel ke setiap instance baru). */
    fun matchesItem(id: Long): Boolean = itemId == id && exoPlayer?.currentMediaItem?.mediaId == mediaId && !isReleased
    fun matchesMedia(id: String?): Boolean = id != null && id == mediaId
    fun hasEnded(): Boolean = exoPlayer?.playbackState == Player.STATE_ENDED

    fun setEventListener(listener: PlayerEventListener) {
        eventListener?.let { old -> exoPlayer?.removeListener(old) }
        eventListener = listener
        exoPlayer?.addListener(listener)
    }

    fun prepare(
        videoPath: String, startPositionMs: Long, itemId: Long, rules: AudioTrackRules,
        playWhenReady: Boolean = true
    ) {
        val active = player
        if (this.itemId != itemId) {
            updateAbRange(AbRepeatRange())
            selectedAudioOverride = null
            pendingAudioRules = rules
        }
        this.itemId = itemId
        val newMediaId = (++prepareCount).toString()
        mediaId = newMediaId
        audioOptions = emptyList()
        pendingAudioFallback = null
        restoringAudio = false

        val mediaItem = MediaItem.Builder().setUri(videoPath.toUri()).setMediaId(newMediaId).build()
        active.setMediaItem(mediaItem, startPositionMs)
        applyAudioOverride(active, selectedAudioOverride)
        setAudioOnly(audioOnly)
        active.prepare()
        active.playWhenReady = playWhenReady
        isReleased = false
        abSeeking = false
        abHandler.removeCallbacks(abTick)
        if (abRange.enabled) abHandler.post(abTick)
    }

    fun selectAudioTrack(id: String) {
        val active = exoPlayer ?: return
        if (active.currentMediaItem?.mediaId != mediaId || active.playerError != null) return
        val target = audioOptions.firstOrNull { it.option.id == id && it.option.isSupported } ?: return
        if (target.option.isSelected) return

        val previous = audioOptions.firstOrNull { it.option.isSelected && it.option.isSupported }
        restoringAudio = false
        pendingAudioRules = null
        pendingAudioFallback = previous?.let { AudioFallback(target.format, it.override) }
        applyAudioOverride(active, target.override)
    }

    fun selectDefaultAudio() {
        val active = exoPlayer ?: return
        if (active.currentMediaItem?.mediaId != mediaId || active.playerError != null) return
        pendingAudioRules = null
        pendingAudioFallback = null
        applyAudioOverride(active, null)
    }

    private fun applyAudioOverride(active: ExoPlayer, override: TrackSelectionOverride?) {
        selectedAudioOverride = override
        val parameters = active.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (override != null) parameters.setOverrideForType(override)
        active.trackSelectionParameters = parameters.build()
    }

    private fun eventMediaId(eventTime: AnalyticsListener.EventTime): String? {
        if (eventTime.timeline.isEmpty) return null
        return eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem.mediaId
    }

    private fun publishAudioTracks(eventId: String, tracks: Tracks) {
        val currentItemId = itemId ?: return
        val options = buildList {
            tracks.groups.forEachIndexed { groupIndex, group ->
                if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)
                    val option = AudioTrackOption(
                        id = "$eventId:$groupIndex:$trackIndex",
                        number = size + 1,
                        label = format.label?.takeIf { it.isNotBlank() },
                        language = format.language?.takeIf { it.isNotBlank() && !it.equals("und", true) },
                        codec = format.codecs?.takeIf { it.isNotBlank() } ?: format.sampleMimeType,
                        channelCount = format.channelCount.takeIf { it > 0 },
                        isSupported = group.isTrackSupported(trackIndex),
                        isSelected = group.isTrackSelected(trackIndex),
                        isDefault = format.selectionFlags and C.SELECTION_FLAG_DEFAULT != 0,
                        containerId = format.id
                    )
                    add(AudioSelection(option, format, TrackSelectionOverride(group.mediaTrackGroup, trackIndex)))
                }
            }
        }
        audioOptions = options
        eventListener?.dispatch(PlayerEvent.AudioTracksChanged(currentItemId, options.map { it.option }))
        if (exoPlayer?.playbackState == Player.STATE_READY && tracks.groups.isNotEmpty()) {
            pendingAudioRules?.let { rules ->
                pendingAudioRules = null
                resolveAudioTrack(rules, options.map { it.option })?.let { selectAudioTrack(it.id) }
            }
        }
    }

    private fun handlePlaybackError(active: ExoPlayer, eventId: String?, error: PlaybackException) {
        val currentMediaId = mediaId ?: return
        if (eventId != null && eventId != currentMediaId) return
        val fallback = pendingAudioFallback
        pendingAudioFallback = null
        restoringAudio = false
        val rendererError = error as? ExoPlaybackException
        val failedFormat = rendererError?.rendererFormat
        val isAudioDecoderFailure = rendererError?.type == ExoPlaybackException.TYPE_RENDERER &&
            rendererError.rendererIndex in 0 until active.rendererCount &&
            active.getRendererType(rendererError.rendererIndex) == C.TRACK_TYPE_AUDIO &&
            error.errorCode in PlaybackException.ERROR_CODE_DECODER_INIT_FAILED..
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED

        val isDifferentFormat = failedFormat != null && fallback != null &&
            (failedFormat.sampleMimeType != fallback.targetFormat.sampleMimeType ||
                (failedFormat.id != null && fallback.targetFormat.id != null && failedFormat.id != fallback.targetFormat.id))
        if (eventId == null || fallback == null || !isAudioDecoderFailure || isDifferentFormat) {
            eventListener?.dispatch(PlayerEvent.Error(error.message ?: "Kesalahan pemutaran"))
            return
        }

        // Retry on the same item after the current Media3 error callback completes.
        val position = active.currentPosition
        Handler(active.applicationLooper).post {
            if (exoPlayer !== active || mediaId != currentMediaId || active.playerError !== error) return@post
            restoringAudio = true
            applyAudioOverride(active, fallback.previous)
            active.seekTo(position.coerceAtLeast(0L))
            active.prepare()
        }
    }

    fun play() {
        exoPlayer?.play()
    }

    fun playIfPaused() {
        val active = exoPlayer ?: return
        if (active.playbackState == Player.STATE_READY && !active.playWhenReady) active.play()
    }

    fun pause() {
        exoPlayer?.pause()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        val next = abRange.afterManualSeek(target)
        if (next != abRange) updateAbRange(next)
        abSeeking = false
        exoPlayer?.seekTo(target)
    }

    fun setAbStart() { updateAbRange(abRange.withStart(getCurrentPosition())) }

    fun setAbEnd(): Boolean {
        val next = abRange.withEnd(getCurrentPosition()) ?: return false
        updateAbRange(next)
        return true
    }

    fun clearAb() { updateAbRange(AbRepeatRange()) }

    fun toggleAb() {
        if (abRange.startMs == null || abRange.endMs == null) return
        updateAbRange(abRange.copy(enabled = !abRange.enabled))
        if (abRange.enabled && (getCurrentPosition() < requireNotNull(abRange.startMs) ||
                getCurrentPosition() >= requireNotNull(abRange.endMs))) {
            exoPlayer?.seekTo(requireNotNull(abRange.startMs))
        }
    }

    private fun updateAbRange(range: AbRepeatRange) {
        abRange = range
        abSeeking = false
        exoPlayer?.repeatMode = if (repeatOne && !range.enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        eventListener?.dispatch(PlayerEvent.AbRepeatChanged(range))
        abHandler.removeCallbacks(abTick)
        if (range.enabled && exoPlayer != null) abHandler.post(abTick)
    }

    /** Claim the end event before the queue can advance. */
    fun repeatAbAtEnd(): Boolean {
        if (!abRange.enabled) return false
        val active = exoPlayer ?: return false
        if (!abSeeking) {
            abSeeking = true
            val playing = active.playWhenReady
            active.seekTo(requireNotNull(abRange.startMs))
            if (playing && active.playbackState == Player.STATE_ENDED) active.play()
        }
        return true
    }

    /** Maju [stepMs] dari posisi sekarang. */
    fun seekForward(stepMs: Long) {
        seekTo(getCurrentPosition() + stepMs)
    }

    /** Mundur [stepMs] dari posisi sekarang (tidak negatif). */
    fun seekBackward(stepMs: Long) {
        seekTo((getCurrentPosition() - stepMs).coerceAtLeast(0L))
    }

    fun setSpeed(speed: Float) {
        exoPlayer?.setPlaybackSpeed(speed)
    }

    /**
     * Bisu di level player: volume ExoPlayer 0 (atau kembali ke 1).
     * Ini terpisah dari volume sistem yang diatur gesture — membisu
     * tidak mengubah volume HP, dan melepas bisu mengembalikan
     * volume player penuh. Wajib diterapkan ulang sesudah [prepare]
     * karena instance ExoPlayer bisa dibuat ulang dari nol.
     */
    fun setMuted(muted: Boolean) {
        exoPlayer?.volume = if (muted) 0f else 1f
    }

    /**
     * Ulangi satu video terus-menerus (mode putar SINGLE_LOOP):
     * memakai repeat bawaan ExoPlayer, jadi STATE_ENDED tidak
     * terpicu dan perulangan berjalan mulus tanpa siapkan ulang.
     * Wajib diterapkan ulang sesudah [prepare] seperti [setMuted].
     */
    fun setRepeatOne(enabled: Boolean) {
        repeatOne = enabled
        exoPlayer?.repeatMode = if (enabled && !abRange.enabled) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
    }

    fun getCurrentPosition(): Long = exoPlayer?.currentPosition ?: 0L

    fun getSubtitlePosition(expectedItemId: Long): Long? {
        val active = exoPlayer ?: return null
        if (itemId != expectedItemId || mediaId == null || active.currentMediaItem?.mediaId != mediaId) return null
        return active.currentPosition
    }

    fun intendsToPlay(): Boolean = exoPlayer?.playWhenReady ?: false

    /** Durasi total; bisa `C.TIME_UNSET` sebelum player siap — pemanggil wajib menormalisasi. */
    fun getDuration(): Long = exoPlayer?.duration ?: 0L

    fun isPlaying(): Boolean = exoPlayer?.isPlaying ?: false

    /** Lepas player sepenuhnya. Aman dipanggil lebih dari sekali. */
    fun release() {
        abHandler.removeCallbacks(abTick)
        abSeeking = false
        mediaId = null
        audioOnly = false
        audioOptions = emptyList()
        pendingAudioFallback = null
        restoringAudio = false
        val active = exoPlayer ?: run {
            isReleased = true
            return
        }
        eventListener?.let { active.removeListener(it) }
        active.stop()
        active.release()
        exoPlayer = null
        isReleased = true
    }

    private fun buildPlayer(): ExoPlayer =
        ExoPlayer.Builder(context).build().also { created ->
            created.setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true
            )
            created.setHandleAudioBecomingNoisy(true)
            exoPlayer = created
            eventListener?.let { created.addListener(it) }
            created.addAnalyticsListener(object : AnalyticsListener {
                override fun onTracksChanged(eventTime: AnalyticsListener.EventTime, tracks: Tracks) {
                    val eventId = eventMediaId(eventTime) ?: return
                    if (exoPlayer === created && eventId == mediaId) publishAudioTracks(eventId, tracks)
                }

                override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
                    val eventId = eventMediaId(eventTime) ?: return
                    val currentItemId = itemId ?: return
                    if (exoPlayer !== created || eventId != mediaId || state != Player.STATE_READY) return
                    publishAudioTracks(eventId, created.currentTracks)
                    if (restoringAudio) {
                        restoringAudio = false
                        if (audioOptions.any { it.option.isSelected && it.override == selectedAudioOverride }) {
                            eventListener?.dispatch(PlayerEvent.AudioTrackRestored(currentItemId))
                        }
                    }
                }

                override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
                    if (exoPlayer === created) handlePlaybackError(created, eventMediaId(eventTime), error)
                }
            })
        }
}
