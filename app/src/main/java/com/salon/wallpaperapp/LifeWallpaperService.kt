package com.salon.wallpaperapp

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * Live Wallpaper Service that renders whichever dot-grid calendar the user has
 * selected (Year, Lifespan, Goal, Relationship, or Birthday). The grid always
 * reflects "right now" - it's recomputed on every draw, so it never goes stale
 * even if the app hasn't been opened in a long time.
 */
class LifeWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return DayCalendarEngine()
    }

    inner class DayCalendarEngine : Engine() {

        private val prefs = getSharedPreferences("wallpaper_prefs", android.content.Context.MODE_PRIVATE)
        private val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            // Any calendar-related preference (type, dates, accent color, ...) can change
            // what should be on screen right now, so just redraw on any change.
            drawFrame()
        }

        init {
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) {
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
            drawFrame()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder?) {
            super.onSurfaceCreated(holder)
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            super.onDestroy()
            prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: android.graphics.Canvas? = null

            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val accentColorHex = prefs.getString("accent_color", "#DC143C") ?: "#DC143C"
                    val data = CalendarCalculator.compute(this@LifeWallpaperService)
                    WallpaperRenderer.drawCalendar(canvas, canvas.width, canvas.height, accentColorHex, data)
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }
    }
}
