package com.tahirlabs.liquidglass.ios.pack.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import com.tahirlabs.liquidglass.ios.pack.theme.GlassWallpaperBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GlassDrawableImage(
    drawableName: String,
    isNight: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    backdrop: GlassWallpaperBackdrop = GlassWallpaperBackdrop.STARRY,
    cornerRadius: Dp = 18.dp,
    maxDimPx: Int = 256,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, drawableName, isNight, maxDimPx) {
        value = withContext(Dispatchers.IO) {
            PackRepository.loadDrawableBitmapForMode(context, drawableName, isNight, maxDimPx)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backdrop.brush())
            .border(
                width = 0.75.dp,
                color = if (isNight) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.45f),
                shape = shape,
            ),
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
