package com.turbogamebooster.network

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.turbogamebooster.core.ForegroundHelper
import java.io.FileInputStream
import kotlin.concurrent.thread

/**
 * VPN 100 % LOCAL, aucun serveur distant.
 *
 * Principe : le jeu choisi ET cette app sont exclus du tunnel
 * (addDisallowedApplication) -> leur trafic part directement, sans latence ajoutée.
 * Toutes les autres apps sont routées dans le tunnel, où chaque paquet est
 * simplement jeté : ces apps n'ont plus de connexion tant que le service tourne.
 * Toute la bande passante (et les données mobiles) reste donc au jeu.
 *
 * Ce n'est PAS un limiteur de débit : brider proprement du TCP demanderait une
 * pile TCP/IP complète en espace utilisateur, volontairement non implémentée
 * plutôt que simulée. L'arrêt se fait depuis la notification, le Game Panel ou l'app.
 */
class GameTrafficPriorityVpnService : VpnService() {

    private var tun: ParcelFileDescriptor? = null
    @Volatile
    private var running = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val gamePackage = intent?.getStringExtra(EXTRA_GAME_PACKAGE_NAME)
        if (gamePackage == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, GameTrafficPriorityVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        ForegroundHelper.startForeground(
            this, NOTIF_ID, "Priorité réseau active : les autres apps sont bloquées",
            ForegroundHelper.specialUseType, stopIntent
        )

        if (!startVpn(gamePackage)) {
            Toast.makeText(this, "Impossible d'activer la priorité réseau.", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        // NOT_STICKY : si le système tue le service, on ne relance jamais seul un VPN bloquant.
        return START_NOT_STICKY
    }

    private fun startVpn(gamePackage: String): Boolean {
        stopVpn()
        return try {
            val builder = Builder()
                .setSession("Turbo Game Booster")
                .addAddress("10.8.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addAddress("fd00:8::2", 128)
                .addRoute("::", 0)
                .setBlocking(true)
            builder.addDisallowedApplication(packageName)
            builder.addDisallowedApplication(gamePackage)

            val iface = builder.establish() ?: return false
            tun = iface
            running = true
            isRunning = true
            thread(name = "TGB-VpnDrain") { drain(iface) }
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Lit et jette tous les paquets des apps non prioritaires. */
    private fun drain(iface: ParcelFileDescriptor) {
        val input = FileInputStream(iface.fileDescriptor)
        val buffer = ByteArray(32 * 1024)
        try {
            while (running) {
                if (input.read(buffer) < 0) break
            }
        } catch (e: Exception) {
            // interface fermée : fin normale
        }
    }

    private fun stopVpn() {
        running = false
        isRunning = false
        try {
            tun?.close()
        } catch (e: Exception) {
            // ignoré
        }
        tun = null
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_GAME_PACKAGE_NAME = "game_package_name"
        const val ACTION_STOP = "com.turbogamebooster.action.STOP_VPN"
        private const val NOTIF_ID = 1003

        @Volatile
        var isRunning = false
            private set

        fun start(context: Context, gamePackage: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, GameTrafficPriorityVpnService::class.java)
                    .putExtra(EXTRA_GAME_PACKAGE_NAME, gamePackage)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GameTrafficPriorityVpnService::class.java))
        }
    }
}
