package com.turbogamebooster.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Informatif uniquement : aucune promesse de réduction de ping.
 * La latence est le temps d'établissement d'une connexion TCP (estimation).
 */
class NetworkInfoMonitor(context: Context) {
    private val cm = context.applicationContext
        .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun connectionLabel(): String {
        val network = cm.activeNetwork ?: return "Hors ligne"
        val caps = cm.getNetworkCapabilities(network) ?: return "Hors ligne"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Données mobiles"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connecté"
        }
    }

    /** Latence en ms, ou null si injoignable. */
    suspend fun sampleLatencyMs(): Long? = withContext(Dispatchers.IO) {
        try {
            Socket().use { socket ->
                val start = System.nanoTime()
                socket.connect(InetSocketAddress("1.1.1.1", 443), 1500)
                (System.nanoTime() - start) / 1_000_000
            }
        } catch (e: Exception) {
            null
        }
    }
}
