package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageUtils {

    fun uriToScaledPngBytes(context: Context, uri: Uri, maxDim: Int = 512): ByteArray? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (origW / sampleSize > maxDim * 2 || origH / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = min(
                1f,
                maxDim.toFloat() / max(decoded.width, decoded.height).toFloat()
            )
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            ByteArrayOutputStream().use { baos ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
                finalBitmap.recycle()
                baos.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmap(bytes: ByteArray?): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Converts any uploaded stamp image (PNG/JPG, colored or monochrome, with or without white background)
     * into crisp black ink with transparent background for the Bill Slip Stamp box.
     */
    fun convertStampToBlackInk(bytes: ByteArray?): Bitmap? {
        val src = decodeBitmap(bytes) ?: return null
        val width = src.width
        val height = src.height
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = Color.alpha(px)
            if (a < 32) {
                outPixels[i] = Color.TRANSPARENT
                continue
            }
            val r = Color.red(px)
            val g = Color.green(px)
            val b = Color.blue(px)
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val chroma = maxC - minC

            // Treat bright neutral pixels as paper background -> transparent
            if (lum > 222f && chroma < 28) {
                outPixels[i] = Color.TRANSPARENT
            } else {
                // Strong dark ink alpha, preserving anti-aliased edges
                val darkness = ((235f - lum) / 235f).coerceIn(0.25f, 1f)
                val chromaBoost = (chroma / 255f) * 0.45f
                val inkStrength = (darkness + chromaBoost).coerceIn(0f, 1f)
                val outAlpha = ((a / 255f) * inkStrength * 255f).roundToInt().coerceIn(0, 255)
                outPixels[i] = Color.argb(outAlpha, 15, 23, 42)
            }
        }
        src.recycle()
        return Bitmap.createBitmap(outPixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
