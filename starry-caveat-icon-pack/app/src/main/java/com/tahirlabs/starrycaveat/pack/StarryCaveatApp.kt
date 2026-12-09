package com.tahirlabs.starrycaveat.pack

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import com.tahirlabs.starrycaveat.pack.wallpaper.AutoWallpaperEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class StarryCaveatApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val systemSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            triggerDayNightSync()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(this, systemSyncReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        triggerDayNightSync(syncScheduler = true)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        triggerDayNightSync()
    }

    fun triggerDayNightSync(syncScheduler: Boolean = false) {
        appScope.launch {
            runCatching {
                if (syncScheduler) {
                    val settings = AutoWallpaperEngine.settingsFlow(this@StarryCaveatApp).first()
                    AutoWallpaperEngine.syncSchedulingAndWatcher(this@StarryCaveatApp, settings)
                }
                AutoWallpaperEngine.applyWallpaperIfNeeded(this@StarryCaveatApp, force = false)
                AutoWallpaperEngine.refreshAllWidgets(this@StarryCaveatApp)
            }
        }
    }
}
