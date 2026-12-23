package com.turbogamebooster.performance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.boost.BoostManager
import com.turbogamebooster.core.InstalledApp
import com.turbogamebooster.network.NetworkInfoMonitor
import com.turbogamebooster.network.SmartRouteManager
import com.turbogamebooster.tgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class NetworkStats(
    val connection: String = "—",
    val pingMs: Long? = null,
    val jitterMs: Long? = null,
    val lossPercent: Int? = null
)

data class PerformanceUiState(
    val snapshot: PerformanceSnapshot? = null,
    val network: NetworkStats = NetworkStats(),
    val optimizableApps: List<InstalledApp> = emptyList(),
    val routeAdvice: String? = null,
    val analyzingRoute: Boolean = false,
    val freeing: Boolean = false,
    val freedMessage: String? = null
)

class PerformanceViewModel(application: Application) : AndroidViewModel(application) {

    private val tgb = application.tgb()
    private val monitor = PerformanceMonitor(application)
    private val networkMonitor = NetworkInfoMonitor(application)
    private val smartRoute = SmartRouteManager(application)
    private val boostManager = BoostManager(application)
    private val samples = ArrayDeque<Long?>()

    private val _state = MutableStateFlow(PerformanceUiState())
    val state: StateFlow<PerformanceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            var tick = 0
            while (true) {
                val snapshot = withContext(Dispatchers.IO) { monitor.snapshot() }
                _state.update { it.copy(snapshot = snapshot) }
                if (tick % 3 == 0) sampleNetwork()
                if (tick % 15 == 0) loadApps()
                tick++
                delay(2000)
            }
        }
    }

    private suspend fun sampleNetwork() {
        val latency = networkMonitor.sampleLatencyMs()
        samples.addLast(latency)
        while (samples.size > 10) samples.removeFirst()
        val reachable = samples.filterNotNull()
        val jitter = if (reachable.size >= 2) {
            reachable.zipWithNext { a, b -> abs(b - a) }.average().toLong()
        } else {
            null
        }
        val loss = if (samples.isNotEmpty()) samples.count { it == null } * 100 / samples.size else null
        _state.update {
            it.copy(network = NetworkStats(networkMonitor.connectionLabel(), latency, jitter, loss))
        }
    }

    private suspend fun loadApps() {
        val apps = withContext(Dispatchers.IO) { boostManager.optimizableApps(tgb.prefs.selectedGamePackage) }
        _state.update { it.copy(optimizableApps = apps) }
    }

    fun analyzeRoute() {
        if (_state.value.analyzingRoute) return
        viewModelScope.launch {
            _state.update { it.copy(analyzingRoute = true) }
            val candidates = smartRoute.analyze()
            _state.update { it.copy(analyzingRoute = false, routeAdvice = smartRoute.advice(candidates)) }
        }
    }

    fun freeMemory() {
        if (_state.value.freeing) return
        viewModelScope.launch {
            _state.update { it.copy(freeing = true) }
            val result = boostManager.runBoost(tgb.prefs.selectedGamePackage, true, false)
            _state.update {
                it.copy(
                    freeing = false,
                    freedMessage = "RAM libre : ${result.freeRamMbBefore} Mo → ${result.freeRamMbAfter} Mo"
                )
            }
        }
    }
}
