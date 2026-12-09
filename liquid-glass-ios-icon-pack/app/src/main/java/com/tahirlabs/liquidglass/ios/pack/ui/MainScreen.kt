package com.tahirlabs.liquidglass.ios.pack.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackIcon
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.data.UnthemedApp
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    previewNight: Boolean,
    onTogglePreviewNight: () -> Unit,
    isPickerMode: Boolean,
    onPickIcon: (PackIcon) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember(isPickerMode) {
        mutableIntStateOf(if (isPickerMode) 1 else 0)
    }
    var selectedBackdrop by remember { mutableStateOf(GlassWallpaperBackdrop.STARRY) }
    var packData by remember { mutableStateOf<PackData?>(null) }
    var unthemedApps by remember { mutableStateOf<List<UnthemedApp>>(emptyList()) }
    var isScanning by remember { mutableStateOf(true) }

    fun rescanUnthemed(data: PackData) {
        scope.launch {
            isScanning = true
            unthemedApps = PackRepository.scanUnthemedApps(context, data)
            isScanning = false
        }
    }

    LaunchedEffect(Unit) {
        val loaded = PackRepository.loadPackData(context)
        packData = loaded
        isScanning = true
        unthemedApps = PackRepository.scanUnthemedApps(context, loaded)
        isScanning = false
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isPickerMode) "Pick Liquid Glass Icon" else "Liquid Glass iOS",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    if (!isPickerMode) {
                        IconButton(onClick = { selectedTab = 5 }) {
                            BadgedBox(
                                badge = {
                                    if (!isScanning && unthemedApps.isNotEmpty()) {
                                        Badge {
                                            Text(unthemedApps.size.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesomeMosaic,
                                    contentDescription = "Unthemed Apps",
                                )
                            }
                        }
                    }
                    IconButton(onClick = onTogglePreviewNight) {
                        Icon(
                            imageVector = if (previewNight) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (previewNight) "Switch to Clear Light Glass" else "Switch to Smoked Obsidian",
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!isPickerMode) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Apply") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                        label = { Text("Icons") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Widgets, contentDescription = null) },
                        label = { Text("Tiles") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                        label = { Text("Walls") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("SysUI") },
                    )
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selectedTab) {
                0 -> ApplyTab(
                    packData = data,
                    unthemedCount = unthemedApps.size,
                    previewNight = previewNight,
                    backdrop = selectedBackdrop,
                    onShowMessage = showMessage,
                    onNavigateToWidgets = { selectedTab = 2 },
                    onNavigateToUnthemed = { selectedTab = 5 },
                )
                1 -> IconsTab(
                    packData = data,
                    previewNight = previewNight,
                    backdrop = selectedBackdrop,
                    onSelectBackdrop = { selectedBackdrop = it },
                    isPickerMode = isPickerMode,
                    onPickIcon = onPickIcon,
                )
                2 -> WidgetsTab(
                    packData = data,
                    previewNight = previewNight,
                    backdrop = selectedBackdrop,
                    onShowMessage = showMessage,
                )
                3 -> WallpapersTab(
                    previewNight = previewNight,
                    onTogglePreviewNight = onTogglePreviewNight,
                    onShowMessage = showMessage,
                )
                4 -> SystemUiTab(
                    previewNight = previewNight,
                    backdrop = selectedBackdrop,
                    onTogglePreviewNight = onTogglePreviewNight,
                    onShowMessage = showMessage,
                )
                5 -> UnthemedTab(
                    packData = data,
                    unthemedApps = unthemedApps,
                    isScanning = isScanning,
                    previewNight = previewNight,
                    backdrop = selectedBackdrop,
                    onRescan = { rescanUnthemed(data) },
                    onShowMessage = showMessage,
                )
            }
        }
    }
}
