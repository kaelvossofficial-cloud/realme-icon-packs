package com.tahirlabs.liquidglass.ios.pack

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import com.tahirlabs.liquidglass.ios.pack.wallpaper.AutoWallpaperEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LiquidGlassApp : Application() {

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
                    val settings = AutoWallpaperEngine.settingsFlow(this@LiquidGlassApp).first()
                    AutoWallpaperEngine.syncSchedulingAndWatcher(this@LiquidGlassApp, settings)
                }
                AutoWallpaperEngine.applyWallpaperIfNeeded(this@LiquidGlassApp, force = false)
                AutoWallpaperEngine.refreshAllWidgets(this@LiquidGlassApp)
            }
        }
    }
}
