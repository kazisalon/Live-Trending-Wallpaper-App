package com.salon.wallpaperapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.min

/**
 * Draws the dot-grid calendar wallpaper. This is the single source of truth for the
 * visual layout - both the live wallpaper engine ([LifeWallpaperService]) and the
 * static wallpaper path ([DailyWallpaperWorker], [MainActivity]) call [drawCalendar]
 * so the two can never visually drift apart.
 */
object WallpaperRenderer {

    fun renderWallpaper(context: Context, width: Int, height: Int, accentColorHex: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawCalendar(canvas, width, height, accentColorHex, CalendarCalculator.compute(context))
        return bitmap
    }

    fun drawCalendar(canvas: Canvas, width: Int, height: Int, accentColorHex: String, data: CalendarGridData) {
        val accentColor = try {
            Color.parseColor(accentColorHex)
        } catch (e: IllegalArgumentException) {
            Color.parseColor("#DC143C")
        }

        val backgroundPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        val livedPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val futurePaint = Paint().apply {
            color = Color.parseColor("#3A3A3A")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val currentDayPaint = Paint().apply {
            color = accentColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 44f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val accentTextPaint = Paint().apply {
            color = accentColor
            textSize = 24f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        val columns = data.columns.coerceAtLeast(1)
        val totalUnits = data.totalUnits.coerceAtLeast(0)
        val rows = if (totalUnits == 0) 1 else ceil(totalUnits / columns.toFloat()).toInt().coerceAtLeast(1)

        val drawTitle = data.showTitleOnWallpaper && data.title.isNotBlank()
        val sideMargin = 60f
        val titleSpace = if (drawTitle) 70f else 0f
        // Scales with screen height instead of a fixed pixel value, since lock-screen clock
        // widgets vary a lot in height across OEM skins (some reserve much more than others).
        val clockClearance = height * 0.24f
        val topMargin = clockClearance + titleSpace
        val bottomTextSpace = 100f

        val availableHeight = height - topMargin - bottomTextSpace
        val availableWidth = width - (2 * sideMargin)

        val cellSizeFromWidth = availableWidth / columns
        val cellSizeFromHeight = availableHeight / rows
        val cellSize = min(cellSizeFromWidth, cellSizeFromHeight)
        val radius = cellSize * 0.26f

        val actualGridWidth = cellSize * columns
        val actualGridHeight = cellSize * rows
        val gridStartX = (width - actualGridWidth) / 2
        val gridStartY = topMargin + (availableHeight - actualGridHeight) / 2

        if (drawTitle) {
            canvas.drawText(data.title, width / 2f, clockClearance + 44f, titlePaint)
        }

        for (i in 0 until totalUnits) {
            val row = i / columns
            val col = i % columns
            if (row >= rows) break

            val cx = gridStartX + (col * cellSize) + (cellSize / 2)
            val cy = gridStartY + (row * cellSize) + (cellSize / 2)

            val paint = when {
                i < data.elapsedUnits -> livedPaint
                i == data.currentIndex -> currentDayPaint
                else -> futurePaint
            }

            canvas.drawCircle(cx, cy, radius, paint)
        }

        canvas.drawText(data.bottomText, width / 2f, height - 35f, accentTextPaint)
    }
}
