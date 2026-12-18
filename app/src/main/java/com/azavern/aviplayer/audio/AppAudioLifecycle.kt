package com.azavern.aviplayer.audio

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.azavern.aviplayer.ui.customization.CustomizationActivity
import com.azavern.aviplayer.ui.home.HomeActivity
import com.azavern.aviplayer.ui.player.PlayerActivity
import com.azavern.aviplayer.ui.splash.SplashActivity

/** Maps activity visibility to the process-owned audio controller. */
internal class AppAudioLifecycle(private val audio: AppAudioManager) : Application.ActivityLifecycleCallbacks {
    private val visible = linkedSetOf<Activity>()
    private val players = mutableSetOf<Activity>()

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        ContextCompat.registerReceiver(
            application,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                        audio.onAudioRouteLost()
                    } else {
                        audio.refreshScreenState()
                    }
                }
            },
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
        blockPlayer(activity)
    }

    override fun onActivityPreStarted(activity: Activity) {
        blockPlayer(activity)
    }

    private fun blockPlayer(activity: Activity) {
        if (activity is PlayerActivity && players.add(activity)) publish()
    }

    override fun onActivityStarted(activity: Activity) {
        visible.add(activity)
        publish()
    }

    override fun onActivityResumed(activity: Activity) {
        publish()
    }

    override fun onActivityPostStopped(activity: Activity) {
        // Visible PiP remains STARTED. onStop means the player window is no longer visible,
        // and PlayerActivity has already released the session synchronously.
        visible.remove(activity)
        players.remove(activity)
        publish()
    }

    override fun onActivityDestroyed(activity: Activity) {
        visible.remove(activity)
        players.remove(activity)
        publish()
    }

    private fun publish() {
        val scene = if (players.isNotEmpty()) AudioScene.SILENT else when (visible.lastOrNull()) {
            is SplashActivity -> AudioScene.SPLASH
            is CustomizationActivity -> AudioScene.CUSTOMIZATION
            is HomeActivity -> AudioScene.HOME
            else -> AudioScene.SILENT
        }
        audio.setScene(scene)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
