package dev.tvsopen.ui.theme

import android.content.Context

/**
 * Theme preferences for the app.
 * Separate from RidePrefs because these affect display only, not behaviour.
 */
object ThemePrefs {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_DARK_THEME = "dark_theme"

    fun isDarkTheme(ctx: Context): Boolean {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME, false)
    }

    fun setDarkTheme(ctx: Context, dark: Boolean) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, dark)
            .apply()
    }

    fun reload(ctx: Context) {
        // No-op: theme is read from prefs on each compose
    }
}