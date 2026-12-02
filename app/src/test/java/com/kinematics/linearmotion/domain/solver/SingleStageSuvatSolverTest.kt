package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.SuvatInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleStageSuvatSolverTest {

    private val solver = SingleStageSuvatSolver()
    private val tol = 1e-6

    // Ground-truth kinematics state: s = 60 m, u = 4 m/s, v = 16 m/s, a = 2 m/s^2, t = 6 s
    private val refS = 60.0
    private val refU = 4.0
    private val refV = 16.0
    private val refA = 2.0
    private val refT = 6.0

    @Test
    fun `solves all 10 valid 3-variable combinations identically`() {
        val combinations = listOf(
            SuvatInput(displacement = refS, initialVelocity = refU, finalVelocity = refV),
            SuvatInput(displacement = refS, initialVelocity = refU, acceleration = refA),
            SuvatInput(displacement = refS, initialVelocity = refU, time = refT),
            SuvatInput(displacement = refS, finalVelocity = refV, acceleration = refA),
            SuvatInput(displacement = refS, finalVelocity = refV, time = refT),
            SuvatInput(displacement = refS, acceleration = refA, time = refT),
            SuvatInput(initialVelocity = refU, finalVelocity = refV, acceleration = refA),
            SuvatInput(initialVelocity = refU, finalVelocity = refV, time = refT),
            SuvatInput(initialVelocity = refU, acceleration = refA, time = refT),
            SuvatInput(finalVelocity = refV, acceleration = refA, time = refT)
        )

        combinations.forEachIndexed { index, input ->
            val outcome = solver.solve(input)
            assertTrue("Combination #$index should succeed", outcome is SuvatSolveOutcome.Success)
            val resolved = (outcome as SuvatSolveOutcome.Success).solution.resolved
            assertEquals("s mismatch on #$index", refS, resolved.displacement, tol)
            assertEquals("u mismatch on #$index", refU, resolved.initialVelocity, tol)
            assertEquals("v mismatch on #$index", refV, resolved.finalVelocity, tol)
            assertEquals("a mismatch on #$index", refA, resolved.acceleration, tol)
            assertEquals("t mismatch on #$index", refT, resolved.time, tol)
        }
    }

    @Test
    fun `resolves quadratic time with two distinct positive roots`() {
        // s = 16 m, u = 10 m/s, a = -2 m/s^2 => t^2 - 10t + 16 = 0 => t1 = 2 s, t2 = 8 s
        val outcome = solver.solve(
            SuvatInput(displacement = 16.0, initialVelocity = 10.0, acceleration = -2.0)
        )
        assertTrue(outcome is SuvatSolveOutcome.Success)
        val sol = (outcome as SuvatSolveOutcome.Success).solution

        assertEquals(2.0, sol.resolved.time, tol)
        assertEquals(6.0, sol.resolved.finalVelocity, tol)
        assertNotNull("Expected alternate quadratic root", sol.alternateSolution)
        assertEquals(8.0, sol.alternateSolution!!.time, tol)
        assertEquals(-6.0, sol.alternateSolution!!.finalVelocity, tol)
    }

    @Test
    fun `prioritizes non-trivial root when returning to origin s equals 0`() {
        // s = 0 m, u = 12 m/s, a = -4 m/s^2 => roots t = 0 s and t = 6 s; primary must be t = 6 s
        val outcome = solver.solve(
            SuvatInput(displacement = 0.0, initialVelocity = 12.0, acceleration = -4.0)
        )
        assertTrue(outcome is SuvatSolveOutcome.Success)
        val sol = (outcome as SuvatSolveOutcome.Success).solution

        assertEquals(6.0, sol.resolved.time, tol)
        assertEquals(-12.0, sol.resolved.finalVelocity, tol)
        assertNotNull(sol.alternateSolution)
        assertEquals(0.0, sol.alternateSolution!!.time, tol)
    }

    @Test
    fun `detects direction reversal and separates total distance from net displacement`() {
        // u = 12 m/s, a = -4 m/s^2, t = 6 s => stops at t = 3 s (s = 18 m), returns to s = 0 m at t = 6 s
        val outcome = solver.solve(
            SuvatInput(initialVelocity = 12.0, acceleration = -4.0, time = 6.0)
        )
        assertTrue(outcome is SuvatSolveOutcome.Success)
        val sol = (outcome as SuvatSolveOutcome.Success).solution

        assertEquals(0.0, sol.resolved.displacement, tol)
        assertEquals(36.0, sol.totalDistance, tol)
        assertEquals(6.0, sol.averageSpeed, tol)
        assertEquals(0.0, sol.averageVelocity, tol)
        assertNotNull(sol.directionReversal)
        assertEquals(3.0, sol.directionReversal!!.reversalTime, tol)
        assertEquals(18.0, sol.directionReversal!!.displacementAtReversal, tol)
    }

    @Test
    fun `validates overdetermined 4-variable consistency`() {
        val consistent = SuvatInput(
            displacement = refS,
            initialVelocity = refU,
            finalVelocity = refV,
            acceleration = refA
        )
        val consistentOutcome = solver.solve(consistent, allowOverdetermined = true)
        assertTrue(consistentOutcome is SuvatSolveOutcome.Success)

        val conflicting = SuvatInput(
            displacement = 999.0,
            initialVelocity = refU,
            finalVelocity = refV,
            acceleration = refA
        )
        val conflictOutcome = solver.solve(conflicting, allowOverdetermined = true)
        assertTrue(conflictOutcome is SuvatSolveOutcome.Failure)
    }

    @Test
    fun `rejects underdetermined, negative time, and physically impossible inputs`() {
        // Fewer than 3 known variables
        val underdetermined = solver.solve(SuvatInput(initialVelocity = 5.0, time = 2.0))
        assertTrue(underdetermined is SuvatSolveOutcome.Failure)

        // Negative time
        val negativeTime = solver.solve(SuvatInput(initialVelocity = 5.0, acceleration = 2.0, time = -3.0))
        assertTrue(negativeTime is SuvatSolveOutcome.Failure)

        // Unreachable displacement: u = 5 m/s, a = -2 m/s^2 reaches max s = 6.25 m, never 50 m
        val unreachable = solver.solve(SuvatInput(displacement = 50.0, initialVelocity = 5.0, acceleration = -2.0))
        assertTrue(unreachable is SuvatSolveOutcome.Failure)

        // Indeterminate u = -v with s = 0
        val indeterminate = solver.solve(SuvatInput(displacement = 0.0, initialVelocity = 10.0, finalVelocity = -10.0))
        assertTrue(indeterminate is SuvatSolveOutcome.Failure)
    }

    @Test
    fun `monotonic motion has null direction reversal and equal distance and displacement magnitude`() {
        val outcome = solver.solve(
            SuvatInput(initialVelocity = 0.0, finalVelocity = 24.0, acceleration = 3.0)
        )
        assertTrue(outcome is SuvatSolveOutcome.Success)
        val sol = (outcome as SuvatSolveOutcome.Success).solution

        assertNull(sol.directionReversal)
        assertEquals(96.0, sol.resolved.displacement, tol)
        assertEquals(96.0, sol.totalDistance, tol)
    }
}