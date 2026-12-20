package com.abhi.smartspend.data


import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.stringPreferencesKey

private val Context.store by preferencesDataStore("settings")

data class ReminderPrefs(val enabled: Boolean, val hour: Int, val minute: Int)
enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}
class SettingsStore(private val ctx: Context) {
    private val salaryKey = longPreferencesKey("salary_minor")
    private val remindOn = booleanPreferencesKey("reminders_on")
    private val remindHour = intPreferencesKey("reminder_hour")
    private val remindMinute = intPreferencesKey("reminder_minute")

    val salaryMinor: Flow<Long> = ctx.store.data.map { it[salaryKey] ?: 8_500_000L }
    suspend fun setSalary(minor: Long) { ctx.store.edit { it[salaryKey] = minor } }

    val reminderPrefs: Flow<ReminderPrefs> = ctx.store.data.map {
        ReminderPrefs(it[remindOn] ?: true, it[remindHour] ?: 9, it[remindMinute] ?: 0)
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        ctx.store.edit {
            it[remindOn] = enabled
            it[remindHour] = hour
            it[remindMinute] = minute
        }
    }

    private val themeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = ctx.store.data.map { prefs ->
        ThemeMode.entries.firstOrNull {
            it.name == prefs[themeKey]
        } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        ctx.store.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    private val onboardingKey =
        booleanPreferencesKey("onboarding_complete")

    val onboardingComplete: Flow<Boolean> =
        ctx.store.data.map { prefs ->
            prefs[onboardingKey] ?: false
        }

    suspend fun completeOnboarding() {
        ctx.store.edit { prefs ->
            prefs[onboardingKey] = true
        }
    }

    private val dashboardNameKey =
        stringPreferencesKey("dashboard_name")

    val dashboardName: Flow<String> = ctx.store.data.map { prefs ->
        prefs[dashboardNameKey]?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "SmartSpend"
    }

    suspend fun setDashboardName(name: String) {
        val cleaned = name.trim().take(30).ifBlank { "SmartSpend" }

        ctx.store.edit { prefs ->
            prefs[dashboardNameKey] = cleaned
        }
    }

}