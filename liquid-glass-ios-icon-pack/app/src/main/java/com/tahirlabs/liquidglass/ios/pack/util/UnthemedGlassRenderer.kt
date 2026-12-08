package com.tahirlabs.liquidglass.ios.pack.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.tahirlabs.liquidglass.ios.pack.data.PackRepository

/**
 * Layer 2 — Liquid Glass Unthemed Preview Generator.
 *
 * Composites the real `iconback`, `iconmask`, and `iconupon` Liquid Glass layers from
 * `drawable-nodpi/` or `drawable-night-nodpi/` around the installed app's launcher icon at
 * `0.72` scale, preserving translucent glass plate and diagonal specular highlight.
 */
object UnthemedGlassRenderer {

    fun renderGlassPreview(
        context: Context,
        iconDrawable: Drawable,
        isNight: Boolean,
        sizePx: Int = 192,
    ): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 1. Translucent Liquid Glass backplate (`iconback`)
        val backBmp = PackRepository.loadDrawableBitmapForMode(context, "iconback", isNight, sizePx)
        if (backBmp != null) {
            canvas.drawBitmap(backBmp, null, RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), paint)
        }

        // 2. Installed app icon scaled inside the safe zone (0.72 factor)
        val appRaw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val appCanvas = Canvas(appRaw)
        val inset = sizePx * 0.14f
        iconDrawable.setBounds(
            inset.toInt(),
            inset.toInt(),
            (sizePx - inset).toInt(),
            (sizePx - inset).toInt(),
        )
        iconDrawable.draw(appCanvas)
        canvas.drawBitmap(appRaw, 0f, 0f, paint)
        appRaw.recycle()

        // 3. Diagonal specular Liquid Glass highlight overlay (`iconupon`)
        val uponBmp = PackRepository.loadDrawableBitmapForMode(context, "iconupon", isNight, sizePx)
        if (uponBmp != null) {
            canvas.drawBitmap(uponBmp, null, RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), paint)
        }

        // 4. Mask cleanly to the Liquid Glass rounded squircle (`iconmask`)
        val maskBmp = PackRepository.loadDrawableBitmapForMode(context, "iconmask", isNight, sizePx)
        if (maskBmp != null) {
            val masked = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val mCanvas = Canvas(masked)
            mCanvas.drawBitmap(output, 0f, 0f, paint)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            mCanvas.drawBitmap(maskBmp, null, RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), maskPaint)
            output.recycle()

            // Crisp specular outer rim
            val rimCanvas = Canvas(masked)
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.018f).coerceAtLeast(1.8f)
                color = if (isNight) Color.argb(110, 220, 232, 255) else Color.argb(150, 255, 255, 255)
            }
            val rimPad = sizePx * 0.14f
            rimCanvas.drawRoundRect(
                RectF(rimPad, rimPad, sizePx - rimPad, sizePx - rimPad),
                sizePx * 0.22f,
                sizePx * 0.22f,
                rimPaint,
            )
            return masked
        }

        return output
    }
}
