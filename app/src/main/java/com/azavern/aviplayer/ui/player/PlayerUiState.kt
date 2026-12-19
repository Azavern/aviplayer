package com.azavern.aviplayer.ui.player

import android.net.Uri
import com.azavern.aviplayer.player.core.AbRepeatRange
import androidx.media3.common.text.Cue
import com.azavern.aviplayer.data.model.SubtitleFolder
import com.azavern.aviplayer.data.model.SavedSubtitle
import com.azavern.aviplayer.data.model.SubtitleFailure
import com.azavern.aviplayer.data.model.SubtitleOutline
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.OrientationMode
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.data.model.PlayerUiConfig
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.player.core.AudioTrackOption
import com.azavern.aviplayer.player.core.PlayerState

/** Hasil tangkapan frame terakhir (Milestone 6). */
sealed class CaptureResult {
    data class Success(val uri: Uri) : CaptureResult()
    data class Error(val message: String) : CaptureResult()
}

/** Mode pengisian layar yang mempertahankan rasio asli video. */
enum class ScreenRatioMode { FIT, FILL }

data class PlayerSubtitleState(
    val activeDocumentUri: String? = null,
    val documents: List<SavedSubtitle> = emptyList(),
    val isOff: Boolean = false,
    val loading: Boolean = false,
    val failure: SubtitleFailure? = null,
    val cues: List<Cue> = emptyList()
) {
    val overridesEmbedded: Boolean get() = activeDocumentUri != null || isOff
}

/** State layar Player selama satu sesi. */
data class PlayerUiState(
    val isInPip: Boolean = false,
    val sessionActive: Boolean = false,
    val autoBackgroundAudio: Boolean = false,
    val backgroundAudio: Boolean = false,
    val backgroundServiceHeld: Boolean = false,
    val backgroundError: Boolean = false,
    val autoPip: Boolean = false,
    val menuRightCollapsed: Boolean = false,
    val callPaused: Boolean = false,
    val playerSettingsFailed: Boolean = false,
    val pipSettingsFailed: Boolean = false,
    val abRange: AbRepeatRange = AbRepeatRange(),
    val abInvalidEnd: Boolean = false,
    val playerState: PlayerState = PlayerState.Idle,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val videoTitle: String = "",
    val videoPath: String = "",
    val videoId: String = "",
    val audioItemId: Long = 0L,
    val audioTracks: List<AudioTrackOption>? = null,
    val audioTrackRestored: Boolean = false,
    val audioTrackScope: AudioTrackScope = AudioTrackScope.FOLDER,
    val audioTrackFolderAvailable: Boolean = true,
    val audioPreferencesFailed: Boolean = false,
    val subtitle: PlayerSubtitleState = PlayerSubtitleState(),
    val subtitleFolders: List<SubtitleFolder> = emptyList(),
    val subtitleOutline: SubtitleOutline = SubtitleOutline.FOLLOW_FILE,
    val subtitleNotice: SubtitleFailure? = null,
    /** Rasio aspek video (lebar/tinggi); null sampai ukuran video diketahui. */
    val videoAspectRatio: Float? = null,
    /** Mode orientasi runtime (Bagian 10F), diterapkan Activity sebagai requestedOrientation. */
    val orientationMode: OrientationMode = OrientationMode.AUTO,
    val screenRatioMode: ScreenRatioMode = ScreenRatioMode.FIT,
    /** Status kunci rotasi HP (dibaca Activity dari Settings.System). */
    val systemAutoRotate: Boolean = true,
    /** Konfigurasi tema berjalan dari SettingsRepository (Milestone 4). */
    val themeConfig: ThemeConfig = ThemeConfig.Default,
    /** Kecepatan putar aktif (tombol "1.0×" di bar kontrol bawah). */
    val playbackSpeed: Float = 1.0f,
    /** Player sedang dibisukan lewat tombol bisu (volume player 0). */
    val isMuted: Boolean = false,
    /**
     * Kontrol player terkunci (fitur LOCK, Veo 2026-11-07): semua
     * gesture dan tombol mati; yang tersisa hanya tombol LOCK itu
     * sendiri, diam di posisi slotnya sebagai tombol buka kunci.
     */
    val isLocked: Boolean = false,
    /** Mode putar antrean aktif (menu titik tiga; bawaan LOOP_ALL). */
    val playbackMode: PlaybackMode = PlaybackMode.LOOP_ALL,
    /**
     * Permintaan tutup player dari mode SINGLE_PLAY sesudah video
     * berakhir; dikonsumsi PlayerActivity (finish), tidak direset.
     */
    val closePlayerRequested: Boolean = false,
    /** Level kecerahan jendela 0f..1f; -1f = ikuti sistem (Milestone 5). */
    val brightnessLevel: Float = -1f,
    /**
     * True hanya setelah pengguna mengubah kecerahan lewat gesture.
     * Selama false, PlayerActivity TIDAK menerapkan brightnessLevel
     * ke window — nilai state hanya baseline awal gesture. (Perbaikan
     * 2026-11-04: penerapan otomatis saat video mulai membuat
     * kecerahan melonjak sendiri; atas perintah Veo fungsi penerapan
     * otomatis itu dihapus.)
     */
    val brightnessOverrideActive: Boolean = false,
    /** Level volume media 0f..1f sebagai fraksi volume maksimum (Milestone 5). */
    val volumeLevel: Float = 1f,
    /** Posisi pratinjau saat gesture seek aktif; null = tidak ada pratinjau. */
    val seekPreviewMs: Long? = null,
    /** Masih ada video berikutnya di antrean konteks putar (Milestone 10). */
    val hasNext: Boolean = false,
    /** Masih ada video sebelumnya di antrean konteks putar (Milestone 10). */
    val hasPrevious: Boolean = false,
    /** Hasil capture frame terakhir; null = belum ada / sudah ditampilkan. */
    val captureResult: CaptureResult? = null,
    /** Konfigurasi tampilan player dari SettingsRepository (Milestone 7). */
    val playerUiConfig: PlayerUiConfig = PlayerUiConfig.Default
)
