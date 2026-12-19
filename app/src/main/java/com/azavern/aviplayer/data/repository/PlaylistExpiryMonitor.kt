package com.azavern.aviplayer.data.repository

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** One foreground timer; persisted deadlines are checked again after process death. */
@Singleton
class PlaylistExpiryMonitor @Inject constructor(private val playlists: PlaylistRepository) : Application.ActivityLifecycleCallbacks {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val visible = mutableSetOf<Activity>()
    private var timer: Job? = null

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        ContextCompat.registerReceiver(application, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { restart() }
        }, IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun restart() {
        timer?.cancel()
        if (visible.isEmpty()) return
        timer = scope.launch {
            while (true) {
                try {
                    playlists.removeExpiredPlaylists()
                    playlists.observeExpiry().collectLatest { deadline ->
                        if (deadline != null) {
                            delay((deadline - System.currentTimeMillis()).coerceAtLeast(1L))
                            playlists.removeExpiredPlaylists()
                        }
                    }
                } catch (error: android.database.SQLException) {
                    Log.e("PlaylistExpiry", "Unable to check playlist expiry", error)
                    delay(30_000L)
                }
            }
        }
    }

    override fun onActivityStarted(activity: Activity) { visible.add(activity); restart() }
    override fun onActivityResumed(activity: Activity) { restart() }
    override fun onActivityStopped(activity: Activity) { visible.remove(activity); restart() }
    override fun onActivityDestroyed(activity: Activity) { visible.remove(activity); restart() }
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
