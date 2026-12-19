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
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** One foreground timer; persisted deadlines are checked again after process death. */
@Singleton
class PlaylistExpiryMonitor @Inject constructor(private val playlists: PlaylistRepository, private val scanner: com.azavern.aviplayer.data.source.FileScannerDataSource) : Application.ActivityLifecycleCallbacks {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val visible = mutableSetOf<Activity>()
    private var timer: Job? = null

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        scope.launch {
            scanner.observeChanges().retryWhen { error, _ ->
                if (error is SecurityException || error is java.io.IOException) {
                    Log.w("PlaylistExpiry", "Media observer unavailable")
                    delay(30_000L)
                    true
                } else false
            }.collectLatest {
                delay(500L)
                if (visible.isNotEmpty()) restart()
            }
        }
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
                    playlists.refreshToday()
                    playlists.observeExpiry().collectLatest { deadline ->
                        val midnight = java.time.LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        delay((minOf(deadline ?: midnight, midnight) - System.currentTimeMillis()).coerceAtLeast(1L))
                        playlists.removeExpiredPlaylists()
                        playlists.refreshToday()
                        restart()
                    }
                } catch (error: android.database.SQLException) {
                    Log.e("PlaylistExpiry", "Unable to check playlist expiry", error)
                    delay(30_000L)
                } catch (_: SecurityException) {
                    Log.w("PlaylistExpiry", "Media access unavailable")
                    delay(30_000L)
                } catch (_: java.io.IOException) {
                    Log.w("PlaylistExpiry", "Media provider unavailable")
                    delay(30_000L)
                }
            }
        }
    }

    override fun onActivityStarted(activity: Activity) { val entering = visible.isEmpty(); visible.add(activity); if (entering) restart() }
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) { visible.remove(activity); if (visible.isEmpty()) timer?.cancel() }
    override fun onActivityDestroyed(activity: Activity) { visible.remove(activity); if (visible.isEmpty()) timer?.cancel() }
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
