package com.example.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// -------------------------------------------------------------------------
// LEGS EXERCISES
// -------------------------------------------------------------------------

internal fun gluteBridge(t: Float): AthletePose {
    val x = (t % 1f + 1f) % 1f
    val head = Vec2(0.19f, 0.80f)
    val shoulder = Vec2(0.30f, 0.805f)
    val foot = Vec2(0.75f, 0.84f)
    val armHand = Vec2(0.49f, 0.84f)

    // Sequence: Drive up -> March Front Knee -> March Back Knee -> Lower
    val (drive, marchFront, marchBack, cue) = when {
        x < 0.24f -> {
            val d = smoothStep(x / 0.24f)
            QuadState(d, 0f, 0f, "DRIVE THROUGH HEELS")
        }
        x < 0.50f -> {
            val local = (x - 0.24f) / 0.26f
            val m = sin(local * PI.toFloat()).coerceIn(0f, 1f)
            QuadState(1f, m, 0f, "MARCH KNEE • HIPS LEVEL")
        }
        x < 0.76f -> {
            val local = (x - 0.50f) / 0.26f
            val m = sin(local * PI.toFloat()).coerceIn(0f, 1f)
            QuadState(1f, 0f, m, "SWITCH LEG • SQUEEZE")
        }
        else -> {
            val d = 1f - smoothStep((x - 0.76f) / 0.24f)
            QuadState(d, 0f, 0f, "LOWER HIPS SLOWLY")
        }
    }

    val hip = lerpVec2(Vec2(0.50f, 0.82f), Vec2(0.52f, 0.65f), drive)
    val baseKnee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)

    val frontKnee = lerpVec2(baseKnee, Vec2(0.57f, 0.50f), marchFront)
    val frontAnkle = lerpVec2(foot, Vec2(0.72f, 0.56f), marchFront)

    val backBaseKnee = baseKnee + Vec2(-0.02f, -0.01f)
    val backBaseFoot = foot + Vec2(-0.02f, -0.005f)
    val backKnee = lerpVec2(backBaseKnee, Vec2(0.55f, 0.49f), marchBack)
    val backAnkle = lerpVec2(backBaseFoot, Vec2(0.70f, 0.55f), marchBack)

    return AthletePose(
        head = head,
        neck = Vec2(0.245f, 0.80f),
        facing = 1f,
        headUp = Vec2(-1f, -0.15f).normalized(),
        eyeDirection = Vec2(0.05f, -1f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.01f, -0.012f),
        backElbow = Vec2(0.38f, 0.82f),
        backWrist = armHand + Vec2(-0.01f, -0.005f),
        frontShoulder = shoulder,
        frontElbow = Vec2(0.39f, 0.83f),
        frontWrist = armHand,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backAnkle,
        backToe = backAnkle + Vec2(0.036f, if (marchBack > 0.2f) -0.025f else 0.006f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontAnkle,
        frontToe = frontAnkle + Vec2(0.044f, if (marchFront > 0.2f) -0.025f else 0.008f),
        muscleTarget = MuscleTarget.GLUTES_HAMS,
        phaseCue = cue,
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = shoulder to baseKnee,
        motionPath = listOf(Vec2(0.50f, 0.82f), Vec2(0.52f, 0.65f))
    )
}

private data class QuadState(
    val drive: Float,
    val marchFront: Float,
    val marchBack: Float,
    val cue: String
)

internal fun splitSquat(t: Float): AthletePose {
    val c = proRepCycle(
        t,
        eccentricLabel = "DROP BACK KNEE",
        pauseLabel = "90° / 90° HOLD",
        concentricLabel = "DRIVE FRONT FOOT",
        topLabel = "TALL TORSO"
    )
    val p = c.amount
    // Exact stance distances <= THIGH+SHIN (0.340) so knees never stretch
    val frontFoot = Vec2(0.60f, 0.84f)
    val backFoot = Vec2(0.33f, 0.83f)
    val hipTop = Vec2(0.47f, 0.53f)
    val hipBot = Vec2(0.46f, 0.675f)
    val hip = lerpVec2(hipTop, hipBot, p)
    val shoulder = lerpVec2(Vec2(0.485f, 0.29f), Vec2(0.48f, 0.435f), p)
    val head = shoulder + Vec2(0.01f, -0.095f)
    val frontKnee = ikJoint(hip, frontFoot, THIGH, SHIN, bendDir = -1f)
    val backKnee = ikJoint(hip, backFoot, THIGH, SHIN, bendDir = -1f)
    val hand = hip + Vec2(0.02f, 0.01f)
    val elbow = ikJoint(shoulder, hand, UPPER_ARM, FOREARM, bendDir = +1f)

    return AthletePose(
        head = head,
        neck = shoulder + Vec2(0.005f, -0.045f),
        facing = 1f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.02f, 0f),
        backElbow = elbow + Vec2(-0.02f, -0.005f),
        backWrist = hand + Vec2(-0.015f, 0f),
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = hand,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backFoot,
        backToe = backFoot + Vec2(0.036f, 0.018f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontFoot,
        frontToe = frontFoot + Vec2(0.048f, 0.008f),
        muscleTarget = MuscleTarget.QUADS_GLUTES,
        phaseCue = c.phaseLabel,
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = hip to shoulder,
        motionPath = listOf(hipTop, hipBot)
    )
}

internal fun dumbbellRdl(t: Float): AthletePose {
    val c = proRepCycle(
        t,
        eccentricLabel = "HINGE HIPS BACK",
        pauseLabel = "MID-SHIN LOAD",
        concentricLabel = "DRIVE HIPS FORWARD",
        topLabel = "NEUTRAL SPINE"
    )
    val p = c.amount
    val foot = Vec2(0.50f, 0.84f)
    val hipTop = Vec2(0.49f, 0.515f)
    val hipBot = Vec2(0.36f, 0.545f)
    val hip = lerpVec2(hipTop, hipBot, p)
    val shoulder = lerpVec2(Vec2(0.495f, 0.27f), Vec2(0.625f, 0.455f), p)
    val dir = (shoulder - hip).normalized()
    val headUp = upPerpFromRightDir(dir)
    val head = shoulder + dir * 0.088f
    val knee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)
    val wristTop = Vec2(0.525f, 0.51f)
    val wristBot = Vec2(0.585f, 0.685f)
    val wrist = lerpVec2(wristTop, wristBot, p)
    val elbow = ikJoint(shoulder, wrist, UPPER_ARM, FOREARM, bendDir = +1f)
    val backShift = Vec2(-0.022f, -0.010f)

    return AthletePose(
        head = head,
        neck = shoulder + dir * 0.03f,
        facing = 1f,
        headUp = headUp,
        eyeDirection = Vec2(dir.x * 0.6f - headUp.x * 0.7f, dir.y * 0.6f - headUp.y * 0.7f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + backShift,
        backElbow = elbow + backShift,
        backWrist = wrist + Vec2(-0.018f, -0.005f),
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = wrist,
        backHip = hip,
        backKnee = knee + Vec2(-0.022f, -0.006f),
        backAnkle = foot + Vec2(-0.022f, -0.004f),
        backToe = foot + Vec2(0.024f, 0.006f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = foot,
        frontToe = foot + Vec2(0.048f, 0.008f),
        muscleTarget = MuscleTarget.GLUTES_HAMS,
        phaseCue = c.phaseLabel,
        props = listOf(
            ExerciseProp.Dumbbell(handPos = wrist, secondHandPos = wrist + Vec2(-0.018f, -0.005f))
        ),
        spineGuide = hip to shoulder,
        motionPath = listOf(wristTop, wristBot)
    )
}

internal fun gobletSquat(t: Float): AthletePose {
    val c = proRepCycle(
        t,
        eccentricLabel = "SIT HIPS DEEP",
        pauseLabel = "BELOW PARALLEL",
        concentricLabel = "DRIVE THROUGH FEET",
        topLabel = "UPRIGHT CHEST"
    )
    val p = c.amount
    val foot = Vec2(0.52f, 0.84f)
    val backFoot = Vec2(0.46f, 0.83f)
    val hipTop = Vec2(0.49f, 0.515f)
    val hipBot = Vec2(0.37f, 0.665f)
    val hip = lerpVec2(hipTop, hipBot, p)
    val shoulder = lerpVec2(Vec2(0.50f, 0.27f), Vec2(0.485f, 0.44f), p)
    val dir = (shoulder - hip).normalized()
    val headUp = upPerpFromRightDir(dir)
    val head = shoulder + dir * 0.088f
    val knee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)
    val backKnee = ikJoint(hip + Vec2(-0.02f, -0.01f), backFoot, THIGH, SHIN, bendDir = -1f)
    val dbHand = shoulder + Vec2(0.088f, 0.055f)
    val elbow = ikJoint(shoulder, dbHand, UPPER_ARM, FOREARM, bendDir = +1f)

    return AthletePose(
        head = head,
        neck = shoulder + dir * 0.03f,
        facing = 1f,
        headUp = headUp,
        eyeDirection = Vec2(1f, 0.08f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.02f, -0.008f),
        backElbow = elbow + Vec2(-0.02f, -0.012f),
        backWrist = dbHand + Vec2(-0.01f, -0.008f),
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = dbHand,
        backHip = hip + Vec2(-0.015f, -0.008f),
        backKnee = backKnee,
        backAnkle = backFoot,
        backToe = backFoot + Vec2(0.044f, 0.006f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = foot,
        frontToe = foot + Vec2(0.050f, 0.008f),
        muscleTarget = MuscleTarget.QUADS_GLUTES,
        phaseCue = c.phaseLabel,
        props = listOf(ExerciseProp.Dumbbell(handPos = dbHand, vertical = true)),
        spineGuide = hip to shoulder,
        motionPath = listOf(hipTop, hipBot)
    )
}

internal fun legPress(t: Float): AthletePose {
    val c = proRepCycle(
        t,
        eccentricLabel = "LOWER TO 90°",
        pauseLabel = "KNEES TRACKING",
        concentricLabel = "PRESS SLED",
        topLabel = "SOFT LOCKOUT"
    )
    val push = 1f - c.amount
    val shoulder = Vec2(0.24f, 0.55f)
    val hip = Vec2(0.35f, 0.68f)
    val head = Vec2(0.20f, 0.455f)
    // Max distance <= 0.338 so knees never stretch past THIGH + SHIN (0.340)
    val plateStart = Vec2(0.555f, 0.555f)
    val plateEnd = Vec2(0.635f, 0.485f)
    val plate = lerpVec2(plateStart, plateEnd, push)
    val knee = ikJoint(hip, plate, THIGH, SHIN, bendDir = -1f)
    val handle = Vec2(0.39f, 0.715f)
    val elbow = ikJoint(shoulder, handle, UPPER_ARM, FOREARM, bendDir = +1f)
    val backShift = Vec2(-0.022f, -0.016f)

    return AthletePose(
        head = head,
        neck = Vec2(0.22f, 0.50f),
        facing = 1f,
        headUp = Vec2(-0.42f, -0.91f).normalized(),
        eyeDirection = Vec2(0.88f, -0.46f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.01f, -0.01f),
        backElbow = elbow + Vec2(-0.01f, -0.01f),
        backWrist = handle,
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = handle,
        backHip = hip,
        backKnee = knee + backShift,
        backAnkle = plate + Vec2(-0.015f, -0.018f),
        backToe = plate + Vec2(-0.015f, -0.062f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = plate,
        frontToe = plate + Vec2(0.004f, -0.056f),
        muscleTarget = MuscleTarget.QUADS_GLUTES,
        phaseCue = c.phaseLabel,
        props = listOf(ExerciseProp.LegPressSled(seatX = 0.24f, footPlateCenter = plate)),
        motionPath = listOf(plateStart, plateEnd)
    )
}

// -------------------------------------------------------------------------
// CORE EXERCISES
// -------------------------------------------------------------------------

internal fun deadBug(t: Float): AthletePose {
    val (extA, extB, isFirst) = sequentialAlternatingCycle(t)
    val head = Vec2(0.22f, 0.80f)
    val shoulder = Vec2(0.33f, 0.805f)
    val hip = Vec2(0.56f, 0.815f)

    // Tabletop rest: arm straight up above shoulder, knee 90°, shin horizontal
    val armRest = Vec2(0.34f, 0.575f)
    val armReach = Vec2(0.14f, 0.705f) // passes cleanly ABOVE head (y=0.80) without clipping!
    val frontWrist = lerpVec2(armRest, armReach, extA)
    val frontElbow = ikJoint(shoulder, frontWrist, UPPER_ARM, FOREARM, bendDir = +1f)
    val backWrist = lerpVec2(armRest + Vec2(-0.02f, -0.01f), armReach + Vec2(-0.02f, -0.01f), extB)
    val backElbow = ikJoint(shoulder, backWrist, UPPER_ARM, FOREARM, bendDir = +1f)

    // Contralateral legs: frontArm + backLeg extend together, backArm + frontLeg extend together
    val footRest = Vec2(0.73f, 0.65f)
    val footReach = Vec2(0.875f, 0.79f)
    val backAnkle = lerpVec2(footRest + Vec2(-0.015f, -0.01f), footReach, extA)
    val backKnee = ikJoint(hip, backAnkle, THIGH, SHIN, bendDir = -1f)
    val frontAnkle = lerpVec2(footRest, footReach, extB)
    val frontKnee = ikJoint(hip, frontAnkle, THIGH, SHIN, bendDir = -1f)

    return AthletePose(
        head = head,
        neck = Vec2(0.275f, 0.802f),
        facing = 1f,
        headUp = Vec2(-1f, -0.15f).normalized(),
        eyeDirection = Vec2(0.05f, -1f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.015f, -0.014f),
        backElbow = backElbow + Vec2(-0.015f, -0.010f),
        backWrist = backWrist,
        frontShoulder = shoulder,
        frontElbow = frontElbow,
        frontWrist = frontWrist,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backAnkle,
        backToe = backAnkle + Vec2(0.012f, -0.042f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontAnkle,
        frontToe = frontAnkle + Vec2(0.012f, -0.042f),
        muscleTarget = MuscleTarget.ABS_CORE,
        phaseCue = if (isFirst) "EXTEND RIGHT ARM + LEFT LEG" else "EXTEND LEFT ARM + RIGHT LEG",
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = shoulder to hip,
        motionPath = listOf(armRest, armReach)
    )
}

internal fun forearmPlank(t: Float): AthletePose {
    val breath = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    val shoulder = Vec2(0.67f, 0.68f - breath * 0.008f)
    val hip = Vec2(0.42f, 0.72f - breath * 0.008f)
    val feet = Vec2(0.16f, 0.84f)
    val elbow = Vec2(0.66f, 0.835f)
    val wrist = Vec2(0.77f, 0.835f)
    val dir = (shoulder - feet).normalized()
    val headUp = upPerpFromRightDir(dir)
    val head = shoulder + dir * 0.088f + Vec2(0f, 0.014f)
    val knee = lerpVec2(feet, shoulder, 0.27f)
    val backShift = Vec2(-0.020f, -0.012f)

    return AthletePose(
        head = head,
        neck = shoulder + dir * 0.03f,
        facing = 1f,
        headUp = headUp,
        eyeDirection = Vec2(0.35f, 0.94f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + backShift,
        backElbow = elbow + backShift,
        backWrist = wrist + backShift,
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = wrist,
        backHip = hip + backShift * 0.5f,
        backKnee = knee + backShift * 0.5f,
        backAnkle = feet + Vec2(-0.016f, -0.004f),
        backToe = feet + Vec2(0.014f, 0.012f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = feet,
        frontToe = feet + Vec2(0.032f, 0.014f),
        muscleTarget = MuscleTarget.ABS_CORE,
        phaseCue = "BRACE ABS & GLUTES • BREATHE",
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = feet to shoulder,
        breathPulse = breath
    )
}

internal fun birdDog(t: Float): AthletePose {
    val (extA, extB, isFirst) = sequentialAlternatingCycle(t)
    val shoulder = Vec2(0.61f, 0.56f)
    val hip = Vec2(0.37f, 0.56f)
    val head = Vec2(0.705f, 0.53f)
    val groundWrist = Vec2(0.61f, 0.835f)
    val groundKnee = Vec2(0.37f, 0.835f)
    val groundFoot = Vec2(0.23f, 0.835f)

    val frontWrist = lerpVec2(groundWrist, Vec2(0.855f, 0.55f), extA)
    val frontElbow = lerpVec2(shoulder, frontWrist, 0.52f)
    val backWrist = lerpVec2(groundWrist + Vec2(-0.02f, -0.008f), Vec2(0.84f, 0.54f), extB)
    val backElbow = lerpVec2(shoulder, backWrist, 0.52f)

    val backKnee = lerpVec2(groundKnee + Vec2(-0.02f, -0.008f), Vec2(0.215f, 0.565f), extA)
    val backAnkle = lerpVec2(groundFoot + Vec2(-0.02f, -0.008f), Vec2(0.075f, 0.565f), extA)

    val frontKnee = lerpVec2(groundKnee, Vec2(0.215f, 0.565f), extB)
    val frontAnkle = lerpVec2(groundFoot, Vec2(0.075f, 0.565f), extB)

    return AthletePose(
        head = head,
        neck = Vec2(0.66f, 0.545f),
        facing = 1f,
        headUp = Vec2(0.22f, -0.97f).normalized(),
        eyeDirection = Vec2(0.45f, 0.89f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.018f, -0.01f),
        backElbow = backElbow,
        backWrist = backWrist,
        frontShoulder = shoulder,
        frontElbow = frontElbow,
        frontWrist = frontWrist,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backAnkle,
        backToe = backAnkle + Vec2(-0.01f, 0.032f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontAnkle,
        frontToe = frontAnkle + Vec2(-0.01f, 0.032f),
        muscleTarget = MuscleTarget.ABS_CORE,
        phaseCue = if (isFirst) "REACH RIGHT ARM + LEFT LEG" else "SWITCH • ZERO HIP TWIST",
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = hip to shoulder,
        motionPath = listOf(groundWrist, Vec2(0.855f, 0.55f))
    )
}

internal fun suitcaseCarry(t: Float): AthletePose {
    val (stepA, stepB) = alternatingCycle(t)
    val bob = sin(t * 4f * PI.toFloat()) * 0.008f
    val shoulderCenter = Vec2(0.50f, 0.27f + bob)
    val hipCenter = Vec2(0.50f, 0.51f + bob)
    val head = Vec2(0.50f, 0.17f + bob)
    val leftShoulder = Vec2(0.41f, 0.28f + bob)
    val rightShoulder = Vec2(0.59f, 0.28f + bob)
    val dbHand = Vec2(0.61f, 0.53f + bob)
    val freeHand = Vec2(0.365f, 0.51f + bob)
    val leftHip = Vec2(0.45f, 0.52f + bob)
    val rightHip = Vec2(0.55f, 0.52f + bob)
    val leftFoot = Vec2(0.44f, 0.84f - stepA * 0.055f)
    val rightFoot = Vec2(0.56f, 0.84f - stepB * 0.055f)

    return AthletePose(
        head = head,
        neck = Vec2(0.50f, 0.22f + bob),
        facing = 0f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulderCenter,
        hipCenter = hipCenter,
        backShoulder = leftShoulder,
        backElbow = lerpVec2(leftShoulder, freeHand, 0.5f) + Vec2(-0.014f, 0f),
        backWrist = freeHand,
        frontShoulder = rightShoulder,
        frontElbow = lerpVec2(rightShoulder, dbHand, 0.5f),
        frontWrist = dbHand,
        backHip = leftHip,
        backKnee = lerpVec2(leftHip, leftFoot, 0.5f) + Vec2(0f, -stepA * 0.025f),
        backAnkle = leftFoot,
        backToe = leftFoot + Vec2(-0.026f, 0.012f),
        frontHip = rightHip,
        frontKnee = lerpVec2(rightHip, rightFoot, 0.5f) + Vec2(0f, -stepB * 0.025f),
        frontAnkle = rightFoot,
        frontToe = rightFoot + Vec2(0.026f, 0.012f),
        muscleTarget = MuscleTarget.ABS_CORE,
        phaseCue = "STAY TALL • RESIST SIDE LEAN",
        props = listOf(ExerciseProp.Dumbbell(handPos = dbHand)),
        spineGuide = hipCenter to head,
        frontViewTorsoWidth = 0.09f
    )
}

// -------------------------------------------------------------------------
// CARDIO EXERCISES
// -------------------------------------------------------------------------

internal fun highKneeMarch(t: Float): AthletePose {
    val (driveA, driveB) = alternatingCycle(t)
    val bob = sin(t * 4f * PI.toFloat()) * 0.010f
    val hip = Vec2(0.49f, 0.51f + bob)
    val shoulder = Vec2(0.50f, 0.27f + bob)
    val head = Vec2(0.51f, 0.17f + bob)

    // Only lift leg when its phase > 0.5 so planted foot stays crisp on floor!
    val liftFront = ((driveA - 0.5f) * 2f).coerceIn(0f, 1f)
    val liftBack = ((driveB - 0.5f) * 2f).coerceIn(0f, 1f)

    val frontFoot = lerpVec2(Vec2(0.51f, 0.84f), Vec2(0.65f, 0.67f), liftFront)
    val frontKnee = ikJoint(hip, frontFoot, THIGH, SHIN, bendDir = -1f)
    val backFoot = lerpVec2(Vec2(0.47f, 0.84f), Vec2(0.63f, 0.66f), liftBack)
    val backKnee = ikJoint(hip, backFoot, THIGH, SHIN, bendDir = -1f)

    // Contralateral arm pump with 90-deg athletic bend
    val frontWrist = lerpVec2(Vec2(0.45f, 0.49f), Vec2(0.63f, 0.31f), driveB)
    val frontElbow = ikJoint(shoulder, frontWrist, UPPER_ARM, FOREARM, bendDir = +1f)
    val backWrist = lerpVec2(Vec2(0.45f, 0.49f), Vec2(0.63f, 0.31f), driveA)
    val backElbow = ikJoint(shoulder, backWrist, UPPER_ARM, FOREARM, bendDir = +1f)

    return AthletePose(
        head = head,
        neck = Vec2(0.505f, 0.22f + bob),
        facing = 1f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.018f, 0f),
        backElbow = backElbow,
        backWrist = backWrist,
        frontShoulder = shoulder,
        frontElbow = frontElbow,
        frontWrist = frontWrist,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backFoot,
        backToe = backFoot + Vec2(0.044f, 0.012f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontFoot,
        frontToe = frontFoot + Vec2(0.044f, 0.012f),
        muscleTarget = MuscleTarget.CARDIO_FULL,
        phaseCue = "DRIVE KNEES • PUMP ARMS",
        props = listOf(ExerciseProp.FloorMat)
    )
}

internal fun shadowBox(t: Float): AthletePose {
    val (jab, cross, isJab) = sequentialAlternatingCycle(t)
    val bob = sin(t * 4f * PI.toFloat()) * 0.009f
    val hip = Vec2(0.45f, 0.53f + bob)
    val lean = if (isJab) jab * 0.025f else cross * 0.035f
    val shoulder = Vec2(0.48f + lean, 0.29f + bob)
    val head = Vec2(0.50f + lean * 0.6f, 0.19f + bob)
    val frontFoot = Vec2(0.58f, 0.84f)
    val backFoot = Vec2(0.32f, 0.84f)
    val frontKnee = ikJoint(hip, frontFoot, THIGH, SHIN, bendDir = -1f)
    val backKnee = ikJoint(hip, backFoot, THIGH, SHIN, bendDir = -1f)

    val guardFront = Vec2(0.56f, 0.24f + bob)
    val guardBack = Vec2(0.53f, 0.255f + bob)
    val punchEnd = Vec2(0.76f, 0.24f + bob)

    val frontWrist = lerpVec2(guardFront, punchEnd, jab)
    val frontElbow = ikJoint(shoulder, frontWrist, UPPER_ARM, FOREARM, bendDir = +1f)
    val backWrist = lerpVec2(guardBack, punchEnd + Vec2(0.02f, -0.01f), cross)
    val backElbow = ikJoint(shoulder, backWrist, UPPER_ARM, FOREARM, bendDir = +1f)

    val props = buildList {
        add(ExerciseProp.FloorMat)
        if (jab > 0.6f || cross > 0.6f) {
            add(ExerciseProp.PunchBurst(origin = punchEnd + Vec2(0.01f, 0f)))
        }
    }

    return AthletePose(
        head = head,
        neck = Vec2(0.49f + lean * 0.7f, 0.24f + bob),
        facing = 1f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.022f, 0f),
        backElbow = backElbow,
        backWrist = backWrist,
        frontShoulder = shoulder,
        frontElbow = frontElbow,
        frontWrist = frontWrist,
        backHip = hip,
        backKnee = backKnee,
        backAnkle = backFoot,
        backToe = backFoot + Vec2(0.044f, 0.008f),
        frontHip = hip,
        frontKnee = frontKnee,
        frontAnkle = frontFoot,
        frontToe = frontFoot + Vec2(0.046f, 0.008f),
        muscleTarget = MuscleTarget.CARDIO_FULL,
        phaseCue = if (isJab) "SNAP JAB • CHIN GUARD" else "ROTATE CROSS • STAY LIGHT",
        props = props
    )
}

internal fun skaterSteps(t: Float): AthletePose {
    val glide = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    val shiftX = lerpFloat(-0.15f, 0.15f, glide)
    val jumpArc = -sin(glide * PI.toFloat()) * 0.05f
    val landFlex = (1f - sin(glide * PI.toFloat())) * 0.025f
    val hip = Vec2(0.50f + shiftX, 0.53f + jumpArc + landFlex)
    val shoulder = Vec2(0.50f + shiftX * 1.06f, 0.30f + jumpArc + landFlex)
    val head = shoulder + Vec2(0f, -0.095f)
    val goingRight = sin(t * 2f * PI.toFloat()) >= 0f
    val plantFoot = Vec2(0.50f + shiftX, 0.84f + jumpArc * 0.45f)
    val trailFoot = Vec2(0.50f + shiftX + if (goingRight) -0.18f else 0.18f, 0.77f + jumpArc)
    val plantKnee = Vec2(plantFoot.x + (if (goingRight) 0.025f else -0.025f), 0.69f + jumpArc + landFlex * 0.5f)
    val trailKnee = lerpVec2(hip, trailFoot, 0.52f)
    val leadArm = Vec2(shoulder.x + if (goingRight) 0.15f else -0.15f, shoulder.y + 0.12f)
    val backArm = Vec2(shoulder.x + if (goingRight) -0.15f else 0.15f, shoulder.y + 0.17f)

    return AthletePose(
        head = head,
        neck = shoulder + Vec2(0f, -0.045f),
        facing = 0f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.07f, 0f),
        backElbow = lerpVec2(shoulder, backArm, 0.5f),
        backWrist = backArm,
        frontShoulder = shoulder + Vec2(0.07f, 0f),
        frontElbow = lerpVec2(shoulder, leadArm, 0.5f),
        frontWrist = leadArm,
        backHip = hip + Vec2(-0.03f, 0f),
        backKnee = trailKnee,
        backAnkle = trailFoot,
        backToe = trailFoot + Vec2(0f, 0.028f),
        frontHip = hip + Vec2(0.03f, 0f),
        frontKnee = plantKnee,
        frontAnkle = plantFoot,
        frontToe = plantFoot + Vec2(0.03f, 0.008f),
        muscleTarget = MuscleTarget.CARDIO_FULL,
        phaseCue = "BOUND LATERALLY • STICK LANDING",
        props = listOf(ExerciseProp.FloorMat),
        frontViewTorsoWidth = 0.086f,
        motionPath = listOf(Vec2(0.35f, 0.84f), Vec2(0.50f, 0.77f), Vec2(0.65f, 0.84f))
    )
}

internal fun ergRower(t: Float): AthletePose {
    // True 3-part Olympic Rowing Stroke: Legs -> Body -> Arms on drive; Arms -> Body -> Legs on recovery
    val x = (t % 1f + 1f) % 1f
    val (legsExt, bodyLean, armPull, cue) = when {
        x < 0.25f -> {
            val u = smoothStep(x / 0.25f)
            RowPhase(u, u * 0.25f, 0f, "DRIVE LEGS • ARMS STRAIGHT")
        }
        x < 0.48f -> {
            val u = smoothStep((x - 0.25f) / 0.23f)
            RowPhase(1f, 0.25f + u * 0.75f, u, "SWING BACK • PULL TO RIBS")
        }
        x < 0.72f -> {
            val u = smoothStep((x - 0.48f) / 0.24f)
            RowPhase(1f, 1f - u * 0.65f, 1f - u, "ARMS EXTEND FIRST")
        }
        else -> {
            val u = smoothStep((x - 0.72f) / 0.28f)
            RowPhase(1f - u, 0.35f * (1f - u), 0f, "RECOVER TO CATCH")
        }
    }

    val hip = lerpVec2(Vec2(0.51f, 0.685f), Vec2(0.33f, 0.685f), legsExt)
    val shoulder = hip + lerpVec2(Vec2(0.06f, -0.22f), Vec2(-0.08f, -0.22f), bodyLean)
    val dir = (shoulder - hip).normalized()
    val head = shoulder + dir * 0.088f
    val feet = Vec2(0.75f, 0.765f)
    val knee = ikJoint(hip, feet, THIGH, SHIN, bendDir = -1f)

    val handleReach = shoulder + Vec2(0.22f, 0.03f)
    val handleFinish = shoulder + Vec2(0.11f, 0.08f)
    val handle = lerpVec2(handleReach, handleFinish, armPull)
    val elbow = ikJoint(shoulder, handle, UPPER_ARM, FOREARM, bendDir = +1f)
    val backShift = Vec2(-0.016f, -0.012f)

    return AthletePose(
        head = head,
        neck = shoulder + dir * 0.03f,
        facing = 1f,
        headUp = Vec2(-0.15f, -0.98f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + backShift,
        backElbow = elbow + backShift,
        backWrist = handle + Vec2(-0.012f, -0.012f),
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = handle,
        backHip = hip,
        backKnee = knee + backShift,
        backAnkle = feet,
        backToe = feet + Vec2(0.02f, -0.04f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = feet,
        frontToe = feet + Vec2(0.02f, -0.04f),
        muscleTarget = MuscleTarget.CARDIO_FULL,
        phaseCue = cue,
        props = listOf(ExerciseProp.ErgRower(seatX = hip.x, handlePos = handle)),
        motionPath = listOf(Vec2(0.70f, 0.50f), Vec2(0.36f, 0.54f))
    )
}

private data class RowPhase(
    val legsExt: Float,
    val bodyLean: Float,
    val armPull: Float,
    val cue: String
)

// -------------------------------------------------------------------------
// WARMUPS & COOLDOWNS
// -------------------------------------------------------------------------

internal fun warmupShoulders(t: Float): AthletePose {
    val angle = t * 2f * PI.toFloat()
    val shoulder = Vec2(0.50f, 0.30f)
    val hip = Vec2(0.50f, 0.53f)
    val head = Vec2(0.50f, 0.195f)
    val lShoulder = Vec2(0.415f, 0.30f)
    val rShoulder = Vec2(0.585f, 0.30f)
    val radius = 0.21f
    val rightWrist = Vec2(rShoulder.x + cos(angle) * radius * 0.65f, rShoulder.y + sin(angle) * radius)
    val leftWrist = Vec2(lShoulder.x - cos(angle) * radius * 0.65f, lShoulder.y + sin(angle) * radius)
    val rightElbow = lerpVec2(rShoulder, rightWrist, 0.52f)
    val leftElbow = lerpVec2(lShoulder, leftWrist, 0.52f)

    return AthletePose(
        head = head,
        neck = Vec2(0.50f, 0.25f),
        facing = 0f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = lShoulder,
        backElbow = leftElbow,
        backWrist = leftWrist,
        frontShoulder = rShoulder,
        frontElbow = rightElbow,
        frontWrist = rightWrist,
        backHip = Vec2(0.45f, 0.53f),
        backKnee = Vec2(0.44f, 0.69f),
        backAnkle = Vec2(0.43f, 0.84f),
        backToe = Vec2(0.40f, 0.855f),
        frontHip = Vec2(0.55f, 0.53f),
        frontKnee = Vec2(0.56f, 0.69f),
        frontAnkle = Vec2(0.57f, 0.84f),
        frontToe = Vec2(0.60f, 0.855f),
        muscleTarget = MuscleTarget.SHOULDERS,
        phaseCue = "WIDE ARM CIRCLES • OPEN CHEST",
        props = listOf(ExerciseProp.FloorMat),
        frontViewTorsoWidth = 0.088f
    )
}

internal fun warmupHingeAndMarch(t: Float): AthletePose {
    val x = (t % 1f + 1f) % 1f
    return if (x < 0.55f) {
        val u = x / 0.55f
        val p = sin(u * PI.toFloat()).coerceIn(0f, 1f)
        val foot = Vec2(0.50f, 0.84f)
        val hip = lerpVec2(Vec2(0.49f, 0.515f), Vec2(0.40f, 0.535f), p)
        val shoulder = lerpVec2(Vec2(0.50f, 0.27f), Vec2(0.60f, 0.42f), p)
        val dir = (shoulder - hip).normalized()
        val headUp = upPerpFromRightDir(dir)
        val head = shoulder + dir * 0.088f
        val knee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)
        val wrist = lerpVec2(Vec2(0.50f, 0.50f), Vec2(0.55f, 0.62f), p)
        AthletePose(
            head = head,
            neck = shoulder + dir * 0.03f,
            facing = 1f,
            headUp = headUp,
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + Vec2(-0.015f, -0.01f),
            backElbow = lerpVec2(shoulder, wrist, 0.5f),
            backWrist = wrist + Vec2(-0.01f, 0f),
            frontShoulder = shoulder,
            frontElbow = lerpVec2(shoulder, wrist, 0.5f),
            frontWrist = wrist,
            backHip = hip,
            backKnee = knee + Vec2(-0.016f, -0.005f),
            backAnkle = foot + Vec2(-0.016f, -0.004f),
            backToe = foot + Vec2(0.025f, 0.008f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = foot,
            frontToe = foot + Vec2(0.048f, 0.008f),
            muscleTarget = MuscleTarget.GLUTES_HAMS,
            phaseCue = "GENTLE HIP HINGE • SOFT KNEES",
            props = listOf(ExerciseProp.FloorMat),
            spineGuide = hip to shoulder
        )
    } else {
        val local = (x - 0.55f) / 0.45f
        highKneeMarch(local).copy(phaseCue = "EASY MARCH • WARM ANKLES")
    }
}

internal fun cooldownChest(t: Float): AthletePose {
    val breath = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    val shoulder = Vec2(0.50f, 0.30f)
    val hip = Vec2(0.50f, 0.53f)
    val lShoulder = Vec2(0.415f, 0.30f)
    val rShoulder = Vec2(0.585f, 0.30f)
    val leftWrist = lerpVec2(Vec2(0.32f, 0.43f), Vec2(0.24f, 0.32f), breath)
    val rightWrist = lerpVec2(Vec2(0.68f, 0.43f), Vec2(0.76f, 0.32f), breath)

    return AthletePose(
        head = Vec2(0.50f, 0.195f),
        neck = Vec2(0.50f, 0.25f),
        facing = 0f,
        headUp = Vec2(0f, -1f),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = lShoulder,
        backElbow = lerpVec2(lShoulder, leftWrist, 0.5f),
        backWrist = leftWrist,
        frontShoulder = rShoulder,
        frontElbow = lerpVec2(rShoulder, rightWrist, 0.5f),
        frontWrist = rightWrist,
        backHip = Vec2(0.45f, 0.53f),
        backKnee = Vec2(0.45f, 0.69f),
        backAnkle = Vec2(0.44f, 0.84f),
        backToe = Vec2(0.41f, 0.855f),
        frontHip = Vec2(0.55f, 0.53f),
        frontKnee = Vec2(0.55f, 0.69f),
        frontAnkle = Vec2(0.56f, 0.84f),
        frontToe = Vec2(0.59f, 0.855f),
        muscleTarget = MuscleTarget.CHEST_TRICEPS,
        phaseCue = if (breath > 0.45f) "INHALE 4s • OPEN CHEST" else "EXHALE 6s • RELAX",
        props = listOf(ExerciseProp.FloorMat),
        breathPulse = breath,
        frontViewTorsoWidth = 0.088f
    )
}

internal fun cooldownHamstring(t: Float): AthletePose {
    val breath = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    val hip = Vec2(0.34f, 0.81f)
    val shoulder = lerpVec2(Vec2(0.36f, 0.58f), Vec2(0.47f, 0.645f), breath)
    val dir = (shoulder - hip).normalized()
    val headUp = upPerpFromRightDir(dir)
    val head = shoulder + dir * 0.086f
    val foot = Vec2(0.73f, 0.835f)
    val knee = Vec2(0.54f, 0.835f)
    val wrist = lerpVec2(Vec2(0.54f, 0.72f), Vec2(0.67f, 0.78f), breath)
    val elbow = lerpVec2(shoulder, wrist, 0.52f)

    return AthletePose(
        head = head,
        neck = shoulder + dir * 0.028f,
        facing = 1f,
        headUp = headUp,
        eyeDirection = Vec2(0.82f, 0.56f).normalized(),
        shoulderCenter = shoulder,
        hipCenter = hip,
        backShoulder = shoulder + Vec2(-0.015f, -0.01f),
        backElbow = elbow + Vec2(-0.015f, -0.008f),
        backWrist = wrist + Vec2(-0.012f, -0.006f),
        frontShoulder = shoulder,
        frontElbow = elbow,
        frontWrist = wrist,
        backHip = hip,
        backKnee = Vec2(0.46f, 0.77f),
        backAnkle = Vec2(0.39f, 0.835f),
        backToe = Vec2(0.42f, 0.845f),
        frontHip = hip,
        frontKnee = knee,
        frontAnkle = foot,
        frontToe = foot + Vec2(0.008f, -0.045f),
        muscleTarget = MuscleTarget.GLUTES_HAMS,
        phaseCue = "MILD STRETCH • SLOW BREATH",
        props = listOf(ExerciseProp.FloorMat),
        spineGuide = hip to shoulder,
        breathPulse = breath
    )
}
