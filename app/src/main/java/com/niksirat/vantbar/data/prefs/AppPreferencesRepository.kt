package com.niksirat.vantbar.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.niksirat.vantbar.data.model.MapAppPreference
import com.niksirat.vantbar.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vantBarDataStore: DataStore<Preferences> by preferencesDataStore(name = "vantbar_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultReminderMinutes: Int = 30,
    val driverName: String = "",
    val vehiclePlate: String = "",
    val preferredMapApp: MapAppPreference = MapAppPreference.ASK
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
        val DRIVER_NAME = stringPreferencesKey("driver_name")
        val VEHICLE_PLATE = stringPreferencesKey("vehicle_plate")
        val PREFERRED_MAP_APP = stringPreferencesKey("preferred_map_app")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vantBarDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            defaultReminderMinutes = prefs[Keys.DEFAULT_REMINDER_MINUTES] ?: 30,
            driverName = prefs[Keys.DRIVER_NAME] ?: "",
            vehiclePlate = prefs[Keys.VEHICLE_PLATE] ?: "",
            preferredMapApp = MapAppPreference.fromName(
                prefs[Keys.PREFERRED_MAP_APP] ?: MapAppPreference.ASK.name
            )
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vantBarDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.vantBarDataStore.edit { it[Keys.DEFAULT_REMINDER_MINUTES] = minutes }
    }

    suspend fun setDriverProfile(name: String, plate: String) {
        context.vantBarDataStore.edit {
            it[Keys.DRIVER_NAME] = name.trim()
            it[Keys.VEHICLE_PLATE] = plate.trim()
        }
    }

    suspend fun setPreferredMapApp(pref: MapAppPreference) {
        context.vantBarDataStore.edit { it[Keys.PREFERRED_MAP_APP] = pref.name }
    }
}
