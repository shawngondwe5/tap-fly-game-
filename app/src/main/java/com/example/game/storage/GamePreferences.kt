package com.example.game.storage

import android.content.Context
import android.content.SharedPreferences
import com.example.game.model.GameSettings
import com.example.game.model.LiftSensitivity

class GamePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_SCORE, value).apply()

    var bestDistance: Int
        get() = prefs.getInt(KEY_BEST_DISTANCE, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_DISTANCE, value).apply()

    var totalStars: Int
        get() = prefs.getInt(KEY_TOTAL_STARS, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_STARS, value).apply()

    fun loadSettings(): GameSettings {
        val sensName = prefs.getString(KEY_SENSITIVITY, LiftSensitivity.BALANCED.name)
        val sensitivity = LiftSensitivity.entries.firstOrNull { it.name == sensName }
            ?: LiftSensitivity.BALANCED
        return GameSettings(
            sfxEnabled = prefs.getBoolean(KEY_SFX, true),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            engineEnabled = prefs.getBoolean(KEY_ENGINE, true),
            liftSensitivity = sensitivity
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_SFX, settings.sfxEnabled)
            .putBoolean(KEY_MUSIC, settings.musicEnabled)
            .putBoolean(KEY_ENGINE, settings.engineEnabled)
            .putString(KEY_SENSITIVITY, settings.liftSensitivity.name)
            .apply()
    }

    fun resetBestScore() {
        prefs.edit()
            .putInt(KEY_BEST_SCORE, 0)
            .putInt(KEY_BEST_DISTANCE, 0)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "windspire_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_BEST_DISTANCE = "best_distance"
        private const val KEY_TOTAL_STARS = "total_stars"
        private const val KEY_SFX = "sfx_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_ENGINE = "engine_enabled"
        private const val KEY_SENSITIVITY = "lift_sensitivity"
    }
}
