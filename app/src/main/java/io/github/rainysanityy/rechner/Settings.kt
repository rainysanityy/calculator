package io.github.rainysanityy.rechner

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Alle Einstellungen. Die Standardwerte sind die datensparsamsten bzw. sichersten. */
data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val grouping: Boolean = true,
    val haptics: Boolean = true,
    val degrees: Boolean = true,
    val screenProtection: Boolean = true,
    val keepHistory: Boolean = true,
    val clearOnLeave: Boolean = false,
)

/**
 * Speichert ausschließlich die Einstellungen (App-privat, nicht im Backup).
 * Rechnungen, Ergebnisse und Verlauf werden hier nie abgelegt.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(): Settings {
        val defaults = Settings()
        return try {
            Settings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) }
                    ?: defaults.themeMode,
                dynamicColor = prefs.getBoolean(KEY_DYNAMIC, defaults.dynamicColor),
                grouping = prefs.getBoolean(KEY_GROUPING, defaults.grouping),
                haptics = prefs.getBoolean(KEY_HAPTICS, defaults.haptics),
                degrees = prefs.getBoolean(KEY_DEGREES, defaults.degrees),
                screenProtection = prefs.getBoolean(KEY_PROTECT, defaults.screenProtection),
                keepHistory = prefs.getBoolean(KEY_HISTORY, defaults.keepHistory),
                clearOnLeave = prefs.getBoolean(KEY_CLEAR_ON_LEAVE, defaults.clearOnLeave),
            )
        } catch (e: ClassCastException) {
            // Beschädigte Datei: mit sicheren Standardwerten weiterarbeiten.
            defaults
        }
    }

    fun save(settings: Settings) {
        prefs.edit()
            .clear()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_DYNAMIC, settings.dynamicColor)
            .putBoolean(KEY_GROUPING, settings.grouping)
            .putBoolean(KEY_HAPTICS, settings.haptics)
            .putBoolean(KEY_DEGREES, settings.degrees)
            .putBoolean(KEY_PROTECT, settings.screenProtection)
            .putBoolean(KEY_HISTORY, settings.keepHistory)
            .putBoolean(KEY_CLEAR_ON_LEAVE, settings.clearOnLeave)
            .apply()
    }

    private companion object {
        const val FILE = "settings"
        const val KEY_THEME = "theme"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_GROUPING = "grouping"
        const val KEY_HAPTICS = "haptics"
        const val KEY_DEGREES = "degrees"
        const val KEY_PROTECT = "screen_protection"
        const val KEY_HISTORY = "keep_history"
        const val KEY_CLEAR_ON_LEAVE = "clear_on_leave"
    }
}
