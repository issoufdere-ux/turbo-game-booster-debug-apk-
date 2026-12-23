package com.turbogamebooster.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.turbogamebooster.MainActivity
import com.turbogamebooster.R

/**
 * Sans passage au premier plan, Android arrête les services de l'app dès que le
 * jeu prend l'écran : le panneau, le crosshair et le VPN doivent donc afficher
 * une notification persistante.
 */
object ForegroundHelper {
    const val CHANNEL_ID = "tgb_foreground"

    val specialUseType: Int
        get() = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0

    val mediaPlaybackType: Int
        get() = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Turbo Game Booster", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }

    /** Retourne false si Android refuse de passer le service au premier plan. */
    fun startForeground(
        service: Service,
        id: Int,
        text: String,
        type: Int,
        stopAction: PendingIntent? = null
    ): Boolean {
        ensureChannel(service)
        val openApp = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(service, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Turbo Game Booster")
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
        if (stopAction != null) {
            builder.addAction(0, "Arrêter", stopAction)
        }
        return try {
            ServiceCompat.startForeground(service, id, builder.build(), type)
            true
        } catch (e: Exception) {
            false
        }
    }
}
