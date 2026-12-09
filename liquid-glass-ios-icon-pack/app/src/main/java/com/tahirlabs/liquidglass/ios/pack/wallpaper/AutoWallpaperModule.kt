package com.tahirlabs.liquidglass.ios.pack.wallpaper

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.WallpaperManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import com.tahirlabs.liquidglass.ios.pack.MainActivity
import com.tahirlabs.liquidglass.ios.pack.R
import com.tahirlabs.liquidglass.ios.pack.widgets.ClockGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.CustomHorizontalGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.CustomVerticalGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.FilesGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.GalleryGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.GeminiGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.MusicGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.NotesGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.WeatherGlassWidget
import com.tahirlabs.liquidglass.ios.pack.widgets.WhatsAppGlassWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

private val Context.wallpaperDataStore by preferencesDataStore(name = "liquid_glass_auto_wallpaper")

enum class WallpaperTarget(val label: String, val flags: Int) {
    BOTH("Both", WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
    HOME("Home", WallpaperManager.FLAG_SYSTEM),
    LOCK("Lock", WallpaperManager.FLAG_LOCK),
}

data class WallpaperPair(
    val id: String,
    val name: String,
    val dayFile: String,
    val nightFile: String,
    val recommendedPack: String,
    val dayAccent: String,
    val nightAccent: String,
    val description: String,
)

data class AutoWallpaperSettings(
    val selectedPairId: String = "deep_astronaut",
    val autoSwitchEnabled: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val dayStartMinutes: Int = 6 * 60 + 30,
    val nightStartMinutes: Int = 18 * 60 + 30,
    val target: WallpaperTarget = WallpaperTarget.BOTH,
    val lastAppliedPairId: String = "",
    val lastAppliedMode: String = "",
    val watcherRunning: Boolean = false,
)

object AutoWallpaperKeys {
    val SELECTED_PAIR_ID = stringPreferencesKey("selected_pair_id")
    val AUTO_SWITCH_ENABLED = booleanPreferencesKey("auto_switch_enabled")
    val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
    val DAY_START_MINUTES = intPreferencesKey("day_start_minutes")
    val NIGHT_START_MINUTES = intPreferencesKey("night_start_minutes")
    val TARGET_SURFACE = stringPreferencesKey("target_surface")
    val LAST_APPLIED_PAIR_ID = stringPreferencesKey("last_applied_pair_id")
    val LAST_APPLIED_MODE = stringPreferencesKey("last_applied_mode")
    val WATCHER_RUNNING = booleanPreferencesKey("watcher_running")
}

object AutoWallpaperEngine {
    const val ACTION_SCHEDULE_TICK = "com.tahirlabs.liquidglass.ios.pack.ACTION_WALLPAPER_TICK"
    private const val JOB_ID = 5201
    private const val CHANNEL_ID = "liquid_glass_auto_wallpaper_channel"
    private const val NOTIF_ID = 5202

    fun settingsFlow(context: Context): Flow<AutoWallpaperSettings> =
        context.wallpaperDataStore.data.map { prefs ->
            AutoWallpaperSettings(
                selectedPairId = prefs[AutoWallpaperKeys.SELECTED_PAIR_ID] ?: "deep_astronaut",
                autoSwitchEnabled = prefs[AutoWallpaperKeys.AUTO_SWITCH_ENABLED] ?: true,
                scheduleEnabled = prefs[AutoWallpaperKeys.SCHEDULE_ENABLED] ?: false,
                dayStartMinutes = prefs[AutoWallpaperKeys.DAY_START_MINUTES] ?: (6 * 60 + 30),
                nightStartMinutes = prefs[AutoWallpaperKeys.NIGHT_START_MINUTES] ?: (18 * 60 + 30),
                target = runCatching {
                    WallpaperTarget.valueOf(prefs[AutoWallpaperKeys.TARGET_SURFACE] ?: WallpaperTarget.BOTH.name)
                }.getOrDefault(WallpaperTarget.BOTH),
                lastAppliedPairId = prefs[AutoWallpaperKeys.LAST_APPLIED_PAIR_ID].orEmpty(),
                lastAppliedMode = prefs[AutoWallpaperKeys.LAST_APPLIED_MODE].orEmpty(),
                watcherRunning = prefs[AutoWallpaperKeys.WATCHER_RUNNING] ?: false,
            )
        }

    fun loadPairs(context: Context): List<WallpaperPair> {
        val raw = context.assets.open("wallpapers/wallpaper_pairs.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("pairs")
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    WallpaperPair(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        dayFile = obj.getString("day_file"),
                        nightFile = obj.getString("night_file"),
                        recommendedPack = obj.optString("recommended_pack", "both"),
                        dayAccent = obj.optString("day_accent", "#48B8FF"),
                        nightAccent = obj.optString("night_accent", "#1E5AA8"),
                        description = obj.optString("description", ""),
                    ),
                )
            }
        }
    }

    fun loadPairThumbnail(context: Context, assetPath: String, maxDimPx: Int = 540): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimPx, maxDimPx)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }

    fun isNightModeNow(context: Context, settings: AutoWallpaperSettings): Boolean {
        if (!settings.scheduleEnabled) {
            return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dayStart = settings.dayStartMinutes
        val nightStart = settings.nightStartMinutes
        val isDay = if (dayStart < nightStart) {
            nowMinutes in dayStart until nightStart
        } else {
            nowMinutes >= dayStart || nowMinutes < nightStart
        }
        return !isDay
    }

    suspend fun updateSettings(
        context: Context,
        transform: (MutablePreferences) -> Unit,
    ) {
        context.wallpaperDataStore.edit(transform)
    }

    suspend fun applyWallpaperIfNeeded(
        context: Context,
        force: Boolean = false,
        overridePairId: String? = null,
        overrideMode: String? = null,
    ): String = withContext(Dispatchers.IO) {
        val settings = settingsFlow(context).first()
        if (!force && !settings.autoSwitchEnabled && overrideMode == null && overridePairId == null) {
            return@withContext "Auto-switch paused"
        }
        val pairs = loadPairs(context)
        val targetPairId = overridePairId ?: settings.selectedPairId
        val pair = pairs.firstOrNull { it.id == targetPairId } ?: pairs.firstOrNull()
            ?: return@withContext "No bundled wallpaper pairs found"

        val mode = overrideMode ?: if (isNightModeNow(context, settings)) "night" else "day"
        if (!force && settings.lastAppliedPairId == pair.id && settings.lastAppliedMode == mode) {
            return@withContext "Already active (${pair.name} · ${mode.uppercase(Locale.US)})"
        }

        val assetPath = if (mode == "night") pair.nightFile else pair.dayFile
        val bmp = decodeScaledCenterCrop(context, assetPath)
            ?: return@withContext "Failed to decode wallpaper $assetPath"

        val wm = WallpaperManager.getInstance(context)
        val ok = runCatching {
            wm.setBitmap(bmp, null, true, settings.target.flags)
            true
        }.getOrDefault(false)

        if (!ok) {
            return@withContext "WallpaperManager refused update"
        }

        context.wallpaperDataStore.edit { prefs ->
            prefs[AutoWallpaperKeys.SELECTED_PAIR_ID] = pair.id
            prefs[AutoWallpaperKeys.LAST_APPLIED_PAIR_ID] = pair.id
            prefs[AutoWallpaperKeys.LAST_APPLIED_MODE] = mode
        }

        refreshAllWidgets(context)
        "Applied ${pair.name} (${mode.uppercase(Locale.US)} -> ${settings.target.label})"
    }

    suspend fun refreshAllWidgets(context: Context) {
        runCatching { ClockGlassWidget().updateAll(context) }
        runCatching { FilesGlassWidget().updateAll(context) }
        runCatching { NotesGlassWidget().updateAll(context) }
        runCatching { WeatherGlassWidget().updateAll(context) }
        runCatching { GalleryGlassWidget().updateAll(context) }
        runCatching { MusicGlassWidget().updateAll(context) }
        runCatching { GeminiGlassWidget().updateAll(context) }
        runCatching { WhatsAppGlassWidget().updateAll(context) }
        runCatching { CustomVerticalGlassWidget().updateAll(context) }
        runCatching { CustomHorizontalGlassWidget().updateAll(context) }
    }

    fun syncSchedulingAndWatcher(context: Context, settings: AutoWallpaperSettings) {
        scheduleFallbackJob(context, settings.autoSwitchEnabled)
        if (settings.autoSwitchEnabled && settings.scheduleEnabled) {
            scheduleNextAlarm(context, settings)
        } else {
            cancelScheduledAlarm(context)
        }
        if (settings.autoSwitchEnabled && settings.watcherRunning) {
            startWatcherService(context)
        }
    }

    fun startWatcherService(context: Context) {
        val intent = Intent(context, AutoWallpaperForegroundService::class.java)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun stopWatcherService(context: Context) {
        context.stopService(Intent(context, AutoWallpaperForegroundService::class.java))
    }

    private fun scheduleFallbackJob(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            return
        }
        val info = JobInfo.Builder(JOB_ID, ComponentName(context, WallpaperSyncJobService::class.java))
            .setPeriodic(15 * 60 * 1000L)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(info) }
    }

    private fun scheduleNextAlarm(context: Context, settings: AutoWallpaperSettings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = Calendar.getInstance()
        val nextDay = nextOccurrenceMillis(now, settings.dayStartMinutes)
        val nextNight = nextOccurrenceMillis(now, settings.nightStartMinutes)
        val triggerAt = minOf(nextDay, nextNight)

        val intent = Intent(context, ThemeChangeReceiver::class.java).apply {
            action = ACTION_SCHEDULE_TICK
        }
        val pi = PendingIntent.getBroadcast(
            context,
            5203,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    private fun cancelScheduledAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ThemeChangeReceiver::class.java).apply {
            action = ACTION_SCHEDULE_TICK
        }
        val pi = PendingIntent.getBroadcast(
            context,
            5203,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) alarmManager.cancel(pi)
    }

    private fun nextOccurrenceMillis(now: Calendar, minutesOfDay: Int): Long {
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 1000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    private fun decodeScaledCenterCrop(context: Context, assetPath: String): Bitmap? {
        val (targetW, targetH) = getDisplayDimensions(context)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, targetW, targetH)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val scale = maxOf(targetW.toFloat() / decoded.width, targetH.toFloat() / decoded.height)
        val scaledW = (decoded.width * scale).toInt().coerceAtLeast(targetW)
        val scaledH = (decoded.height * scale).toInt().coerceAtLeast(targetH)
        val scaled = if (scaledW != decoded.width || scaledH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, scaledW, scaledH, true)
        } else {
            decoded
        }
        val cropX = ((scaled.width - targetW) / 2).coerceAtLeast(0)
        val cropY = ((scaled.height - targetH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(
            scaled,
            cropX,
            cropY,
            targetW.coerceAtMost(scaled.width),
            targetH.coerceAtMost(scaled.height),
        )
    }

    @Suppress("DEPRECATION")
    private fun getDisplayDimensions(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(WindowManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            bounds.width().coerceAtLeast(1080) to bounds.height().coerceAtLeast(2400)
        } else {
            val metrics = DisplayMetrics()
            wm.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels.coerceAtLeast(1080) to metrics.heightPixels.coerceAtLeast(2400)
        }
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun buildNotification(context: Context): Notification {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Liquid Glass Day/Night Wallpaper Sync",
                    NotificationManager.IMPORTANCE_MIN,
                ),
            )
        }
        val launchPi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setContentTitle("Liquid Glass Day/Night Sync")
            .setContentText("Watching Dark/Light Mode for automatic wallpaper & tile updates")
            .setSmallIcon(R.drawable.ic_qs_auto_wallpaper)
            .setContentIntent(launchPi)
            .setOngoing(true)
            .build()
    }

    const val FOREGROUND_NOTIF_ID = NOTIF_ID
}

class ThemeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val settings = AutoWallpaperEngine.settingsFlow(context).first()
                AutoWallpaperEngine.applyWallpaperIfNeeded(context, force = false)
                AutoWallpaperEngine.refreshAllWidgets(context)
                AutoWallpaperEngine.syncSchedulingAndWatcher(context, settings)
            }
            pending.finish()
        }
    }
}

class WallpaperSyncJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                AutoWallpaperEngine.applyWallpaperIfNeeded(applicationContext, force = false)
                AutoWallpaperEngine.refreshAllWidgets(applicationContext)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}

class AutoWallpaperForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val configReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch {
                runCatching {
                    AutoWallpaperEngine.applyWallpaperIfNeeded(context, force = false)
                    AutoWallpaperEngine.refreshAllWidgets(context)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val notif = AutoWallpaperEngine.buildNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                AutoWallpaperEngine.FOREGROUND_NOTIF_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(AutoWallpaperEngine.FOREGROUND_NOTIF_ID, notif)
        }
        val filter = IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED)
        ContextCompat.registerReceiver(this, configReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            runCatching {
                AutoWallpaperEngine.applyWallpaperIfNeeded(applicationContext, force = false)
                AutoWallpaperEngine.refreshAllWidgets(applicationContext)
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scope.launch {
            runCatching {
                AutoWallpaperEngine.applyWallpaperIfNeeded(applicationContext, force = false)
                AutoWallpaperEngine.refreshAllWidgets(applicationContext)
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(configReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
