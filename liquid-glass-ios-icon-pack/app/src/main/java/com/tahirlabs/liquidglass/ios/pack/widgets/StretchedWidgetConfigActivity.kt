package com.tahirlabs.liquidglass.ios.pack.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.tahirlabs.liquidglass.ios.pack.data.InstalledAppSummary
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.data.StretchedTile
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import com.tahirlabs.liquidglass.ios.pack.theme.LiquidGlassTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StretchedWidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val isVerticalDefault = info?.provider?.className?.contains("CustomVertical") == true

        setContent {
            val isDark = isSystemInDarkTheme()
            LiquidGlassTheme(darkTheme = isDark) {
                ConfigScreen(
                    isDark = isDark,
                    initialOrientation = if (isVerticalDefault) "1x2" else "2x1",
                    onConfirm = { tile, targetPackage ->
                        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        saveAndApplyWidget(
                            appWidgetId = appWidgetId,
                            isVerticalWidget = isVerticalDefault,
                            tile = tile,
                            targetPackage = targetPackage,
                            resultIntent = resultIntent,
                        )
                    },
                )
            }
        }
    }

    private fun saveAndApplyWidget(
        appWidgetId: Int,
        isVerticalWidget: Boolean,
        tile: StretchedTile,
        targetPackage: String,
        resultIntent: Intent,
    ) {
        val context = this
        MainScope().launch {
            runCatching {
                val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[CustomWidgetPrefsKeys.DrawableName] = tile.drawableName
                    prefs[CustomWidgetPrefsKeys.TargetPackage] = targetPackage
                    prefs[CustomWidgetPrefsKeys.Label] = tile.displayName
                }
                val widget = if (isVerticalWidget) {
                    CustomVerticalGlassWidget()
                } else {
                    CustomHorizontalGlassWidget()
                }
                widget.update(context, glanceId)
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigScreen(
    isDark: Boolean,
    initialOrientation: String,
    onConfirm: (StretchedTile, String) -> Unit,
) {
    val context = LocalContext.current
    var packData by remember { mutableStateOf<PackData?>(null) }
    var installedApps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var orientationFilter by remember { mutableStateOf(initialOrientation) }
    var query by remember { mutableStateOf("") }
    var selectedTile by remember { mutableStateOf<StretchedTile?>(null) }
    var selectedAppPkg by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val loaded = PackRepository.loadPackData(context)
        val apps = PackRepository.listInstalledApps(context)
        packData = loaded
        installedApps = apps
        val pending = CustomGlassPendingStore.getPending(context, initialOrientation)
        val matchedPending = pending?.let { p ->
            loaded.stretchedTiles.firstOrNull { it.drawableName == p.drawableName }
        }
        selectedTile = matchedPending ?: loaded.stretchedTiles.firstOrNull { it.orientation == initialOrientation }
        if (pending != null && pending.targetPackage.isNotBlank()) {
            selectedAppPkg = pending.targetPackage
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (step == 0) "1/2 Pick Liquid Glass Tile" else "2/2 Pick App to Launch",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        bottomBar = {
            if (selectedTile != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (step == 1) {
                        Button(
                            onClick = { step = 0 },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Back to Tiles")
                        }
                    }
                    Button(
                        enabled = !saving,
                        onClick = {
                            val tile = selectedTile ?: return@Button
                            if (step == 0) {
                                val autoPkg = tile.defaultPackages.firstOrNull {
                                    PackRepository.isPackageInstalled(context.packageManager, it)
                                } ?: tile.defaultPackages.firstOrNull().orEmpty()
                                selectedAppPkg = autoPkg
                                step = 1
                            } else {
                                saving = true
                                val finalPkg = selectedAppPkg.ifBlank {
                                    tile.defaultPackages.joinToString(",")
                                }
                                onConfirm(tile, finalPkg)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (step == 0) "Next: Choose App" else if (saving) "Applying..." else "Place Glass Tile")
                    }
                }
            }
        },
    ) { padding ->
        val data = packData
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(if (step == 0) "Search 167 Liquid Glass tiles..." else "Search installed apps...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))

            if (step == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = orientationFilter == "1x2",
                        onClick = { orientationFilter = "1x2" },
                        label = { Text("1x2 Vertical") },
                    )
                    FilterChip(
                        selected = orientationFilter == "2x1",
                        onClick = { orientationFilter = "2x1" },
                        label = { Text("2x1 Horizontal") },
                    )
                    FilterChip(
                        selected = orientationFilter == "all",
                        onClick = { orientationFilter = "all" },
                        label = { Text("All (167)") },
                    )
                }
                Spacer(Modifier.height(10.dp))

                val filteredTiles = remember(data, orientationFilter, query) {
                    data.stretchedTiles.filter { tile ->
                        (orientationFilter == "all" || tile.orientation == orientationFilter) &&
                            (query.isBlank() || tile.displayName.contains(query, ignoreCase = true) ||
                                tile.appSlug.contains(query, ignoreCase = true))
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredTiles, key = { it.drawableName }) { tile ->
                        val isSelected = selectedTile?.drawableName == tile.drawableName
                        val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, tile.drawableName, isDark) {
                            value = withContext(Dispatchers.IO) {
                                PackRepository.loadDrawableBitmapForMode(context, tile.drawableName, isDark, 384)
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTile = tile },
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                val aspect = if (tile.orientation == "1x2") 0.5f else 2f
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(aspect.coerceIn(0.6f, 2f))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(GlassWallpaperBackdrop.STARRY.brush()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    bmp?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = tile.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${tile.displayName} (${tile.orientation})",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                val filteredApps = remember(installedApps, query) {
                    installedApps.filter {
                        query.isBlank() || it.label.contains(query, ignoreCase = true) ||
                            it.packageName.contains(query, ignoreCase = true)
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val selected = selectedAppPkg == app.packageName
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedAppPkg = app.packageName },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Default.Check, contentDescription = "Selected")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
