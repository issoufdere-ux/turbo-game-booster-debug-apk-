package com.turbogamebooster.achievements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AchievementsScreen(viewModel: AchievementsViewModel = viewModel()) {
    val items by viewModel.items.collectAsState()
    Column {
        Text("Succès", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp))
        LazyColumn {
            items(items) { item ->
                ListItem(
                    headlineContent = { Text(item.title) },
                    supportingContent = {
                        Text(
                            if (item.unlocked && !item.integrityValid) {
                                item.description + " — ⚠ sauvegarde modifiée"
                            } else {
                                item.description
                            }
                        )
                    },
                    leadingContent = {
                        if (item.unlocked) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Débloqué", tint = Color(0xFF00E5A8))
                        } else {
                            Icon(Icons.Filled.Lock, contentDescription = "Verrouillé")
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }
}
