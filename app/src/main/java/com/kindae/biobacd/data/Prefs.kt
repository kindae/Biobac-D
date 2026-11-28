package com.kindae.biobacd.data

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

/** Préférences et progression de l'élève (stockées localement). */
object Prefs {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("biobac", Context.MODE_PRIVATE)
    }

    // --- Favoris -----------------------------------------------------------
    val favorites: Set<String> get() = prefs.getStringSet("favorites", emptySet()).orEmpty()

    fun isFavorite(id: String) = id in favorites

    fun toggleFavorite(id: String): Boolean {
        val set = favorites.toMutableSet()
        val added = if (id in set) { set.remove(id); false } else { set.add(id); true }
        prefs.edit().putStringSet("favorites", set).apply()
        return added
    }

    // --- Progression -------------------------------------------------------
    val done: Set<String> get() = prefs.getStringSet("done", emptySet()).orEmpty()

    fun isDone(id: String) = id in done

    fun setDone(id: String, value: Boolean) {
        val set = done.toMutableSet()
        if (if (value) set.add(id) else set.remove(id)) prefs.edit().putStringSet("done", set).apply()
    }

    var lastPage: String?
        get() = prefs.getString("last", null)
        set(value) = prefs.edit().putString("last", value).apply()

    // --- QCM ---------------------------------------------------------------
    /** Meilleur score obtenu (nombre de bonnes réponses), ou -1 si jamais tenté. */
    fun bestScore(id: String): Int = prefs.getInt("quiz_$id", -1)

    fun saveScore(id: String, score: Int): Boolean {
        if (score <= bestScore(id)) return false
        prefs.edit().putInt("quiz_$id", score).apply()
        return true
    }

    // --- Affichage ---------------------------------------------------------
    var textScale: Float
        get() = prefs.getFloat("text_scale", 1f)
        set(value) = prefs.edit().putFloat("text_scale", value.coerceIn(0.8f, 1.6f)).apply()

    var nightMode: Int
        get() = prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(value) {
            prefs.edit().putInt("night_mode", value).apply()
            AppCompatDelegate.setDefaultNightMode(value)
        }

    // --- Publicité ---------------------------------------------------------
    var lastInterstitial: Long
        get() = prefs.getLong("last_interstitial", 0L)
        set(value) = prefs.edit().putLong("last_interstitial", value).apply()
}
