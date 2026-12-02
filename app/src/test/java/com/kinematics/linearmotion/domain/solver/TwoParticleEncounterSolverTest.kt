package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class TwoParticleEncounterSolverTest {

    private val solver = TwoParticleEncounterSolver()
    private val tol = 1e-6

    @Test
    fun `solves delayed start chase scenario`() {
        // Car A starts at t = 2 s from x = 0 with u = 0, a = 4 m/s^2 => x_A(t) = 2(t - 2)^2
        // Speeder B starts at t = 0 s from x = 30 with u = 18 m/s, a = 0 => x_B(t) = 30 + 18t
        // 2(t^2 - 4t + 4) = 30 + 18t => 2t^2 - 26t - 22 = 0 => t = (13 + sqrt(213)) / 2 ≈ 13.797259 s
        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig("Car A", initialPosition = 0.0, initialVelocity = 0.0, acceleration = 4.0, startTime = 2.0),
            particleB = ParticleInitialConfig("Speeder B", initialPosition = 30.0, initialVelocity = 18.0, acceleration = 0.0, startTime = 0.0)
        )

        val outcome = solver.solve(scenario)
        assertTrue(outcome is TwoParticleSolveOutcome.Success)
        val sol = (outcome as TwoParticleSolveOutcome.Success).solution

        val expectedT = (13.0 + sqrt(213.0)) / 2.0
        val expectedX = 30.0 + 18.0 * expectedT

        assertEquals(1, sol.encounters.size)
        assertEquals(expectedT, sol.encounters[0].time, tol)
        assertEquals(expectedX, sol.encounters[0].position, tol)
        assertEquals(4.0 * (expectedT - 2.0), sol.encounters[0].particleAVelocity, tol)
        assertEquals(18.0, sol.encounters[0].particleBVelocity, tol)
    }

    @Test
    fun `resolves double pass scenario with two encounter roots`() {
        // Runner A: x = 20t - t^2; Cyclist B: x = 24 + 6t => t^2 - 14t + 24 = 0 => t1 = 2 s (x = 36 m), t2 = 12 s (x = 96 m)
        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig("Runner A", initialPosition = 0.0, initialVelocity = 20.0, acceleration = -2.0),
            particleB = ParticleInitialConfig("Cyclist B", initialPosition = 24.0, initialVelocity = 6.0, acceleration = 0.0)
        )

        val outcome = solver.solve(scenario)
        assertTrue(outcome is TwoParticleSolveOutcome.Success)
        val sol = (outcome as TwoParticleSolveOutcome.Success).solution

        assertEquals(2, sol.encounters.size)
        assertEquals(2.0, sol.encounters[0].time, tol)
        assertEquals(36.0, sol.encounters[0].position, tol)
        assertEquals(12.0, sol.encounters[1].time, tol)
        assertEquals(96.0, sol.encounters[1].position, tol)
    }

    @Test
    fun `solves head-on collision with opposite initial velocities`() {
        // Train A: x = 25t - 0.5t^2; Train B: x = 400 - 15t => 0.5t^2 - 40t + 400 = 0 => (t - 20)(t - 60) -> wait: 25t - 0.5t^2 = 400 - 15t => 0.5t^2 - 40t + 400 = 0 => t = 40 - sqrt(800) ≈ 11.715729 s
        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig("Train A", initialPosition = 0.0, initialVelocity = 25.0, acceleration = -1.0),
            particleB = ParticleInitialConfig("Train B", initialPosition = 400.0, initialVelocity = -15.0, acceleration = 0.0)
        )

        val outcome = solver.solve(scenario)
        assertTrue(outcome is TwoParticleSolveOutcome.Success)
        val sol = (outcome as TwoParticleSolveOutcome.Success).solution

        val expectedT1 = 40.0 - sqrt(800.0)
        val expectedT2 = 40.0 + sqrt(800.0)
        assertEquals(2, sol.encounters.size)
        assertEquals(expectedT1, sol.encounters[0].time, tol)
        assertEquals(400.0 - 15.0 * expectedT1, sol.encounters[0].position, tol)
        assertEquals(expectedT2, sol.encounters[1].time, tol)
        assertEquals(400.0 - 15.0 * expectedT2, sol.encounters[1].position, tol)
    }

    @Test
    fun `computes minimum separation and closest approach time for near miss`() {
        // Sprinter A: x = 10t - 0.75t^2; Bus B: x = 35 + 4t
        // Gap d(t) = 35 - 6t + 0.75t^2 => vertex at t = 6 / 1.5 = 4.0 s, d(4) = 35 - 24 + 12 = 23 m
        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig("Sprinter A", initialPosition = 0.0, initialVelocity = 10.0, acceleration = -1.5),
            particleB = ParticleInitialConfig("Bus B", initialPosition = 35.0, initialVelocity = 4.0, acceleration = 0.0)
        )

        val outcome = solver.solve(scenario)
        assertTrue(outcome is TwoParticleSolveOutcome.Success)
        val sol = (outcome as TwoParticleSolveOutcome.Success).solution

        assertTrue(sol.encounters.isEmpty())
        assertEquals(4.0, sol.closestApproachTime!!, tol)
        assertEquals(23.0, sol.closestApproachDistance, tol)
    }

    @Test
    fun `ignores mathematical intersections occurring before active start time`() {
        // Mathematical intersection at t = 2 s, but Particle A only starts moving at t = 5 s
        val scenario = TwoParticleScenario(
            particleA = ParticleInitialConfig("Delayed A", initialPosition = 0.0, initialVelocity = 10.0, acceleration = 0.0, startTime = 5.0),
            particleB = ParticleInitialConfig("Steady B", initialPosition = 10.0, initialVelocity = 5.0, acceleration = 0.0, startTime = 0.0)
        )

        val outcome = solver.solve(scenario)
        assertTrue(outcome is TwoParticleSolveOutcome.Success)
        val sol = (outcome as TwoParticleSolveOutcome.Success).solution

        // At t = 5 s, A is at 0 m and B is at 35 m; A moves at 10 m/s vs B at 5 m/s => meets at t = 5 + 35/5 = 12 s (x = 70 m)
        assertEquals(1, sol.encounters.size)
        assertEquals(12.0, sol.encounters[0].time, tol)
        assertEquals(70.0, sol.encounters[0].position, tol)
    }
}