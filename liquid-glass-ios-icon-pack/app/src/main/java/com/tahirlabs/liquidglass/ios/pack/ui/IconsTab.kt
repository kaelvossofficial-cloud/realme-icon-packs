package com.tahirlabs.liquidglass.ios.pack.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tahirlabs.liquidglass.ios.pack.data.PackData
import com.tahirlabs.liquidglass.ios.pack.data.PackIcon
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop

@Composable
fun IconsTab(
    packData: PackData,
    previewNight: Boolean,
    backdrop: GlassWallpaperBackdrop,
    onSelectBackdrop: (GlassWallpaperBackdrop) -> Unit,
    isPickerMode: Boolean,
    onPickIcon: (PackIcon) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var inspectedIcon by remember { mutableStateOf<PackIcon?>(null) }

    val filteredIcons = remember(packData, query, selectedCategory) {
        packData.icons.filter { icon ->
            val matchesCat = selectedCategory == "All" || icon.category == selectedCategory
            val matchesQuery = query.isBlank() ||
                icon.displayName.contains(query, ignoreCase = true) ||
                icon.drawableName.contains(query, ignoreCase = true) ||
                icon.mappedPackages.any { it.contains(query, ignoreCase = true) }
            matchesCat && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isPickerMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Icon Picker Mode: Tap any Liquid Glass icon to assign it.",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search ${packData.icons.size} Liquid Glass icons...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            // Backdrop switcher so users can test RGBA glass transparency over different wallpapers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Backdrop:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GlassWallpaperBackdrop.entries.forEach { bg ->
                    FilterChip(
                        selected = backdrop == bg,
                        onClick = { onSelectBackdrop(bg) },
                        label = { Text(bg.label) },
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == "All",
                    onClick = { selectedCategory = "All" },
                    label = { Text("All (${packData.icons.size})") },
                )
                packData.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(filteredIcons, key = { it.drawableName }) { icon ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isPickerMode) {
                                onPickIcon(icon)
                            } else {
                                inspectedIcon = icon
                            }
                        }
                        .padding(vertical = 2.dp),
                ) {
                    GlassDrawableImage(
                        drawableName = icon.drawableName,
                        isNight = previewNight,
                        backdrop = backdrop,
                        contentDescription = icon.displayName,
                        cornerRadius = 18.dp,
                        maxDimPx = 192,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = icon.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    inspectedIcon?.let { icon ->
        AlertDialog(
            onDismissRequest = { inspectedIcon = null },
            title = { Text(icon.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                GlassDrawableImage(
                                    drawableName = icon.drawableName,
                                    isNight = false,
                                    backdrop = backdrop,
                                    contentDescription = "${icon.displayName} Clear Light Glass",
                                    cornerRadius = 20.dp,
                                    maxDimPx = 256,
                                    modifier = Modifier.size(92.dp),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("Clear Light Glass", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                GlassDrawableImage(
                                    drawableName = icon.drawableName,
                                    isNight = true,
                                    backdrop = backdrop,
                                    contentDescription = "${icon.displayName} Smoked Dark Glass",
                                    cornerRadius = 20.dp,
                                    maxDimPx = 256,
                                    modifier = Modifier.size(92.dp),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("Smoked Obsidian", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Text(
                        text = "Drawable: ${icon.drawableName}\nCategory: ${icon.category}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (icon.mappedPackages.isNotEmpty()) {
                        Text(
                            text = "Mapped Packages:\n${icon.mappedPackages.joinToString("\n")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedIcon = null }) {
                    Text("Close")
                }
            },
        )
    }
}
