package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.solver.SingleStageSuvatSolver
import com.kinematics.linearmotion.domain.solver.SuvatSolveOutcome
import com.kinematics.linearmotion.domain.solver.VerticalGravitySolver
import com.kinematics.linearmotion.domain.solver.VerticalMotionInput
import com.kinematics.linearmotion.domain.solver.VerticalSolveOutcome
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

enum class PracticeProblemCategory(val displayName: String) {
    HORIZONTAL_SUVAT("Horizontal Acceleration & Braking"),
    VERTICAL_GRAVITY("Free Fall & Vertical Throw"),
    DIRECTION_REVERSAL("Direction Reversal & Distance")
}

data class PracticeProblem(
    val id: String,
    val category: PracticeProblemCategory,
    val prompt: String,
    val targetVariable: SuvatVariable,
    val targetLabel: String,
    val unitSymbol: String,
    val expectedAnswer: Double,
    val tolerance: Double,
    val hint: String,
    val steps: List<SolutionStep>
) {
    fun isAnswerCorrect(userAnswer: Double): Boolean =
        userAnswer.isFinite() && abs(userAnswer - expectedAnswer) <= tolerance
}

class GeneratePracticeProblemUseCase(
    private val singleStageSolver: SingleStageSuvatSolver = SingleStageSuvatSolver(),
    private val verticalSolver: VerticalGravitySolver = VerticalGravitySolver()
) {
    operator fun invoke(
        category: PracticeProblemCategory? = null,
        random: Random = Random.Default
    ): PracticeProblem {
        val selectedCategory = category ?: PracticeProblemCategory.entries.random(random)
        return when (selectedCategory) {
            PracticeProblemCategory.HORIZONTAL_SUVAT -> buildHorizontalProblem(random)
            PracticeProblemCategory.VERTICAL_GRAVITY -> buildVerticalProblem(random)
            PracticeProblemCategory.DIRECTION_REVERSAL -> buildDirectionReversalProblem(random)
        }
    }

    private fun buildHorizontalProblem(random: Random): PracticeProblem {
        val u = (random.nextInt(2, 16) * 2).toDouble() // 4..30 m/s
        val a = random.nextInt(2, 7).toDouble()        // 2..6 m/s²
        val t = random.nextInt(3, 10).toDouble()       // 3..9 s
        val askForDisplacement = random.nextBoolean()

        val input = SuvatInput(initialVelocity = u, acceleration = a, time = t)
        val solution = (singleStageSolver.solve(input) as SuvatSolveOutcome.Success).solution

        return if (askForDisplacement) {
            val ans = solution.resolved.displacement
            PracticeProblem(
                id = "horiz_s_${u.roundToInt()}_${a.roundToInt()}_${t.roundToInt()}",
                category = PracticeProblemCategory.HORIZONTAL_SUVAT,
                prompt = "A train moving along a straight track at ${fmt(u)} m/s accelerates uniformly at ${fmt(a)} m/s² for ${fmt(t)} s. What displacement does it cover during this interval?",
                targetVariable = SuvatVariable.DISPLACEMENT,
                targetLabel = "Displacement (s)",
                unitSymbol = "m",
                expectedAnswer = ans,
                tolerance = maxOf(0.05, abs(ans) * 0.02),
                hint = "Use s = ut + ½at² with u = ${fmt(u)} m/s, a = ${fmt(a)} m/s², and t = ${fmt(t)} s.",
                steps = solution.steps
            )
        } else {
            val ans = solution.resolved.finalVelocity
            PracticeProblem(
                id = "horiz_v_${u.roundToInt()}_${a.roundToInt()}_${t.roundToInt()}",
                category = PracticeProblemCategory.HORIZONTAL_SUVAT,
                prompt = "A car traveling at ${fmt(u)} m/s accelerates uniformly at ${fmt(a)} m/s² for ${fmt(t)} s. Calculate its final velocity.",
                targetVariable = SuvatVariable.FINAL_VELOCITY,
                targetLabel = "Final Velocity (v)",
                unitSymbol = "m/s",
                expectedAnswer = ans,
                tolerance = maxOf(0.05, abs(ans) * 0.02),
                hint = "Use v = u + at with u = ${fmt(u)} m/s, a = ${fmt(a)} m/s², and t = ${fmt(t)} s.",
                steps = solution.steps
            )
        }
    }

    private fun buildVerticalProblem(random: Random): PracticeProblem {
        val u = (random.nextInt(3, 13) * 5).toDouble() // 15..60 m/s upward
        val g = 9.8
        val vInput = VerticalMotionInput(
            initialHeight = 0.0,
            initialVelocity = u,
            finalVelocity = 0.0,
            gravity = g,
            upwardPositive = true
        )
        val solution = (verticalSolver.solve(vInput) as VerticalSolveOutcome.Success).solution
        val maxH = solution.maxHeight

        return PracticeProblem(
            id = "vert_apex_${u.roundToInt()}",
            category = PracticeProblemCategory.VERTICAL_GRAVITY,
            prompt = "A stone is launched vertically upward from ground level at ${fmt(u)} m/s. Taking g = 9.8 m/s², find the maximum height it reaches.",
            targetVariable = SuvatVariable.DISPLACEMENT,
            targetLabel = "Maximum Height (y_max)",
            unitSymbol = "m",
            expectedAnswer = maxH,
            tolerance = maxOf(0.05, abs(maxH) * 0.02),
            hint = "At maximum height, instantaneous velocity v = 0 m/s. Apply v² = u² - 2gs.",
            steps = solution.suvatSolution.steps
        )
    }

    private fun buildDirectionReversalProblem(random: Random): PracticeProblem {
        val u = (random.nextInt(3, 9) * 4).toDouble()  // 12..32 m/s
        val decel = random.nextInt(2, 6).toDouble()    // 2..5 m/s² opposing
        val tApex = u / decel
        val totalTime = tApex * 2.0
        val input = SuvatInput(initialVelocity = u, acceleration = -decel, time = totalTime)
        val solution = (singleStageSolver.solve(input) as SuvatSolveOutcome.Success).solution
        val totalDist = solution.totalDistance

        return PracticeProblem(
            id = "rev_dist_${u.roundToInt()}_${decel.roundToInt()}",
            category = PracticeProblemCategory.DIRECTION_REVERSAL,
            prompt = "A cart moves along a straight rail with initial velocity +${fmt(u)} m/s and constant acceleration -${fmt(decel)} m/s² for ${fmt(totalTime)} s. What is the total distance traveled (not net displacement)?",
            targetVariable = SuvatVariable.DISPLACEMENT,
            targetLabel = "Total Distance (d)",
            unitSymbol = "m",
            expectedAnswer = totalDist,
            tolerance = maxOf(0.05, abs(totalDist) * 0.02),
            hint = "Find the turning time t_rev = -u / a where v = 0, then sum the forward and backward distances.",
            steps = solution.steps
        )
    }

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", if (abs(value) <= 1e-9) 0.0 else value)
}