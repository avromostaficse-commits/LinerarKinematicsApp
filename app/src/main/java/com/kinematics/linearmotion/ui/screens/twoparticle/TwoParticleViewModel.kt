package com.kinematics.linearmotion.ui.screens.twoparticle

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kinematics.linearmotion.data.local.UserPreferencesDataStore
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import com.kinematics.linearmotion.domain.usecase.SolveTwoParticleUseCase
import com.kinematics.linearmotion.domain.usecase.TwoParticleResult
import com.kinematics.linearmotion.domain.usecase.TwoParticleUseCaseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

data class ParticleInstantReadout(
    val positionA: Double,
    val velocityA: Double,
    val positionB: Double,
    val velocityB: Double,
    val separation: Double,
    val relativeVelocity: Double
)

data class TwoParticleUiState(
    val nameA: String = "Car A",
    val x0AText: String = "0",
    val uAText: String = "0",
    val aAText: String = "4",
    val t0AText: String = "2",
    val nameB: String = "Speeder B",
    val x0BText: String = "30",
    val uBText: String = "18",
    val aBText: String = "0",
    val t0BText: String = "0",
    val significantFigures: Int = 4,
    val autoExpandDerivations: Boolean = true,
    val scrubTime: Double = 0.0,
    val result: TwoParticleResult? = null,
    val errorMessage: String? = null
) {
    val maxTime: Double
        get() = result?.particleAPositionGraph?.maxTime ?: 10.0

    fun readoutAt(t: Double): ParticleInstantReadout? {
        val scenario = result?.solution?.scenario ?: return null
        val pA = evalPosition(scenario.particleA, t)
        val vA = evalVelocity(scenario.particleA, t)
        val pB = evalPosition(scenario.particleB, t)
        val vB = evalVelocity(scenario.particleB, t)
        return ParticleInstantReadout(
            positionA = pA,
            velocityA = vA,
            positionB = pB,
            velocityB = vB,
            separation = abs(pA - pB),
            relativeVelocity = vA - vB
        )
    }
}

class TwoParticleViewModel(application: Application) : AndroidViewModel(application) {

    private val solveTwoParticleUseCase = SolveTwoParticleUseCase()
    private val preferencesStore = UserPreferencesDataStore(application)

    private val _uiState = MutableStateFlow(TwoParticleUiState())
    val uiState: StateFlow<TwoParticleUiState> = _uiState.asStateFlow()

    init {
        recalculate()

        viewModelScope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        significantFigures = prefs.significantFigures,
                        autoExpandDerivations = prefs.autoExpandDerivations
                    )
                }
            }
        }
    }

    fun onX0AChanged(v: String) { _uiState.update { it.copy(x0AText = v) }; recalculate() }
    fun onUAChanged(v: String) { _uiState.update { it.copy(uAText = v) }; recalculate() }
    fun onAAChanged(v: String) { _uiState.update { it.copy(aAText = v) }; recalculate() }
    fun onT0AChanged(v: String) { _uiState.update { it.copy(t0AText = v) }; recalculate() }

    fun onX0BChanged(v: String) { _uiState.update { it.copy(x0BText = v) }; recalculate() }
    fun onUBChanged(v: String) { _uiState.update { it.copy(uBText = v) }; recalculate() }
    fun onABChanged(v: String) { _uiState.update { it.copy(aBText = v) }; recalculate() }
    fun onT0BChanged(v: String) { _uiState.update { it.copy(t0BText = v) }; recalculate() }

    fun onScrubTimeChanged(t: Double) {
        _uiState.update { it.copy(scrubTime = t) }
    }

    fun applyPoliceChasePreset() {
        _uiState.update {
            it.copy(
                nameA = "Car A", x0AText = "0", uAText = "0", aAText = "4", t0AText = "2",
                nameB = "Speeder B", x0BText = "30", uBText = "18", aBText = "0", t0BText = "0"
            )
        }
        recalculate(snapToFirstEvent = true)
    }

    fun applyDoublePassPreset() {
        _uiState.update {
            it.copy(
                nameA = "Runner A", x0AText = "0", uAText = "20", aAText = "-2", t0AText = "0",
                nameB = "Cyclist B", x0BText = "24", uBText = "6", aBText = "0", t0BText = "0"
            )
        }
        recalculate(snapToFirstEvent = true)
    }

    fun applyHeadOnPreset() {
        _uiState.update {
            it.copy(
                nameA = "Train A", x0AText = "0", uAText = "25", aAText = "-1", t0AText = "0",
                nameB = "Train B", x0BText = "400", uBText = "-15", aBText = "0", t0BText = "0"
            )
        }
        recalculate(snapToFirstEvent = true)
    }

    fun applyNearMissPreset() {
        _uiState.update {
            it.copy(
                nameA = "Sprinter A", x0AText = "0", uAText = "10", aAText = "-1.5", t0AText = "0",
                nameB = "Bus B", x0BText = "35", uBText = "4", aBText = "0", t0BText = "0"
            )
        }
        recalculate(snapToFirstEvent = true)
    }

    private fun recalculate(snapToFirstEvent: Boolean = false) {
        val state = _uiState.value
        val x0A = state.x0AText.trim().toDoubleOrNull()
        val uA = state.uAText.trim().toDoubleOrNull()
        val aA = state.aAText.trim().toDoubleOrNull()
        val t0A = state.t0AText.trim().toDoubleOrNull()

        val x0B = state.x0BText.trim().toDoubleOrNull()
        val uB = state.uBText.trim().toDoubleOrNull()
        val aB = state.aBText.trim().toDoubleOrNull()
        val t0B = state.t0BText.trim().toDoubleOrNull()

        if (listOf(x0A, uA, aA, t0A, x0B, uB, aB, t0B).any { it == null }) {
            _uiState.update {
                it.copy(
                    result = null,
                    errorMessage = "Enter valid decimal values for all parameters of both particles."
                )
            }
            return
        }

        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig(
                name = state.nameA,
                initialPosition = x0A!!,
                initialVelocity = uA!!,
                acceleration = aA!!,
                startTime = t0A!!
            ),
            particleB = ParticleInitialConfig(
                name = state.nameB,
                initialPosition = x0B!!,
                initialVelocity = uB!!,
                acceleration = aB!!,
                startTime = t0B!!
            )
        )

        when (val outcome = solveTwoParticleUseCase(scenario)) {
            is TwoParticleUseCaseResult.Error -> {
                _uiState.update {
                    it.copy(
                        result = null,
                        errorMessage = outcome.validationError.message
                    )
                }
            }
            is TwoParticleUseCaseResult.Success -> {
                val maxT = outcome.result.particleAPositionGraph.maxTime
                val targetScrub = if (snapToFirstEvent) {
                    outcome.result.solution.encounters.firstOrNull()?.time
                        ?: outcome.result.solution.closestApproachTime
                        ?: 0.0
                } else {
                    state.scrubTime.coerceIn(0.0, maxT)
                }
                _uiState.update {
                    it.copy(
                        result = outcome.result,
                        errorMessage = null,
                        scrubTime = targetScrub.coerceIn(0.0, maxT)
                    )
                }
            }
        }
    }

    companion object {
        fun fmt(value: Double?, sigFigs: Int = 4): String {
            if (value == null || !value.isFinite()) return "—"
            val clean = if (abs(value) <= 1e-8) 0.0 else value
            val digits = sigFigs.coerceIn(2, 6)
            return String.format(Locale.US, "%.${digits}g", clean)
        }
    }
}

private fun evalPosition(p: ParticleInitialConfig, t: Double): Double {
    if (t <= p.startTime) return p.initialPosition
    val dt = t - p.startTime
    return p.initialPosition + p.initialVelocity * dt + 0.5 * p.acceleration * dt * dt
}

private fun evalVelocity(p: ParticleInitialConfig, t: Double): Double {
    if (t < p.startTime) return 0.0
    return p.initialVelocity + p.acceleration * (t - p.startTime)
}