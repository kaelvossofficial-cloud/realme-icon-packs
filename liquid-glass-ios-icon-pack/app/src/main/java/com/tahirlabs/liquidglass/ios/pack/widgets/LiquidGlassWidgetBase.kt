package com.tahirlabs.liquidglass.ios.pack.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.tahirlabs.liquidglass.ios.pack.MainActivity
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.wallpaper.AutoWallpaperEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object WidgetActionKeys {
    val CandidatePackages = ActionParameters.Key<String>("candidate_packages")
    val FallbackAction = ActionParameters.Key<String>("fallback_action")
    val FallbackCategory = ActionParameters.Key<String>("fallback_category")
}

abstract class LiquidGlassStretchedWidget(
    private val drawableResId: Int,
    private val label: String,
    private val candidatePackages: List<String>,
    private val fallbackAction: String? = null,
    private val fallbackCategory: String? = null,
) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (isNight, modeBitmap) = withContext(Dispatchers.IO) {
            val night = runCatching {
                val settings = AutoWallpaperEngine.settingsFlow(context).first()
                AutoWallpaperEngine.isNightModeNow(context, settings)
            }.getOrDefault(false)
            val bmp = runCatching {
                val entryName = context.resources.getResourceEntryName(drawableResId)
                PackRepository.loadDrawableBitmapForMode(context, entryName, night, maxDimPx = 420)
            }.getOrNull()
            night to bmp
        }
        val params = actionParametersOf(
            WidgetActionKeys.CandidatePackages to candidatePackages.joinToString(","),
            WidgetActionKeys.FallbackAction to (fallbackAction ?: ""),
            WidgetActionKeys.FallbackCategory to (fallbackCategory ?: ""),
        )
        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(28.dp)
                    .background(Color(if (isNight) 0x330A1324 else 0x22FFFFFF))
                    .clickable(actionRunCallback<LaunchTargetAppAction>(params)),
            ) {
                Image(
                    provider = modeBitmap?.let { ImageProvider(it) } ?: ImageProvider(drawableResId),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(28.dp),
                )
            }
        }
    }
}

class LaunchTargetAppAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val pm = context.packageManager
        val packages = (parameters[WidgetActionKeys.CandidatePackages] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        for (pkg in packages) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(launch) }.onSuccess { return }
            }
        }

        val fallbackAction = parameters[WidgetActionKeys.FallbackAction].orEmpty()
        if (fallbackAction.isNotEmpty()) {
            val intent = Intent(fallbackAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(pm) != null) {
                runCatching { context.startActivity(intent) }.onSuccess { return }
            }
        }

        val fallbackCategory = parameters[WidgetActionKeys.FallbackCategory].orEmpty()
        if (fallbackCategory.isNotEmpty()) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(fallbackCategory)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(pm) != null) {
                runCatching { context.startActivity(intent) }.onSuccess { return }
            }
        }

        val companion = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(companion)
    }
}
