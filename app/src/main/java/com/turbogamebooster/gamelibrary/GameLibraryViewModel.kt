package com.turbogamebooster.gamelibrary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.core.InstalledApp
import com.turbogamebooster.storage.GameEntity
import com.turbogamebooster.tgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameLibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val tgb = application.tgb()
    private val dao = tgb.database.gameDao()
    private val detector = InstalledGamesDetector(application)

    val games: StateFlow<List<GameEntity>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _addableApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val addableApps: StateFlow<List<InstalledApp>> = _addableApps.asStateFlow()

    private val _selectedPackage = MutableStateFlow(tgb.prefs.selectedGamePackage)
    val selectedPackage: StateFlow<String?> = _selectedPackage.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val detected = detector.detectInstalledGames()
            dao.insertIfAbsent(detected)
            dao.pruneAutoDetected(detected.map { it.packageName })
        }
        _selectedPackage.value = tgb.prefs.selectedGamePackage
    }

    fun loadAddableApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.allPackages().toSet()
            _addableApps.value = detector.launchableApps().filter { it.packageName !in existing }
        }
    }

    fun addGame(app: InstalledApp) {
        viewModelScope.launch {
            dao.upsert(GameEntity(app.packageName, app.label, true))
        }
    }
}
