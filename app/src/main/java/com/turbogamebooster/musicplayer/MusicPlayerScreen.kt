package com.turbogamebooster.musicplayer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MusicPlayerScreen(viewModel: MusicPlayerViewModel = viewModel()) {
    val ui by viewModel.state.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFilePicked(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Lecteur de musique", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text(ui.fileName ?: "Aucun fichier sélectionné")
        Text("Fichiers de ton téléphone uniquement, sans compte ni Internet.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { picker.launch(arrayOf("audio/*")) }) { Text("Choisir un fichier audio") }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { viewModel.togglePlayPause() }, enabled = ui.fileName != null) {
                Text(if (ui.isPlaying) "Pause" else "Lecture")
            }
            OutlinedButton(onClick = { viewModel.stop() }, enabled = ui.fileName != null) { Text("Arrêter") }
        }
        Spacer(Modifier.height(16.dp))
        Text("Volume : " + (ui.volume * 100).toInt() + " %")
        Slider(
            value = ui.volume,
            onValueChange = { viewModel.setVolume(it) },
            enabled = ui.fileName != null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
