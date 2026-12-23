package com.turbogamebooster.keymapping

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turbogamebooster.core.keyLabel
import kotlin.math.roundToInt

private data class CaptureRequest(val controlId: Long, val slot: String, val prompt: String)

/**
 * KEY MAPPING : éditeur visuel (écran en paysage). L'utilisateur place des
 * contrôles avec le doigt et leur assigne une touche de clavier physique.
 */
@Composable
fun KeyMappingEditorScreen(gameId: String, viewModel: KeyMappingEditorViewModel = viewModel()) {
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    val state by viewModel.state.collectAsState()
    var capture by remember { mutableStateOf<CaptureRequest?>(null) }
    var showRename by remember { mutableStateOf(false) }
    val selected = state.controls.firstOrNull { it.id == state.selectedControlId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Text("Key Mapping — ${state.gameName}", style = MaterialTheme.typography.titleLarge)
        Text(
            "Clavier physique requis (USB ou Bluetooth). Le service d'accessibilité doit être activé dans les Paramètres de l'app.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.profiles) { profile ->
                FilterChip(
                    selected = profile.id == state.activeProfileId,
                    onClick = { viewModel.selectProfile(profile.id) },
                    label = { Text(profile.profileName) }
                )
            }
            item {
                AssistChip(onClick = { viewModel.addProfile() }, label = { Text("+ Profil") })
            }
        }
        Row {
            TextButton(onClick = { showRename = true }) { Text("Renommer") }
            TextButton(onClick = { viewModel.deleteProfile() }) { Text("Supprimer le profil") }
        }

        // Représentation de l'écran du téléphone en paysage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF14151C), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF3A3D4D), RoundedCornerShape(12.dp))
        ) {
            val boxW = constraints.maxWidth.toFloat()
            val boxH = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            state.controls.forEach { control ->
                key(control.id) {
                    val sizePx = with(density) { control.sizeDp.dp.toPx() }
                    val isSelected = control.id == state.selectedControlId
                    val caption = if (control.controlType == "JOYSTICK") {
                        keyLabel(control.keyUp) + keyLabel(control.keyLeft) + keyLabel(control.keyDown) + keyLabel(control.keyRight)
                    } else {
                        control.label + "\n" + keyLabel(control.keyCode)
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (control.xFraction * boxW - sizePx / 2).roundToInt(),
                                    (control.yFraction * boxH - sizePx / 2).roundToInt()
                                )
                            }
                            .size(control.sizeDp.dp)
                            .background(
                                if (isSelected) Color(0xAA00E5A8) else Color(0x883A3D4D),
                                CircleShape
                            )
                            .border(2.dp, if (isSelected) Color(0xFF00E5A8) else Color(0xFF6B6F85), CircleShape)
                            .pointerInput(control.id) {
                                detectDragGestures(
                                    onDragStart = { viewModel.select(control.id) }
                                ) { change, drag ->
                                    change.consume()
                                    viewModel.move(control.id, drag.x / boxW, drag.y / boxH)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(caption, color = Color.White, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        if (selected != null) {
            Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        (if (selected.controlType == "JOYSTICK") "Joystick" else "Bouton") + " : " + selected.label,
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = selected.label,
                        onValueChange = { text -> viewModel.modify(selected.id) { c -> c.copy(label = text) } },
                        label = { Text("Nom") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    if (selected.controlType == "JOYSTICK") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { capture = CaptureRequest(selected.id, "up", "Touche HAUT") }) {
                                Text("Haut : " + keyLabel(selected.keyUp))
                            }
                            OutlinedButton(onClick = { capture = CaptureRequest(selected.id, "down", "Touche BAS") }) {
                                Text("Bas : " + keyLabel(selected.keyDown))
                            }
                            OutlinedButton(onClick = { capture = CaptureRequest(selected.id, "left", "Touche GAUCHE") }) {
                                Text("Gauche : " + keyLabel(selected.keyLeft))
                            }
                            OutlinedButton(onClick = { capture = CaptureRequest(selected.id, "right", "Touche DROITE") }) {
                                Text("Droite : " + keyLabel(selected.keyRight))
                            }
                        }
                    } else {
                        OutlinedButton(onClick = { capture = CaptureRequest(selected.id, "key", "Touche pour « " + selected.label + " »") }) {
                            Text("Touche : " + keyLabel(selected.keyCode))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Taille : " + selected.sizeDp + " dp")
                    Slider(
                        value = selected.sizeDp.toFloat(),
                        onValueChange = { v -> viewModel.modify(selected.id) { c -> c.copy(sizeDp = v.roundToInt()) } },
                        valueRange = 40f..160f
                    )
                    if (selected.controlType == "JOYSTICK") {
                        Text("Amplitude du joystick : ×" + "%.1f".format(selected.sensitivity))
                        Slider(
                            value = selected.sensitivity,
                            onValueChange = { v -> viewModel.modify(selected.id) { c -> c.copy(sensitivity = v) } },
                            valueRange = 0.5f..1.5f
                        )
                    }
                    TextButton(onClick = { viewModel.delete(selected.id) }) { Text("Supprimer ce contrôle") }
                }
            }
        } else {
            Text(
                "Touche un contrôle pour le modifier, fais-le glisser pour le déplacer.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { viewModel.addTap() }) { Text("+ Bouton") }
            OutlinedButton(onClick = { viewModel.addJoystick() }) { Text("+ Joystick") }
            OutlinedButton(onClick = { viewModel.applyShooterPreset() }) { Text("Disposition tir") }
            OutlinedButton(onClick = { viewModel.resetControls() }) { Text("Réinitialiser") }
            Button(onClick = { viewModel.save() }) { Text("Sauvegarder") }
        }

        state.status?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }

        Text(
            "Limites Android : la souris n'est pas gérable sans root (ses boutons ne sont pas transmis aux services d'accessibilité). " +
                "Chaque touche déclenche un appui bref ; le joystick est rejoué par petits segments tant que les touches sont tenues.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp)
        )
    }

    capture?.let { request ->
        KeyCaptureDialog(
            prompt = request.prompt,
            onKey = { code ->
                viewModel.assignKey(request.controlId, request.slot, code)
                capture = null
            },
            onDismiss = { capture = null }
        )
    }

    if (showRename) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Renommer le profil") },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Nouveau nom") })
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameProfile(text)
                    showRename = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun KeyCaptureDialog(prompt: String, onKey: (Int) -> Unit, onDismiss: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            onKey(event.nativeKeyEvent.keyCode)
                            true
                        } else {
                            false
                        }
                    }
                    .focusRequester(focusRequester)
                    .focusable()
            ) {
                Text(prompt, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Appuie sur une touche de ton clavier physique.", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onDismiss) { Text("Annuler") }
            }
        }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}
