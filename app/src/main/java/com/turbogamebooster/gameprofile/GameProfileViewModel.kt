package com.turbogamebooster.gameprofile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.achievements.AchievementsManager
import com.turbogamebooster.storage.GameProfileEntity
import com.turbogamebooster.tgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GameProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val tgb = application.tgb()
    private val profileDao = tgb.database.gameProfileDao()
    private val saveMutex = Mutex()

    private val _profile = MutableStateFlow(GameProfileEntity(gamePackageName = "", profileName = "Par défaut"))
    val profile: StateFlow<GameProfileEntity> = _profile.asStateFlow()

    private val _gameName = MutableStateFlow("")
    val gameName: StateFlow<String> = _gameName.asStateFlow()

    fun load(pkg: String) {
        if (_profile.value.gamePackageName == pkg) return
        viewModelScope.launch {
            val existing = profileDao.firstForGame(pkg)
            _profile.value = existing ?: GameProfileEntity(gamePackageName = pkg, profileName = "Par défaut")
            _gameName.value = tgb.database.gameDao().findByPackage(pkg)?.displayName ?: pkg
        }
    }

    fun selectedPackage(): String? = tgb.prefs.selectedGamePackage

    fun selectAsBoostGame() {
        tgb.prefs.selectedGamePackage = _profile.value.gamePackageName
        tgb.prefs.selectedGameName = _gameName.value
    }

    fun mutate(transform: (GameProfileEntity) -> GameProfileEntity) {
        _profile.value = transform(_profile.value)
        persist()
    }

    private fun persist() {
        viewModelScope.launch {
            saveMutex.withLock {
                val current = _profile.value
                if (current.gamePackageName.isEmpty()) return@withLock
                val id = profileDao.upsert(current)
                if (current.id == 0L) {
                    _profile.update { if (it.id == 0L) it.copy(id = id) else it }
                }
                if (profileDao.distinctGameCount() >= 5) {
                    AchievementsManager(tgb.database.achievementsDao()).unlock("five_games_profiled")
                }
            }
        }
    }

    fun onNetworkPriorityUsed() {
        viewModelScope.launch {
            AchievementsManager(tgb.database.achievementsDao()).unlock("bandwidth_priority_used")
        }
    }
}
