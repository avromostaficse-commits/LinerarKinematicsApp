package com.kinematics.linearmotion.domain

import com.kinematics.linearmotion.domain.graph.AreaUnderCurveCalculator
import com.kinematics.linearmotion.domain.graph.TangentAndGradientCalculator
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.MotionStage
import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.VelocityUnit
import com.kinematics.linearmotion.domain.solver.MultiStageMotionSolver
import com.kinematics.linearmotion.domain.solver.MultiStageSolveOutcome
import com.kinematics.linearmotion.domain.solver.ReverseGraphProblemSolver
import com.kinematics.linearmotion.domain.solver.ReverseGraphSolveOutcome
import com.kinematics.linearmotion.domain.solver.SingleStageSuvatSolver
import com.kinematics.linearmotion.domain.solver.SuvatSolveOutcome
import com.kinematics.linearmotion.domain.solver.TwoParticleEncounterSolver
import com.kinematics.linearmotion.domain.solver.TwoParticleSolveOutcome
import com.kinematics.linearmotion.domain.solver.VerticalGravitySolver
import com.kinematics.linearmotion.domain.solver.VerticalMotionInput
import com.kinematics.linearmotion.domain.solver.VerticalSolveOutcome
import com.kinematics.linearmotion.domain.usecase.GenerateAllKinematicGraphsUseCase
import com.kinematics.linearmotion.domain.usecase.GeneratePracticeProblemUseCase
import com.kinematics.linearmotion.domain.usecase.PracticeProblemCategory
import com.kinematics.linearmotion.domain.usecase.SingleStageUseCaseResult
import com.kinematics.linearmotion.domain.usecase.SolveSingleStageUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KinematicsDomainVerificationTest {

    private val singleSolver = SingleStageSuvatSolver()
    private val verticalSolver = VerticalGravitySolver()
    private val multiStageSolver = MultiStageMotionSolver()
    private val twoParticleSolver = TwoParticleEncounterSolver()
    private val reverseGraphSolver = ReverseGraphProblemSolver()
    private val graphBundleUseCase = GenerateAllKinematicGraphsUseCase()
    private val areaCalculator = AreaUnderCurveCalculator()
    private val tangentCalculator = TangentAndGradientCalculator()

    @Test
    fun `all 10 three-known SUVAT combinations resolve consistently`() {
        val cases = listOf(
            SuvatInput(displacement = 40.0, initialVelocity = 4.0, finalVelocity = 16.0),
            SuvatInput(displacement = 40.0, initialVelocity = 4.0, acceleration = 3.0),
            SuvatInput(displacement = 40.0, initialVelocity = 4.0, time = 4.0),
            SuvatInput(displacement = 40.0, finalVelocity = 16.0, acceleration = 3.0),
            SuvatInput(displacement = 40.0, finalVelocity = 16.0, time = 4.0),
            SuvatInput(displacement = 40.0, acceleration = 3.0, time = 4.0),
            SuvatInput(initialVelocity = 4.0, finalVelocity = 16.0, acceleration = 3.0),
            SuvatInput(initialVelocity = 4.0, finalVelocity = 16.0, time = 4.0),
            SuvatInput(initialVelocity = 4.0, acceleration = 3.0, time = 4.0),
            SuvatInput(finalVelocity = 16.0, acceleration = 3.0, time = 4.0)
        )

        for (input in cases) {
            val outcome = singleSolver.solve(input)
            assertTrue("Expected success for $input", outcome is SuvatSolveOutcome.Success)
            val resolved = (outcome as SuvatSolveOutcome.Success).solution.resolved
            assertEquals(40.0, resolved.displacement, 1e-6)
            assertEquals(4.0, resolved.initialVelocity, 1e-6)
            assertEquals(16.0, resolved.finalVelocity, 1e-6)
            assertEquals(3.0, resolved.acceleration, 1e-6)
            assertEquals(4.0, resolved.time, 1e-6)
        }
    }

    @Test
    fun `direction reversal separates net displacement from total distance`() {
        val outcome = singleSolver.solve(
            SuvatInput(initialVelocity = 10.0, acceleration = -5.0, time = 4.0)
        )
        val solution = (outcome as SuvatSolveOutcome.Success).solution

        assertEquals(0.0, solution.resolved.displacement, 1e-6)
        assertEquals(20.0, solution.totalDistance, 1e-6)
        assertEquals(5.0, solution.averageSpeed, 1e-6)
        assertEquals(0.0, solution.averageVelocity, 1e-6)

        val reversal = solution.directionReversal
        assertNotNull(reversal)
        assertEquals(2.0, reversal!!.reversalTime, 1e-6)
        assertEquals(10.0, reversal.displacementAtReversal, 1e-6)
    }

    @Test
    fun `vertical gravity solver computes apex and ground impact accurately`() {
        val outcome = verticalSolver.solve(
            VerticalMotionInput(
                initialHeight = 15.0,
                initialVelocity = 10.0,
                time = 3.0,
                gravity = 10.0,
                upwardPositive = true
            )
        )
        val sol = (outcome as VerticalSolveOutcome.Success).solution
        assertEquals(20.0, sol.maxHeight, 1e-6)
        assertEquals(1.0, sol.timeToApex!!, 1e-6)
        assertEquals(0.0, sol.finalHeight, 1e-6)
        assertEquals(3.0, sol.totalFlightTimeToGround!!, 1e-6)
        assertEquals(-20.0, sol.impactVelocity!!, 1e-6)
    }

    @Test
    fun `multi-stage journey chains velocity and displacement across stages`() {
        val journey = MultiStageJourney(
            stages = listOf(
                MotionStage(1, "Accelerate", StageMotionType.CONSTANT_ACCELERATION, SuvatInput(initialVelocity = 0.0, finalVelocity = 20.0, time = 4.0)),
                MotionStage(2, "Cruise", StageMotionType.CONSTANT_VELOCITY, SuvatInput(time = 5.0)),
                MotionStage(3, "Brake", StageMotionType.CONSTANT_ACCELERATION, SuvatInput(finalVelocity = 0.0, time = 2.0))
            )
        )

        val outcome = multiStageSolver.solve(journey)
        val sol = (outcome as MultiStageSolveOutcome.Success).solution
        assertEquals(11.0, sol.totalTime, 1e-6)
        assertEquals(160.0, sol.netDisplacement, 1e-6)
        assertEquals(160.0, sol.totalDistance, 1e-6)
        assertEquals(20.0, sol.maxVelocity, 1e-6)
    }

    @Test
    fun `two-particle solver finds overtaking encounter and closest approach`() {
        val chase = TwoParticleScenario(
            particleA = ParticleInitialConfig("Car A", initialPosition = 0.0, initialVelocity = 15.0, acceleration = 0.0),
            particleB = ParticleInitialConfig("Car B", initialPosition = 50.0, initialVelocity = 5.0, acceleration = 0.0)
        )
        val chaseSol = (twoParticleSolver.solve(chase) as TwoParticleSolveOutcome.Success).solution
        assertEquals(1, chaseSol.encounters.size)
        assertEquals(5.0, chaseSol.encounters[0].time, 1e-6)
        assertEquals(75.0, chaseSol.encounters[0].position, 1e-6)

        val miss = TwoParticleScenario(
            particleA = ParticleInitialConfig("Train A", initialPosition = 0.0, initialVelocity = 10.0, acceleration = 0.0),
            particleB = ParticleInitialConfig("Train B", initialPosition = 25.0, initialVelocity = 10.0, acceleration = 0.0)
        )
        val missSol = (twoParticleSolver.solve(miss) as TwoParticleSolveOutcome.Success).solution
        assertTrue(missSol.encounters.isEmpty())
        assertEquals(25.0, missSol.closestApproachDistance, 1e-6)
    }

    @Test
    fun `graph generators match analytical area and tangent calculus`() {
        val suvatSol = (singleSolver.solve(SuvatInput(initialVelocity = 10.0, acceleration = -5.0, time = 4.0)) as SuvatSolveOutcome.Success).solution
        val bundle = graphBundleUseCase(suvatSol, samplesPerStage = 80)

        val vtArea = areaCalculator.computeArea(bundle.velocityTime)
        assertEquals(0.0, vtArea.signedArea, 1e-4)
        assertEquals(20.0, vtArea.unsignedArea, 1e-4)

        val vtSlope = tangentCalculator.evaluateTangent(bundle.velocityTime, queryTime = 1.5)
        assertEquals(-5.0, vtSlope.slope, 1e-4)

        val revOutcome = reverseGraphSolver.solveDisplacementFromVelocityGraphArea(
            positiveAreaAboveAxis = 10.0,
            negativeAreaMagnitudeBelowAxis = 10.0
        )
        val geomSol = (revOutcome as ReverseGraphSolveOutcome.Success).result
        assertEquals(0.0, geomSol.derivedValue, 1e-6)
        assertEquals(20.0, geomSol.totalDistanceIfApplicable!!, 1e-6)
    }

    @Test
    fun `unit conversions and practice generator work end-to-end`() {
        val useCase = SolveSingleStageUseCase()
        val units = UnitSystem(
            displacementUnit = DisplacementUnit.KILOMETERS,
            velocityUnit = VelocityUnit.KILOMETERS_PER_HOUR
        )
        val res = useCase(
            rawInput = SuvatInput(initialVelocity = 0.0, finalVelocity = 108.0, time = 10.0),
            unitSystem = units
        )
        val success = (res as SingleStageUseCaseResult.Success).result
        assertEquals(150.0, success.siSolution.resolved.displacement, 1e-6)
        assertEquals(0.15, success.displayValues.displacement, 1e-6)
        assertEquals(3.0, success.displayValues.acceleration, 1e-6)

        val practiceGen = GeneratePracticeProblemUseCase()
        for (cat in PracticeProblemCategory.entries) {
            val problem = practiceGen(cat, Random(42))
            assertTrue(problem.isAnswerCorrect(problem.expectedAnswer))
            assertNull(singleSolver.solve(SuvatInput(displacement = 50.0, initialVelocity = 0.0, acceleration = -2.0)) as? SuvatSolveOutcome.Success)
        }
    }
}