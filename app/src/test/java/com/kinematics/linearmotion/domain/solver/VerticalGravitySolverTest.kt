package com.kinematics.linearmotion.domain.solver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class VerticalGravitySolverTest {

    private val solver = VerticalGravitySolver()
    private val tol = 1e-6

    @Test
    fun `computes apex height, apex time, and ground impact for upward launch from cliff`() {
        // y0 = 15 m, u = 12 m/s, t = 3 s, g = 10 m/s^2 (upward positive)
        val outcome = solver.solve(
            VerticalMotionInput(
                initialHeight = 15.0,
                initialVelocity = 12.0,
                time = 3.0,
                gravity = 10.0,
                upwardPositive = true
            )
        )
        assertTrue(outcome is VerticalSolveOutcome.Success)
        val sol = (outcome as VerticalSolveOutcome.Success).solution

        // Apex: t_apex = 12 / 10 = 1.2 s, y_max = 15 + 144 / 20 = 22.2 m
        assertEquals(1.2, sol.timeToApex!!, tol)
        assertEquals(22.2, sol.maxHeight, tol)

        // At t = 3 s: y = 15 + 36 - 45 = 6 m, v = 12 - 30 = -18 m/s
        assertEquals(6.0, sol.finalHeight, tol)
        assertEquals(-18.0, sol.suvatSolution.resolved.finalVelocity, tol)

        // Ground impact (y = 0): -15 = 12t - 5t^2 => 5t^2 - 12t - 15 = 0 => t = (12 + sqrt(444)) / 10
        val expectedFlight = (12.0 + sqrt(444.0)) / 10.0
        assertEquals(expectedFlight, sol.totalFlightTimeToGround!!, tol)
        assertEquals(12.0 - 10.0 * expectedFlight, sol.impactVelocity!!, tol)
    }

    @Test
    fun `solves free fall dropped from rest to target ground height`() {
        // Dropped from 45 m with g = 10 m/s^2 => hits y = 0 at t = 3 s with v = -30 m/s
        val outcome = solver.solve(
            VerticalMotionInput(
                initialHeight = 45.0,
                targetHeight = 0.0,
                initialVelocity = 0.0,
                gravity = 10.0,
                upwardPositive = true
            )
        )
        assertTrue(outcome is VerticalSolveOutcome.Success)
        val sol = (outcome as VerticalSolveOutcome.Success).solution

        assertNull("Dropped object should not have a future apex", sol.timeToApex)
        assertEquals(45.0, sol.maxHeight, tol)
        assertEquals(3.0, sol.suvatSolution.resolved.time, tol)
        assertEquals(-30.0, sol.suvatSolution.resolved.finalVelocity, tol)
    }

    @Test
    fun `supports downward-positive sign convention`() {
        // Downward positive: y0 = 20 m, u = +5 m/s (downward), g = 10 m/s^2 => a = +10 m/s^2, t = 2 s
        val outcome = solver.solve(
            VerticalMotionInput(
                initialHeight = 20.0,
                initialVelocity = 5.0,
                time = 2.0,
                gravity = 10.0,
                upwardPositive = false
            )
        )
        assertTrue(outcome is VerticalSolveOutcome.Success)
        val sol = (outcome as VerticalSolveOutcome.Success).solution

        assertNull(sol.timeToApex)
        assertEquals(25.0, sol.suvatSolution.resolved.finalVelocity, tol)
        assertEquals(30.0, sol.suvatSolution.resolved.displacement, tol)
        assertEquals(50.0, sol.finalHeight, tol)
    }

    @Test
    fun `lunar gravity produces proportionally higher apex than Earth`() {
        val earth = (solver.solve(
            VerticalMotionInput(initialHeight = 0.0, initialVelocity = 10.0, time = 1.0, gravity = 9.81)
        ) as VerticalSolveOutcome.Success).solution

        val moon = (solver.solve(
            VerticalMotionInput(initialHeight = 0.0, initialVelocity = 10.0, time = 1.0, gravity = 1.62)
        ) as VerticalSolveOutcome.Success).solution

        assertNotNull(earth.timeToApex)
        assertNotNull(moon.timeToApex)
        assertTrue(moon.maxHeight > earth.maxHeight * 5.0)
    }

    @Test
    fun `rejects zero or negative gravity magnitude`() {
        val zeroG = solver.solve(VerticalMotionInput(initialVelocity = 10.0, time = 2.0, gravity = 0.0))
        assertTrue(zeroG is VerticalSolveOutcome.Failure)

        val negativeG = solver.solve(VerticalMotionInput(initialVelocity = 10.0, time = 2.0, gravity = -9.8))
        assertTrue(negativeG is VerticalSolveOutcome.Failure)
    }
}