package com.turbogamebooster

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.turbogamebooster.achievements.AchievementsManager
import com.turbogamebooster.boost.BoostManager
import com.turbogamebooster.crosshair.CrosshairOverlayService
import com.turbogamebooster.gamepanel.GamePanelOverlayService
import com.turbogamebooster.navigation.AppNavigation
import com.turbogamebooster.network.GameTrafficPriorityVpnService
import com.turbogamebooster.ui.theme.TurboGameBoosterTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingVpn: Pair<String, (Boolean) -> Unit>? = null

    // Boîte de dialogue système de consentement VPN : ne peut être lancée que depuis une Activity.
    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingVpn
        pendingVpn = null
        if (pending != null) {
            if (result.resultCode == RESULT_OK) {
                GameTrafficPriorityVpnService.start(this, pending.first)
                pending.second(true)
            } else {
                Toast.makeText(this, "Consentement VPN refusé : priorité réseau non activée.", Toast.LENGTH_LONG).show()
                pending.second(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TurboGameBoosterTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }

    /** Active le VPN local de priorité réseau (consentement système si nécessaire). */
    fun startNetworkPriority(gamePackage: String, onResult: (Boolean) -> Unit = {}) {
        val consent: Intent? = VpnService.prepare(this)
        if (consent == null) {
            GameTrafficPriorityVpnService.start(this, gamePackage)
            onResult(true)
        } else {
            pendingVpn = Pair(gamePackage, onResult)
            vpnConsentLauncher.launch(consent)
        }
    }

    /** Mode Gaming : Boost, panneau, crosshair, priorité réseau selon le profil, puis lancement du jeu. */
    fun startGamingMode(gamePackage: String) {
        lifecycleScope.launch {
            val app = application as TurboGameBoosterApp
            val profile = app.database.gameProfileDao().firstForGame(gamePackage)
            val closeApps = profile?.boostCloseBackgroundApps ?: true
            val dnd = profile?.boostEnableDnd ?: true

            val boost = BoostManager(this@MainActivity).runBoost(gamePackage, closeApps, dnd)

            val canOverlay = Settings.canDrawOverlays(this@MainActivity)
            if (canOverlay) {
                if (profile?.gamePanelEnabled != false) {
                    GamePanelOverlayService.start(this@MainActivity, gamePackage)
                }
                if (profile != null && profile.crosshairEnabled) {
                    CrosshairOverlayService.start(
                        this@MainActivity,
                        profile.crosshairStyleId,
                        profile.crosshairSizeDp,
                        profile.crosshairOffsetX,
                        profile.crosshairOffsetY
                    )
                }
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Panneau et crosshair indisponibles : autorise l'affichage par-dessus les apps (Réglages).",
                    Toast.LENGTH_LONG
                ).show()
            }

            val sessions = app.prefs.gamingSessions + 1
            app.prefs.gamingSessions = sessions
            if (sessions >= 10) {
                AchievementsManager(app.database.achievementsDao()).unlock("ten_sessions")
            }
            if (boost.success) {
                AchievementsManager(app.database.achievementsDao()).unlock("first_boost")
            }

            val launchGame = {
                val intent = packageManager.getLaunchIntentForPackage(gamePackage)
                if (intent != null) {
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Impossible de lancer ce jeu (non installé ?).", Toast.LENGTH_LONG).show()
                }
            }

            if (profile != null && profile.bandwidthPriorityEnabled) {
                startNetworkPriority(gamePackage) { ok ->
                    if (ok) {
                        lifecycleScope.launch {
                            AchievementsManager(app.database.achievementsDao()).unlock("bandwidth_priority_used")
                        }
                    }
                    launchGame()
                }
            } else {
                launchGame()
            }
        }
    }
}
