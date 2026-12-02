package com.kinematics.linearmotion.ui.screens.multistage

import androidx.lifecycle.ViewModel
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.MotionStage
import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.usecase.MultiStageJourneyResult
import com.kinematics.linearmotion.domain.usecase.MultiStageUseCaseResult
import com.kinematics.linearmotion.domain.usecase.SolveMultiStageJourneyUseCase
import com.kinematics.linearmotion.ui.components.EditableStageUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs

data class MultiStageUiState(
    val initialPositionText: String = "0",
    val stages: List<EditableStageUiModel> = defaultStages(),
    val selectedGraphTab: GraphType = GraphType.VELOCITY_TIME,
    val scrubTime: Double = 0.0,
    val result: MultiStageJourneyResult? = null,
    val errorMessage: String? = null
)

class MultiStageViewModel(
    private val solveMultiStageUseCase: SolveMultiStageJourneyUseCase = SolveMultiStageJourneyUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MultiStageUiState())
    val uiState: StateFlow<MultiStageUiState> = _uiState.asStateFlow()

    init {
        recalculate()
    }

    fun onInitialPositionChanged(text: String) {
        _uiState.update { it.copy(initialPositionText = text) }
        recalculate()
    }

    fun onStageUpdated(index: Int, updated: EditableStageUiModel) {
        _uiState.update { state ->
            val mutable = state.stages.toMutableList()
            if (index in mutable.indices) {
                mutable[index] = updated
            }
            state.copy(stages = mutable)
        }
        recalculate()
    }

    fun onAddStage() {
        _uiState.update { state ->
            val nextId = (state.stages.maxOfOrNull { it.id } ?: 0) + 1
            val newStage = EditableStageUiModel(
                id = nextId,
                label = "Stage ${state.stages.size + 1}",
                motionType = StageMotionType.CONSTANT_VELOCITY,
                timeText = "4"
            )
            state.copy(stages = state.stages + newStage)
        }
        recalculate()
    }

    fun onRemoveStage(index: Int) {
        _uiState.update { state ->
            if (state.stages.size <= 1 || index !in state.stages.indices) return@update state
            val filtered = state.stages.filterIndexed { i, _ -> i != index }
            state.copy(stages = filtered)
        }
        recalculate()
    }

    fun onGraphTabSelected(type: GraphType) {
        _uiState.update { it.copy(selectedGraphTab = type) }
    }

    fun onScrubTimeChanged(time: Double) {
        _uiState.update { it.copy(scrubTime = time) }
    }

    fun loadTrapezoidPreset() {
        _uiState.update {
            it.copy(
                initialPositionText = "0",
                stages = defaultStages()
            )
        }
        recalculate()
    }

    fun loadElevatorPreset() {
        _uiState.update {
            it.copy(
                initialPositionText = "0",
                stages = listOf(
                    EditableStageUiModel(1, "Boost Up", StageMotionType.CONSTANT_ACCELERATION, initialVelocityText = "0", accelerationText = "2.5", timeText = "4"),
                    EditableStageUiModel(2, "Steady Ascent", StageMotionType.CONSTANT_VELOCITY, timeText = "6"),
                    EditableStageUiModel(3, "Decelerate to Stop", StageMotionType.CONSTANT_ACCELERATION, finalVelocityText = "0", timeText = "5")
                )
            )
        }
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val s0 = state.initialPositionText.trim().toDoubleOrNull() ?: 0.0

        val domainStages = state.stages.mapIndexed { idx, uiStage ->
            val s = uiStage.displacementText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val u = uiStage.initialVelocityText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val v = uiStage.finalVelocityText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val a = uiStage.accelerationText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val t = uiStage.timeText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

            MotionStage(
                id = idx + 1,
                label = uiStage.label.ifBlank { "Stage ${idx + 1}" },
                motionType = uiStage.motionType,
                input = SuvatInput(
                    displacement = s,
                    initialVelocity = u,
                    finalVelocity = v,
                    acceleration = a,
                    time = t
                )
            )
        }

        val journey = MultiStageJourney(
            stages = domainStages,
            initialDisplacement = s0
        )

        when (val outcome = solveMultiStageUseCase(journey)) {
            is MultiStageUseCaseResult.Error -> {
                _uiState.update {
                    it.copy(
                        result = null,
                        errorMessage = outcome.validationError.message
                    )
                }
            }
            is MultiStageUseCaseResult.Success -> {
                val maxT = outcome.result.solution.totalTime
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
        fun fmt(value: Double): String {
            val clean = if (abs(value) <= 1e-8) 0.0 else value
            return String.format(Locale.US, "%.4g", clean)
        }
    }
}

private fun defaultStages(): List<EditableStageUiModel> = listOf(
    EditableStageUiModel(
        id = 1,
        label = "Accelerate",
        motionType = StageMotionType.CONSTANT_ACCELERATION,
        initialVelocityText = "0",
        finalVelocityText = "20",
        timeText = "4"
    ),
    EditableStageUiModel(
        id = 2,
        label = "Cruise",
        motionType = StageMotionType.CONSTANT_VELOCITY,
        timeText = "5"
    ),
    EditableStageUiModel(
        id = 3,
        label = "Brake to Rest",
        motionType = StageMotionType.CONSTANT_ACCELERATION,
        finalVelocityText = "0",
        timeText = "2"
    )
)