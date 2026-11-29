package io.github.tohrutodo.tohru.ui

import android.content.SharedPreferences
import androidx.core.content.edit

// Appearance switches shared by the main activity, the quick overlay and the
// settings screen. The defaults are part of the reset contract.
object AppearanceSettings {
    const val KEY_DYNAMIC = "dynamic"
    const val KEY_HAPTICS = "haptics"

    const val DEFAULT_DYNAMIC = true
    const val DEFAULT_HAPTICS = true

    fun readDynamic(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_DYNAMIC, DEFAULT_DYNAMIC)

    fun readHaptics(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_HAPTICS, DEFAULT_HAPTICS)

    fun saveDynamic(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC, enabled) }
    }

    fun saveHaptics(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
    }
}
