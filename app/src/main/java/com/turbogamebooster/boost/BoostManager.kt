package com.turbogamebooster.boost

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.BatteryManager
import com.turbogamebooster.core.InstalledApp
import com.turbogamebooster.storage.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class BoostResult(
    val freeRamMbBefore: Long,
    val freeRamMbAfter: Long,
    val batteryPercent: Int,
    /** Actions réellement exécutées. Vide = rien n'a pu être fait. */
    val actions: List<String>,
    /** Ce qui n'a pas pu être fait, et pourquoi. */
    val notes: List<String>
) {
    val success: Boolean get() = actions.isNotEmpty()
}

/**
 * Seules des actions réelles, sans root :
 *  - demander l'arrêt des processus d'arrière-plan des apps utilisateur
 *    (ActivityManager.killBackgroundProcesses) ; l'effet est mesuré en comparant
 *    la RAM libre avant/après, jamais annoncé d'avance ;
 *  - activer "Ne pas déranger" (priorités uniquement) si l'utilisateur a donné l'accès.
 */
class BoostManager(context: Context) {
    private val context = context.applicationContext
    private val prefs = AppPrefs(this.context)

    /** Apps utilisateur (hors système) visibles dans le lanceur, hors app et jeu exclus. */
    @Suppress("DEPRECATION")
    fun optimizableApps(excludePackage: String?): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .filter { it.packageName != context.packageName && it.packageName != excludePackage }
            .distinctBy { it.packageName }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun runBoost(
        gamePackage: String?,
        closeBackgroundApps: Boolean,
        enableDnd: Boolean
    ): BoostResult = withContext(Dispatchers.Default) {
        val actions = mutableListOf<String>()
        val notes = mutableListOf<String>()
        val before = freeRamMb()

        if (closeBackgroundApps) {
            val apps = optimizableApps(gamePackage)
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            apps.forEach { am.killBackgroundProcesses(it.packageName) }
            actions.add("Arrêt demandé pour ${apps.size} apps en arrière-plan")
            delay(700) // laisse Android libérer la mémoire avant de mesurer
        }

        if (enableDnd) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.isNotificationPolicyAccessGranted) {
                if (prefs.savedInterruptionFilter < 0) {
                    prefs.savedInterruptionFilter = nm.currentInterruptionFilter
                }
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                actions.add("Mode Ne pas déranger activé (prioritaires uniquement)")
            } else {
                notes.add("Ne pas déranger : accès non accordé (Paramètres de l'app)")
            }
        }

        val after = freeRamMb()
        if (closeBackgroundApps) {
            actions.add("RAM libre : $before Mo → $after Mo")
        }
        BoostResult(before, after, batteryPercent(), actions, notes)
    }

    /** Remet "Ne pas déranger" dans l'état d'avant le Boost. */
    fun restoreDnd() {
        val saved = prefs.savedInterruptionFilter
        val nm = context.getSystemService(NotificationManager::class.java)
        if (saved > 0 && nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(saved)
        }
        prefs.savedInterruptionFilter = -1
    }

    private fun freeRamMb(): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.availMem / (1024 * 1024)
    }

    private fun batteryPercent(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
}
