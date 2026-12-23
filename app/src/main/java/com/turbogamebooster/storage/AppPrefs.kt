package com.turbogamebooster.storage

import android.content.Context

/** Petites préférences locales (jeu sélectionné, mapping actif, etc.). */
class AppPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("tgb_prefs", Context.MODE_PRIVATE)

    var selectedGamePackage: String?
        get() = sp.getString("selected_pkg", null)
        set(value) { sp.edit().putString("selected_pkg", value).apply() }

    var selectedGameName: String?
        get() = sp.getString("selected_name", null)
        set(value) { sp.edit().putString("selected_name", value).apply() }

    var keyMappingEnabled: Boolean
        get() = sp.getBoolean("km_enabled", true)
        set(value) { sp.edit().putBoolean("km_enabled", value).apply() }

    var gamingSessions: Int
        get() = sp.getInt("sessions", 0)
        set(value) { sp.edit().putInt("sessions", value).apply() }

    /** Filtre "Ne pas déranger" d'origine, restauré à la fin de la session (-1 = rien de sauvegardé). */
    var savedInterruptionFilter: Int
        get() = sp.getInt("saved_dnd", -1)
        set(value) { sp.edit().putInt("saved_dnd", value).apply() }
}
