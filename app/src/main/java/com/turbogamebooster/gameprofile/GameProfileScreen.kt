package com.turbogamebooster.gameprofile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.turbogamebooster.core.findMainActivity
import com.turbogamebooster.crosshair.CrosshairOverlayService
import com.turbogamebooster.gamepanel.GamePanelOverlayService
import com.turbogamebooster.navigation.Screen
import com.turbogamebooster.network.GameTrafficPriorityVpnService
import kotlin.math.roundToInt

/** GAME PROFILE : Boost, Key Mapping, Game Panel, Crosshair, priorité réseau pour un jeu. */
@Composable
fun GameProfileScreen(
    navController: NavHostController,
    gameId: String,
    viewModel: GameProfileViewModel = viewModel()
) {
    val context = LocalContext.current
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    val profile by viewModel.profile.collectAsState()
    val gameName by viewModel.gameName.collectAsState()
    var isBoostGame by remember { mutableStateOf(viewModel.selectedPackage() == gameId) }
    var vpnRunning by remember { mutableStateOf(GameTrafficPriorityVpnService.isRunning) }
    val canOverlay = Settings.canDrawOverlays(context)

    fun askOverlayPermission() {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))
        )
    }

    fun applyCrosshair(enabled: Boolean, style: String, size: Int, offsetX: Int, offsetY: Int) {
        if (enabled && canOverlay) {
            CrosshairOverlayService.start(context, style, size, offsetX, offsetY)
        } else {
            CrosshairOverlayService.stop(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(gameName.ifEmpty { gameId }, style = MaterialTheme.typography.headlineSmall)
        Text(gameId, style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                viewModel.selectAsBoostGame()
                isBoostGame = true
            }) { Text(if (isBoostGame) "✓ Jeu du Boost" else "Choisir pour le Boost") }
            Button(onClick = { context.findMainActivity()?.startGamingMode(gameId) }) { Text("▶ Lancer le jeu") }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Boost", style = MaterialTheme.typography.titleMedium)
                ListItem(
                    headlineContent = { Text("Arrêter les apps en arrière-plan") },
                    trailingContent = {
                        Switch(
                            checked = profile.boostCloseBackgroundApps,
                            onCheckedChange = { v -> viewModel.mutate { it.copy(boostCloseBackgroundApps = v) } }
                        )
                    }
                )
                ListItem(
                    headlineContent = { Text("Ne pas déranger") },
                    supportingContent = { Text("Nécessite l'accès « Ne pas déranger » (Paramètres de l'app).") },
                    trailingContent = {
                        Switch(
                            checked = profile.boostEnableDnd,
                            onCheckedChange = { v -> viewModel.mutate { it.copy(boostEnableDnd = v) } }
                        )
                    }
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Key Mapping", style = MaterialTheme.typography.titleMedium)
                ListItem(
                    headlineContent = { Text("Ouvrir l'éditeur") },
                    supportingContent = { Text("Clavier physique → appuis tactiles") },
                    modifier = Modifier.clickable {
                        navController.navigate(Screen.KeyMapping.buildRoute(gameId))
                    }
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Game Panel", style = MaterialTheme.typography.titleMedium)
                ListItem(
                    headlineContent = { Text("Afficher au lancement du jeu") },
                    trailingContent = {
                        Switch(
                            checked = profile.gamePanelEnabled,
                            onCheckedChange = { v -> viewModel.mutate { it.copy(gamePanelEnabled = v) } }
                        )
                    }
                )
                if (!canOverlay) {
                    Button(onClick = { askOverlayPermission() }) { Text("Autoriser l'affichage par-dessus les apps") }
                } else {
                    OutlinedButton(onClick = { GamePanelOverlayService.start(context, gameId) }) { Text("Afficher le panneau maintenant") }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Crosshair", style = MaterialTheme.typography.titleMedium)
                ListItem(
                    headlineContent = { Text("Activer (aperçu en direct)") },
                    supportingContent = { Text("S'affiche par-dessus tout jusqu'à désactivation ou fin de session.") },
                    trailingContent = {
                        Switch(
                            checked = profile.crosshairEnabled,
                            onCheckedChange = { v ->
                                viewModel.mutate { it.copy(crosshairEnabled = v) }
                                if (v && !canOverlay) {
                                    askOverlayPermission()
                                } else {
                                    applyCrosshair(v, profile.crosshairStyleId, profile.crosshairSizeDp, profile.crosshairOffsetX, profile.crosshairOffsetY)
                                }
                            }
                        )
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("cross" to "Croix", "dot" to "Point", "circle" to "Cercle").forEach { (id, label) ->
                        FilterChip(
                            selected = profile.crosshairStyleId == id,
                            onClick = {
                                viewModel.mutate { it.copy(crosshairStyleId = id) }
                                if (profile.crosshairEnabled) {
                                    applyCrosshair(true, id, profile.crosshairSizeDp, profile.crosshairOffsetX, profile.crosshairOffsetY)
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Taille : " + profile.crosshairSizeDp + " dp")
                Slider(
                    value = profile.crosshairSizeDp.toFloat(),
                    onValueChange = { v -> viewModel.mutate { it.copy(crosshairSizeDp = v.roundToInt()) } },
                    onValueChangeFinished = {
                        if (profile.crosshairEnabled) {
                            applyCrosshair(true, profile.crosshairStyleId, profile.crosshairSizeDp, profile.crosshairOffsetX, profile.crosshairOffsetY)
                        }
                    },
                    valueRange = 16f..96f
                )
                Text("Décalage horizontal : " + profile.crosshairOffsetX + " dp")
                Slider(
                    value = profile.crosshairOffsetX.toFloat(),
                    onValueChange = { v -> viewModel.mutate { it.copy(crosshairOffsetX = v.roundToInt()) } },
                    onValueChangeFinished = {
                        if (profile.crosshairEnabled) {
                            applyCrosshair(true, profile.crosshairStyleId, profile.crosshairSizeDp, profile.crosshairOffsetX, profile.crosshairOffsetY)
                        }
                    },
                    valueRange = -200f..200f
                )
                Text("Décalage vertical : " + profile.crosshairOffsetY + " dp")
                Slider(
                    value = profile.crosshairOffsetY.toFloat(),
                    onValueChange = { v -> viewModel.mutate { it.copy(crosshairOffsetY = v.roundToInt()) } },
                    onValueChangeFinished = {
                        if (profile.crosshairEnabled) {
                            applyCrosshair(true, profile.crosshairStyleId, profile.crosshairSizeDp, profile.crosshairOffsetX, profile.crosshairOffsetY)
                        }
                    },
                    valueRange = -200f..200f
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Priorité réseau", style = MaterialTheme.typography.titleMedium)
                Text(
                    "VPN 100 % local, sans serveur : ce jeu et Turbo Game Booster gardent un accès direct, " +
                        "toutes les autres apps sont coupées d'Internet pendant la session.",
                    style = MaterialTheme.typography.bodySmall
                )
                ListItem(
                    headlineContent = { Text("Activer au lancement du jeu") },
                    trailingContent = {
                        Switch(
                            checked = profile.bandwidthPriorityEnabled,
                            onCheckedChange = { v -> viewModel.mutate { it.copy(bandwidthPriorityEnabled = v) } }
                        )
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Attention : l'activer maintenant coupe aussi ton navigateur et tes autres apps jusqu'à l'arrêt.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (vpnRunning) {
                    Button(onClick = {
                        GameTrafficPriorityVpnService.stop(context)
                        vpnRunning = false
                    }) { Text("Arrêter la priorité réseau") }
                } else {
                    OutlinedButton(onClick = {
                        val activity = context.findMainActivity()
                        if (activity == null) {
                            Toast.makeText(context, "Action impossible ici.", Toast.LENGTH_SHORT).show()
                        } else {
                            activity.startNetworkPriority(gameId) { ok ->
                                vpnRunning = ok
                                if (ok) viewModel.onNetworkPriorityUsed()
                            }
                        }
                    }) { Text("Activer maintenant") }
                }
            }
        }
    }
}
