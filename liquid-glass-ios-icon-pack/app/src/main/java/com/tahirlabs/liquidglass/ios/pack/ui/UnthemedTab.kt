package com.tahirlabs.liquidglass.ios.pack.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.data.UnthemedApp
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import com.tahirlabs.liquidglass.ios.pack.util.UnthemedGlassRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UnthemedTab(
    packData: PackData,
    unthemedApps: List<UnthemedApp>,
    isScanning: Boolean,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onRescan: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(unthemedApps, query) {
        if (query.isBlank()) {
            unthemedApps
        } else {
            unthemedApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                        Icon(Icons.Default.Shield, contentDescription = null)
                        Text(
                            text = "2-Layer Liquid Glass Frame Active",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${packData.themedPackages.size} mapped packages · ${unthemedApps.size} installed unthemed apps detected. " +
                            "Unthemed icons are framed inside translucent glass plate + specular sheen (iconback + iconupon at 0.68 scale, keeping original app artwork intact).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            enabled = unthemedApps.isNotEmpty(),
                            onClick = {
                                val exported = PackRepository.formatAppFilterExport(unthemedApps)
                                clipboard.setText(AnnotatedString(exported))
                                onShowMessage("Copied ${unthemedApps.size} appfilter.xml lines to clipboard.")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text("Export Unthemed List")
                        }
                        OutlinedButton(
                            enabled = unthemedApps.isNotEmpty(),
                            onClick = {
                                val exported = PackRepository.formatAppFilterExport(unthemedApps)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Liquid Glass iOS Unthemed Apps (appfilter.xml)")
                                    putExtra(Intent.EXTRA_TEXT, exported)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Unthemed appfilter.xml"))
                            },
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share XML")
                        }
                        OutlinedButton(onClick = onRescan) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan apps")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Filter unthemed apps or packages...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (isScanning) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (unthemedApps.isEmpty()) {
                            "Every launcher app detected on this device is already mapped in appfilter.xml!"
                        } else {
                            "No unthemed apps matched \"$query\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { "${it.packageName}/${it.activityName}" }) { app ->
                UnthemedGlassAppCard(
                    app = app,
                    previewNight = previewNight,
                    backdrop = backdrop,
                    onCopyOne = {
                        val line = PackRepository.formatSingleAppFilterLine(
                            app.label,
                            app.packageName,
                            app.activityName,
                        )
                        clipboard.setText(AnnotatedString(line))
                        onShowMessage("Copied appfilter line for ${app.label}")
                    },
                )
            }
        }
    }
}

@Composable
private fun UnthemedGlassAppCard(
    app: UnthemedApp,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onCopyOne: () -> Unit,
) {
    val context = LocalContext.current
    val previewPair by produceState<Pair<Bitmap, Bitmap>?>(
        initialValue = null,
        app.packageName,
        app.activityName,
        previewNight,
    ) {
        value = withContext(Dispatchers.Default) {
            val drawable = app.resolveInfo.loadIcon(context.packageManager)
            val originalBmp = drawable.toBitmap(width = 144, height = 144, config = Bitmap.Config.ARGB_8888)
            val glassBmp = UnthemedGlassRenderer.renderGlassPreview(
                context = context,
                iconDrawable = drawable,
                isNight = previewNight,
                sizePx = 192,
            )
            originalBmp to glassBmp
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    previewPair?.first?.let { orig ->
                        Image(
                            bitmap = orig.asImageBitmap(),
                            contentDescription = "${app.label} original icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(backdrop.brush()),
                    contentAlignment = Alignment.Center,
                ) {
                    previewPair?.second?.let { glass ->
                        Image(
                            bitmap = glass.asImageBitmap(),
                            contentDescription = "${app.label} Liquid Glass preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "ic_${app.suggestedSlug}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onCopyOne) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy appfilter entry")
            }
        }
    }
}
