package com.tahirlabs.liquidglass.ios.pack

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tahirlabs.liquidglass.ios.pack.data.PackIcon
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.theme.LiquidGlassTheme
import com.tahirlabs.liquidglass.ios.pack.ui.MainScreen

class MainActivity : ComponentActivity() {

    private val pickerActions = setOf(
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "com.oppo.launcher.icons.ACTION_PICK_ICON",
        "com.oplus.launcher.icons.ACTION_PICK_ICON",
        "com.realme.launcher.icons.ACTION_PICK_ICON",
        "net.oneplus.launcher.icons.ACTION_PICK_ICON",
        "com.android.launcher.icons.ACTION_PICK_ICON",
        "com.phonemetra.turbo.launcher.icons.ACTION_PICK_ICON",
        Intent.ACTION_PICK,
        Intent.ACTION_GET_CONTENT,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as? LiquidGlassApp)?.triggerDayNightSync(syncScheduler = true)

        val isPickerMode = intent?.action in pickerActions

        setContent {
            val systemDark = isSystemInDarkTheme()
            var previewNight by rememberSaveable(systemDark) { mutableStateOf(systemDark) }

            LiquidGlassTheme(darkTheme = previewNight) {
                MainScreen(
                    previewNight = previewNight,
                    onTogglePreviewNight = { previewNight = !previewNight },
                    isPickerMode = isPickerMode,
                    onPickIcon = { icon ->
                        returnPickedIcon(icon, previewNight)
                    },
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun returnPickedIcon(icon: PackIcon, isNight: Boolean) {
        val bitmap = PackRepository.loadDrawableBitmapForMode(
            context = this,
            drawableName = icon.drawableName,
            isNight = isNight,
            maxDimPx = 256,
        )
        val resId = resources.getIdentifier(icon.drawableName, "drawable", packageName)
        val result = Intent().apply {
            if (bitmap != null) {
                putExtra(Intent.EXTRA_SHORTCUT_ICON, bitmap)
                putExtra("icon", bitmap)
            }
            if (resId != 0) {
                putExtra(
                    Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                    Intent.ShortcutIconResource.fromContext(this@MainActivity, resId),
                )
            }
        }
        setResult(Activity.RESULT_OK, result)
        finish()
    }
}
