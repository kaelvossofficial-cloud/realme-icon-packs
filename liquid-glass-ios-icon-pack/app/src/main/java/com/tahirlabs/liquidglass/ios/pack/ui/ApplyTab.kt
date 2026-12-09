package com.tahirlabs.liquidglass.ios.pack.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tahirlabs.liquidglass.ios.pack.R
import com.tahirlabs.liquidglass.ios.pack.data.LauncherOption
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop

@Composable
fun ApplyTab(
    packData: PackData,
    unthemedCount: Int,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onShowMessage: (String) -> Unit,
    onNavigateToWidgets: () -> Unit,
    onNavigateToUnthemed: () -> Unit,
) {
    val context = LocalContext.current
    val pm = context.packageManager

    val launcherStates = remember {
        PackRepository.SUPPORTED_LAUNCHERS
            .map { option ->
                val installedPkg = option.packages.firstOrNull {
                    PackRepository.isPackageInstalled(pm, it)
                }
                option to installedPkg
            }
            .sortedByDescending { it.second != null }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.wallpaper_preview_hero),
                        contentDescription = "Liquid Glass iOS Wallpaper Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.5f)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Liquid Glass iOS v${packData.version}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Clear Light & Smoked Dark Glass",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${packData.icons.size} true semi-transparent RGBA icons + ${packData.stretchedTiles.size} translucent Glance tiles. Live wallpapers shine right through the frosted rim.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf("ic_phone_realme", "ic_camera", "ic_whatsapp", "ic_gemini").forEach { resName ->
                            GlassDrawableImage(
                                drawableName = resName,
                                isNight = previewNight,
                                backdrop = backdrop,
                                contentDescription = resName,
                                cornerRadius = 18.dp,
                                maxDimPx = 192,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onNavigateToWidgets,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Glass Widgets")
                        }
                        OutlinedButton(
                            onClick = onNavigateToUnthemed,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Unthemed ($unthemedCount)")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                ),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Smartphone, contentDescription = null)
                        Text(
                            text = "Realme UI / ColorOS Setup",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "1. Long-press an empty space on your Realme home screen.\n" +
                            "2. Tap Icons -> scroll right to Custom -> select Liquid Glass iOS Icon Pack.\n" +
                            "3. Switched Dark <-> Light Mode and some icons stayed dark? Realme System Launcher caches bitmaps across mode toggles: tap 'Refresh Icon Cache' below -> Storage -> Clear Cache, or re-apply in Icons.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                    true
                                }.getOrElse {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                                        true
                                    }.getOrDefault(false)
                                }
                                if (!opened) {
                                    onShowMessage("Long-press home screen -> Icons -> Liquid Glass iOS Icon Pack")
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Launcher Settings")
                        }
                        OutlinedButton(
                            onClick = {
                                val launcherPkgs = listOf(
                                    "com.android.launcher",
                                    "com.oppo.launcher",
                                    "com.realme.launcher",
                                )
                                val targetPkg = launcherPkgs.firstOrNull {
                                    PackRepository.isPackageInstalled(pm, it)
                                } ?: "com.android.launcher"
                                val opened = runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:$targetPkg")
                                        },
                                    )
                                    true
                                }.getOrDefault(false)
                                if (opened) {
                                    onShowMessage("Tap Storage usage -> Clear cache (or Force stop) to refresh Day/Night icons.")
                                } else {
                                    onShowMessage("Settings -> Apps -> App management -> System Launcher -> Storage -> Clear cache.")
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Refresh Icon Cache")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Compatible Launchers",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(launcherStates, key = { it.first.id }) { (launcher, installedPkg) ->
            LauncherRowCard(
                launcher = launcher,
                installedPkg = installedPkg,
                onClick = {
                    if (installedPkg != null) {
                        applyToLauncher(context, launcher, installedPkg, onShowMessage)
                    } else {
                        val targetPkg = launcher.packages.first()
                        val storeIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("market://details?id=$targetPkg"),
                        )
                        runCatching { context.startActivity(storeIntent) }.onFailure {
                            onShowMessage("Install ${launcher.name} from Google Play to apply directly.")
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun LauncherRowCard(
    launcher: LauncherOption,
    installedPkg: String?,
    onClick: () -> Unit,
) {
    val isInstalled = installedPkg != null
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isInstalled) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(launcher.name, style = MaterialTheme.typography.titleMedium)
                    if (isInstalled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = launcher.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (isInstalled) {
                Button(onClick = onClick) {
                    Text("Apply")
                }
            } else {
                OutlinedButton(onClick = onClick) {
                    Text("Get")
                }
            }
        }
    }
}

private fun applyToLauncher(
    context: android.content.Context,
    launcher: LauncherOption,
    installedPkg: String,
    onShowMessage: (String) -> Unit,
) {
    if (launcher.applyAction != null && launcher.extraKey != null) {
        val applyIntent = Intent(launcher.applyAction).apply {
            putExtra(launcher.extraKey, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(applyIntent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
    val openLauncher = context.packageManager.getLaunchIntentForPackage(installedPkg)
    if (openLauncher != null) {
        openLauncher.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(openLauncher) }
        onShowMessage("Opened ${launcher.name}. Select Liquid Glass iOS in Icon Pack settings.")
    } else {
        onShowMessage("Open ${launcher.name} settings and pick Liquid Glass iOS Icon Pack.")
    }
}
