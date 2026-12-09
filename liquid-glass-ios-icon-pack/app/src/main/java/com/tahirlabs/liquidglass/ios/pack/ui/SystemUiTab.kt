package com.tahirlabs.liquidglass.ios.pack.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tahirlabs.liquidglass.ios.pack.systemui.QuickSettingTileSpec
import com.tahirlabs.liquidglass.ios.pack.systemui.SystemUiSpecs
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SystemUiTab(
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onTogglePreviewNight: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var hudEnabled by remember { mutableStateOf(SystemUiSpecs.isVolumeAccessibilityEnabled(context)) }
    val previewSheet by produceState<Bitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            SystemUiSpecs.loadAssetBitmap(context, "system_ui_preview.png")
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null)
                            Text("Liquid Glass System UI", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(onClick = onTogglePreviewNight) {
                            Text(if (previewNight) "Night Glass" else "Clear Light")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "39 translucent Control Center & Volume HUD assets with real-time RenderEffect glass blur over your wallpaper.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassControlCenterPreviewStrip(previewNight = previewNight, backdrop = backdrop)
                }
            }
        }

        previewSheet?.let { sheet ->
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Control Center & Volume Day/Night Sheet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Image(
                            bitmap = sheet.asImageBitmap(),
                            contentDescription = "Liquid Glass System UI Preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                        Text("Themed Liquid Glass Volume HUD", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hudEnabled) {
                            "Active! Volume keys show your translucent Liquid Glass slider HUD."
                        } else {
                            "Optional Accessibility overlay that renders the Liquid Glass Volume slider when pressing Volume Up/Down."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    onShowMessage("Enable 'Liquid Glass Volume HUD' under Downloaded Apps.")
                                }.onFailure {
                                    onShowMessage("Open Settings -> Accessibility -> Liquid Glass Volume HUD.")
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (hudEnabled) "Manage in Accessibility" else "Enable Volume HUD")
                        }
                        OutlinedButton(
                            onClick = {
                                hudEnabled = SystemUiSpecs.isVolumeAccessibilityEnabled(context)
                                onShowMessage(if (hudEnabled) "Volume HUD is ON." else "Volume HUD is OFF.")
                            },
                        ) {
                            Text("Refresh")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Custom Quick Settings Tiles",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(SystemUiSpecs.TILES, key = { it.id }) { spec ->
            GlassQsTileInstallerRow(
                spec = spec,
                previewNight = previewNight,
                backdrop = backdrop,
                onPin = {
                    SystemUiSpecs.requestAddTile(context, spec, onShowMessage)
                },
            )
        }
    }
}

@Composable
private fun GlassControlCenterPreviewStrip(
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
) {
    val context = LocalContext.current
    val modeDir = if (previewNight) "night" else "day"
    val qsDir = if (previewNight) "night_active" else "day_active"
    val previewNames = remember {
        listOf("wifi.png", "bluetooth.png", "torch.png", "dnd_moon.png", "eye_comfort.png", "shazam.png")
    }
    val sliderTrack by produceState<Bitmap?>(initialValue = null, modeDir) {
        value = withContext(Dispatchers.IO) {
            SystemUiSpecs.loadAssetBitmap(context, "ui_components/$modeDir/volume_slider_track.png")
        }
    }
    val sliderFill by produceState<Bitmap?>(initialValue = null, modeDir) {
        value = withContext(Dispatchers.IO) {
            SystemUiSpecs.loadAssetBitmap(context, "ui_components/$modeDir/volume_slider_fill.png")
        }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(backdrop.brush())
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (previewNight) 0.25f else 0.55f),
                shape = RoundedCornerShape(20.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(
                    if (previewNight) Color(0x550B1220) else Color(0x44FFFFFF),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                previewNames.forEach { file ->
                    val bmp by produceState<Bitmap?>(initialValue = null, qsDir, file) {
                        value = withContext(Dispatchers.IO) {
                            SystemUiSpecs.loadAssetBitmap(context, "qs_icons/$qsDir/$file")
                        }
                    }
                    bmp?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = file,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(19.dp)),
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(13.dp)),
            ) {
                sliderTrack?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                sliderFill?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassQsTileInstallerRow(
    spec: QuickSettingTileSpec,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onPin: () -> Unit,
) {
    val context = LocalContext.current
    val qsDir = if (previewNight) "night_active" else "day_active"
    val bmp by produceState<Bitmap?>(initialValue = null, qsDir, spec.assetName) {
        value = withContext(Dispatchers.IO) {
            SystemUiSpecs.loadAssetBitmap(context, "qs_icons/$qsDir/${spec.assetName}")
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(backdrop.brush()),
            ) {
                bmp?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = spec.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(spec.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onPin) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 4.dp),
                )
                Text("Add")
            }
        }
    }
}
