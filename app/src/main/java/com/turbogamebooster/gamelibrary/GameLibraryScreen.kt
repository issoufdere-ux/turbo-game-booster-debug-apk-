package com.turbogamebooster.gamelibrary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.turbogamebooster.navigation.Screen

@Composable
fun GameLibraryScreen(navController: NavHostController, viewModel: GameLibraryViewModel = viewModel()) {
    val games by viewModel.games.collectAsState()
    val selected by viewModel.selectedPackage.collectAsState()
    val addable by viewModel.addableApps.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Bibliothèque de jeux") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.loadAddableApps()
                showAdd = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Ajouter un jeu")
            }
        }
    ) { padding ->
        if (games.isEmpty()) {
            Box(modifier = Modifier.padding(padding).padding(24.dp)) {
                Text("Aucun jeu détecté. Appuie sur + pour ajouter une app de ton téléphone.")
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                items(games) { game ->
                    ListItem(
                        headlineContent = { Text(game.displayName) },
                        supportingContent = { Text(game.packageName) },
                        trailingContent = {
                            if (game.packageName == selected) Text("✓ Boost")
                        },
                        modifier = Modifier.clickable {
                            navController.navigate(Screen.GameProfile.buildRoute(game.packageName))
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Ajouter une app comme jeu") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(addable) { app ->
                        ListItem(
                            headlineContent = { Text(app.label) },
                            supportingContent = { Text(app.packageName) },
                            modifier = Modifier.clickable {
                                viewModel.addGame(app)
                                showAdd = false
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAdd = false }) { Text("Fermer") } }
        )
    }
}
