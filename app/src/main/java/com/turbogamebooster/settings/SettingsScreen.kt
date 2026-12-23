package com.turbogamebooster.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.turbogamebooster.permissions.PermissionsManager
import kotlinx.coroutines.delay

/** SETTINGS : permissions expliquées une par une, limites connues, informations sur l'app. */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    // Rafraîchit l'état des permissions pendant que l'écran est visible (retour des réglages Android).
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val permissions = remember(tick) { PermissionsManager(context).checkAll() }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun openSettings(id: String) {
        when (id) {
            "overlay" -> context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))
            )
            "accessibility" -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            "dnd" -> context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            "notifications" -> if (Build.VERSION.SDK_INT >= 33) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Paramètres", style = MaterialTheme.typography.headlineSmall)
        Text("Permissions", style = MaterialTheme.typography.titleMedium)
        permissions.forEach { permission ->
            ListItem(
                headlineContent = { Text(permission.label) },
                supportingContent = { Text(permission.explanation) },
                trailingContent = {
                    if (permission.isGranted) {
                        Text("✓ Accordée")
                    } else {
                        Button(onClick = { openSettings(permission.id) }) { Text("Autoriser") }
                    }
                }
            )
            HorizontalDivider()
        }
        Text(
            "Le VPN local de priorité réseau demande son propre consentement système au moment de l'activer.",
            style = MaterialTheme.typography.bodySmall
        )

        Text("Limites connues", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text(
            "• Key Mapping : clavier physique uniquement ; la souris n'est pas gérable sans root.\n" +
                "• Pas de FPS : Android ne le fournit pas de façon fiable.\n" +
                "• Smart Route : recommandation seulement, Android ne permet pas de forcer un jeu sur un réseau.\n" +
                "• Priorité réseau : coupe toutes les autres apps, elle ne limite pas leur débit.",
            style = MaterialTheme.typography.bodySmall
        )

        Text("À propos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text("Turbo Game Booster — version 0.2.0")
        Text("Aucun compte requis. Toutes les données restent sur l'appareil.", style = MaterialTheme.typography.bodySmall)
    }
}
