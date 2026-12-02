package com.kinematics.linearmotion.ui.screens.graphs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kinematics.linearmotion.data.local.UserPreferencesDataStore
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.solver.SingleStageSuvatSolver
import com.kinematics.linearmotion.domain.solver.SuvatSolveOutcome
import com.kinematics.linearmotion.domain.usecase.GenerateAllKinematicGraphsUseCase
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GraphExplorerUiState(
    val scenarioTitle: String,
    val bundle: KinematicGraphBundle,
    val scrubTime: Double = 0.0,
    val showShadedAreas: Boolean = true
)

class GraphExplorerViewModel(application: Application) : AndroidViewModel(application) {

    private val solver = SingleStageSuvatSolver()
    private val generateGraphs = GenerateAllKinematicGraphsUseCase()
    private val preferencesStore = UserPreferencesDataStore(application)

    private val _uiState = MutableStateFlow(
        GraphExplorerUiState(
            scenarioTitle = "Direction Reversal (u = 12 m/s, a = -4 m/s²)",
            bundle = buildSampleBundle(u = 12.0, a = -4.0, t = 6.0)
        )
    )
    val uiState: StateFlow<GraphExplorerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(showShadedAreas = prefs.showAreaShading) }
            }
        }
    }

    fun setExternalBundle(bundle: KinematicGraphBundle, title: String = "Active Solver Trajectory") {
        _uiState.update {
            it.copy(
                scenarioTitle = title,
                bundle = bundle,
                scrubTime = bundle.displacementTime.minTime
            )
        }
    }

    fun onScrubTimeChanged(time: Double) {
        _uiState.update { it.copy(scrubTime = time) }
    }

    fun onToggleShadedAreas(show: Boolean) {
        _uiState.update { it.copy(showShadedAreas = show) }
    }

    fun loadReversalSample() {
        setExternalBundle(
            buildSampleBundle(u = 12.0, a = -4.0, t = 6.0),
            "Direction Reversal (u = 12 m/s, a = -4 m/s²)"
        )
    }

    fun loadUniformAccelSample() {
        setExternalBundle(
            buildSampleBundle(u = 2.0, a = 3.0, t = 6.0),
            "Uniform Acceleration (u = 2 m/s, a = 3 m/s²)"
        )
    }

    fun loadBrakingSample() {
        setExternalBundle(
            buildSampleBundle(u = 24.0, a = -4.0, t = 6.0),
            "Uniform Braking to Rest (u = 24 m/s, a = -4 m/s²)"
        )
    }

    private fun buildSampleBundle(u: Double, a: Double, t: Double): KinematicGraphBundle {
        val sol = (solver.solve(SuvatInput(initialVelocity = u, acceleration = a, time = t)) as SuvatSolveOutcome.Success).solution
        return generateGraphs(sol, samplesPerStage = 70)
    }
}