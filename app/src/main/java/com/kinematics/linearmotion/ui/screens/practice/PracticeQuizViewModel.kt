package com.kinematics.linearmotion.ui.screens.practice

import androidx.lifecycle.ViewModel
import com.kinematics.linearmotion.data.preset.KinematicsQuizQuestion
import com.kinematics.linearmotion.data.preset.QuizCategory
import com.kinematics.linearmotion.data.preset.SyllabusProblemBank
import com.kinematics.linearmotion.data.preset.TargetQuantity
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.usecase.SingleStageResult
import com.kinematics.linearmotion.domain.usecase.SingleStageUseCaseResult
import com.kinematics.linearmotion.domain.usecase.SolveSingleStageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class PracticeQuizUiState(
    val selectedCategory: QuizCategory = QuizCategory.ALL,
    val questions: List<KinematicsQuizQuestion> = SyllabusProblemBank.questions,
    val currentIndex: Int = 0,
    val userAnswerText: String = "",
    val isCorrect: Boolean? = null,
    val showHint: Boolean = false,
    val showSolution: Boolean = false,
    val score: Int = 0,
    val attempted: Int = 0,
    val streak: Int = 0,
    val activeResult: SingleStageResult? = null,
    val expectedAnswer: Double = 0.0
) {
    val currentQuestion: KinematicsQuizQuestion
        get() = questions[currentIndex.coerceIn(questions.indices)]
}

class PracticeQuizViewModel(
    private val solveSingleStageUseCase: SolveSingleStageUseCase = SolveSingleStageUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PracticeQuizUiState())
    val uiState: StateFlow<PracticeQuizUiState> = _uiState.asStateFlow()

    init {
        prepareQuestion(0)
    }

    fun onCategorySelected(category: QuizCategory) {
        val filtered = if (category == QuizCategory.ALL) {
            SyllabusProblemBank.questions
        } else {
            SyllabusProblemBank.questions.filter { it.category == category }
        }.ifEmpty { SyllabusProblemBank.questions }

        _uiState.update {
            it.copy(
                selectedCategory = category,
                questions = filtered
            )
        }
        prepareQuestion(0)
    }

    fun onAnswerChanged(text: String) {
        _uiState.update { it.copy(userAnswerText = text) }
    }

    fun onToggleHint() {
        _uiState.update { it.copy(showHint = !it.showHint) }
    }

    fun onToggleSolution() {
        _uiState.update { it.copy(showSolution = !it.showSolution) }
    }

    fun submitAnswer() {
        val state = _uiState.value
        val parsed = state.userAnswerText.trim().toDoubleOrNull() ?: return
        val expected = state.expectedAnswer
        val tolerance = max(0.05, abs(expected) * 0.02)
        val correct = abs(parsed - expected) <= tolerance

        _uiState.update {
            val firstAttempt = it.isCorrect == null
            it.copy(
                isCorrect = correct,
                showSolution = if (correct) true else it.showSolution,
                score = if (correct && it.isCorrect != true) it.score + 1 else it.score,
                attempted = if (firstAttempt) it.attempted + 1 else it.attempted,
                streak = when {
                    correct && it.isCorrect != true -> it.streak + 1
                    !correct -> 0
                    else -> it.streak
                }
            )
        }
    }

    fun nextQuestion() {
        val nextIdx = (_uiState.value.currentIndex + 1) % _uiState.value.questions.size
        prepareQuestion(nextIdx)
    }

    fun previousQuestion() {
        val size = _uiState.value.questions.size
        val prevIdx = (_uiState.value.currentIndex - 1 + size) % size
        prepareQuestion(prevIdx)
    }

    private fun prepareQuestion(index: Int) {
        val q = _uiState.value.questions[index]
        val outcome = solveSingleStageUseCase(q.input, UnitSystem(), allowOverdetermined = false)
                as? SingleStageUseCaseResult.Success
        val res = outcome?.result
        val resolved = res?.siSolution?.resolved
        val targetVal = when (q.target) {
            TargetQuantity.DISPLACEMENT -> resolved?.displacement ?: 0.0
            TargetQuantity.INITIAL_VELOCITY -> resolved?.initialVelocity ?: 0.0
            TargetQuantity.FINAL_VELOCITY -> resolved?.finalVelocity ?: 0.0
            TargetQuantity.ACCELERATION -> resolved?.acceleration ?: 0.0
            TargetQuantity.TIME -> resolved?.time ?: 0.0
        }
        _uiState.update {
            it.copy(
                currentIndex = index,
                userAnswerText = "",
                isCorrect = null,
                showHint = false,
                showSolution = false,
                activeResult = res,
                expectedAnswer = targetVal
            )
        }
    }

    companion object {
        fun fmt(value: Double): String {
            val clean = if (abs(value) <= 1e-7) 0.0 else value
            return String.format(Locale.US, "%.4g", clean)
        }
    }
}