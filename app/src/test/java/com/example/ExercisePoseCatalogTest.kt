package com.example

import com.example.data.ExerciseLibrary
import com.example.data.model.ExerciseCategory
import com.example.ui.components.AthletePose
import com.example.ui.components.ExercisePoseCatalog
import com.example.ui.components.Vec2
import com.example.ui.components.proRepCycle
import com.example.ui.components.sequentialAlternatingCycle
import com.example.ui.components.solveTwoBoneIK
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExercisePoseCatalogTest {

    private fun assertVecValid(label: String, v: Vec2) {
        assertTrue("$label x should be finite but was ${v.x}", v.x.isFinite())
        assertTrue("$label y should be finite but was ${v.y}", v.y.isFinite())
        assertTrue("$label x=${v.x} out of canvas bounds", v.x in -0.25f..1.25f)
        assertTrue("$label y=${v.y} out of canvas bounds", v.y in -0.25f..1.25f)
    }

    private fun assertPoseValid(id: String, phase: Float, pose: AthletePose) {
        assertVecValid("$id@$phase head", pose.head)
        assertTrue("$id@$phase headUp finite", pose.headUp.x.isFinite() && pose.headUp.y.isFinite())
        assertTrue("$id@$phase headUp unit length", pose.headUp.length() in 0.9f..1.1f)
        assertVecValid("$id@$phase neck", pose.neck)
        assertVecValid("$id@$phase shoulderCenter", pose.shoulderCenter)
        assertVecValid("$id@$phase hipCenter", pose.hipCenter)
        assertVecValid("$id@$phase backShoulder", pose.backShoulder)
        assertVecValid("$id@$phase backElbow", pose.backElbow)
        assertVecValid("$id@$phase backWrist", pose.backWrist)
        assertVecValid("$id@$phase frontShoulder", pose.frontShoulder)
        assertVecValid("$id@$phase frontElbow", pose.frontElbow)
        assertVecValid("$id@$phase frontWrist", pose.frontWrist)
        assertVecValid("$id@$phase backHip", pose.backHip)
        assertVecValid("$id@$phase backKnee", pose.backKnee)
        assertVecValid("$id@$phase backAnkle", pose.backAnkle)
        assertVecValid("$id@$phase backToe", pose.backToe)
        assertVecValid("$id@$phase frontHip", pose.frontHip)
        assertVecValid("$id@$phase frontKnee", pose.frontKnee)
        assertVecValid("$id@$phase frontAnkle", pose.frontAnkle)
        assertVecValid("$id@$phase frontToe", pose.frontToe)
        assertTrue("$id@$phase phaseCue should not be blank", pose.phaseCue.isNotBlank())
    }

    @Test
    fun allLibraryExercises_produceFiniteBoundedPosesAcrossAllPhases() {
        val phases = listOf(0f, 0.2f, 0.45f, 0.65f, 0.88f, 0.99f)
        assertTrue(ExerciseLibrary.allExercises.isNotEmpty())
        for (exercise in ExerciseLibrary.allExercises) {
            for (phase in phases) {
                val pose = ExercisePoseCatalog.poseFor(exercise.id, exercise.category, phase)
                assertPoseValid(exercise.id, phase, pose)
            }
        }
    }

    @Test
    fun allWarmupAndCooldownMovements_produceFiniteBoundedPoses() {
        val phases = listOf(0f, 0.25f, 0.5f, 0.75f)
        val preps = ExerciseLibrary.warmupMovements + ExerciseLibrary.cooldownMovements
        assertEquals(4, preps.size)
        for (prep in preps) {
            for (phase in phases) {
                val pose = ExercisePoseCatalog.poseFor(prep.id, ExerciseCategory.CORE, phase)
                assertPoseValid(prep.id, phase, pose)
            }
        }
    }

    @Test
    fun proRepCycle_transitionsThroughEccentricPauseConcentricAndReset() {
        val eccentric = proRepCycle(0.20f)
        val pause = proRepCycle(0.48f)
        val concentric = proRepCycle(0.70f)
        val reset = proRepCycle(0.95f)

        assertTrue(eccentric.amount in 0f..1f)
        assertEquals(1f, pause.amount, 1e-4f)
        assertTrue(concentric.amount in 0f..1f)
        assertEquals(0f, reset.amount, 1e-4f)

        assertEquals("LOWER • CONTROL", eccentric.phaseLabel)
        assertEquals("PAUSE • BRACE", pause.phaseLabel)
        assertEquals("DRIVE • EXHALE", concentric.phaseLabel)
        assertEquals("RESET • INHALE", reset.phaseLabel)
    }

    @Test
    fun sequentialAlternatingCycle_holdsRestingSideAtZeroDuringActiveSide() {
        val (a1, b1, isFirst1) = sequentialAlternatingCycle(0.22f)
        assertTrue(isFirst1)
        assertEquals(1f, a1, 1e-4f)
        assertEquals(0f, b1, 1e-4f)

        val (a2, b2, isFirst2) = sequentialAlternatingCycle(0.72f)
        assertFalse(isFirst2)
        assertEquals(0f, a2, 1e-4f)
        assertEquals(1f, b2, 1e-4f)
    }

    @Test
    fun twoBoneIK_maintainsSegmentLengthsForReachableTargets() {
        val root = Vec2(0.4f, 0.4f)
        val target = Vec2(0.55f, 0.55f)
        val len1 = 0.14f
        val len2 = 0.13f

        val joint = solveTwoBoneIK(root, target, len1, len2, bendSign = 1f)
        val actualLen1 = (joint - root).length()
        val actualLen2 = (target - joint).length()

        assertTrue(abs(actualLen1 - len1) < 0.005f)
        assertTrue(abs(actualLen2 - len2) < 0.005f)
    }
}
