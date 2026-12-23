package com.turbogamebooster.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.turbogamebooster.boost.GamingSession
import com.turbogamebooster.core.findMainActivity
import com.turbogamebooster.navigation.Screen
import kotlinx.coroutines.delay

/** HOME : gros bouton BOOST, jeu sélectionné, état du téléphone, accès aux autres pages. */
@Composable
fun HomeScreen(navController: NavHostController, viewModel: HomeViewModel = viewModel()) {
    val ui by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refresh()
            delay(3000)
        }
    }

    val transition = rememberInfiniteTransition(label = "boost")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("TURBO GAME BOOSTER", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(ui.selectedGameName ?: "Aucun jeu sélectionné (choisis-en un dans la bibliothèque)")

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { viewModel.onBoostClicked() },
            modifier = Modifier
                .size(190.dp)
                .scale(if (ui.isBoosting) pulse else 1f),
            shape = CircleShape
        ) {
            val label = when {
                ui.isBoosting -> "OPTIMISATION…"
                ui.boostDone && ui.boostSuccess -> "BOOST\nACTIVÉ"
                else -> "BOOST"
            }
            Text(label, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }

        Spacer(Modifier.height(16.dp))
        if (ui.boostDone) {
            if (ui.boostLines.isEmpty()) {
                Text("Aucune optimisation disponible.", style = MaterialTheme.typography.bodySmall)
            }
            ui.boostLines.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }

        Spacer(Modifier.height(20.dp))
        Text("RAM libre : ${ui.freeRamMb} / ${ui.totalRamMb} Mo")
        val temp = ui.batteryTempC?.let { " • %.1f°C".format(it) } ?: ""
        Text("Batterie : ${ui.batteryPercent}%$temp")

        Spacer(Modifier.height(20.dp))
        val gamePackage = ui.selectedGamePackage
        if (gamePackage != null) {
            Button(onClick = { context.findMainActivity()?.startGamingMode(gamePackage) }) {
                Text("▶ Lancer le jeu (mode Gaming)")
            }
            TextButton(onClick = { GamingSession.end(context) }) { Text("Terminer la session") }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { navController.navigate(Screen.GameLibrary.route) }) { Text("Jeux") }
            OutlinedButton(onClick = { navController.navigate(Screen.Performance.route) }) { Text("Performance") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { navController.navigate(Screen.MusicPlayer.route) }) { Text("Musique") }
            OutlinedButton(onClick = { navController.navigate(Screen.Achievements.route) }) { Text("Succès") }
            OutlinedButton(onClick = { navController.navigate(Screen.Settings.route) }) { Text("Réglages") }
        }
    }
}
