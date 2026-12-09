package com.tahirlabs.liquidglass.ios.pack.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.data.StretchedTile
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import com.tahirlabs.liquidglass.ios.pack.widgets.ClockGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.CustomHorizontalGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.CustomVerticalGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.FilesGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.GalleryGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.GeminiGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.MusicGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.NotesGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.WeatherGlassWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.widgets.WhatsAppGlassWidgetReceiver

private data class FlagshipGlassWidgetSpec(
    val title: String,
    val subtitle: String,
    val sizeLabel: String,
    val drawableName: String,
    val aspectRatio: Float,
    val receiverClass: Class<*>,
)

private val FLAGSHIP_GLASS_WIDGETS = listOf(
    FlagshipGlassWidgetSpec(
        title = "Clock",
        subtitle = "1x2 Vertical Translucent Glance Tile",
        sizeLabel = "1x2",
        drawableName = "st_clock_1x2",
        aspectRatio = 0.5f,
        receiverClass = ClockGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "My Files",
        subtitle = "1x2 Vertical Translucent Glance Tile",
        sizeLabel = "1x2",
        drawableName = "st_my_files_1x2",
        aspectRatio = 0.5f,
        receiverClass = FilesGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "Notes",
        subtitle = "1x2 Vertical Translucent Glance Tile",
        sizeLabel = "1x2",
        drawableName = "st_notes_realme_1x2",
        aspectRatio = 0.5f,
        receiverClass = NotesGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "Weather",
        subtitle = "1x2 Vertical Translucent Glance Tile",
        sizeLabel = "1x2",
        drawableName = "st_weather_1x2",
        aspectRatio = 0.5f,
        receiverClass = WeatherGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "Gallery / Photos",
        subtitle = "2x1 Horizontal Translucent Glance Tile",
        sizeLabel = "2x1",
        drawableName = "st_photos_realme_2x1",
        aspectRatio = 2f,
        receiverClass = GalleryGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "Music",
        subtitle = "2x1 Horizontal Translucent Glance Tile",
        sizeLabel = "2x1",
        drawableName = "st_music_note_2x1",
        aspectRatio = 2f,
        receiverClass = MusicGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "Gemini",
        subtitle = "2x1 Horizontal Translucent Glance Tile",
        sizeLabel = "2x1",
        drawableName = "st_gemini_2x1",
        aspectRatio = 2f,
        receiverClass = GeminiGlassWidgetReceiver::class.java,
    ),
    FlagshipGlassWidgetSpec(
        title = "WhatsApp",
        subtitle = "2x1 Horizontal Translucent Glance Tile",
        sizeLabel = "2x1",
        drawableName = "st_whatsapp_2x1",
        aspectRatio = 2f,
        receiverClass = WhatsAppGlassWidgetReceiver::class.java,
    ),
)

@Composable
fun WidgetsTab(
    packData: PackData,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var filterMode by remember { mutableStateOf("featured") }
    var query by remember { mutableStateOf("") }

    val filteredAllTiles = remember(packData, filterMode, query) {
        packData.stretchedTiles.filter { tile ->
            val matchOrient = when (filterMode) {
                "1x2" -> tile.orientation == "1x2"
                "2x1" -> tile.orientation == "2x1"
                else -> true
            }
            val matchQuery = query.isBlank() ||
                tile.displayName.contains(query, ignoreCase = true) ||
                tile.appSlug.contains(query, ignoreCase = true)
            matchOrient && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Stretched Liquid Glass Widgets",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Note: Realme's native drag-resize handle stretches only the outer card around a 1x1 icon. Use any tile below (or tap 'Use in Custom 1x2 / 2x1') to place genuine full-bleed translucent 1x2 / 2x1 tiles on your home screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                requestPinWidget(
                                    context = context,
                                    receiverClass = CustomVerticalGlassWidgetReceiver::class.java,
                                    label = "Custom Liquid Glass 1x2",
                                    orientation = "1x2",
                                    drawableName = null,
                                    targetPackages = emptyList(),
                                    onShowMessage = onShowMessage,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Pin Custom 1x2")
                        }
                        OutlinedButton(
                            onClick = {
                                requestPinWidget(
                                    context = context,
                                    receiverClass = CustomHorizontalGlassWidgetReceiver::class.java,
                                    label = "Custom Liquid Glass 2x1",
                                    orientation = "2x1",
                                    drawableName = null,
                                    targetPackages = emptyList(),
                                    onShowMessage = onShowMessage,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Pin Custom 2x1")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterMode == "featured",
                    onClick = { filterMode = "featured" },
                    label = { Text("Flagship 8") },
                )
                FilterChip(
                    selected = filterMode == "1x2",
                    onClick = { filterMode = "1x2" },
                    label = { Text("1x2 Vertical (${packData.stretchedTiles.count { it.orientation == "1x2" }})") },
                )
                FilterChip(
                    selected = filterMode == "2x1",
                    onClick = { filterMode = "2x1" },
                    label = { Text("2x1 Horizontal (${packData.stretchedTiles.count { it.orientation == "2x1" }})") },
                )
            }
        }

        if (filterMode != "featured") {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search Liquid Glass stretched tiles...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (filterMode == "featured") {
            items(FLAGSHIP_GLASS_WIDGETS, key = { it.drawableName }) { spec ->
                FlagshipGlassWidgetCard(
                    spec = spec,
                    previewNight = previewNight,
                    backdrop = backdrop,
                    onPin = {
                        requestPinWidget(
                            context = context,
                            receiverClass = spec.receiverClass,
                            label = spec.title,
                            orientation = spec.sizeLabel,
                            drawableName = null,
                            targetPackages = emptyList(),
                            onShowMessage = onShowMessage,
                        )
                    },
                )
            }
        } else {
            items(filteredAllTiles, key = { it.drawableName }) { tile ->
                StretchedGlassGalleryCard(
                    tile = tile,
                    previewNight = previewNight,
                    backdrop = backdrop,
                    onPinCustom = {
                        val receiver = if (tile.orientation == "1x2") {
                            CustomVerticalGlassWidgetReceiver::class.java
                        } else {
                            CustomHorizontalGlassWidgetReceiver::class.java
                        }
                        requestPinWidget(
                            context = context,
                            receiverClass = receiver,
                            label = "${tile.displayName} (${tile.orientation})",
                            orientation = tile.orientation,
                            drawableName = tile.drawableName,
                            targetPackages = tile.defaultPackages,
                            onShowMessage = onShowMessage,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun FlagshipGlassWidgetCard(
    spec: FlagshipGlassWidgetSpec,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onPin: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previewWidth = if (spec.aspectRatio < 1f) 96.dp else 188.dp
            GlassDrawableImage(
                drawableName = spec.drawableName,
                isNight = previewNight,
                backdrop = backdrop,
                contentDescription = spec.title,
                cornerRadius = 24.dp,
                maxDimPx = 384,
                modifier = Modifier
                    .width(previewWidth)
                    .aspectRatio(spec.aspectRatio),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(spec.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = onPin) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Text("Pin ${spec.sizeLabel}")
                }
            }
        }
    }
}

@Composable
private fun StretchedGlassGalleryCard(
    tile: StretchedTile,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onPinCustom: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isVert = tile.orientation == "1x2"
            GlassDrawableImage(
                drawableName = tile.drawableName,
                isNight = previewNight,
                backdrop = backdrop,
                contentDescription = tile.displayName,
                cornerRadius = 22.dp,
                maxDimPx = 384,
                modifier = Modifier
                    .width(if (isVert) 84.dp else 172.dp)
                    .aspectRatio(if (isVert) 0.5f else 2f),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tile.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${tile.orientation} · ${tile.drawableName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onPinCustom) {
                    Text("Use in Custom ${tile.orientation}")
                }
            }
        }
    }
}

private fun requestPinWidget(
    context: android.content.Context,
    receiverClass: Class<*>,
    label: String,
    orientation: String,
    drawableName: String?,
    targetPackages: List<String>,
    onShowMessage: (String) -> Unit,
) {
    val resolvedPkg = targetPackages.firstOrNull {
        PackRepository.isPackageInstalled(context.packageManager, it)
    } ?: targetPackages.joinToString(",")

    var successCallback: android.app.PendingIntent? = null
    if (!drawableName.isNullOrBlank()) {
        com.tahirlabs.liquidglass.ios.pack.widgets.CustomGlassPendingStore.savePending(
            context = context,
            orientation = orientation,
            drawableName = drawableName,
            targetPackage = resolvedPkg,
            label = label,
        )
        val callbackIntent = android.content.Intent(
            context,
            com.tahirlabs.liquidglass.ios.pack.widgets.PinWidgetSuccessReceiver::class.java,
        ).apply {
            putExtra(
                com.tahirlabs.liquidglass.ios.pack.widgets.PinWidgetSuccessReceiver.EXTRA_DRAWABLE_NAME,
                drawableName,
            )
            putExtra(
                com.tahirlabs.liquidglass.ios.pack.widgets.PinWidgetSuccessReceiver.EXTRA_TARGET_PACKAGE,
                resolvedPkg,
            )
            putExtra(
                com.tahirlabs.liquidglass.ios.pack.widgets.PinWidgetSuccessReceiver.EXTRA_LABEL,
                label,
            )
            putExtra(
                com.tahirlabs.liquidglass.ios.pack.widgets.PinWidgetSuccessReceiver.EXTRA_ORIENTATION,
                orientation,
            )
        }
        val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                android.app.PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
        successCallback = android.app.PendingIntent.getBroadcast(
            context,
            drawableName.hashCode(),
            callbackIntent,
            flags,
        )
    }

    val awm = AppWidgetManager.getInstance(context)
    if (awm.isRequestPinAppWidgetSupported) {
        val provider = ComponentName(context, receiverClass)
        val ok = runCatching { awm.requestPinAppWidget(provider, null, successCallback) }.getOrDefault(false)
        if (ok) {
            onShowMessage("Confirm placing $label on your home screen.")
            return
        }
    }
    onShowMessage("Long-press home screen -> Widgets -> Liquid Glass iOS -> $label.")
}
