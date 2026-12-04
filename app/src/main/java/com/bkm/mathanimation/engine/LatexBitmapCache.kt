package com.bkm.mathanimation.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import ru.noties.jlatexmath.JLatexMathDrawable
import kotlin.math.max
import kotlin.math.roundToInt

data class ScaledLatexBitmap(
    val bitmap: Bitmap,
    val scale: Float
)

/**
 * Caches anti-aliased LaTeX bitmaps rendered via JLatexMathDrawable so playback stays at 60 fps.
 */
class LatexBitmapCache(maxSizeKb: Int = 24 * 1024) {

    private data class CacheKey(
        val latex: String,
        val fontSizePx: Int,
        val colorInt: Int
    )

    private data class CacheEntry(
        val bitmap: Bitmap,
        val isError: Boolean
    )

    private val cache = object : LruCache<CacheKey, CacheEntry>(maxSizeKb) {
        override fun sizeOf(key: CacheKey, value: CacheEntry): Int {
            return max(1, value.bitmap.allocationByteCount / 1024)
        }
    }

    fun getOrRender(latex: String, fontSizePx: Float, colorInt: Int): Bitmap {
        val quantizedSize = fontSizePx.roundToInt().coerceIn(10, 512)
        val key = CacheKey(latex.trim(), quantizedSize, colorInt)

        cache.get(key)?.let { cached ->
            if (!cached.bitmap.isRecycled) return cached.bitmap
        }

        val entry = renderOrPlaceholderEntry(key.latex, key.fontSizePx, key.colorInt)
        cache.put(key, entry)
        return entry.bitmap
    }

    /**
     * Renders [latex] into an anti-aliased [Bitmap] or returns `null` if [latex] is blank or invalid.
     * Useful for live equation previews that retain the last valid render while typing.
     */
    fun getOrRenderOrNull(latex: String, fontSizePx: Float, colorInt: Int): Bitmap? {
        val trimmed = latex.trim()
        if (trimmed.isEmpty()) return null

        val quantizedSize = fontSizePx.roundToInt().coerceIn(10, 512)
        val key = CacheKey(trimmed, quantizedSize, colorInt)

        cache.get(key)?.let { cached ->
            if (!cached.bitmap.isRecycled) {
                return if (cached.isError) null else cached.bitmap
            }
        }

        val rendered = tryRenderLatexBitmap(key.latex, key.fontSizePx, key.colorInt) ?: return null
        cache.put(key, CacheEntry(rendered, isError = false))
        return rendered
    }

    fun getOrRenderScaled(latex: String, fontSizePx: Float, colorInt: Int): ScaledLatexBitmap {
        val clampedTarget = fontSizePx.coerceIn(10f, 512f)
        val step = when {
            clampedTarget < 40f -> 6
            clampedTarget < 120f -> 12
            else -> 24
        }
        val quantizedSize = (((clampedTarget / step.toFloat()).roundToInt() * step))
            .coerceIn(12, 512)
        val key = CacheKey(latex.trim(), quantizedSize, colorInt)

        val bitmap = cache.get(key)?.takeIf { !it.bitmap.isRecycled }?.bitmap ?: run {
            renderOrPlaceholderEntry(key.latex, key.fontSizePx, key.colorInt).also {
                cache.put(key, it)
            }.bitmap
        }
        val scale = (clampedTarget / quantizedSize.toFloat()).coerceIn(0.25f, 4f)
        return ScaledLatexBitmap(bitmap = bitmap, scale = scale)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun renderOrPlaceholderEntry(latex: String, fontSizePx: Int, colorInt: Int): CacheEntry {
        if (latex.isBlank()) {
            return CacheEntry(renderErrorPlaceholder(fontSizePx, "Empty LaTeX"), isError = true)
        }
        val rendered = tryRenderLatexBitmap(latex, fontSizePx, colorInt)
        return if (rendered != null) {
            CacheEntry(rendered, isError = false)
        } else {
            CacheEntry(renderErrorPlaceholder(fontSizePx, "LaTeX Syntax Error"), isError = true)
        }
    }

    private fun tryRenderLatexBitmap(latex: String, fontSizePx: Int, colorInt: Int): Bitmap? {
        if (latex.isBlank()) return null

        return try {
            val drawable = JLatexMathDrawable.builder(latex)
                .textSize(fontSizePx.toFloat())
                .color(colorInt)
                .align(JLatexMathDrawable.ALIGN_CENTER)
                .build()

            val w = drawable.intrinsicWidth.coerceAtLeast(1)
            val h = drawable.intrinsicHeight.coerceAtLeast(1)
            val pad = 12

            val bitmap = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(pad, pad, pad + w, pad + h)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    private fun renderErrorPlaceholder(fontSizePx: Int, message: String): Bitmap {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF6B6B")
            textSize = (fontSizePx * 0.45f).coerceIn(14f, 48f)
            textAlign = Paint.Align.CENTER
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 220, 38, 38)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 239, 68, 68)
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, fontSizePx * 0.03f)
        }

        val padX = textPaint.textSize * 0.9f
        val padY = textPaint.textSize * 0.55f
        val textW = textPaint.measureText(message)
        val fm = textPaint.fontMetrics
        val textH = fm.descent - fm.ascent

        val w = (textW + padX * 2f).roundToInt().coerceAtLeast(32)
        val h = (textH + padY * 2f).roundToInt().coerceAtLeast(24)

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = borderPaint.strokeWidth
        val rect = RectF(inset, inset, w - inset, h - inset)
        val radius = h * 0.25f

        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(message, w * 0.5f, baseline, textPaint)
        return bitmap
    }
}
