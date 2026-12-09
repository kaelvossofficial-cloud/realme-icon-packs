package com.tahirlabs.starrycaveat.pack.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tahirlabs.starrycaveat.pack.wallpaper.AutoWallpaperEngine
import com.tahirlabs.starrycaveat.pack.wallpaper.AutoWallpaperKeys
import com.tahirlabs.starrycaveat.pack.wallpaper.AutoWallpaperSettings
import com.tahirlabs.starrycaveat.pack.wallpaper.WallpaperPair
import com.tahirlabs.starrycaveat.pack.wallpaper.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun WallpapersTab(
    previewNight: Boolean,
    onTogglePreviewNight: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by AutoWallpaperEngine.settingsFlow(context)
        .collectAsState(initial = AutoWallpaperSettings())
    val pairs = remember { AutoWallpaperEngine.loadPairs(context) }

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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null)
                            Text("Auto Day/Night Wallpapers", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(onClick = onTogglePreviewNight) {
                            Text(if (previewNight) "Night" else "Day")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "3 dual-state wallpaper pairs that adapt automatically when Realme Dark Mode toggles or on your custom schedule.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (settings.lastAppliedPairId.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Last Applied: ${settings.lastAppliedPairId} (${settings.lastAppliedMode.uppercase(Locale.US)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Switch with System Dark Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (settings.scheduleEnabled) {
                                    "Using custom schedule (${formatMinutes(settings.dayStartMinutes)} / ${formatMinutes(settings.nightStartMinutes)})"
                                } else {
                                    "Following Realme UI Dark / Light Mode"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.autoSwitchEnabled,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    AutoWallpaperEngine.updateSettings(context) {
                                        it[AutoWallpaperKeys.AUTO_SWITCH_ENABLED] = checked
                                    }
                                    val updated = settings.copy(autoSwitchEnabled = checked)
                                    AutoWallpaperEngine.syncSchedulingAndWatcher(context, updated)
                                    if (checked) {
                                        onShowMessage(AutoWallpaperEngine.applyWallpaperIfNeeded(context, force = true))
                                    }
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Background Config Watcher", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Instant switch when toggling Control Center Dark Mode",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.watcherRunning,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    AutoWallpaperEngine.updateSettings(context) {
                                        it[AutoWallpaperKeys.WATCHER_RUNNING] = checked
                                    }
                                    if (checked) {
                                        AutoWallpaperEngine.startWatcherService(context)
                                        onShowMessage("Live Dark Mode watcher enabled.")
                                    } else {
                                        AutoWallpaperEngine.stopWatcherService(context)
                                        onShowMessage("Live watcher paused (15-min Job fallback remains active).")
                                    }
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Apply Target Surface", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperTarget.entries.forEach { target ->
                            FilterChip(
                                selected = settings.target == target,
                                onClick = {
                                    scope.launch {
                                        AutoWallpaperEngine.updateSettings(context) {
                                            it[AutoWallpaperKeys.TARGET_SURFACE] = target.name
                                        }
                                        onShowMessage("Target set to ${target.label}.")
                                    }
                                },
                                label = { Text(target.label) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null)
                            Text("Custom Sunrise / Sunset Override", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = settings.scheduleEnabled,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    AutoWallpaperEngine.updateSettings(context) {
                                        it[AutoWallpaperKeys.SCHEDULE_ENABLED] = checked
                                    }
                                    AutoWallpaperEngine.syncSchedulingAndWatcher(
                                        context,
                                        settings.copy(scheduleEnabled = checked),
                                    )
                                }
                            },
                        )
                    }

                    if (settings.scheduleEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = (settings.dayStartMinutes + 30) % (24 * 60)
                                    scope.launch {
                                        AutoWallpaperEngine.updateSettings(context) {
                                            it[AutoWallpaperKeys.DAY_START_MINUTES] = next
                                        }
                                        AutoWallpaperEngine.syncSchedulingAndWatcher(
                                            context,
                                            settings.copy(dayStartMinutes = next),
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Day: ${formatMinutes(settings.dayStartMinutes)}")
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = (settings.nightStartMinutes + 30) % (24 * 60)
                                    scope.launch {
                                        AutoWallpaperEngine.updateSettings(context) {
                                            it[AutoWallpaperKeys.NIGHT_START_MINUTES] = next
                                        }
                                        AutoWallpaperEngine.syncSchedulingAndWatcher(
                                            context,
                                            settings.copy(nightStartMinutes = next),
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Night: ${formatMinutes(settings.nightStartMinutes)}")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val batteryIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(batteryIntent) }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }.onFailure {
                                    onShowMessage("Open Settings -> Battery -> Unrestricted for Starry Caveat.")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text("Allow Auto-Launch & Unrestricted Battery (Realme UI)")
                    }
                }
            }
        }

        items(pairs, key = { it.id }) { pair ->
            WallpaperPairCard(
                pair = pair,
                isActive = settings.selectedPairId == pair.id,
                previewNight = previewNight,
                onApplyPair = { modeOverride ->
                    scope.launch {
                        AutoWallpaperEngine.updateSettings(context) {
                            it[AutoWallpaperKeys.SELECTED_PAIR_ID] = pair.id
                        }
                        val result = AutoWallpaperEngine.applyWallpaperIfNeeded(
                            context = context,
                            force = true,
                            overridePairId = pair.id,
                            overrideMode = modeOverride,
                        )
                        onShowMessage(result)
                    }
                },
            )
        }
    }
}

@Composable
private fun WallpaperPairCard(
    pair: WallpaperPair,
    isActive: Boolean,
    previewNight: Boolean,
    onApplyPair: (String?) -> Unit,
) {
    val context = LocalContext.current
    val dayBmp by produceState<Bitmap?>(initialValue = null, pair.dayFile) {
        value = withContext(Dispatchers.IO) {
            AutoWallpaperEngine.loadPairThumbnail(context, pair.dayFile)
        }
    }
    val nightBmp by produceState<Bitmap?>(initialValue = null, pair.nightFile) {
        value = withContext(Dispatchers.IO) {
            AutoWallpaperEngine.loadPairThumbnail(context, pair.nightFile)
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isActive) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pair.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        pair.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isActive) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Active pair",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PairThumb(
                    label = "Day",
                    bmp = dayBmp,
                    highlighted = !previewNight,
                    accentHex = pair.dayAccent,
                    onClick = { onApplyPair("day") },
                    modifier = Modifier.weight(1f),
                )
                PairThumb(
                    label = "Night",
                    bmp = nightBmp,
                    highlighted = previewNight,
                    accentHex = pair.nightAccent,
                    onClick = { onApplyPair("night") },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onApplyPair(null) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (isActive) "Re-Sync Active Mode" else "Set Active Pair")
                }
                OutlinedButton(onClick = { onApplyPair(if (previewNight) "night" else "day") }) {
                    Text("Apply ${if (previewNight) "Night" else "Day"}")
                }
            }
        }
    }
}

@Composable
private fun PairThumb(
    label: String,
    bmp: Bitmap?,
    highlighted: Boolean,
    accentHex: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.62f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(
                    if (highlighted) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    } else {
                        Modifier
                    },
                ),
        ) {
            bmp?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val dotColor = remember(accentHex) {
                runCatching { Color(android.graphics.Color.parseColor(accentHex)) }
                    .getOrDefault(Color.Gray)
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = (minutes / 60) % 24
    val m = minutes % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}
