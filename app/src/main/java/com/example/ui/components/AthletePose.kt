package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)

    fun length(): Float = hypot(x, y)

    fun normalized(): Vec2 {
        val len = length().coerceAtLeast(1e-5f)
        return Vec2(x / len, y / len)
    }

    fun perpLeft(): Vec2 = Vec2(-y, x)

    fun toOffset(ox: Float, oy: Float, scale: Float): Offset =
        Offset(ox + x * scale, oy + y * scale)
}

fun lerpVec2(a: Vec2, b: Vec2, t: Float): Vec2 {
    val c = t.coerceIn(0f, 1f)
    return Vec2(a.x + (b.x - a.x) * c, a.y + (b.y - a.y) * c)
}

fun lerpFloat(a: Float, b: Float, t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return a + (b - a) * c
}

fun smoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

data class CycleState(
    val amount: Float,
    val phaseLabel: String
)

/**
 * Asymmetric professional tempo rep cycle:
 * - Eccentric: slow controlled lowering / stretch
 * - Pause: brief isometric brace / tension hold
 * - Concentric: crisp athletic drive
 * - Reset: brief breath & alignment reset
 */
fun proRepCycle(
    t: Float,
    eccentricFrac: Float = 0.42f,
    pauseFrac: Float = 0.14f,
    concentricFrac: Float = 0.30f,
    eccentricLabel: String = "LOWER • CONTROL",
    pauseLabel: String = "PAUSE • BRACE",
    concentricLabel: String = "DRIVE • EXHALE",
    topLabel: String = "RESET • INHALE"
): CycleState {
    val x = (t % 1f + 1f) % 1f
    val p1 = eccentricFrac
    val p2 = p1 + pauseFrac
    val p3 = p2 + concentricFrac
    return when {
        x < p1 -> CycleState(smoothStep(x / p1), eccentricLabel)
        x < p2 -> CycleState(1f, pauseLabel)
        x < p3 -> CycleState(1f - smoothStep((x - p2) / concentricFrac), concentricLabel)
        else -> CycleState(0f, topLabel)
    }
}

/**
 * Smooth continuous 180-degree out-of-phase alternating rhythm (for marching, punches, carries).
 */
fun alternatingCycle(t: Float): Pair<Float, Float> {
    val x = ((t % 1f + 1f) % 1f) * 2f * PI.toFloat()
    val a = (0.5f - 0.5f * cos(x)).coerceIn(0f, 1f)
    val b = (0.5f + 0.5f * cos(x)).coerceIn(0f, 1f)
    return a to b
}

/**
 * True contralateral hold-and-return cycle:
 * First half [0.0..0.5): Side A extends, pauses, returns while Side B stays planted at 0.
 * Second half [0.5..1.0): Side B extends, pauses, returns while Side A stays planted at 0.
 */
fun sequentialAlternatingCycle(t: Float): Triple<Float, Float, Boolean> {
    val x = (t % 1f + 1f) % 1f
    val isFirstSide = x < 0.5f
    val local = if (isFirstSide) x * 2f else (x - 0.5f) * 2f
    val ext = when {
        local < 0.34f -> smoothStep(local / 0.34f)
        local < 0.60f -> 1f
        local < 0.92f -> 1f - smoothStep((local - 0.60f) / 0.32f)
        else -> 0f
    }
    return if (isFirstSide) Triple(ext, 0f, true) else Triple(0f, ext, false)
}

/**
 * Exact 2-bone inverse kinematics solver in screen coordinates (+x right, +y down).
 * bendSign = +1f rotates clockwise; bendSign = -1f rotates counter-clockwise.
 */
fun solveTwoBoneIK(
    root: Vec2,
    target: Vec2,
    len1: Float,
    len2: Float,
    bendSign: Float
): Vec2 {
    val delta = target - root
    val minDist = kotlin.math.abs(len1 - len2) + 0.004f
    val maxDist = (len1 + len2) - 0.004f
    val rawDist = delta.length().coerceIn(minDist, maxDist)
    val dir = delta.normalized()
    val cosAngle = ((len1 * len1 + rawDist * rawDist - len2 * len2) / (2f * len1 * rawDist))
        .coerceIn(-1f, 1f)
    val sinAngle = sqrt((1f - cosAngle * cosAngle).coerceAtLeast(0f)) * bendSign
    val jointOffset = Vec2(
        dir.x * cosAngle - dir.y * sinAngle,
        dir.x * sinAngle + dir.y * cosAngle
    ) * len1
    return root + jointOffset
}

fun ikJoint(
    root: Vec2,
    end: Vec2,
    l1: Float,
    l2: Float,
    bendDir: Float
): Vec2 = solveTwoBoneIK(root, end, l1, l2, bendDir)

enum class MuscleTarget {
    CHEST_TRICEPS,
    SHOULDERS,
    BACK_LATS,
    REAR_DELTS,
    GLUTES_HAMS,
    QUADS_GLUTES,
    ABS_CORE,
    CARDIO_FULL
}

sealed interface ExerciseProp {
    data object FloorMat : ExerciseProp
    data class PlyoBox(val leftX: Float = 0.64f, val rightX: Float = 0.86f, val topY: Float = 0.56f) : ExerciseProp
    data class InclineBench(val basePos: Vec2 = Vec2(0.32f, 0.70f), val topPos: Vec2 = Vec2(0.62f, 0.51f)) : ExerciseProp
    data class FlatBench(val centerX: Float = 0.50f, val topY: Float = 0.65f, val width: Float = 0.24f) : ExerciseProp
    data class Dumbbell(
        val handPos: Vec2,
        val secondHandPos: Vec2? = null,
        val vertical: Boolean = false
    ) : ExerciseProp
    data class LatPulldownStation(
        val barCenter: Vec2,
        val leftGrip: Vec2,
        val rightGrip: Vec2,
        val seatX: Float = 0.50f
    ) : ExerciseProp
    data class ChestPressMachine(
        val seatX: Float = 0.37f,
        val handlePos: Vec2
    ) : ExerciseProp
    data class CableStation(
        val pulleyOrigin: Vec2,
        val handlePos: Vec2,
        val splitHandlePos: Vec2? = null
    ) : ExerciseProp
    data class LegPressSled(
        val seatX: Float = 0.24f,
        val footPlateCenter: Vec2
    ) : ExerciseProp
    data class RowRackBar(val barPos: Vec2) : ExerciseProp
    data class ErgRower(
        val seatX: Float,
        val handlePos: Vec2
    ) : ExerciseProp
    data class PunchBurst(val origin: Vec2) : ExerciseProp
}

data class AthletePose(
    val head: Vec2,
    val neck: Vec2,
    val facing: Float, // -1f = left, +1f = right, 0f = front view
    val headUp: Vec2 = Vec2(0f, -1f), // Unit direction of crown of head (fixes prone/supine head/hair/band!)
    val eyeDirection: Vec2? = null, // Optional custom gaze direction override
    val shoulderCenter: Vec2,
    val hipCenter: Vec2,
    val backShoulder: Vec2,
    val backElbow: Vec2,
    val backWrist: Vec2,
    val frontShoulder: Vec2,
    val frontElbow: Vec2,
    val frontWrist: Vec2,
    val backHip: Vec2,
    val backKnee: Vec2,
    val backAnkle: Vec2,
    val backToe: Vec2,
    val frontHip: Vec2,
    val frontKnee: Vec2,
    val frontAnkle: Vec2,
    val frontToe: Vec2,
    val muscleTarget: MuscleTarget,
    val phaseCue: String,
    val props: List<ExerciseProp> = emptyList(),
    val spineGuide: Pair<Vec2, Vec2>? = null,
    val motionPath: List<Vec2> = emptyList(),
    val breathPulse: Float = 0f,
    val frontViewTorsoWidth: Float = 0.088f
)
