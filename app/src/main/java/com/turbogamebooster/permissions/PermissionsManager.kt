package com.turbogamebooster.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.turbogamebooster.keymapping.KeyMappingAccessibilityService

data class AppPermission(
    val id: String,
    val label: String,
    val explanation: String,
    val isGranted: Boolean
)

/** Chaque permission est expliquée à l'utilisateur ; aucune n'est demandée sans raison. */
class PermissionsManager(context: Context) {
    private val context = context.applicationContext

    fun checkAll(): List<AppPermission> = listOf(
        AppPermission(
            "overlay", "Affichage par-dessus les apps",
            "Nécessaire pour le Game Panel flottant et le Crosshair.",
            Settings.canDrawOverlays(context)
        ),
        AppPermission(
            "accessibility", "Service d'accessibilité",
            "Nécessaire au Key Mapping : il simule des appuis tactiles à partir de ton clavier physique. Il ne lit pas le contenu de l'écran.",
            isAccessibilityEnabled()
        ),
        AppPermission(
            "dnd", "Accès « Ne pas déranger »",
            "Permet au Boost de couper les notifications pendant le jeu, puis de les rétablir.",
            context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        ),
        AppPermission(
            "notifications", "Notifications",
            "Nécessaire pour afficher la notification des services actifs (panneau, VPN local, musique).",
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    )

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val mine = ComponentName(context, KeyMappingAccessibilityService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
    }
}
