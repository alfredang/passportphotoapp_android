package com.tertiaryinfotech.passportphoto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lays out copies of a passport photo on a standard 4 × 6 inch print (300 DPI),
 * with cutting guides and generous spacing so photos are not cut by accident.
 */
object PrintSheet {
    private const val SHORT_MM = 101.6   // 4 in
    private const val LONG_MM = 152.4    // 6 in
    /** Space between photos, so each one can be cut out cleanly. */
    private const val GAP_MM = 4.0
    /** Margin kept clear at the paper edge (printers and kiosks may trim it). */
    private const val MARGIN_MM = 3.0

    data class Layout(val landscape: Boolean, val cols: Int, val rows: Int)

    private fun maxGrid(spec: PhotoSpec, sheetW: Double, sheetH: Double): Pair<Int, Int> {
        val cols = ((sheetW - 2 * MARGIN_MM + GAP_MM) / (spec.widthMM + GAP_MM)).toInt()
        val rows = ((sheetH - 2 * MARGIN_MM + GAP_MM) / (spec.heightMM + GAP_MM)).toInt()
        return max(cols, 0) to max(rows, 0)
    }

    /** The most photos of this size that fit on one 4 × 6 sheet. */
    fun maxCount(spec: PhotoSpec): Int {
        val (pc, pr) = maxGrid(spec, SHORT_MM, LONG_MM)
        val (lc, lr) = maxGrid(spec, LONG_MM, SHORT_MM)
        return max(1, max(pc * pr, lc * lr))
    }

    /** Choices offered to the user: 1 up to the maximum that fits. */
    fun countOptions(spec: PhotoSpec): List<Int> = (1..maxCount(spec)).toList()

    /** Two per sheet by default: easy to cut, and what most passport offices ask for. */
    fun defaultCount(spec: PhotoSpec): Int = min(2, maxCount(spec))

    /** The tightest grid holding [count] photos, portrait sheet preferred. */
    fun layout(spec: PhotoSpec, count: Int): Layout {
        val n = count.coerceIn(1, maxCount(spec))
        var best: Layout? = null
        var bestCells = Int.MAX_VALUE
        for (landscape in listOf(false, true)) {
            val (w, h) = if (landscape) LONG_MM to SHORT_MM else SHORT_MM to LONG_MM
            val (maxCols, maxRows) = maxGrid(spec, w, h)
            if (maxCols == 0 || maxRows == 0) continue
            for (cols in 1..maxCols) {
                val rows = ceil(n.toDouble() / cols).toInt()
                if (rows > maxRows) continue
                if (cols * rows < bestCells) {
                    bestCells = cols * rows
                    best = Layout(landscape, cols, rows)
                }
            }
        }
        return best ?: Layout(false, 1, 1)
    }

    private fun px(mm: Double): Int = (mm / 25.4 * PhotoSpec.DPI).roundToInt()

    /** Renders a 1200 × 1800 px (or 1800 × 1200 px) sheet with [count] copies of [photo]. */
    fun render(photo: Bitmap, spec: PhotoSpec, count: Int): Bitmap {
        val layout = layout(spec, count)
        val n = count.coerceIn(1, layout.cols * layout.rows)
        val sheetW = if (layout.landscape) px(LONG_MM) else px(SHORT_MM)
        val sheetH = if (layout.landscape) px(SHORT_MM) else px(LONG_MM)
        val photoW = spec.pixelWidth
        val photoH = spec.pixelHeight
        val gap = px(GAP_MM)

        val blockW = layout.cols * photoW + (layout.cols - 1) * gap
        val blockH = layout.rows * photoH + (layout.rows - 1) * gap
        val originX = (sheetW - blockW) / 2
        val originY = (sheetH - blockH) / 2

        val out = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(184, 184, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }

        for (i in 0 until n) {
            val col = i % layout.cols
            val row = i / layout.cols
            val left = (originX + col * (photoW + gap)).toFloat()
            val top = (originY + row * (photoH + gap)).toFloat()
            val rect = RectF(left, top, left + photoW, top + photoH)
            canvas.drawBitmap(photo, null, rect, photoPaint)
            // Dashed cutting guide just outside the photo edge.
            canvas.drawRect(RectF(rect.left - 3, rect.top - 3, rect.right + 3, rect.bottom + 3), guidePaint)
        }
        return out
    }
}
