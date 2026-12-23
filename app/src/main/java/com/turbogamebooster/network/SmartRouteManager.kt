package com.turbogamebooster.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress

data class NetworkCandidate(val label: String, val latencyMs: Long?)

/**
 * Smart Route — version honnête.
 * Android ne permet pas à une app de forcer UN AUTRE jeu sur un réseau précis
 * (bindProcessToNetwork ne concerne que le processus appelant). Ce module mesure
 * donc la latence réelle de chaque réseau disponible et RECOMMANDE le meilleur ;
 * c'est à l'utilisateur de changer de réseau si l'écart est important.
 */
class SmartRouteManager(context: Context) {
    private val cm = context.applicationContext
        .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    @Suppress("DEPRECATION")
    suspend fun analyze(): List<NetworkCandidate> = withContext(Dispatchers.IO) {
        val result = mutableListOf<NetworkCandidate>()
        for (network in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
            val label = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Données mobiles"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Autre réseau"
            }
            result.add(NetworkCandidate(label, measure(network)))
        }
        result
    }

    fun advice(candidates: List<NetworkCandidate>): String {
        val reachable = candidates.filter { it.latencyMs != null }
        if (reachable.isEmpty()) return "Aucun réseau n'a pu être mesuré."
        if (reachable.size == 1) {
            val only = reachable[0]
            return "Un seul réseau disponible : ${only.label} (${only.latencyMs} ms)."
        }
        val best = reachable.minByOrNull { it.latencyMs ?: Long.MAX_VALUE } ?: return "Mesure impossible."
        return "Meilleur réseau mesuré : ${best.label} (${best.latencyMs} ms). " +
            "Android ne permet pas de forcer un jeu sur un réseau : change de réseau toi-même si l'écart est important."
    }

    private fun measure(network: Network): Long? {
        return try {
            network.socketFactory.createSocket().use { socket ->
                val start = System.nanoTime()
                socket.connect(InetSocketAddress("1.1.1.1", 443), 1500)
                (System.nanoTime() - start) / 1_000_000
            }
        } catch (e: Exception) {
            null
        }
    }
}
