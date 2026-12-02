package com.kinematics.linearmotion.ui.screens.suvat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kinematics.linearmotion.data.local.KinematicsDatabase
import com.kinematics.linearmotion.data.local.SavedProblemEntity
import com.kinematics.linearmotion.data.local.UserPreferencesDataStore
import com.kinematics.linearmotion.domain.model.AccelerationUnit
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.TimeUnit
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.VelocityUnit
import com.kinematics.linearmotion.domain.usecase.SingleStageResult
import com.kinematics.linearmotion.domain.usecase.SingleStageUseCaseResult
import com.kinematics.linearmotion.domain.usecase.SolveSingleStageUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class SuvatField { S, U, V, A, T }

data class SuvatSolverUiState(
    val displacementText: String = "",
    val initialVelocityText: String = "0",
    val finalVelocityText: String = "24",
    val accelerationText: String = "3",
    val timeText: String = "",
    val editOrder: List<SuvatField> = listOf(SuvatField.U, SuvatField.V, SuvatField.A),
    val unitSystem: UnitSystem = UnitSystem(),
    val defaultUnitSystem: UnitSystem = UnitSystem(),
    val significantFigures: Int = 4,
    val autoExpandDerivations: Boolean = true,
    val allowOverdetermined: Boolean = true,
    val selectedGraphTab: GraphType = GraphType.VELOCITY_TIME,
    val scrubTime: Double = 0.0,
    val result: SingleStageResult? = null,
    val errorMessage: String? = null,
    val savedProblems: List<SavedProblemEntity> = emptyList(),
    val showSavedDrawer: Boolean = false,
    val justSavedFeedback: Boolean = false
) {
    val enteredCount: Int
        get() = listOf(
            displacementText,
            initialVelocityText,
            finalVelocityText,
            accelerationText,
            timeText
        ).count { it.trim().toDoubleOrNull() != null }
}

class SuvatSolverViewModel(application: Application) : AndroidViewModel(application) {

    private val solveSingleStageUseCase = SolveSingleStageUseCase()
    private val preferencesStore = UserPreferencesDataStore(application)
    private val savedProblemDao = KinematicsDatabase.getInstance(application).savedProblemDao()
    private var hasUserOverriddenUnits = false

    private val _uiState = MutableStateFlow(SuvatSolverUiState())
    val uiState: StateFlow<SuvatSolverUiState> = _uiState.asStateFlow()

    init {
        recalculate()

        viewModelScope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                _uiState.update { current ->
                    val nextUnits = if (!hasUserOverriddenUnits) prefs.defaultUnitSystem else current.unitSystem
                    current.copy(
                        defaultUnitSystem = prefs.defaultUnitSystem,
                        unitSystem = nextUnits,
                        significantFigures = prefs.significantFigures,
                        autoExpandDerivations = prefs.autoExpandDerivations
                    )
                }
                recalculate()
            }
        }

        viewModelScope.launch {
            savedProblemDao.observeAll().collect { items ->
                _uiState.update { it.copy(savedProblems = items) }
            }
        }
    }

    fun onDisplacementChanged(text: String) {
        _uiState.update {
            it.copy(
                displacementText = text,
                editOrder = updateEditOrder(it.editOrder, SuvatField.S, text)
            )
        }
        recalculate()
    }

    fun onInitialVelocityChanged(text: String) {
        _uiState.update {
            it.copy(
                initialVelocityText = text,
                editOrder = updateEditOrder(it.editOrder, SuvatField.U, text)
            )
        }
        recalculate()
    }

    fun onFinalVelocityChanged(text: String) {
        _uiState.update {
            it.copy(
                finalVelocityText = text,
                editOrder = updateEditOrder(it.editOrder, SuvatField.V, text)
            )
        }
        recalculate()
    }

    fun onAccelerationChanged(text: String) {
        _uiState.update {
            it.copy(
                accelerationText = text,
                editOrder = updateEditOrder(it.editOrder, SuvatField.A, text)
            )
        }
        recalculate()
    }

    fun onTimeChanged(text: String) {
        _uiState.update {
            it.copy(
                timeText = text,
                editOrder = updateEditOrder(it.editOrder, SuvatField.T, text)
            )
        }
        recalculate()
    }

    fun keepLatestThreeInputs() {
        _uiState.update { state ->
            val keep = state.editOrder.takeLast(3).toSet()
            state.copy(
                displacementText = if (SuvatField.S in keep) state.displacementText else "",
                initialVelocityText = if (SuvatField.U in keep) state.initialVelocityText else "",
                finalVelocityText = if (SuvatField.V in keep) state.finalVelocityText else "",
                accelerationText = if (SuvatField.A in keep) state.accelerationText else "",
                timeText = if (SuvatField.T in keep) state.timeText else "",
                editOrder = state.editOrder.filter { it in keep }
            )
        }
        recalculate()
    }

    fun onDisplacementUnitChanged(unit: DisplacementUnit) {
        hasUserOverriddenUnits = true
        _uiState.update { it.copy(unitSystem = it.unitSystem.copy(displacementUnit = unit)) }
        recalculate()
    }

    fun onVelocityUnitChanged(unit: VelocityUnit) {
        hasUserOverriddenUnits = true
        _uiState.update { it.copy(unitSystem = it.unitSystem.copy(velocityUnit = unit)) }
        recalculate()
    }

    fun onAccelerationUnitChanged(unit: AccelerationUnit) {
        hasUserOverriddenUnits = true
        _uiState.update { it.copy(unitSystem = it.unitSystem.copy(accelerationUnit = unit)) }
        recalculate()
    }

    fun onTimeUnitChanged(unit: TimeUnit) {
        hasUserOverriddenUnits = true
        _uiState.update { it.copy(unitSystem = it.unitSystem.copy(timeUnit = unit)) }
        recalculate()
    }

    fun onGraphTabSelected(type: GraphType) {
        _uiState.update { it.copy(selectedGraphTab = type) }
    }

    fun onScrubTimeChanged(time: Double) {
        _uiState.update { it.copy(scrubTime = time) }
    }

    fun toggleSavedDrawer() {
        _uiState.update { it.copy(showSavedDrawer = !it.showSavedDrawer) }
    }

    fun saveCurrentProblem() {
        val state = _uiState.value
        val display = state.result?.displayValues ?: return
        val units = state.unitSystem
        val sf = state.significantFigures

        val titleParts = buildList {
            if (state.displacementText.isNotBlank()) add("s=${state.displacementText}${units.displacementUnit.symbol}")
            if (state.initialVelocityText.isNotBlank()) add("u=${state.initialVelocityText}${units.velocityUnit.symbol}")
            if (state.finalVelocityText.isNotBlank()) add("v=${state.finalVelocityText}${units.velocityUnit.symbol}")
            if (state.accelerationText.isNotBlank()) add("a=${state.accelerationText}${units.accelerationUnit.symbol}")
            if (state.timeText.isNotBlank()) add("t=${state.timeText}${units.timeUnit.symbol}")
        }

        val summary = "s=${formatNumber(display.displacement, sf)} ${units.displacementUnit.symbol}, " +
            "u=${formatNumber(display.initialVelocity, sf)} ${units.velocityUnit.symbol}, " +
            "v=${formatNumber(display.finalVelocity, sf)} ${units.velocityUnit.symbol}, " +
            "a=${formatNumber(display.acceleration, sf)} ${units.accelerationUnit.symbol}, " +
            "t=${formatNumber(display.time, sf)} ${units.timeUnit.symbol}"

        viewModelScope.launch {
            savedProblemDao.insert(
                SavedProblemEntity(
                    title = titleParts.joinToString(", "),
                    displacementText = state.displacementText,
                    initialVelocityText = state.initialVelocityText,
                    finalVelocityText = state.finalVelocityText,
                    accelerationText = state.accelerationText,
                    timeText = state.timeText,
                    displacementUnitName = units.displacementUnit.name,
                    velocityUnitName = units.velocityUnit.name,
                    accelerationUnitName = units.accelerationUnit.name,
                    timeUnitName = units.timeUnit.name,
                    summaryLine = summary
                )
            )
            _uiState.update { it.copy(justSavedFeedback = true) }
            delay(1500)
            _uiState.update { it.copy(justSavedFeedback = false) }
        }
    }

    fun loadSavedProblem(item: SavedProblemEntity) {
        hasUserOverriddenUnits = true
        val restoredUnits = UnitSystem(
            displacementUnit = DisplacementUnit.entries.find { it.name == item.displacementUnitName } ?: DisplacementUnit.METERS,
            velocityUnit = VelocityUnit.entries.find { it.name == item.velocityUnitName } ?: VelocityUnit.METERS_PER_SECOND,
            accelerationUnit = AccelerationUnit.entries.find { it.name == item.accelerationUnitName } ?: AccelerationUnit.METERS_PER_SECOND_SQUARED,
            timeUnit = TimeUnit.entries.find { it.name == item.timeUnitName } ?: TimeUnit.SECONDS
        )
        val order = buildList {
            if (item.displacementText.isNotBlank()) add(SuvatField.S)
            if (item.initialVelocityText.isNotBlank()) add(SuvatField.U)
            if (item.finalVelocityText.isNotBlank()) add(SuvatField.V)
            if (item.accelerationText.isNotBlank()) add(SuvatField.A)
            if (item.timeText.isNotBlank()) add(SuvatField.T)
        }
        _uiState.update {
            it.copy(
                displacementText = item.displacementText,
                initialVelocityText = item.initialVelocityText,
                finalVelocityText = item.finalVelocityText,
                accelerationText = item.accelerationText,
                timeText = item.timeText,
                editOrder = order,
                unitSystem = restoredUnits,
                showSavedDrawer = false
            )
        }
        recalculate()
    }

    fun deleteSavedProblem(id: Long) {
        viewModelScope.launch {
            savedProblemDao.deleteById(id)
        }
    }

    fun clearAll() {
        hasUserOverriddenUnits = false
        _uiState.update {
            it.copy(
                displacementText = "",
                initialVelocityText = "",
                finalVelocityText = "",
                accelerationText = "",
                timeText = "",
                editOrder = emptyList(),
                unitSystem = it.defaultUnitSystem,
                result = null,
                errorMessage = null,
                scrubTime = 0.0
            )
        }
    }

    fun applyPreset(s: String, u: String, v: String, a: String, t: String) {
        hasUserOverriddenUnits = true
        val order = buildList {
            if (s.isNotBlank()) add(SuvatField.S)
            if (u.isNotBlank()) add(SuvatField.U)
            if (v.isNotBlank()) add(SuvatField.V)
            if (a.isNotBlank()) add(SuvatField.A)
            if (t.isNotBlank()) add(SuvatField.T)
        }
        _uiState.update {
            it.copy(
                displacementText = s,
                initialVelocityText = u,
                finalVelocityText = v,
                accelerationText = a,
                timeText = t,
                editOrder = order,
                unitSystem = UnitSystem()
            )
        }
        recalculate()
    }

    private fun updateEditOrder(
        current: List<SuvatField>,
        field: SuvatField,
        text: String
    ): List<SuvatField> {
        val without = current.filterNot { it == field }
        return if (text.isBlank()) without else without + field
    }

    private fun recalculate() {
        val state = _uiState.value
        val sVal = parseNullableDouble(state.displacementText)
        val uVal = parseNullableDouble(state.initialVelocityText)
        val vVal = parseNullableDouble(state.finalVelocityText)
        val aVal = parseNullableDouble(state.accelerationText)
        val tVal = parseNullableDouble(state.timeText)

        if (sVal == null && state.displacementText.isNotBlank() ||
            uVal == null && state.initialVelocityText.isNotBlank() ||
            vVal == null && state.finalVelocityText.isNotBlank() ||
            aVal == null && state.accelerationText.isNotBlank() ||
            tVal == null && state.timeText.isNotBlank()
        ) {
            _uiState.update {
                it.copy(
                    result = null,
                    errorMessage = "Please enter valid decimal numbers (use '-' for negative direction)."
                )
            }
            return
        }

        val input = SuvatInput(
            displacement = sVal,
            initialVelocity = uVal,
            finalVelocity = vVal,
            acceleration = aVal,
            time = tVal
        )

        if (input.knownCount < 3) {
            _uiState.update {
                it.copy(
                    result = null,
                    errorMessage = null
                )
            }
            return
        }

        when (val outcome = solveSingleStageUseCase(input, state.unitSystem, state.allowOverdetermined)) {
            is SingleStageUseCaseResult.Error -> {
                _uiState.update {
                    it.copy(
                        result = null,
                        errorMessage = outcome.validationError.message
                    )
                }
            }
            is SingleStageUseCaseResult.Success -> {
                val maxT = outcome.result.siSolution.resolved.time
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

    private fun parseNullableDouble(text: String): Double? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return trimmed.toDoubleOrNull()
    }

    companion object {
        fun formatNumber(value: Double?, sigFigs: Int = 4): String {
            if (value == null || !value.isFinite()) return ""
            val clean = if (abs(value) <= 1e-8) 0.0 else value
            val digits = sigFigs.coerceIn(2, 6)
            return String.format(Locale.US, "%.${digits}g", clean)
        }
    }
}