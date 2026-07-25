package com.salon.wallpaperapp

/**
 * The set of countdown/progress calendars the wallpaper can render.
 * [key] is the persisted SharedPreferences value - do not rename existing entries,
 * it would silently reset every installed user back to YEAR.
 */
enum class CalendarType(val key: String, val displayName: String, val description: String) {
    YEAR(
        key = "YEAR",
        displayName = "Year",
        description = "Days lived vs. remaining in the current year"
    ),
    LIFESPAN(
        key = "LIFESPAN",
        displayName = "Lifespan",
        description = "Weeks of your life, from birth to life expectancy"
    ),
    GOAL(
        key = "GOAL",
        displayName = "Goal",
        description = "Countdown to any custom event or deadline"
    ),
    RELATIONSHIP(
        key = "RELATIONSHIP",
        displayName = "Relationship",
        description = "Days together since your anniversary"
    ),
    BIRTHDAY(
        key = "BIRTHDAY",
        displayName = "Birthday",
        description = "Countdown to your next birthday"
    );

    companion object {
        fun fromKey(key: String?): CalendarType = entries.find { it.key == key } ?: YEAR
    }
}
