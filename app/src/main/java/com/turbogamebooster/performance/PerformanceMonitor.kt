package com.turbogamebooster.performance

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File

data class PerformanceSnapshot(
    val totalRamMb: Long,
    val usedRamMb: Long,
    val freeRamMb: Long,
    val batteryPercent: Int,
    val batteryTemperatureCelsius: Float?,
    val cpuFrequencyMhz: Int?
)

/**
 * Uniquement des données réellement lisibles. Pas de FPS (aucune API publique
 * fiable). Température et fréquence CPU : null si Android ne les expose pas.
 */
class PerformanceMonitor(context: Context) {
    private val context = context.applicationContext

    fun snapshot(): PerformanceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)

        val battery: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val tempTenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE

        return PerformanceSnapshot(
            totalRamMb = info.totalMem / (1024 * 1024),
            usedRamMb = (info.totalMem - info.availMem) / (1024 * 1024),
            freeRamMb = info.availMem / (1024 * 1024),
            batteryPercent = percent,
            batteryTemperatureCelsius = if (tempTenths == Int.MIN_VALUE) null else tempTenths / 10f,
            cpuFrequencyMhz = readCpuFrequencyMhz()
        )
    }

    private fun readCpuFrequencyMhz(): Int? {
        return try {
            val khz = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
                .readText().trim().toLong()
            (khz / 1000).toInt()
        } catch (e: Exception) {
            null
        }
    }
}
