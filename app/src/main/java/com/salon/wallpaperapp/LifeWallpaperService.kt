package com.salon.wallpaperapp

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.Calendar

/**
 * Live Wallpaper Service that renders a year-based day calendar.
 * Displays a grid of circles representing days lived vs. days remaining in the current year.
 * A daily reminder to make the most of each day - don't waste them!
 */
class LifeWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return DayCalendarEngine()
    }

    inner class DayCalendarEngine : Engine() {

        // Paint objects for drawing
        private val livedPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        private val futurePaint = Paint().apply {
            color = Color.parseColor("#3A3A3A") // Dark gray
            style = Paint.Style.FILL  // FILLED circles, not hollow!
            isAntiAlias = true
        }

        private val currentDayPaint = Paint().apply {
            color = Color.parseColor("#DC143C") // Deep red - urgency & importance
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        private val backgroundPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }

        private val textPaint = Paint().apply {
            color = Color.WHITE
            textSize = 48f
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        private val subtextPaint = Paint().apply {
            color = Color.parseColor("#8E8E93")
            textSize = 24f
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        private val accentTextPaint = Paint().apply {
            color = Color.parseColor("#DC143C") // Default, will be updated
            textSize = 24f
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        private val prefs = getSharedPreferences("wallpaper_prefs", android.content.Context.MODE_PRIVATE)
        private val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "accent_color") {
                updateColors()
                drawFrame()
            }
        }

        init {
            updateColors()
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
        }

        private fun updateColors() {
            val colorHex = prefs.getString("accent_color", "#DC143C") ?: "#DC143C"
            val colorInt = android.graphics.Color.parseColor(colorHex)
            currentDayPaint.color = colorInt
            accentTextPaint.color = colorInt
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) {
                updateColors() // Ensure color is fresh
                drawFrame()
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            updateColors()
            drawFrame()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder?) {
            super.onSurfaceCreated(holder)
            updateColors()
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            super.onSurfaceDestroyed(holder)
        }

        /**
         * Main drawing function - renders the year calendar grid
         */
        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null

            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val width = canvas.width.toFloat()
                    val height = canvas.height.toFloat()

                    // Black background
                    canvas.drawRect(0f, 0f, width, height, backgroundPaint)

                    // Get current year data
                    val calendar = Calendar.getInstance()
                    val currentYear = calendar.get(Calendar.YEAR)
                    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
                    val totalDaysInYear = if (isLeapYear(currentYear)) 366 else 365
                    val daysRemaining = totalDaysInYear - dayOfYear
                    val percentComplete = (dayOfYear.toFloat() / totalDaysInYear * 100).toInt()

                    // Grid configuration - TIGHTENED FOR AESTHETIC SPACING
                    val columns = 15
                    val rows = 25  // 15×25 = 375 cells (enough for 366 days)
                    
                    // Controlled margins for a centered, professional look
                    val sideMargin = 60f // Increased side margin to center the grid
                    val topMargin = 300f // Clears lockscreen time/date
                    val bottomTextSpace = 100f
                    
                    // Available height for the grid
                    val availableHeight = height - topMargin - bottomTextSpace
                    val availableWidth = width - (2 * sideMargin)
                    
                    // Calculate cell size based on both dimensions to tighten spacing
                    val cellSizeFromWidth = availableWidth / columns
                    val cellSizeFromHeight = availableHeight / rows
                    
                    // Use the smaller of the two to ensure it fits and is compact
                    val cellSize = minOf(cellSizeFromWidth, cellSizeFromHeight)
                    
                    // DOT SIZE: Adjusted to 26% to keep visual size with smaller cells
                    val radius = cellSize * 0.26f
                    
                    // Recalculate actual grid dimensions
                    val actualGridWidth = cellSize * columns
                    val actualGridHeight = cellSize * rows
                    
                    // CENTER the grid horizontally and vertically in available space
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
                    
                    // Text at bottom - USES ACCENT COLOR FOR BETTER VISIBILITY
                    val statsText = "$daysRemaining days left • $percentComplete%"
                    canvas.drawText(statsText, width / 2, height - 35f, accentTextPaint)
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }

        /**
         * Checks if a year is a leap year
         * @param year The year to check
         * @return true if leap year, false otherwise
         */
        private fun isLeapYear(year: Int): Boolean {
            return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
        }
    }
}
