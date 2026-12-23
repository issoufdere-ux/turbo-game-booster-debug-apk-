package com.turbogamebooster.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.achievements.AchievementsManager
import com.turbogamebooster.boost.BoostManager
import com.turbogamebooster.performance.PerformanceMonitor
import com.turbogamebooster.tgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val selectedGameName: String? = null,
    val selectedGamePackage: String? = null,
    val isBoosting: Boolean = false,
    val boostDone: Boolean = false,
    val boostSuccess: Boolean = false,
    val boostLines: List<String> = emptyList(),
    val freeRamMb: Long = 0,
    val totalRamMb: Long = 0,
    val batteryPercent: Int = 0,
    val batteryTempC: Float? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val tgb = application.tgb()
    private val monitor = PerformanceMonitor(application)
    private val boostManager = BoostManager(application)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) { monitor.snapshot() }
            _uiState.update {
                it.copy(
                    selectedGameName = tgb.prefs.selectedGameName,
                    selectedGamePackage = tgb.prefs.selectedGamePackage,
                    freeRamMb = snapshot.freeRamMb,
                    totalRamMb = snapshot.totalRamMb,
                    batteryPercent = snapshot.batteryPercent,
                    batteryTempC = snapshot.batteryTemperatureCelsius
                )
            }
        }
    }

    fun onBoostClicked() {
        if (_uiState.value.isBoosting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBoosting = true, boostDone = false) }
            val result = boostManager.runBoost(_uiState.value.selectedGamePackage, true, true)
            if (result.success) {
                AchievementsManager(tgb.database.achievementsDao()).unlock("first_boost")
            }
            _uiState.update {
                it.copy(
                    isBoosting = false,
                    boostDone = true,
                    boostSuccess = result.success,
                    boostLines = result.actions + result.notes,
                    freeRamMb = result.freeRamMbAfter
                )
            }
        }
    }
}
