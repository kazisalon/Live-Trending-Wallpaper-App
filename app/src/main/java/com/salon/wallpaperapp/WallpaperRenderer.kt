package com.salon.wallpaperapp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.util.Calendar

/**
 * Utility class to render the year calendar wallpaper to a static bitmap.
 * Used for background daily wallpaper updates.
 */
object WallpaperRenderer {

    fun renderWallpaper(width: Int, height: Int, accentColorHex: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Paint objects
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
            color = Color.parseColor("#3A3A3A") // Dark gray
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val accentColor = try {
            Color.parseColor(accentColorHex)
        } catch (e: Exception) {
            Color.parseColor("#DC143C") // Default red
        }

        val currentDayPaint = Paint().apply {
            color = accentColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val accentTextPaint = Paint().apply {
            color = accentColor
            textSize = 24f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        // Draw background
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        // Get current year data
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val totalDaysInYear = if (isLeapYear(currentYear)) 366 else 365
        val daysRemaining = totalDaysInYear - dayOfYear
        val percentComplete = (dayOfYear.toFloat() / totalDaysInYear * 100).toInt()

        // Grid configuration - Matches LifeWallpaperService
        val columns = 15
        val rows = 25
        
        val sideMargin = 60f
        val topMargin = 300f
        val bottomTextSpace = 100f
        
        val availableHeight = height - topMargin - bottomTextSpace
        val availableWidth = width - (2 * sideMargin)
        
        val cellSizeFromWidth = availableWidth / columns
        val cellSizeFromHeight = availableHeight / rows
        
        val cellSize = minOf(cellSizeFromWidth, cellSizeFromHeight)
        val radius = cellSize * 0.26f
        
        val actualGridWidth = cellSize * columns
        val actualGridHeight = cellSize * rows
        
        val gridStartX = (width - actualGridWidth) / 2
        val gridStartY = topMargin + (availableHeight - actualGridHeight) / 2

        // Draw grid
        for (day in 1..totalDaysInYear) {
            val row = (day - 1) / columns
            val col = (day - 1) % columns
            
            if (row >= rows) break
            
            val cx = gridStartX + (col * cellSize) + (cellSize / 2)
            val cy = gridStartY + (row * cellSize) + (cellSize / 2)

            val paint = when {
                day < dayOfYear -> livedPaint
                day == dayOfYear -> currentDayPaint
                else -> futurePaint
            }

            canvas.drawCircle(cx, cy, radius, paint)
        }

        // Text at bottom
        val statsText = "$daysRemaining days left • $percentComplete%"
        canvas.drawText(statsText, width / 2f, height - 35f, accentTextPaint)

        return bitmap
    }

    private fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }
}
