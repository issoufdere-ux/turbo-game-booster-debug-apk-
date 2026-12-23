package com.turbogamebooster.gamelibrary

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.turbogamebooster.core.InstalledApp
import com.turbogamebooster.storage.GameEntity

/**
 * Détecte les jeux réellement installés via PackageManager (QUERY_ALL_PACKAGES
 * est déclaré dans le Manifest) : catégorie "jeu" déclarée par l'app, ou
 * package connu (Free Fire, COD Mobile, PUBG...).
 */
class InstalledGamesDetector(context: Context) {
    private val context = context.applicationContext

    private val knownGamePackages = mapOf(
        "com.dts.freefireth" to "Free Fire",
        "com.dts.freefiremax" to "Free Fire MAX",
        "com.activision.callofduty.shooter" to "Call of Duty Mobile",
        "com.tencent.ig" to "PUBG Mobile",
        "com.epicgames.fortnite" to "Fortnite",
        "com.gameloft.android.ANMP.GloftA9HM" to "Asphalt 9"
    )

    @Suppress("DEPRECATION")
    private fun installedApplications(): List<ApplicationInfo> {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            pm.getInstalledApplications(0)
        }
    }

    fun detectInstalledGames(): List<GameEntity> {
        val pm = context.packageManager
        return installedApplications()
            .filter { it.packageName != context.packageName }
            .filter { knownGamePackages.containsKey(it.packageName) || it.category == ApplicationInfo.CATEGORY_GAME }
            .map {
                GameEntity(
                    packageName = it.packageName,
                    displayName = knownGamePackages[it.packageName] ?: pm.getApplicationLabel(it).toString(),
                    isManuallyAdded = false
                )
            }
    }

    /** Toutes les apps utilisateur lançables, pour l'ajout manuel d'un jeu. */
    @Suppress("DEPRECATION")
    fun launchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.label.lowercase() }
    }
}
