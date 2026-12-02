package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.MotionStage
import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiStageMotionSolverTest {

    private val solver = MultiStageMotionSolver()
    private val tol = 1e-6

    @Test
    fun `chains velocity and displacement across accelerate-cruise-brake stages`() {
        // Stage 1: Accelerate from rest at 2 m/s^2 for 5 s => v1 = 10 m/s, s1 = 25 m
        // Stage 2: Cruise at constant velocity (10 m/s) for 10 s => v2 = 10 m/s, s2 = 100 m
        // Stage 3: Brake to rest (v = 0) at -2.5 m/s^2 => t3 = 4 s, s3 = 20 m
        // Totals: T = 19 s, net S = 145 m, totalDistance = 145 m
        val journey = MultiStageJourney(
            title = "Commuter Train Profile",
            initialDisplacement = 0.0,
            stages = listOf(
                MotionStage(
                    id = 1,
                    label = "Launch",
                    motionType = StageMotionType.CONSTANT_ACCELERATION,
                    input = SuvatInput(initialVelocity = 0.0, acceleration = 2.0, time = 5.0)
                ),
                MotionStage(
                    id = 2,
                    label = "Cruise",
                    motionType = StageMotionType.CONSTANT_VELOCITY,
                    input = SuvatInput(time = 10.0)
                ),
                MotionStage(
                    id = 3,
                    label = "Braking",
                    motionType = StageMotionType.CONSTANT_ACCELERATION,
                    input = SuvatInput(finalVelocity = 0.0, acceleration = -2.5)
                )
            )
        )

        val outcome = solver.solve(journey)
        assertTrue(outcome is MultiStageSolveOutcome.Success)
        val sol = (outcome as MultiStageSolveOutcome.Success).solution

        assertEquals(3, sol.resolvedStages.size)
        assertEquals(19.0, sol.totalTime, tol)
        assertEquals(145.0, sol.netDisplacement, tol)
        assertEquals(145.0, sol.totalDistance, tol)
        assertEquals(10.0, sol.maxVelocity, tol)
        assertEquals(0.0, sol.minVelocity, tol)

        // Verify stage boundary chaining
        assertEquals(25.0, sol.resolvedStages[0].endDisplacement, tol)
        assertEquals(125.0, sol.resolvedStages[1].endDisplacement, tol)
        assertEquals(145.0, sol.resolvedStages[2].endDisplacement, tol)
    }

    @Test
    fun `tracks direction reversal and cumulative distance across multi-stage motion`() {
        // Stage 1: Constant velocity u = 8 m/s for 3 s => s1 = +24 m
        // Stage 2: Decelerate at a = -4 m/s^2 for 4 s => stops at t_local = 2 s (+8 m), reverses to v = -8 m/s (s2 = 0 m)
        val journey = MultiStageJourney(
            title = "Shuttle Reversal",
            initialDisplacement = 10.0,
            stages = listOf(
                MotionStage(
                    id = 1,
                    label = "Forward Run",
                    motionType = StageMotionType.CONSTANT_VELOCITY,
                    input = SuvatInput(initialVelocity = 8.0, time = 3.0)
                ),
                MotionStage(
                    id = 2,
                    label = "Reverse Thrust",
                    motionType = StageMotionType.CONSTANT_ACCELERATION,
                    input = SuvatInput(acceleration = -4.0, time = 4.0)
                )
            )
        )

        val outcome = solver.solve(journey)
        assertTrue(outcome is MultiStageSolveOutcome.Success)
        val sol = (outcome as MultiStageSolveOutcome.Success).solution

        assertEquals(7.0, sol.totalTime, tol)
        assertEquals(24.0, sol.netDisplacement, tol)
        assertEquals(40.0, sol.totalDistance, tol)
        assertEquals(1, sol.reversalEvents.size)
        assertEquals(5.0, sol.reversalEvents[0].reversalTime, tol)
    }

    @Test
    fun `rejects empty stage list and reports stage-specific errors`() {
        val emptyOutcome = solver.solve(MultiStageJourney(stages = emptyList()))
        assertTrue(emptyOutcome is MultiStageSolveOutcome.Failure)

        // Stage 1 ends at u = 10 m/s (chained into Stage 2), which conflicts with v = 50 m/s, a = 1 m/s^2, t = 2 s
        val conflictJourney = MultiStageJourney(
            stages = listOf(
                MotionStage(
                    id = 1,
                    label = "Accel",
                    motionType = StageMotionType.CONSTANT_ACCELERATION,
                    input = SuvatInput(initialVelocity = 0.0, acceleration = 2.0, time = 5.0)
                ),
                MotionStage(
                    id = 2,
                    label = "Mismatch",
                    motionType = StageMotionType.CONSTANT_ACCELERATION,
                    input = SuvatInput(finalVelocity = 50.0, acceleration = 1.0, time = 2.0)
                )
            )
        )
        val conflictOutcome = solver.solve(conflictJourney)
        assertTrue(conflictOutcome is MultiStageSolveOutcome.Failure)
    }
}