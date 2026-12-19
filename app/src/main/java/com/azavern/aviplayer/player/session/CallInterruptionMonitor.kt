package com.azavern.aviplayer.player.session

import android.Manifest
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Observes Android call/VoIP modes, never callers, numbers, notifications, or call logs. */
class CallInterruptionMonitor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val telecom = context.getSystemService(TelecomManager::class.java)
    private var telecomWasActive = false
    private val handler = Handler(Looper.getMainLooper())
    private var onCall: ((Boolean) -> Unit)? = null
    private var onNoisy: (() -> Unit)? = null
    private var modeEvents: ModeEvents? = null
    private var listening = false
    private val route = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) onNoisy?.invoke()
        }
    }
    private val poll = object : Runnable {
        override fun run() {
            if (!listening) return
            sample()
            if (listening) handler.postDelayed(this, 250)
        }
    }

    fun start(onCall: (Boolean) -> Unit, onNoisy: () -> Unit) {
        this.onCall = onCall
        this.onNoisy = onNoisy
        if (!listening) {
            listening = true
            ContextCompat.registerReceiver(context, route,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
            if (Build.VERSION.SDK_INT >= 31) {
                modeEvents = ModeEvents(audio, context, ::publish).also { it.start() }
            }
            // Telecom has no public call observer for ordinary media apps. Poll only during this session.
            handler.post(poll)
        }
        sample()
    }

    private fun sample() { publish(audio.mode) }

    private fun publish(mode: Int) {
        val telecomActive = if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try { telecom?.isInCall ?: false } catch (_: SecurityException) { null }
        } else null
        val inCall = when {
            mode == AudioManager.MODE_RINGTONE || mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION -> true
            telecomActive == true -> true
            mode == AudioManager.MODE_NORMAL && (telecomActive == false || !telecomWasActive) -> false
            else -> return // A revoked permission/unknown mode does not prove that a call has ended.
        }
        if (telecomActive != null) telecomWasActive = telecomActive
        onCall?.invoke(inCall)
    }

    fun stop() {
        if (!listening) return
        listening = false
        handler.removeCallbacks(poll)
        if (Build.VERSION.SDK_INT >= 31) modeEvents?.stop()
        modeEvents = null
        context.unregisterReceiver(route)
        onCall = null
        onNoisy = null
        telecomWasActive = false
    }

    @RequiresApi(31)
    private class ModeEvents(
        private val audio: AudioManager,
        private val context: Context,
        onMode: (Int) -> Unit
    ) {
        private val listener = AudioManager.OnModeChangedListener(onMode)
        fun start() { audio.addOnModeChangedListener(context.mainExecutor, listener) }
        fun stop() { audio.removeOnModeChangedListener(listener) }
    }
}
