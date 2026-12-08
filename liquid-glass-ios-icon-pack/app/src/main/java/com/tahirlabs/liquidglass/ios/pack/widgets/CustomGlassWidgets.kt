package com.tahirlabs.liquidglass.ios.pack.widgets

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.tahirlabs.liquidglass.ios.pack.R

object CustomWidgetPrefsKeys {
    val DrawableName = stringPreferencesKey("st_drawable_name")
    val TargetPackage = stringPreferencesKey("target_package")
    val Label = stringPreferencesKey("tile_label")
}

abstract class CustomGlassGlanceWidget(
    private val defaultDrawableRes: Int,
    private val defaultLabel: String,
    private val defaultPackage: String,
) : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val drawableName = prefs[CustomWidgetPrefsKeys.DrawableName]
            val targetPackage = prefs[CustomWidgetPrefsKeys.TargetPackage] ?: defaultPackage
            val label = prefs[CustomWidgetPrefsKeys.Label] ?: defaultLabel

            val resId = if (!drawableName.isNullOrBlank()) {
                val resolved = context.resources.getIdentifier(
                    drawableName,
                    "drawable",
                    context.packageName,
                )
                if (resolved != 0) resolved else defaultDrawableRes
            } else {
                defaultDrawableRes
            }

            val params = actionParametersOf(
                WidgetActionKeys.CandidatePackages to targetPackage,
            )

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(28.dp)
                    .background(ImageProvider(R.drawable.bg_glass_widget_frost))
                    .clickable(actionRunCallback<LaunchTargetAppAction>(params)),
            ) {
                Image(
                    provider = ImageProvider(resId),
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

class CustomVerticalGlassWidget : CustomGlassGlanceWidget(
    defaultDrawableRes = R.drawable.st_clock_1x2,
    defaultLabel = "Custom Liquid Glass 1x2 Tile",
    defaultPackage = "com.coloros.alarmclock",
)

class CustomVerticalGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CustomVerticalGlassWidget()
}

class CustomHorizontalGlassWidget : CustomGlassGlanceWidget(
    defaultDrawableRes = R.drawable.st_music_note_2x1,
    defaultLabel = "Custom Liquid Glass 2x1 Tile",
    defaultPackage = "com.heytap.music",
)

class CustomHorizontalGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CustomHorizontalGlassWidget()
}
