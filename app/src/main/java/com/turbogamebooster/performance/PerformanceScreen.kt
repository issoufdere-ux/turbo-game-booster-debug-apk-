package com.turbogamebooster.performance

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PerformanceScreen(viewModel: PerformanceViewModel = viewModel()) {
    val ui by viewModel.state.collectAsState()
    val snapshot = ui.snapshot

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Performance", style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Téléphone", style = MaterialTheme.typography.titleMedium)
                InfoRow("RAM utilisée", if (snapshot != null) "${snapshot.usedRamMb} Mo" else "—")
                InfoRow("RAM disponible", if (snapshot != null) "${snapshot.freeRamMb} Mo" else "—")
                InfoRow("Batterie", if (snapshot != null) "${snapshot.batteryPercent}%" else "—")
                InfoRow(
                    "Température batterie",
                    snapshot?.batteryTemperatureCelsius?.let { "%.1f °C".format(it) } ?: "Non disponible"
                )
                InfoRow(
                    "Fréquence CPU",
                    snapshot?.cpuFrequencyMhz?.let { "$it MHz" } ?: "Non accessible sur cet appareil"
                )
                Text(
                    "Le FPS n'est pas affiché : Android ne le fournit pas de façon fiable sans root.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Réseau (informatif)", style = MaterialTheme.typography.titleMedium)
                InfoRow("Connexion", ui.network.connection)
                InfoRow("Latence TCP", ui.network.pingMs?.let { "$it ms" } ?: "Injoignable")
                InfoRow("Gigue", ui.network.jitterMs?.let { "$it ms" } ?: "—")
                InfoRow("Échecs de mesure", ui.network.lossPercent?.let { "$it %" } ?: "—")
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.analyzeRoute() }, enabled = !ui.analyzingRoute) {
                    Text(if (ui.analyzingRoute) "Analyse…" else "Smart Route : comparer les réseaux")
                }
                ui.routeAdvice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Apps pouvant être arrêtées (${ui.optimizableApps.size})", style = MaterialTheme.typography.titleMedium)
                Text(
                    ui.optimizableApps.take(15).joinToString(", ") { it.label }.ifEmpty { "Aucune" },
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { viewModel.freeMemory() }, enabled = !ui.freeing) {
                    Text(if (ui.freeing) "Libération…" else "Libérer la RAM")
                }
                ui.freedMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
