package com.example.data

import android.content.Context
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserPreferences(
    val defaultGoalDays: Int = 14,
    val defaultUseInstallTime: Boolean = true,
    val autoCheckInOnOpen: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class PreferencesRepository(context: Context) {
    private val prefs = context.getSharedPreferences("betatrack_prefs", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(load())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun load(): UserPreferences {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        return UserPreferences(
            defaultGoalDays = prefs.getInt(KEY_GOAL_DAYS, 14).coerceIn(1, 365),
            defaultUseInstallTime = prefs.getBoolean(KEY_USE_INSTALL_TIME, true),
            autoCheckInOnOpen = prefs.getBoolean(KEY_AUTO_CHECKIN, true),
            themeMode = theme
        )
    }

    fun setDefaultGoalDays(days: Int) {
        val safe = days.coerceIn(1, 365)
        prefs.edit().putInt(KEY_GOAL_DAYS, safe).apply()
        _preferences.value = _preferences.value.copy(defaultGoalDays = safe)
    }

    fun setDefaultUseInstallTime(useInstallTime: Boolean) {
        prefs.edit().putBoolean(KEY_USE_INSTALL_TIME, useInstallTime).apply()
        _preferences.value = _preferences.value.copy(defaultUseInstallTime = useInstallTime)
    }

    fun setAutoCheckInOnOpen(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECKIN, enabled).apply()
        _preferences.value = _preferences.value.copy(autoCheckInOnOpen = enabled)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    companion object {
        private const val KEY_GOAL_DAYS = "default_goal_days"
        private const val KEY_USE_INSTALL_TIME = "default_use_install_time"
        private const val KEY_AUTO_CHECKIN = "auto_check_in_on_open"
        private const val KEY_THEME = "theme_mode"
    }
}
