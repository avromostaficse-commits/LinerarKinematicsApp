package com.kinematics.linearmotion.ui.screens.vertical

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kinematics.linearmotion.data.local.UserPreferencesDataStore
import com.kinematics.linearmotion.domain.solver.VerticalMotionInput
import com.kinematics.linearmotion.domain.usecase.SolveVerticalMotionUseCase
import com.kinematics.linearmotion.domain.usecase.VerticalMotionResult
import com.kinematics.linearmotion.domain.usecase.VerticalMotionUseCaseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class GravityPreset(val label: String, val gValue: Double) {
    EARTH("Earth (9.81)", 9.80665),
    MOON("Moon (1.62)", 1.62),
    MARS("Mars (3.72)", 3.72),
    JUPITER("Jupiter (24.79)", 24.79),
    CUSTOM("Custom g", 10.0)
}

data class VerticalMotionUiState(
    val initialHeightText: String = "15",
    val targetHeightText: String = "",
    val initialVelocityText: String = "12",
    val finalVelocityText: String = "",
    val timeText: String = "3",
    val gravityPreset: GravityPreset = GravityPreset.EARTH,
    val customGravityText: String = "9.80665",
    val upwardPositive: Boolean = true,
    val significantFigures: Int = 4,
    val scrubTime: Double = 0.0,
    val result: VerticalMotionResult? = null,
    val errorMessage: String? = null
)

class VerticalMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val solveVerticalMotionUseCase = SolveVerticalMotionUseCase()
    private val preferencesStore = UserPreferencesDataStore(application)

    private val _uiState = MutableStateFlow(VerticalMotionUiState())
    val uiState: StateFlow<VerticalMotionUiState> = _uiState.asStateFlow()

    init {
        recalculate()

        viewModelScope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                _uiState.update { current ->
                    val updatedG = if (current.gravityPreset == GravityPreset.EARTH) {
                        prefs.standardGravity.toString()
                    } else {
                        current.customGravityText
                    }
                    current.copy(
                        customGravityText = updatedG,
                        significantFigures = prefs.significantFigures
                    )
                }
                recalculate()
            }
        }
    }

    fun onInitialHeightChanged(v: String) {
        _uiState.update { it.copy(initialHeightText = v) }
        recalculate()
    }

    fun onTargetHeightChanged(v: String) {
        _uiState.update { it.copy(targetHeightText = v) }
        recalculate()
    }

    fun onInitialVelocityChanged(v: String) {
        _uiState.update { it.copy(initialVelocityText = v) }
        recalculate()
    }

    fun onFinalVelocityChanged(v: String) {
        _uiState.update { it.copy(finalVelocityText = v) }
        recalculate()
    }

    fun onTimeChanged(v: String) {
        _uiState.update { it.copy(timeText = v) }
        recalculate()
    }

    fun onGravityPresetSelected(preset: GravityPreset) {
        _uiState.update {
            it.copy(
                gravityPreset = preset,
                customGravityText = if (preset != GravityPreset.CUSTOM) preset.gValue.toString() else it.customGravityText
            )
        }
        recalculate()
    }

    fun onCustomGravityChanged(v: String) {
        _uiState.update { it.copy(gravityPreset = GravityPreset.CUSTOM, customGravityText = v) }
        recalculate()
    }

    fun onUpwardPositiveChanged(upward: Boolean) {
        _uiState.update { it.copy(upwardPositive = upward) }
        recalculate()
    }

    fun onScrubTimeChanged(t: Double) {
        _uiState.update { it.copy(scrubTime = t) }
    }

    fun applyPreset(y0: String, y: String, u: String, v: String, t: String) {
        _uiState.update {
            it.copy(
                initialHeightText = y0,
                targetHeightText = y,
                initialVelocityText = u,
                finalVelocityText = v,
                timeText = t,
                upwardPositive = true
            )
        }
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val y0 = state.initialHeightText.trim().toDoubleOrNull() ?: 0.0
        val g = state.customGravityText.trim().toDoubleOrNull()
        if (g == null || g <= 0.0) {
            _uiState.update { it.copy(result = null, errorMessage = "Gravity magnitude g must be positive.") }
            return
        }

        val yTarget = state.targetHeightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val u = state.initialVelocityText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val v = state.finalVelocityText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val t = state.timeText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

        val input = VerticalMotionInput(
            initialHeight = y0,
            targetHeight = yTarget,
            initialVelocity = u,
            finalVelocity = v,
            time = t,
            gravity = g,
            upwardPositive = state.upwardPositive
        )

        when (val outcome = solveVerticalMotionUseCase(input)) {
            is VerticalMotionUseCaseResult.Error -> {
                _uiState.update { it.copy(result = null, errorMessage = outcome.validationError.message) }
            }
            is VerticalMotionUseCaseResult.Success -> {
                val maxT = outcome.result.solution.suvatSolution.resolved.time
                _uiState.update {
                    it.copy(
                        result = outcome.result,
                        errorMessage = null,
                        scrubTime = it.scrubTime.coerceIn(0.0, maxT.coerceAtLeast(0.0))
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