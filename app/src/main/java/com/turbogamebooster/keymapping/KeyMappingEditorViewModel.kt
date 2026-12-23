package com.turbogamebooster.keymapping

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.achievements.AchievementsManager
import com.turbogamebooster.storage.KeyMappingControlEntity
import com.turbogamebooster.storage.KeyMappingProfileEntity
import com.turbogamebooster.tgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val profiles: List<KeyMappingProfileEntity> = emptyList(),
    val activeProfileId: Long = 0,
    val controls: List<KeyMappingControlEntity> = emptyList(),
    val selectedControlId: Long? = null,
    val gameName: String = "",
    val status: String? = null
)

class KeyMappingEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val tgb = application.tgb()
    private val dao = tgb.database.keyMappingDao()
    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var gamePackage = ""
    private var nextLocalId = 1L

    fun load(pkg: String) {
        if (gamePackage == pkg) return
        gamePackage = pkg
        viewModelScope.launch {
            var profiles = dao.profilesForGame(pkg)
            if (profiles.isEmpty()) {
                dao.insertProfile(KeyMappingProfileEntity(gamePackageName = pkg, profileName = "Profil 1", isActive = true))
                profiles = dao.profilesForGame(pkg)
            }
            val active = profiles.firstOrNull { it.isActive } ?: profiles.first()
            val name = tgb.database.gameDao().findByPackage(pkg)?.displayName ?: pkg
            _state.update { it.copy(profiles = profiles, gameName = name) }
            openProfile(active.id)
        }
    }

    private suspend fun openProfile(profileId: Long) {
        val controls = dao.controlsOf(profileId)
        nextLocalId = (controls.maxOfOrNull { it.id } ?: 0L) + 1
        _state.update { it.copy(activeProfileId = profileId, controls = controls, selectedControlId = null) }
    }

    private suspend fun refreshProfiles() {
        val profiles = dao.profilesForGame(gamePackage)
        _state.update { it.copy(profiles = profiles) }
    }

    fun selectProfile(id: Long) {
        if (id == _state.value.activeProfileId) return
        viewModelScope.launch {
            persist()
            openProfile(id)
            dao.setActive(gamePackage, id)
            refreshProfiles()
            KeyMappingAccessibilityService.reload()
        }
    }

    fun addProfile() {
        viewModelScope.launch {
            persist()
            val name = "Profil ${_state.value.profiles.size + 1}"
            val id = dao.insertProfile(KeyMappingProfileEntity(gamePackageName = gamePackage, profileName = name))
            dao.setActive(gamePackage, id)
            refreshProfiles()
            openProfile(id)
            KeyMappingAccessibilityService.reload()
        }
    }

    fun renameProfile(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.renameProfile(_state.value.activeProfileId, clean)
            refreshProfiles()
        }
    }

    fun deleteProfile() {
        val s = _state.value
        if (s.profiles.size <= 1) {
            _state.update { it.copy(status = "Impossible : il faut garder au moins un profil.") }
            return
        }
        viewModelScope.launch {
            dao.deleteControlsOf(s.activeProfileId)
            dao.deleteProfile(s.activeProfileId)
            val remaining = dao.profilesForGame(gamePackage)
            dao.setActive(gamePackage, remaining.first().id)
            refreshProfiles()
            openProfile(remaining.first().id)
            KeyMappingAccessibilityService.reload()
        }
    }

    fun select(id: Long?) {
        _state.update { it.copy(selectedControlId = id) }
    }

    fun addTap() = addControl("TAP", "Bouton", 56)

    fun addJoystick() = addControl("JOYSTICK", "Joystick", 110)

    private fun addControl(type: String, label: String, sizeDp: Int) {
        val control = KeyMappingControlEntity(
            id = nextLocalId++,
            keyMappingProfileId = _state.value.activeProfileId,
            controlType = type,
            label = label,
            xFraction = 0.5f,
            yFraction = 0.5f,
            sizeDp = sizeDp
        )
        _state.update { it.copy(controls = it.controls + control, selectedControlId = control.id) }
    }

    fun modify(id: Long, transform: (KeyMappingControlEntity) -> KeyMappingControlEntity) {
        _state.update { s -> s.copy(controls = s.controls.map { if (it.id == id) transform(it) else it }) }
    }

    fun move(id: Long, dxFraction: Float, dyFraction: Float) {
        modify(id) {
            it.copy(
                xFraction = (it.xFraction + dxFraction).coerceIn(0f, 1f),
                yFraction = (it.yFraction + dyFraction).coerceIn(0f, 1f)
            )
        }
    }

    /** slot : "key", "up", "down", "left" ou "right". */
    fun assignKey(id: Long, slot: String, keyCode: Int) {
        modify(id) {
            when (slot) {
                "up" -> it.copy(keyUp = keyCode)
                "down" -> it.copy(keyDown = keyCode)
                "left" -> it.copy(keyLeft = keyCode)
                "right" -> it.copy(keyRight = keyCode)
                else -> it.copy(keyCode = keyCode)
            }
        }
    }

    fun delete(id: Long) {
        _state.update { s -> s.copy(controls = s.controls.filterNot { it.id == id }, selectedControlId = null) }
    }

    fun resetControls() {
        _state.update { it.copy(controls = emptyList(), selectedControlId = null, status = "Configuration réinitialisée (pense à sauvegarder).") }
    }

    /** Disposition type jeu de tir : joystick ZQSD/WASD + quelques boutons. */
    fun applyShooterPreset() {
        val pid = _state.value.activeProfileId
        fun tap(label: String, key: Int, x: Float, y: Float) = KeyMappingControlEntity(
            id = nextLocalId++, keyMappingProfileId = pid, controlType = "TAP",
            label = label, xFraction = x, yFraction = y, keyCode = key
        )
        val joystick = KeyMappingControlEntity(
            id = nextLocalId++, keyMappingProfileId = pid, controlType = "JOYSTICK",
            label = "Déplacement", xFraction = 0.17f, yFraction = 0.68f, sizeDp = 110,
            keyUp = KeyEvent.KEYCODE_W, keyDown = KeyEvent.KEYCODE_S,
            keyLeft = KeyEvent.KEYCODE_A, keyRight = KeyEvent.KEYCODE_D
        )
        val preset = listOf(
            joystick,
            tap("Tir", KeyEvent.KEYCODE_F, 0.86f, 0.55f),
            tap("Saut", KeyEvent.KEYCODE_SPACE, 0.93f, 0.72f),
            tap("Recharger", KeyEvent.KEYCODE_R, 0.78f, 0.82f),
            tap("Accroupi", KeyEvent.KEYCODE_C, 0.93f, 0.88f),
            tap("Arme 1", KeyEvent.KEYCODE_1, 0.50f, 0.10f),
            tap("Arme 2", KeyEvent.KEYCODE_2, 0.58f, 0.10f)
        )
        _state.update { it.copy(controls = it.controls + preset, status = "Disposition ajoutée : ajuste les positions avec ton doigt.") }
    }

    fun save() {
        viewModelScope.launch {
            persist()
            _state.update { it.copy(status = "Configuration sauvegardée.") }
        }
    }

    private suspend fun persist() {
        val s = _state.value
        if (s.activeProfileId == 0L) return
        dao.replaceControls(s.activeProfileId, s.controls)
        dao.setActive(gamePackage, s.activeProfileId)
        KeyMappingAccessibilityService.reload()
        if (s.controls.isNotEmpty()) {
            AchievementsManager(tgb.database.achievementsDao()).unlock("key_mapping_configured")
        }
        refreshProfiles()
    }
}
