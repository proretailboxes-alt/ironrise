package com.example.ui.components

import com.example.data.model.ExerciseCategory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val UPPER_ARM = 0.132f
internal const val FOREARM = 0.124f
internal const val THIGH = 0.172f
internal const val SHIN = 0.168f

internal fun upPerpFromRightDir(dir: Vec2): Vec2 = Vec2(dir.y, -dir.x).normalized()

object ExercisePoseCatalog {

    fun poseFor(
        exerciseId: String,
        category: ExerciseCategory,
        cycleTime: Float
    ): AthletePose {
        val resolvedId = exerciseId.ifBlank {
            when (category) {
                ExerciseCategory.PUSH -> "push_standard_pushup"
                ExerciseCategory.PULL -> "pull_db_row"
                ExerciseCategory.LEGS -> "legs_db_goblet_squat"
                ExerciseCategory.CORE -> "core_forearm_plank"
                ExerciseCategory.CARDIO -> "cardio_march_intervals"
            }
        }
        return when (resolvedId) {
            // PUSH
            "push_incline_pushup" -> inclinePushup(cycleTime)
            "push_standard_pushup" -> floorPushup(cycleTime)
            "push_db_floor_press" -> dbFloorPress(cycleTime)
            "push_db_shoulder_press" -> dbShoulderPress(cycleTime)
            "push_gym_chest_press" -> machineChestPress(cycleTime)
            // PULL
            "pull_prone_yt" -> proneYT(cycleTime)
            "pull_towel_row" -> invertedRow(cycleTime)
            "pull_db_row" -> chestSupportedDbRow(cycleTime)
            "pull_gym_lat_pulldown" -> latPulldown(cycleTime)
            "pull_gym_cable_facepull" -> cableFacePull(cycleTime)
            // LEGS
            "legs_glute_bridge" -> gluteBridge(cycleTime)
            "legs_split_squat" -> splitSquat(cycleTime)
            "legs_db_rdl" -> dumbbellRdl(cycleTime)
            "legs_db_goblet_squat" -> gobletSquat(cycleTime)
            "legs_gym_leg_press" -> legPress(cycleTime)
            // CORE
            "core_dead_bug" -> deadBug(cycleTime)
            "core_forearm_plank" -> forearmPlank(cycleTime)
            "core_bird_dog" -> birdDog(cycleTime)
            "core_db_suitcase_carry" -> suitcaseCarry(cycleTime)
            // CARDIO
            "cardio_march_intervals" -> highKneeMarch(cycleTime)
            "cardio_shadowbox" -> shadowBox(cycleTime)
            "cardio_skater_steps" -> skaterSteps(cycleTime)
            "cardio_gym_erg" -> ergRower(cycleTime)
            // WARMUPS & COOLDOWNS
            "warmup_shoulders" -> warmupShoulders(cycleTime)
            "warmup_hinge" -> warmupHingeAndMarch(cycleTime)
            "cooldown_chest" -> cooldownChest(cycleTime)
            "cooldown_hamstring" -> cooldownHamstring(cycleTime)
            else -> floorPushup(cycleTime)
        }
    }

    // -------------------------------------------------------------------------
    // PUSH EXERCISES
    // -------------------------------------------------------------------------

    private fun inclinePushup(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "LOWER • 2s",
            pauseLabel = "CHEST NEAR BENCH",
            concentricLabel = "PRESS • DRIVE",
            topLabel = "PLANK LOCK"
        )
        val p = c.amount
        val hands = Vec2(0.68f, 0.55f)
        val feet = Vec2(0.17f, 0.84f)
        val shoulderTop = Vec2(0.58f, 0.39f)
        val shoulderBot = Vec2(0.59f, 0.53f)
        val shoulder = lerpVec2(shoulderTop, shoulderBot, p)
        // Strict collinear plank line from feet -> hip -> shoulder
        val hip = lerpVec2(feet, shoulder, 0.54f)
        val bodyDir = (shoulder - feet).normalized()
        val headUp = upPerpFromRightDir(bodyDir)
        val head = shoulder + bodyDir * 0.088f + headUp * 0.014f
        val elbow = ikJoint(shoulder, hands, UPPER_ARM, FOREARM, bendDir = +1f)
        val knee = lerpVec2(feet, shoulder, 0.27f)
        val backOffset = Vec2(-0.022f, -0.014f)

        return AthletePose(
            head = head,
            neck = shoulder + bodyDir * 0.03f,
            facing = 1f,
            headUp = headUp,
            eyeDirection = Vec2(bodyDir.x * 0.65f - headUp.x * 0.75f, bodyDir.y * 0.65f - headUp.y * 0.75f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backOffset,
            backElbow = elbow + backOffset,
            backWrist = hands + Vec2(-0.018f, -0.008f),
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = hands,
            backHip = hip + backOffset * 0.7f,
            backKnee = knee + backOffset * 0.6f,
            backAnkle = feet + Vec2(-0.022f, -0.006f),
            backToe = feet + Vec2(0.012f, 0.012f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = feet,
            frontToe = feet + Vec2(0.032f, 0.016f),
            muscleTarget = MuscleTarget.CHEST_TRICEPS,
            phaseCue = c.phaseLabel,
            props = listOf(ExerciseProp.PlyoBox(leftX = 0.64f, rightX = 0.87f, topY = 0.56f)),
            spineGuide = feet to shoulder,
            motionPath = listOf(shoulderTop, shoulderBot)
        )
    }

    private fun floorPushup(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "LOWER • ELBOWS 45°",
            pauseLabel = "HOVER • BRACE",
            concentricLabel = "PUSH FLOOR AWAY",
            topLabel = "STRONG PLANK"
        )
        val p = c.amount
        val hands = Vec2(0.72f, 0.84f)
        val feet = Vec2(0.16f, 0.84f)
        val shoulderTop = Vec2(0.66f, 0.60f)
        val shoulderBot = Vec2(0.67f, 0.755f)
        val shoulder = lerpVec2(shoulderTop, shoulderBot, p)
        // Strict straight plank hinge around toes
        val hip = lerpVec2(feet, shoulder, 0.53f)
        val knee = lerpVec2(feet, shoulder, 0.26f)
        val dir = (shoulder - feet).normalized()
        val headUp = upPerpFromRightDir(dir)
        val head = shoulder + dir * 0.088f + headUp * 0.01f
        val elbow = ikJoint(shoulder, hands, UPPER_ARM, FOREARM, bendDir = +1f)
        val backOffset = Vec2(-0.022f, -0.014f)

        return AthletePose(
            head = head,
            neck = shoulder + dir * 0.03f,
            facing = 1f,
            headUp = headUp,
            eyeDirection = Vec2(0.35f, 0.94f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backOffset,
            backElbow = elbow + backOffset,
            backWrist = hands + Vec2(-0.020f, -0.008f),
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = hands,
            backHip = hip + backOffset * 0.7f,
            backKnee = knee + backOffset * 0.6f,
            backAnkle = feet + Vec2(-0.018f, -0.005f),
            backToe = feet + Vec2(0.014f, 0.014f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = feet,
            frontToe = feet + Vec2(0.032f, 0.016f),
            muscleTarget = MuscleTarget.CHEST_TRICEPS,
            phaseCue = c.phaseLabel,
            props = listOf(ExerciseProp.FloorMat),
            spineGuide = feet to shoulder,
            motionPath = listOf(shoulderTop, shoulderBot)
        )
    }

    private fun dbFloorPress(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "LOWER • ELBOWS TO MAT",
            pauseLabel = "TRICEPS ON MAT",
            concentricLabel = "PRESS OVER CHEST",
            topLabel = "TOP CONTROL"
        )
        val p = c.amount
        val head = Vec2(0.19f, 0.79f)
        val shoulder = Vec2(0.31f, 0.80f)
        val hip = Vec2(0.53f, 0.815f)
        val foot = Vec2(0.76f, 0.84f)
        val knee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)

        val wristTop = Vec2(0.34f, 0.545f)
        val wristBot = Vec2(0.39f, 0.685f)
        val wrist = lerpVec2(wristTop, wristBot, p)
        val elbow = ikJoint(shoulder, wrist, UPPER_ARM, FOREARM, bendDir = +1f)
        val backShift = Vec2(-0.025f, -0.018f)

        return AthletePose(
            head = head,
            neck = Vec2(0.25f, 0.795f),
            facing = 1f,
            headUp = Vec2(-1f, -0.15f).normalized(),
            eyeDirection = Vec2(0.05f, -1f).normalized(),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backShift,
            backElbow = elbow + backShift,
            backWrist = wrist + backShift,
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = wrist,
            backHip = hip + Vec2(-0.01f, -0.012f),
            backKnee = knee + Vec2(-0.022f, -0.012f),
            backAnkle = foot + Vec2(-0.024f, -0.005f),
            backToe = foot + Vec2(0.022f, 0.004f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = foot,
            frontToe = foot + Vec2(0.048f, 0.005f),
            muscleTarget = MuscleTarget.CHEST_TRICEPS,
            phaseCue = c.phaseLabel,
            props = listOf(
                ExerciseProp.FloorMat,
                ExerciseProp.Dumbbell(handPos = wrist, secondHandPos = wrist + backShift)
            ),
            motionPath = listOf(wristTop, wristBot)
        )
    }

    private fun dbShoulderPress(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "LOWER TO EARS",
            pauseLabel = "BRACE CORE",
            concentricLabel = "PRESS OVERHEAD",
            topLabel = "ARC LOCKOUT"
        )
        val press = 1f - c.amount
        val hip = Vec2(0.50f, 0.64f)
        val shoulder = Vec2(0.50f, 0.42f)
        val head = Vec2(0.50f, 0.315f)

        val lShoulder = Vec2(0.415f, 0.42f)
        val rShoulder = Vec2(0.585f, 0.42f)
        val lWristBot = Vec2(0.32f, 0.34f)
        val lWristTop = Vec2(0.42f, 0.18f)
        val rWristBot = Vec2(0.68f, 0.34f)
        val rWristTop = Vec2(0.58f, 0.18f)

        val lWrist = lerpVec2(lWristBot, lWristTop, press)
        val rWrist = lerpVec2(rWristBot, rWristTop, press)
        val lElbow = ikJoint(lShoulder, lWrist, UPPER_ARM, FOREARM, bendDir = -1f)
        val rElbow = ikJoint(rShoulder, rWrist, UPPER_ARM, FOREARM, bendDir = +1f)

        return AthletePose(
            head = head,
            neck = Vec2(0.50f, 0.37f),
            facing = 0f,
            headUp = Vec2(0f, -1f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = lShoulder,
            backElbow = lElbow,
            backWrist = lWrist,
            frontShoulder = rShoulder,
            frontElbow = rElbow,
            frontWrist = rWrist,
            backHip = Vec2(0.44f, 0.64f),
            backKnee = Vec2(0.38f, 0.68f),
            backAnkle = Vec2(0.38f, 0.84f),
            backToe = Vec2(0.35f, 0.855f),
            frontHip = Vec2(0.56f, 0.64f),
            frontKnee = Vec2(0.62f, 0.68f),
            frontAnkle = Vec2(0.62f, 0.84f),
            frontToe = Vec2(0.65f, 0.855f),
            muscleTarget = MuscleTarget.SHOULDERS,
            phaseCue = c.phaseLabel,
            props = listOf(
                ExerciseProp.FlatBench(centerX = 0.50f, topY = 0.65f, width = 0.25f),
                ExerciseProp.Dumbbell(handPos = rWrist, secondHandPos = lWrist)
            ),
            spineGuide = hip to shoulder,
            motionPath = listOf(rWristBot, rWristTop)
        )
    }

    private fun machineChestPress(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "2s RETURN STRETCH",
            pauseLabel = "CHEST STRETCH",
            concentricLabel = "PRESS HANDLES",
            topLabel = "SCAPULA PINNED"
        )
        val push = 1f - c.amount
        val shoulder = Vec2(0.37f, 0.43f)
        val hip = Vec2(0.37f, 0.64f)
        val head = Vec2(0.38f, 0.325f)
        val knee = Vec2(0.56f, 0.655f)
        val foot = Vec2(0.58f, 0.84f)
        val handleStart = Vec2(0.45f, 0.445f)
        val handleEnd = Vec2(0.62f, 0.435f)
        val handle = lerpVec2(handleStart, handleEnd, push)
        val elbow = ikJoint(shoulder, handle, UPPER_ARM, FOREARM, bendDir = +1f)
        val backShift = Vec2(-0.018f, -0.014f)

        return AthletePose(
            head = head,
            neck = Vec2(0.375f, 0.38f),
            facing = 1f,
            headUp = Vec2(0f, -1f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backShift,
            backElbow = elbow + backShift,
            backWrist = handle + Vec2(0f, -0.016f),
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = handle,
            backHip = hip,
            backKnee = knee + Vec2(-0.022f, -0.008f),
            backAnkle = foot + Vec2(-0.022f, -0.004f),
            backToe = foot + Vec2(0.024f, 0.008f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = foot,
            frontToe = foot + Vec2(0.048f, 0.01f),
            muscleTarget = MuscleTarget.CHEST_TRICEPS,
            phaseCue = c.phaseLabel,
            props = listOf(ExerciseProp.ChestPressMachine(seatX = 0.39f, handlePos = handle)),
            motionPath = listOf(handleStart, handleEnd)
        )
    }

    // -------------------------------------------------------------------------
    // PULL EXERCISES
    // -------------------------------------------------------------------------

    private fun proneYT(t: Float): AthletePose {
        val (yExt, tExt, isY) = sequentialAlternatingCycle(t)
        val shoulder = Vec2(0.50f, 0.46f)
        val hip = Vec2(0.50f, 0.67f)
        val head = Vec2(0.50f, 0.365f)
        val lShoulder = Vec2(0.415f, 0.46f)
        val rShoulder = Vec2(0.585f, 0.46f)

        val lWrist = if (isY) {
            lerpVec2(Vec2(0.33f, 0.34f), Vec2(0.30f, 0.23f), yExt)
        } else {
            lerpVec2(Vec2(0.24f, 0.47f), Vec2(0.22f, 0.36f), tExt)
        }
        val rWrist = if (isY) {
            lerpVec2(Vec2(0.67f, 0.34f), Vec2(0.70f, 0.23f), yExt)
        } else {
            lerpVec2(Vec2(0.76f, 0.47f), Vec2(0.78f, 0.36f), tExt)
        }

        val lElbow = lerpVec2(lShoulder, lWrist, 0.52f)
        val rElbow = lerpVec2(rShoulder, rWrist, 0.52f)

        return AthletePose(
            head = head,
            neck = Vec2(0.50f, 0.415f),
            facing = 0f,
            headUp = Vec2(0f, -1f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = lShoulder,
            backElbow = lElbow,
            backWrist = lWrist,
            frontShoulder = rShoulder,
            frontElbow = rElbow,
            frontWrist = rWrist,
            backHip = Vec2(0.45f, 0.67f),
            backKnee = Vec2(0.43f, 0.76f),
            backAnkle = Vec2(0.41f, 0.84f),
            backToe = Vec2(0.38f, 0.855f),
            frontHip = Vec2(0.55f, 0.67f),
            frontKnee = Vec2(0.57f, 0.76f),
            frontAnkle = Vec2(0.59f, 0.84f),
            frontToe = Vec2(0.62f, 0.855f),
            muscleTarget = MuscleTarget.REAR_DELTS,
            phaseCue = if (isY) "Y-RAISE • THUMBS UP" else "T-SQUEEZE • UPPER BACK",
            props = listOf(ExerciseProp.FloorMat),
            motionPath = if (isY) {
                listOf(Vec2(0.67f, 0.34f), Vec2(0.70f, 0.23f))
            } else {
                listOf(Vec2(0.76f, 0.47f), Vec2(0.78f, 0.36f))
            }
        )
    }

    private fun invertedRow(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "CONTROL LOWER",
            pauseLabel = "SHOULDERS PACKED",
            concentricLabel = "PULL CHEST TO BAR",
            topLabel = "SQUEEZE 1s"
        )
        val pull = 1f - c.amount
        val anchor = Vec2(0.66f, 0.39f)
        val feet = Vec2(0.18f, 0.84f)
        val shoulderBot = Vec2(0.60f, 0.61f)
        val shoulderTop = Vec2(0.63f, 0.44f)
        val shoulder = lerpVec2(shoulderBot, shoulderTop, pull)
        val hip = lerpVec2(feet, shoulder, 0.54f)
        val knee = lerpVec2(feet, shoulder, 0.27f)
        val dir = (shoulder - feet).normalized()
        val headUp = upPerpFromRightDir(dir)
        val head = shoulder + dir * 0.088f
        val elbow = ikJoint(shoulder, anchor, UPPER_ARM, FOREARM, bendDir = +1f)
        val backShift = Vec2(-0.02f, -0.012f)

        return AthletePose(
            head = head,
            neck = shoulder + dir * 0.03f,
            facing = 1f,
            headUp = headUp,
            eyeDirection = Vec2(0.25f, -0.97f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backShift,
            backElbow = elbow + backShift,
            backWrist = anchor + Vec2(-0.018f, 0f),
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = anchor,
            backHip = hip + backShift * 0.6f,
            backKnee = knee + backShift * 0.5f,
            backAnkle = feet + Vec2(-0.018f, -0.005f),
            backToe = feet + Vec2(-0.038f, -0.028f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = feet,
            frontToe = feet + Vec2(-0.022f, -0.035f),
            muscleTarget = MuscleTarget.BACK_LATS,
            phaseCue = c.phaseLabel,
            props = listOf(ExerciseProp.RowRackBar(barPos = anchor)),
            spineGuide = feet to shoulder,
            motionPath = listOf(shoulderBot, shoulderTop)
        )
    }

    private fun chestSupportedDbRow(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "FULL STRETCH DOWN",
            pauseLabel = "PAUSE AT TOP",
            concentricLabel = "DRIVE ELBOWS TO HIP",
            topLabel = "PACK LATS"
        )
        val pull = 1f - c.amount
        val hip = Vec2(0.39f, 0.62f)
        val shoulder = Vec2(0.57f, 0.45f)
        val dir = (shoulder - hip).normalized()
        val headUp = upPerpFromRightDir(dir)
        val head = shoulder + dir * 0.09f
        val foot = Vec2(0.23f, 0.84f)
        val knee = ikJoint(hip, foot, THIGH, SHIN, bendDir = -1f)

        val wristBot = Vec2(0.57f, 0.70f)
        val wristTop = Vec2(0.45f, 0.57f)
        val wrist = lerpVec2(wristBot, wristTop, pull)
        val elbow = ikJoint(shoulder, wrist, UPPER_ARM, FOREARM, bendDir = +1f)
        val backShift = Vec2(-0.020f, -0.012f)

        return AthletePose(
            head = head,
            neck = shoulder + dir * 0.03f,
            facing = 1f,
            headUp = headUp,
            eyeDirection = Vec2(0.70f, 0.70f).normalized(),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + backShift,
            backElbow = elbow + backShift,
            backWrist = wrist + backShift,
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = wrist,
            backHip = hip,
            backKnee = knee + Vec2(-0.018f, -0.008f),
            backAnkle = foot + Vec2(-0.020f, -0.004f),
            backToe = foot + Vec2(0.024f, 0.008f),
            frontHip = hip,
            frontKnee = knee,
            frontAnkle = foot,
            frontToe = foot + Vec2(0.044f, 0.01f),
            muscleTarget = MuscleTarget.BACK_LATS,
            phaseCue = c.phaseLabel,
            props = listOf(
                ExerciseProp.InclineBench(basePos = Vec2(0.35f, 0.69f), topPos = Vec2(0.60f, 0.48f)),
                ExerciseProp.Dumbbell(handPos = wrist, secondHandPos = wrist + backShift)
            ),
            spineGuide = hip to shoulder,
            motionPath = listOf(wristBot, wristTop)
        )
    }

    private fun latPulldown(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "CONTROL BAR UP",
            pauseLabel = "TOP STRETCH",
            concentricLabel = "PULL TO UPPER CHEST",
            topLabel = "ELBOWS DOWN"
        )
        val pull = 1f - c.amount
        val hip = Vec2(0.50f, 0.64f)
        val shoulder = Vec2(0.50f, 0.44f)
        val head = Vec2(0.50f, 0.335f)
        val lShoulder = Vec2(0.415f, 0.44f)
        val rShoulder = Vec2(0.585f, 0.44f)

        val barY = lerpFloat(0.20f, 0.39f, pull)
        val barCenter = Vec2(0.50f, barY)
        val lGrip = Vec2(lerpFloat(0.32f, 0.34f, pull), barY + 0.015f)
        val rGrip = Vec2(lerpFloat(0.68f, 0.66f, pull), barY + 0.015f)

        // Elbows flare outward and drive down along sides into ribs
        val lElbow = ikJoint(lShoulder, lGrip, UPPER_ARM, FOREARM, bendDir = -1f)
        val rElbow = ikJoint(rShoulder, rGrip, UPPER_ARM, FOREARM, bendDir = +1f)

        return AthletePose(
            head = head,
            neck = Vec2(0.50f, 0.385f),
            facing = 0f,
            headUp = Vec2(0f, -1f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = lShoulder,
            backElbow = lElbow,
            backWrist = lGrip,
            frontShoulder = rShoulder,
            frontElbow = rElbow,
            frontWrist = rGrip,
            backHip = Vec2(0.44f, 0.64f),
            backKnee = Vec2(0.41f, 0.65f),
            backAnkle = Vec2(0.41f, 0.84f),
            backToe = Vec2(0.38f, 0.855f),
            frontHip = Vec2(0.56f, 0.64f),
            frontKnee = Vec2(0.59f, 0.65f),
            frontAnkle = Vec2(0.59f, 0.84f),
            frontToe = Vec2(0.62f, 0.855f),
            muscleTarget = MuscleTarget.BACK_LATS,
            phaseCue = c.phaseLabel,
            props = listOf(
                ExerciseProp.LatPulldownStation(
                    barCenter = barCenter,
                    leftGrip = lGrip,
                    rightGrip = rGrip,
                    seatX = 0.50f
                )
            ),
            spineGuide = hip to shoulder,
            motionPath = listOf(Vec2(0.50f, 0.20f), Vec2(0.50f, 0.39f))
        )
    }

    private fun cableFacePull(t: Float): AthletePose {
        val c = proRepCycle(
            t,
            eccentricLabel = "EXTEND SMOOTHLY",
            pauseLabel = "1s SQUEEZE",
            concentricLabel = "PULL TO FOREHEAD",
            topLabel = "ELBOWS HIGH"
        )
        val pull = 1f - c.amount
        val hip = Vec2(0.39f, 0.54f)
        val shoulder = lerpVec2(Vec2(0.41f, 0.30f), Vec2(0.37f, 0.30f), pull)
        val head = shoulder + Vec2(0.01f, -0.095f)
        val frontFoot = Vec2(0.50f, 0.84f)
        val backFoot = Vec2(0.28f, 0.84f)
        val frontKnee = ikJoint(hip, frontFoot, THIGH, SHIN, bendDir = -1f)
        val backKnee = ikJoint(hip, backFoot, THIGH, SHIN, bendDir = -1f)

        val wristStart = Vec2(0.63f, 0.28f)
        val wristEnd = Vec2(0.44f, 0.205f)
        val wrist = lerpVec2(wristStart, wristEnd, pull)
        // High elbows: blend cleanly from extended arm to flared high-elbow pull behind head line
        val highElbowPull = Vec2(0.28f, 0.255f)
        val extElbow = ikJoint(shoulder, wristStart, UPPER_ARM, FOREARM, bendDir = +1f)
        val elbow = lerpVec2(extElbow, highElbowPull, pull)
        val backWrist = wrist + Vec2(-0.015f, -0.022f)

        return AthletePose(
            head = head,
            neck = shoulder + Vec2(0.005f, -0.045f),
            facing = 1f,
            headUp = Vec2(0f, -1f),
            shoulderCenter = shoulder,
            hipCenter = hip,
            backShoulder = shoulder + Vec2(-0.018f, -0.01f),
            backElbow = elbow + Vec2(0.015f, -0.022f),
            backWrist = backWrist,
            frontShoulder = shoulder,
            frontElbow = elbow,
            frontWrist = wrist,
            backHip = hip,
            backKnee = backKnee,
            backAnkle = backFoot,
            backToe = backFoot + Vec2(0.044f, 0.01f),
            frontHip = hip,
            frontKnee = frontKnee,
            frontAnkle = frontFoot,
            frontToe = frontFoot + Vec2(0.048f, 0.01f),
            muscleTarget = MuscleTarget.REAR_DELTS,
            phaseCue = c.phaseLabel,
            props = listOf(
                ExerciseProp.CableStation(
                    pulleyOrigin = Vec2(0.84f, 0.28f),
                    handlePos = wrist,
                    splitHandlePos = backWrist
                )
            ),
            motionPath = listOf(wristStart, wristEnd)
        )
    }
}
