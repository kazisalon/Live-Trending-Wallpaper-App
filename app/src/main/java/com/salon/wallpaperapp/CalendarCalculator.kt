package com.salon.wallpaperapp

import android.content.Context
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

/**
 * Everything needed to draw one frame of the dot-grid wallpaper:
 * a header label, a grid shape, which dots are "lived"/"current", and a footer line.
 * Dot index 0 is the top-left cell; indices fill left-to-right, top-to-bottom.
 */
data class CalendarGridData(
    val title: String,
    val columns: Int,
    val totalUnits: Int,
    val elapsedUnits: Int,
    val currentIndex: Int, // -1 if no dot should be highlighted as "today"
    val bottomText: String,
    // Year's title is just the current year number - redundant on the wallpaper itself
    // (the device's own lock-screen clock already shows the date) and prone to overlapping
    // it, since clock widget height varies a lot across OEM skins. Still shown in-app.
    val showTitleOnWallpaper: Boolean = true
)

/**
 * Computes [CalendarGridData] for whichever [CalendarType] the user has selected,
 * reading its configuration from the shared "wallpaper_prefs" store. Used by both
 * the live wallpaper engine and the static wallpaper renderer so the two never drift.
 */
object CalendarCalculator {
    const val PREFS_NAME = "wallpaper_prefs"
    const val KEY_CALENDAR_TYPE = "calendar_type"

    const val KEY_GOAL_TITLE = "goal_title"
    const val KEY_GOAL_START_MILLIS = "goal_start_millis"
    const val KEY_GOAL_TARGET_MILLIS = "goal_target_millis"

    const val KEY_RELATIONSHIP_TITLE = "relationship_title"
    const val KEY_RELATIONSHIP_START_MILLIS = "relationship_start_millis"

    const val KEY_BIRTHDAY_MILLIS = "birthday_millis"

    const val KEY_LIFESPAN_BIRTH_MILLIS = "lifespan_birth_millis"
    const val KEY_LIFESPAN_EXPECTANCY_YEARS = "lifespan_expectancy_years"

    private const val DEFAULT_LIFE_EXPECTANCY_YEARS = 80
    private const val DAY_TARGET_ROWS = 25 // matches the original Year wallpaper's density

    fun currentType(context: Context): CalendarType {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return CalendarType.fromKey(prefs.getString(KEY_CALENDAR_TYPE, CalendarType.YEAR.key))
    }

    fun compute(context: Context): CalendarGridData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return when (currentType(context)) {
            CalendarType.YEAR -> computeYear()
            CalendarType.LIFESPAN -> computeLifespan(prefs)
            CalendarType.GOAL -> computeGoal(prefs)
            CalendarType.RELATIONSHIP -> computeRelationship(prefs)
            CalendarType.BIRTHDAY -> computeBirthday(prefs)
        }
    }

    private fun computeYear(): CalendarGridData {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
        val totalDays = if (isLeapYear(year)) 366 else 365
        val daysRemaining = totalDays - dayOfYear
        val percent = dayOfYear * 100 / totalDays

        return CalendarGridData(
            title = "$year",
            columns = pickColumns(totalDays),
            totalUnits = totalDays,
            elapsedUnits = dayOfYear - 1,
            currentIndex = dayOfYear - 1,
            bottomText = "$daysRemaining days left • $percent%",
            showTitleOnWallpaper = false
        )
    }

    private fun computeGoal(prefs: android.content.SharedPreferences): CalendarGridData {
        val title = prefs.getString(KEY_GOAL_TITLE, "Goal") ?: "Goal"
        val now = System.currentTimeMillis()
        val start = prefs.getLong(KEY_GOAL_START_MILLIS, now)
        val target = prefs.getLong(KEY_GOAL_TARGET_MILLIS, now + TimeUnit.DAYS.toMillis(30))

        val totalDays = daysBetween(start, target).toInt().coerceAtLeast(1)
        val elapsedDays = daysBetween(start, now).toInt().coerceIn(0, totalDays)
        val daysRemaining = (totalDays - elapsedDays).coerceAtLeast(0)
        val percent = elapsedDays * 100 / totalDays

        return CalendarGridData(
            title = title,
            columns = pickColumns(totalDays),
            totalUnits = totalDays,
            elapsedUnits = elapsedDays,
            currentIndex = if (elapsedDays < totalDays) elapsedDays else -1,
            bottomText = if (daysRemaining > 0) "$daysRemaining days left • $percent%" else "Today's the day!"
        )
    }

    private fun computeRelationship(prefs: android.content.SharedPreferences): CalendarGridData {
        val title = prefs.getString(KEY_RELATIONSHIP_TITLE, "Together") ?: "Together"
        val start = prefs.getLong(KEY_RELATIONSHIP_START_MILLIS, System.currentTimeMillis())
        val now = System.currentTimeMillis()

        val totalDaysTogether = daysBetween(start, now).toInt().coerceAtLeast(0)
        // The grid shows progress through the current "anniversary year" (resets each
        // anniversary, like the Year wallpaper); the headline count below stays exact.
        val daysInCurrentCycle = totalDaysTogether % 365
        val totalUnits = 365

        return CalendarGridData(
            title = title,
            columns = pickColumns(totalUnits),
            totalUnits = totalUnits,
            elapsedUnits = daysInCurrentCycle,
            currentIndex = daysInCurrentCycle,
            bottomText = "$totalDaysTogether days together"
        )
    }

    private fun computeBirthday(prefs: android.content.SharedPreferences): CalendarGridData {
        val birthMillis = prefs.getLong(KEY_BIRTHDAY_MILLIS, System.currentTimeMillis())
        val birthCal = Calendar.getInstance().apply { timeInMillis = birthMillis }
        val today = Calendar.getInstance()

        val thisYearBirthday = Calendar.getInstance().apply {
            clear()
            set(today.get(Calendar.YEAR), birthCal.get(Calendar.MONTH), birthCal.get(Calendar.DAY_OF_MONTH))
        }

        val nextBirthday = thisYearBirthday.clone() as Calendar
        val lastBirthday = thisYearBirthday.clone() as Calendar
        if (thisYearBirthday.timeInMillis >= startOfToday()) {
            lastBirthday.add(Calendar.YEAR, -1)
        } else {
            nextBirthday.add(Calendar.YEAR, 1)
        }

        val totalDays = daysBetween(lastBirthday.timeInMillis, nextBirthday.timeInMillis).toInt().coerceAtLeast(1)
        val elapsedDays = daysBetween(lastBirthday.timeInMillis, System.currentTimeMillis()).toInt().coerceIn(0, totalDays)
        val daysRemaining = (totalDays - elapsedDays).coerceAtLeast(0)
        val turningAge = nextBirthday.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)

        return CalendarGridData(
            title = "Birthday",
            columns = pickColumns(totalDays),
            totalUnits = totalDays,
            elapsedUnits = elapsedDays,
            currentIndex = if (elapsedDays < totalDays) elapsedDays else -1,
            bottomText = if (daysRemaining > 0) "$daysRemaining days left • turning $turningAge" else "Happy birthday!"
        )
    }

    private fun computeLifespan(prefs: android.content.SharedPreferences): CalendarGridData {
        val birthMillis = prefs.getLong(KEY_LIFESPAN_BIRTH_MILLIS, System.currentTimeMillis())
        val expectancyYears = prefs.getInt(KEY_LIFESPAN_EXPECTANCY_YEARS, DEFAULT_LIFE_EXPECTANCY_YEARS)

        // Weeks-of-life is the classic "memento mori" grid; using weeks instead of days
        // keeps the dot count in the thousands rather than tens of thousands.
        val totalWeeks = (expectancyYears * 52.1775).toInt().coerceAtLeast(1)
        val elapsedWeeks = (daysBetween(birthMillis, System.currentTimeMillis()) / 7).toInt().coerceIn(0, totalWeeks)
        val weeksRemaining = (totalWeeks - elapsedWeeks).coerceAtLeast(0)
        val percent = elapsedWeeks * 100 / totalWeeks

        return CalendarGridData(
            title = "My Life",
            columns = 52, // one column per week-of-year: each row reads as one year of life
            totalUnits = totalWeeks,
            elapsedUnits = elapsedWeeks,
            currentIndex = if (elapsedWeeks < totalWeeks) elapsedWeeks else -1,
            bottomText = if (weeksRemaining > 0) "$weeksRemaining weeks left • $percent%" else "Every week counts"
        )
    }

    /** Chooses a column count that keeps the grid at roughly [DAY_TARGET_ROWS] rows. */
    private fun pickColumns(totalUnits: Int): Int {
        if (totalUnits <= 0) return 1
        return ceil(totalUnits / DAY_TARGET_ROWS.toFloat()).toInt().coerceAtLeast(1)
    }

    private fun startOfToday(): Long = normalizeToMidnight(System.currentTimeMillis())

    private fun normalizeToMidnight(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun daysBetween(fromMillis: Long, toMillis: Long): Long {
        val from = normalizeToMidnight(fromMillis)
        val to = normalizeToMidnight(toMillis)
        return TimeUnit.MILLISECONDS.toDays(to - from)
    }

    private fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }
}
