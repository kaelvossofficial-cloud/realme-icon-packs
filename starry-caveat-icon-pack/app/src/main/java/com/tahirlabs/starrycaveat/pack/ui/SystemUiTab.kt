package com.tahirlabs.starrycaveat.pack.ui

import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tahirlabs.starrycaveat.pack.systemui.QuickSettingTileSpec
import com.tahirlabs.starrycaveat.pack.systemui.SystemUiSpecs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SystemUiTab(
    previewNight: Boolean,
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
                            Text("Starry System UI", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(onClick = onTogglePreviewNight) {
                            Text(if (previewNight) "Night HUD" else "Day HUD")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "39 Quick Settings & Volume HUD assets bundled in Day (#F5E9CE) & Night (#0E1E38) states. Add custom Quick Settings tiles below with 1 tap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))

                    // Live Component Interactive Strip
                    ControlCenterPreviewStrip(previewNight = previewNight)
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
                            contentDescription = "System UI Day & Night Preview",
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
                        Text("Themed Volume Panel HUD", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hudEnabled) {
                            "Active! Volume keys display your Starry Caveat Day/Night slider overlay."
                        } else {
                            "Optional Accessibility overlay that renders the Starry Caveat Volume slider when pressing Volume Up/Down."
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
                                    onShowMessage("Enable 'Starry Caveat Volume HUD' under Downloaded Apps.")
                                }.onFailure {
                                    onShowMessage("Open Settings -> Accessibility -> Starry Caveat Volume HUD.")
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
            QsTileInstallerRow(
                spec = spec,
                previewNight = previewNight,
                onPin = {
                    SystemUiSpecs.requestAddTile(context, spec, onShowMessage)
                },
            )
        }
    }
}

@Composable
private fun ControlCenterPreviewStrip(previewNight: Boolean) {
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

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (previewNight) Color(0xFF0E1E38) else Color(0xFFF5E9CE),
        modifier = Modifier.fillMaxWidth(),
    ) {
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
private fun QsTileInstallerRow(
    spec: QuickSettingTileSpec,
    previewNight: Boolean,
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
                    .background(MaterialTheme.colorScheme.surfaceVariant),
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
