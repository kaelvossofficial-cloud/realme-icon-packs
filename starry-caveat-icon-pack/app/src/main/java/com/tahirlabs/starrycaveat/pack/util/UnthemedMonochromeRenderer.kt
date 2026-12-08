package com.tahirlabs.starrycaveat.pack.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Layer 2 — Companion App Auto-Monochrome Generator.
 *
 * Extracts `AdaptiveIconDrawable.monochrome` on Android 13+ (or computes a crisp
 * grayscale-thresholded foreground silhouette on older icons) and renders it onto a
 * Starry Caveat matte tile (`#0E1E38` Night / `#F5E9CE` Light) tinted via
 * `ColorMatrixColorFilter` to `#F2DFB2` (Night) or `#0E1E38` (Light).
 */
object UnthemedMonochromeRenderer {

    private const val NIGHT_BG = 0xFF0E1E38.toInt()
    private const val NIGHT_INK = 0xFFF2DFB2.toInt()
    private const val LIGHT_BG = 0xFFF5E9CE.toInt()
    private const val LIGHT_INK = 0xFF0E1E38.toInt()

    fun renderPreview(
        iconDrawable: Drawable,
        isNight: Boolean,
        sizePx: Int = 192,
    ): Bitmap {
        val bgColor = if (isNight) NIGHT_BG else LIGHT_BG
        val inkColor = if (isNight) NIGHT_INK else LIGHT_INK

        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColor)

        val glyphMask = extractMonochromeMask(iconDrawable, sizePx)
        val targetR = Color.red(inkColor).toFloat()
        val targetG = Color.green(inkColor).toFloat()
        val targetB = Color.blue(inkColor).toFloat()

        // ColorMatrixColorFilter recoloring every opaque mask pixel to exact Caveat ink
        val tintMatrix = ColorMatrix(
            floatArrayOf(
                0f, 0f, 0f, 0f, targetR,
                0f, 0f, 0f, 0f, targetG,
                0f, 0f, 0f, 0f, targetB,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(tintMatrix)
        }

        val inset = sizePx * 0.14f
        val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
        canvas.drawBitmap(glyphMask, null, dst, glyphPaint)
        glyphMask.recycle()

        // Subtle Starry Caveat inset frame matching iconupon_light / iconupon_night
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * 0.022f).coerceAtLeast(2f)
            color = inkColor
            alpha = if (isNight) 90 else 80
        }
        val framePad = sizePx * 0.06f
        val radius = sizePx * 0.22f
        canvas.drawRoundRect(
            RectF(framePad, framePad, sizePx - framePad, sizePx - framePad),
            radius,
            radius,
            borderPaint,
        )

        return output
    }

    private fun extractMonochromeMask(drawable: Drawable, sizePx: Int): Bitmap {
        val sampleSize = sizePx.coerceIn(96, 192)

        // Prefer native Android 13+ AdaptiveIconDrawable.monochrome layer when available
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bmp = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                // Adaptive foreground/monochrome layers include a 108dp canvas around a 72dp inner zone;
                // expand bounds slightly so the glyph fills the preview crisply.
                val pad = -(sampleSize * 0.16f).roundToInt()
                mono.setBounds(pad, pad, sampleSize - pad, sampleSize - pad)
                mono.draw(canvas)
                return normalizeAlphaMask(bmp)
            }
        }

        val sourceDrawable = if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
            drawable.foreground
        } else {
            drawable
        }

        val raw = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(raw)
        if (drawable is AdaptiveIconDrawable && sourceDrawable === drawable.foreground) {
            val pad = -(sampleSize * 0.16f).roundToInt()
            sourceDrawable.setBounds(pad, pad, sampleSize - pad, sampleSize - pad)
        } else {
            sourceDrawable.setBounds(0, 0, sampleSize, sampleSize)
        }
        sourceDrawable.draw(canvas)

        return thresholdToMonochromeMask(raw)
    }

    private fun normalizeAlphaMask(bmp: Bitmap): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val a = Color.alpha(pixels[i])
            pixels[i] = Color.argb(a, 255, 255, 255)
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun thresholdToMonochromeMask(raw: Bitmap): Bitmap {
        val w = raw.width
        val h = raw.height
        val pixels = IntArray(w * h)
        raw.getPixels(pixels, 0, w, 0, 0, w, h)

        // Check whether corners are transparent or filled with an opaque background
        val cornerCoords = listOf(0, w - 1, (h - 1) * w, (h - 1) * w + (w - 1))
        var opaqueCorners = 0
        var bgLumSum = 0.0
        for (idx in cornerCoords) {
            val p = pixels[idx]
            if (Color.alpha(p) > 200) {
                opaqueCorners++
                bgLumSum += luminance(p)
            }
        }

        val hasOpaqueBackground = opaqueCorners >= 3
        val bgLum = if (opaqueCorners > 0) bgLumSum / opaqueCorners else 0.0

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = Color.alpha(p)
            if (a < 24) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            val lum = luminance(p)
            val maskAlpha = if (hasOpaqueBackground) {
                // Separate foreground motif from uniform background
                val diff = abs(lum - bgLum)
                when {
                    diff < 18.0 -> 0
                    diff > 56.0 -> a
                    else -> ((diff - 18.0) / 38.0 * a).roundToInt().coerceIn(0, 255)
                }
            } else {
                // Transparent-background foreground: preserve crisp silhouette + light inner highlights
                val strength = ((lum * 0.45) + 140.0).coerceIn(140.0, 255.0) / 255.0
                (a * strength).roundToInt().coerceIn(0, 255)
            }
            pixels[i] = Color.argb(maskAlpha, 255, 255, 255)
        }

        raw.setPixels(pixels, 0, w, 0, 0, w, h)
        return raw
    }

    private fun luminance(color: Int): Double {
        return 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
    }
}
