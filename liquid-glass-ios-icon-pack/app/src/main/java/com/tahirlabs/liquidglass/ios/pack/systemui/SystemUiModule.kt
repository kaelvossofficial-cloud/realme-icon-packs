package com.tahirlabs.liquidglass.ios.pack.systemui

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.tahirlabs.liquidglass.ios.pack.R
import com.tahirlabs.liquidglass.ios.pack.wallpaper.AutoWallpaperEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class QuickSettingTileSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetName: String,
    @DrawableRes val iconRes: Int,
    val serviceClass: Class<out TileService>,
)

object SystemUiSpecs {
    val TILES = listOf(
        QuickSettingTileSpec(
            id = "auto_wallpaper",
            title = "Wallpaper Mode",
            subtitle = "Toggle Day ↔ Night bundled wallpaper",
            assetName = "dark_mode.png",
            iconRes = R.drawable.ic_qs_auto_wallpaper,
            serviceClass = AutoWallpaperTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "torch",
            title = "Torch",
            subtitle = "Hardware LED flashlight toggle",
            assetName = "torch.png",
            iconRes = R.drawable.ic_qs_torch,
            serviceClass = TorchTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "dnd",
            title = "Do Not Disturb",
            subtitle = "Quick DND interruption toggle",
            assetName = "dnd_moon.png",
            iconRes = R.drawable.ic_qs_dnd,
            serviceClass = DndTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "focus",
            title = "Focus",
            subtitle = "Open Focus / Digital Wellbeing mode",
            assetName = "focus.png",
            iconRes = R.drawable.ic_qs_focus,
            serviceClass = FocusTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "eye_comfort",
            title = "Eye Comfort",
            subtitle = "Open Realme Eye Comfort / Night Display",
            assetName = "eye_comfort.png",
            iconRes = R.drawable.ic_qs_eye_comfort,
            serviceClass = EyeComfortTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "gt_mode",
            title = "GT / Performance",
            subtitle = "Open Battery & Performance controls",
            assetName = "gt_mode.png",
            iconRes = R.drawable.ic_qs_gt_mode,
            serviceClass = GtModeTileService::class.java,
        ),
        QuickSettingTileSpec(
            id = "screen_record",
            title = "Screen Record",
            subtitle = "Quick Screen Cast / Record tools",
            assetName = "screen_record.png",
            iconRes = R.drawable.ic_qs_screen_record,
            serviceClass = ScreenRecordTileService::class.java,
        ),
    )

    fun loadAssetBitmap(context: Context, path: String): Bitmap? {
        return runCatching {
            context.assets.open(path).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    fun requestAddTile(
        context: Context,
        spec: QuickSettingTileSpec,
        onResult: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sbm = context.getSystemService(StatusBarManager::class.java)
            if (sbm != null) {
                sbm.requestAddTileService(
                    ComponentName(context, spec.serviceClass),
                    spec.title,
                    Icon.createWithResource(context, spec.iconRes),
                    context.mainExecutor,
                ) { resultCode ->
                    val msg = when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            "Added ${spec.title} to your Control Center!"
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            "${spec.title} is already in your Control Center."
                        else ->
                            "Open Control Center edit menu to drag in ${spec.title}."
                    }
                    onResult(msg)
                }
                return
            }
        }
        onResult("Swipe down twice -> Edit Quick Settings -> drag in ${spec.title}.")
    }

    fun isVolumeAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabled.any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == ThemedVolumeAccessibilityService::class.java.name
        }
    }
}

class AutoWallpaperTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val settings = AutoWallpaperEngine.settingsFlow(applicationContext).first()
            val night = AutoWallpaperEngine.isNightModeNow(applicationContext, settings)
            qsTile?.apply {
                state = if (settings.autoSwitchEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                label = if (night) "Night Glass" else "Day Glass"
                updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val settings = AutoWallpaperEngine.settingsFlow(applicationContext).first()
            val nextMode = if (settings.lastAppliedMode == "night") "day" else "night"
            AutoWallpaperEngine.applyWallpaperIfNeeded(applicationContext, force = true, overrideMode = nextMode)
            qsTile?.apply {
                state = Tile.STATE_ACTIVE
                label = if (nextMode == "night") "Night Glass" else "Day Glass"
                updateTile()
            }
        }
    }
}

class TorchTileService : TileService() {
    private var torchEnabled = false
    private val cameraId: String? by lazy {
        val cm = getSystemService(CameraManager::class.java)
        cm?.cameraIdList?.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) {
                torchEnabled = enabled
                qsTile?.apply {
                    state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    updateTile()
                }
            }
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        runCatching {
            getSystemService(CameraManager::class.java)?.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        }
    }

    override fun onStopListening() {
        runCatching { getSystemService(CameraManager::class.java)?.unregisterTorchCallback(callback) }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val id = cameraId ?: return
        runCatching {
            val next = !torchEnabled
            getSystemService(CameraManager::class.java)?.setTorchMode(id, next)
            torchEnabled = next
            qsTile?.apply {
                state = if (next) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }
}

class DndTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val nm = getSystemService(NotificationManager::class.java)
        val active = nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivityAndCollapseIfSupported(intent)
            return
        }
        val active = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val next = if (active) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        }
        nm.setInterruptionFilter(next)
        qsTile?.apply {
            state = if (!active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }
}

class FocusTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val zenIntent = Intent("android.settings.ZEN_MODE_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapseIfSupported(zenIntent)
    }
}

class EyeComfortTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(Settings.ACTION_NIGHT_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapseIfSupported(intent)
    }
}

class GtModeTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapseIfSupported(intent)
    }
}

class ScreenRecordTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapseIfSupported(intent)
    }
}

@Suppress("DEPRECATION")
private fun TileService.startActivityAndCollapseIfSupported(intent: Intent) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = android.app.PendingIntent.getActivity(
                this,
                0,
                intent,
                android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            startActivityAndCollapse(intent)
        }
    }.onFailure {
        val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(fallback) }
    }
}

class ThemedVolumeAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var overlayView: LinearLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private val dismissRunnable = Runnable { removeOverlay() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WindowManager::class.java)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        removeOverlay()
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    adjustAndShowHud(AudioManager.ADJUST_RAISE)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    adjustAndShowHud(AudioManager.ADJUST_LOWER)
                    return true
                }
            }
        }
        return super.onKeyEvent(event)
    }

    private fun adjustAndShowHud(direction: Int) {
        val am = getSystemService(AudioManager::class.java) ?: return
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        showVolumeHud(current, max)
    }

    private fun showVolumeHud(current: Int, max: Int) {
        val wm = windowManager ?: return
        removeOverlay()

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val modeDir = if (isNight) "night" else "day"
        val qsDir = if (isNight) "night_active" else "day_active"

        val density = resources.displayMetrics.density
        val dp = { v: Int -> (v * density).toInt() }

        val trackBmp = SystemUiSpecs.loadAssetBitmap(this, "ui_components/$modeDir/volume_slider_track.png")
        val fillBmp = SystemUiSpecs.loadAssetBitmap(this, "ui_components/$modeDir/volume_slider_fill.png")
        val moreBmp = SystemUiSpecs.loadAssetBitmap(this, "ui_components/$modeDir/volume_more_button.png")
        val speakerBmp = SystemUiSpecs.loadAssetBitmap(this, "qs_icons/$qsDir/volume_speaker.png")

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(26).toFloat()
            setColor(if (isNight) 0xCC0B1220.toInt() else 0xCCF2F6FC.toInt())
            setStroke(dp(1), if (isNight) 0x55DCE6FF else 0x88FFFFFF.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = bgDrawable
        }

        val sliderHeight = dp(148)
        val sliderWidth = dp(52)
        val fraction = (current.toFloat() / max.toFloat()).coerceIn(0.08f, 1f)

        val sliderBox = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(sliderWidth, sliderHeight)
        }
        trackBmp?.let { bmp ->
            sliderBox.addView(
                ImageView(this).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.FIT_XY
                    layoutParams = FrameLayout.LayoutParams(sliderWidth, sliderHeight)
                },
            )
        }
        fillBmp?.let { bmp ->
            val fillHeight = (sliderHeight * fraction).toInt().coerceAtLeast(dp(18))
            sliderBox.addView(
                ImageView(this).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.FIT_XY
                    layoutParams = FrameLayout.LayoutParams(sliderWidth, fillHeight, Gravity.BOTTOM)
                },
            )
        }
        speakerBmp?.let { bmp ->
            sliderBox.addView(
                ImageView(this).apply {
                    setImageBitmap(bmp)
                    layoutParams = FrameLayout.LayoutParams(dp(28), dp(28), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                        bottomMargin = dp(10)
                    }
                },
            )
        }
        root.addView(sliderBox)

        val pctLabel = TextView(this).apply {
            text = "${(current * 100 / max)}%"
            textSize = 11f
            setTextColor(if (isNight) 0xFFE9F0FF.toInt() else 0xFF0F1A2E.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(6))
        }
        root.addView(pctLabel)

        moreBmp?.let { bmp ->
            root.addView(
                ImageView(this).apply {
                    setImageBitmap(bmp)
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(28))
                    setOnClickListener {
                        removeOverlay()
                        runCatching {
                            startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                },
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(14)
        }

        runCatching {
            wm.addView(root, params)
            overlayView = root
            handler.removeCallbacks(dismissRunnable)
            handler.postDelayed(dismissRunnable, 2200L)
        }
    }

    private fun removeOverlay() {
        handler.removeCallbacks(dismissRunnable)
        overlayView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        overlayView = null
    }
}
