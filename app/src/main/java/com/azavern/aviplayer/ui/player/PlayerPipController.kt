package com.azavern.aviplayer.ui.player

import android.app.Activity
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Process
import android.util.Rational
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.azavern.aviplayer.R

/** Activity-only PiP integration. Playback remains owned by the retained player ViewModel. */
internal class PlayerPipController(
    private val activity: Activity,
    private val prepareUi: () -> Unit,
    private val togglePlayback: () -> Unit,
    private val cancelEntry: () -> Unit
) {
    private val action = activity.packageName + ".PIP_PLAY_PAUSE"
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == action && activity.isInPictureInPictureMode) togglePlayback()
        }
    }
    private var rect: Rect? = null
    private var aspectRatio = 16f / 9f
    private var playing = false
    private var auto = false
    private var registered = false

    val supported: Boolean get() =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    fun register() {
        ContextCompat.registerReceiver(activity, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
    }

    fun release() {
        if (registered) activity.unregisterReceiver(receiver)
        registered = false
    }

    fun update(bounds: Rect? = rect, ratio: Float? = null, isPlaying: Boolean = playing, autoEnter: Boolean = auto) {
        bounds?.takeUnless { it.isEmpty }?.let { rect = Rect(it) }
        ratio?.takeIf { it.isFinite() && it > 0f }?.let { aspectRatio = it.coerceIn(0.42f, 2.38f) }
        playing = isPlaying
        auto = autoEnter
        if (!supported || activity.isFinishing) return
        try { activity.setPictureInPictureParams(params()) }
        catch (_: IllegalArgumentException) { /* Ignore a transient layout that the platform cannot represent. */ }
        catch (_: IllegalStateException) { /* The Activity may already be stopping. */ }
    }

    private fun allowed(): Boolean = supported &&
        activity.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
            AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), activity.packageName
        ) == AppOpsManager.MODE_ALLOWED

    private fun params(): PictureInPictureParams {
        val label = activity.getString(if (playing) R.string.player_pip_pause else R.string.player_pip_play)
        val pending = PendingIntent.getBroadcast(activity, 0, Intent(action).setPackage(activity.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val remote = RemoteAction(Icon.createWithResource(activity,
            if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play), label, label, pending)
        return PictureInPictureParams.Builder().apply {
            setAspectRatio(Rational((aspectRatio * 1_000).toInt(), 1_000))
            rect?.let(::setSourceRectHint)
            setActions(listOf(remote))
            if (Build.VERSION.SDK_INT >= 31) {
                setAutoEnterEnabled(auto && playing && allowed())
                setSeamlessResizeEnabled(true)
            }
        }.build()
    }

    fun enter() {
        if (activity.isInPictureInPictureMode || activity.isFinishing) return
        if (!allowed()) { unavailable(); return }
        prepareUi()
        try {
            if (!activity.enterPictureInPictureMode(params())) unavailable()
        } catch (_: IllegalStateException) { unavailable() }
        catch (_: IllegalArgumentException) { unavailable() }
        catch (_: SecurityException) { unavailable() }
    }

    fun onUserLeave() {
        if (auto && playing) {
            prepareUi()
            if (Build.VERSION.SDK_INT < 31) enter()
        }
    }

    private fun unavailable() {
        cancelEntry()
        Toast.makeText(activity, R.string.player_pip_unavailable, Toast.LENGTH_LONG).show()
    }
}
