package com.turbogamebooster

import android.app.Application
import com.turbogamebooster.core.ForegroundHelper
import com.turbogamebooster.storage.AppDatabase
import com.turbogamebooster.storage.AppPrefs

/** Point d'entrée : base locale Room + préférences, aucun compte ni cloud. */
class TurboGameBoosterApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val prefs: AppPrefs by lazy { AppPrefs(this) }

    override fun onCreate() {
        super.onCreate()
        ForegroundHelper.ensureChannel(this)
    }
}

fun Application.tgb(): TurboGameBoosterApp = this as TurboGameBoosterApp
