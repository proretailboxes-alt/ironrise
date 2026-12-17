package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberReward
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

private val BackLimbSkin = Color(0xFF566678)
private val BackLimbApparel = Color(0xFF283442)
private val FrontLimbSkin = Color(0xFFE2E8F0)
private val FrontShortsColor = Color(0xFF1F2B37)
private val TorsoJerseyDark = Color(0xFF1A2633)
private val TorsoJerseyHighlight = Color(0xFF2A3E52)
private val ShoeSoleColor = Color(0xFFCBD5E1)
private val SteelColor = Color(0xFF5C6B7A)
private val SteelLightColor = Color(0xFF94A3B8)
private val PadColor = Color(0xFF2B3440)
private val HairColor = Color(0xFF121A24)

fun DrawScope.drawAthleteStage(pose: AthletePose, showFormDetails: Boolean) {
    val w = size.width
    val h = size.height
    val scale = min(w, h)
    val ox = (w - scale) / 2f
    val oy = (h - scale) / 2f

    fun pt(v: Vec2): Offset = v.toOffset(ox, oy, scale)

    // Subtle radial gym spotlight behind athlete
    val spotlightCenter = pt(lerpVec2(pose.hipCenter, pose.shoulderCenter, 0.45f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                EmeraldPrimary.copy(alpha = 0.16f + pose.breathPulse * 0.05f),
                Color.Transparent
            ),
            center = spotlightCenter,
            radius = scale * 0.48f
        ),
        radius = scale * 0.48f,
        center = spotlightCenter
    )

    // Gym floor baseline spanning full stage width
    val floorY = oy + 0.875f * scale
    drawLine(
        color = CharcoalOutline,
        start = Offset(0f, floorY),
        end = Offset(w, floorY),
        strokeWidth = (scale * 0.012f).coerceIn(1.5f, 3f),
        cap = StrokeCap.Round
    )

    if (showFormDetails) {
        for (i in 1..7) {
            val tx = (w / 8f) * i
            drawLine(
                color = CharcoalOutline.copy(alpha = 0.42f),
                start = Offset(tx, floorY + 2f),
                end = Offset(tx, floorY + (scale * 0.022f)),
                strokeWidth = 1.5f
            )
        }
    }

    // 1. Background props (mats, benches, racks, machines)
    pose.props.forEach { prop ->
        drawBackgroundProp(prop, ox, oy, scale, w, floorY)
    }

    // 2. Neutral spine alignment guide & exact rep motion trajectory
    if (showFormDetails && pose.spineGuide != null) {
        val (gStart, gEnd) = pose.spineGuide
        drawLine(
            color = EmeraldLight.copy(alpha = 0.42f),
            start = pt(gStart),
            end = pt(gEnd),
            strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f),
            cap = StrokeCap.Round
        )
    }
    if (showFormDetails && pose.motionPath.size >= 2) {
        val trailPath = Path().apply {
            val first = pt(pose.motionPath.first())
            moveTo(first.x, first.y)
            for (i in 1 until pose.motionPath.size) {
                val p = pt(pose.motionPath[i])
                lineTo(p.x, p.y)
            }
        }
        drawPath(
            path = trailPath,
            color = AmberLight.copy(alpha = 0.42f),
            style = Stroke(
                width = (scale * 0.008f).coerceIn(1.5f, 2.5f),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                cap = StrokeCap.Round
            )
        )
    }

    // 3. Target muscle activation glow
    drawMuscleActivationGlow(pose, ::pt, scale)

    // 4. Back leg & back arm (muted depth tone for 2.5D separation)
    drawAthleticLeg(
        hip = pose.backHip,
        knee = pose.backKnee,
        ankle = pose.backAnkle,
        toe = pose.backToe,
        isForeground = false,
        pt = ::pt,
        scale = scale
    )
    drawAthleticArm(
        shoulder = pose.backShoulder,
        elbow = pose.backElbow,
        wrist = pose.backWrist,
        isForeground = false,
        pt = ::pt,
        scale = scale
    )

    // 5. Sculpted athletic torso
    drawAthleticTorso(pose, ::pt, scale)

    // 6. Oriented head, neck, hair cap & emerald headband
    drawAthleticHead(pose, ::pt, scale)

    // 7. Front leg & front arm (bright crisp foreground)
    drawAthleticLeg(
        hip = pose.frontHip,
        knee = pose.frontKnee,
        ankle = pose.frontAnkle,
        toe = pose.frontToe,
        isForeground = true,
        pt = ::pt,
        scale = scale
    )
    drawAthleticArm(
        shoulder = pose.frontShoulder,
        elbow = pose.frontElbow,
        wrist = pose.frontWrist,
        isForeground = true,
        pt = ::pt,
        scale = scale
    )

    // 8. Foreground held equipment (dumbbells, cable bars, machine handles, sled)
    pose.props.forEach { prop ->
        drawForegroundProp(prop, ::pt, scale)
    }
}

private fun DrawScope.drawMuscleActivationGlow(
    pose: AthletePose,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    val focusPoint = when (pose.muscleTarget) {
        MuscleTarget.CHEST_TRICEPS -> lerpVec2(pose.shoulderCenter, pose.hipCenter, 0.28f)
        MuscleTarget.SHOULDERS -> pose.shoulderCenter
        MuscleTarget.BACK_LATS -> lerpVec2(pose.shoulderCenter, pose.hipCenter, 0.36f)
        MuscleTarget.REAR_DELTS -> pose.shoulderCenter
        MuscleTarget.GLUTES_HAMS -> lerpVec2(pose.hipCenter, pose.frontKnee, 0.28f)
        MuscleTarget.QUADS_GLUTES -> lerpVec2(pose.hipCenter, pose.frontKnee, 0.55f)
        MuscleTarget.ABS_CORE -> lerpVec2(pose.shoulderCenter, pose.hipCenter, 0.62f)
        MuscleTarget.CARDIO_FULL -> lerpVec2(pose.shoulderCenter, pose.hipCenter, 0.45f)
    }
    val glowCenter = pt(focusPoint)
    val glowRadius = scale * 0.135f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AmberReward.copy(alpha = 0.26f),
                EmeraldPrimary.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = glowCenter,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = glowCenter
    )
}

private fun DrawScope.drawBackgroundProp(
    prop: ExerciseProp,
    ox: Float,
    oy: Float,
    scale: Float,
    canvasW: Float,
    floorY: Float
) {
    fun pt(v: Vec2) = v.toOffset(ox, oy, scale)
    val frameStroke = (scale * 0.020f).coerceIn(2f, 5f)

    when (prop) {
        ExerciseProp.FloorMat -> {
            val matLeft = ox + scale * 0.06f
            val matWidth = scale * 0.88f
            val matTop = floorY - scale * 0.020f
            drawRoundRect(
                color = EmeraldContainer.copy(alpha = 0.75f),
                topLeft = Offset(matLeft, matTop),
                size = Size(matWidth, scale * 0.020f),
                cornerRadius = CornerRadius(scale * 0.008f, scale * 0.008f)
            )
            drawLine(
                color = EmeraldPrimary.copy(alpha = 0.55f),
                start = Offset(matLeft + 4f, matTop),
                end = Offset(matLeft + matWidth - 4f, matTop),
                strokeWidth = (scale * 0.006f).coerceIn(1f, 2f)
            )
        }

        is ExerciseProp.PlyoBox -> {
            val left = ox + prop.leftX * scale
            val right = ox + prop.rightX * scale
            val top = oy + prop.topY * scale
            drawRoundRect(
                color = PadColor,
                topLeft = Offset(left, top),
                size = Size(right - left, floorY - top),
                cornerRadius = CornerRadius(scale * 0.015f, scale * 0.015f)
            )
            drawRoundRect(
                color = SteelColor,
                topLeft = Offset(left, top),
                size = Size(right - left, scale * 0.032f),
                cornerRadius = CornerRadius(scale * 0.012f, scale * 0.012f)
            )
            drawLine(
                color = EmeraldPrimary.copy(alpha = 0.55f),
                start = Offset(left + 3f, top),
                end = Offset(right - 3f, top),
                strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f)
            )
        }

        is ExerciseProp.FlatBench -> {
            val cx = ox + prop.centerX * scale
            val topY = oy + prop.topY * scale
            val bw = scale * prop.width
            drawLine(
                color = SteelColor,
                start = Offset(cx - bw * 0.34f, topY + scale * 0.03f),
                end = Offset(cx - bw * 0.38f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = Offset(cx + bw * 0.34f, topY + scale * 0.03f),
                end = Offset(cx + bw * 0.38f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = PadColor,
                topLeft = Offset(cx - bw * 0.5f, topY),
                size = Size(bw, scale * 0.042f),
                cornerRadius = CornerRadius(scale * 0.014f, scale * 0.014f)
            )
        }

        is ExerciseProp.InclineBench -> {
            val benchBase = pt(prop.basePos)
            val benchTop = pt(prop.topPos)
            drawLine(
                color = SteelColor,
                start = benchTop + Offset(-scale * 0.02f, scale * 0.02f),
                end = Offset(benchTop.x - scale * 0.02f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = benchBase + Offset(scale * 0.02f, scale * 0.02f),
                end = Offset(benchBase.x + scale * 0.02f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = PadColor,
                start = benchBase,
                end = benchTop,
                strokeWidth = (scale * 0.056f).coerceIn(5f, 14f),
                cap = StrokeCap.Round
            )
        }

        is ExerciseProp.LatPulldownStation -> {
            val seatPt = pt(Vec2(prop.seatX, 0.67f))
            val leftTowerX = ox + scale * 0.22f
            val rightTowerX = ox + scale * 0.78f
            val topY = oy + scale * 0.08f
            // Overhead gantry frame
            drawLine(
                color = SteelColor,
                start = Offset(leftTowerX, floorY),
                end = Offset(leftTowerX, topY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = Offset(rightTowerX, floorY),
                end = Offset(rightTowerX, topY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = Offset(leftTowerX, topY),
                end = Offset(rightTowerX, topY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            // Center cable wire
            val barPt = pt(prop.barCenter)
            drawLine(
                color = SteelLightColor,
                start = Offset(barPt.x, topY),
                end = barPt,
                strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f)
            )
            // Bench seat + twin knee pads
            drawRoundRect(
                color = PadColor,
                topLeft = Offset(seatPt.x - scale * 0.11f, seatPt.y),
                size = Size(scale * 0.22f, scale * 0.042f),
                cornerRadius = CornerRadius(scale * 0.015f, scale * 0.015f)
            )
            drawLine(
                color = SteelColor,
                start = Offset(seatPt.x, seatPt.y + scale * 0.042f),
                end = Offset(seatPt.x, floorY),
                strokeWidth = frameStroke
            )
            // Knee roller pads
            drawRoundRect(
                color = PadColor,
                topLeft = pt(Vec2(prop.seatX - 0.12f, 0.59f)),
                size = Size(scale * 0.24f, scale * 0.036f),
                cornerRadius = CornerRadius(scale * 0.018f, scale * 0.018f)
            )
        }

        is ExerciseProp.ChestPressMachine -> {
            val seatPt = pt(Vec2(prop.seatX, 0.67f))
            val backBottom = pt(Vec2(prop.seatX - 0.04f, 0.66f))
            val backTop = pt(Vec2(prop.seatX - 0.06f, 0.36f))
            val pivot = pt(Vec2(prop.seatX + 0.10f, 0.20f))
            val handle = pt(prop.handlePos)
            // Machine frame & overhead pivot lever arm
            drawLine(
                color = SteelColor,
                start = Offset(backTop.x - scale * 0.04f, floorY),
                end = Offset(backTop.x - scale * 0.04f, pivot.y),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = Offset(backTop.x - scale * 0.04f, pivot.y),
                end = pivot,
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelLightColor,
                start = pivot,
                end = handle,
                strokeWidth = (scale * 0.016f).coerceIn(2f, 4.5f),
                cap = StrokeCap.Round
            )
            drawCircle(color = AmberReward, radius = scale * 0.018f, center = pivot)
            // Backrest + seat pad
            drawLine(
                color = PadColor,
                start = backBottom,
                end = backTop,
                strokeWidth = (scale * 0.052f).coerceIn(5f, 12f),
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = PadColor,
                topLeft = Offset(seatPt.x - scale * 0.08f, seatPt.y),
                size = Size(scale * 0.20f, scale * 0.042f),
                cornerRadius = CornerRadius(scale * 0.012f, scale * 0.012f)
            )
            drawLine(
                color = SteelColor,
                start = Offset(seatPt.x - scale * 0.04f, seatPt.y),
                end = Offset(seatPt.x - scale * 0.04f, floorY),
                strokeWidth = frameStroke
            )
        }

        is ExerciseProp.CableStation -> {
            val pulley = pt(prop.pulleyOrigin)
            val handle = pt(prop.handlePos)
            val postX = pulley.x + scale * 0.045f
            drawLine(
                color = SteelColor,
                start = Offset(postX, floorY),
                end = Offset(postX, oy + scale * 0.14f),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawCircle(color = SteelLightColor, radius = scale * 0.022f, center = pulley)
            drawLine(
                color = SteelLightColor,
                start = pulley,
                end = handle,
                strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f)
            )
            if (prop.splitHandlePos != null) {
                drawLine(
                    color = SteelLightColor,
                    start = lerpOffset(pulley, handle, 0.72f),
                    end = pt(prop.splitHandlePos),
                    strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f)
                )
            }
        }

        is ExerciseProp.LegPressSled -> {
            val backBot = pt(Vec2(prop.seatX + 0.07f, 0.72f))
            val backTop = pt(Vec2(prop.seatX - 0.09f, 0.49f))
            drawLine(
                color = SteelColor,
                start = backBot,
                end = Offset(backBot.x, floorY),
                strokeWidth = frameStroke
            )
            drawLine(
                color = SteelColor,
                start = backBot,
                end = pt(Vec2(0.86f, 0.34f)),
                strokeWidth = (scale * 0.015f).coerceIn(2f, 4f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = PadColor,
                start = backBot,
                end = backTop,
                strokeWidth = (scale * 0.056f).coerceIn(6f, 14f),
                cap = StrokeCap.Round
            )
        }

        is ExerciseProp.RowRackBar -> {
            val bar = pt(prop.barPos)
            // Twin sturdy upright posts + horizontal barbell
            drawLine(
                color = SteelColor,
                start = Offset(bar.x - scale * 0.03f, bar.y),
                end = Offset(bar.x - scale * 0.03f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = Offset(bar.x + scale * 0.03f, bar.y),
                end = Offset(bar.x + scale * 0.03f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = AmberLight,
                start = Offset(bar.x - scale * 0.07f, bar.y),
                end = Offset(bar.x + scale * 0.07f, bar.y),
                strokeWidth = (scale * 0.020f).coerceIn(2.5f, 5f),
                cap = StrokeCap.Round
            )
        }

        is ExerciseProp.ErgRower -> {
            val railStart = pt(Vec2(0.18f, 0.74f))
            val railEnd = pt(Vec2(0.80f, 0.74f))
            drawLine(
                color = SteelColor,
                start = Offset(railStart.x + scale * 0.04f, railStart.y),
                end = Offset(railStart.x + scale * 0.04f, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SteelColor,
                start = railStart,
                end = railEnd,
                strokeWidth = (scale * 0.020f).coerceIn(2f, 5f),
                cap = StrokeCap.Round
            )
            val wheelCenter = pt(Vec2(0.82f, 0.62f))
            drawLine(
                color = SteelColor,
                start = wheelCenter,
                end = Offset(wheelCenter.x, floorY),
                strokeWidth = frameStroke,
                cap = StrokeCap.Round
            )
            drawCircle(color = PadColor, radius = scale * 0.09f, center = wheelCenter)
            drawCircle(
                color = EmeraldPrimary.copy(alpha = 0.7f),
                radius = scale * 0.09f,
                center = wheelCenter,
                style = Stroke(width = (scale * 0.01f).coerceIn(1.5f, 3f))
            )
            val seatPt = pt(Vec2(prop.seatX, 0.715f))
            drawRoundRect(
                color = PadColor,
                topLeft = Offset(seatPt.x - scale * 0.055f, seatPt.y),
                size = Size(scale * 0.11f, scale * 0.03f),
                cornerRadius = CornerRadius(scale * 0.01f, scale * 0.01f)
            )
            drawLine(
                color = SteelLightColor,
                start = wheelCenter + Offset(-scale * 0.06f, -scale * 0.04f),
                end = pt(prop.handlePos),
                strokeWidth = (scale * 0.007f).coerceIn(1.2f, 2f)
            )
        }

        is ExerciseProp.Dumbbell,
        is ExerciseProp.PunchBurst -> Unit
    }
    drawLine(
        color = Color.Transparent,
        start = Offset(0f, floorY),
        end = Offset(canvasW, floorY),
        strokeWidth = 0.5f
    )
}

private fun DrawScope.drawForegroundProp(
    prop: ExerciseProp,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    when (prop) {
        is ExerciseProp.Dumbbell -> {
            drawSingleDumbbell(pt(prop.handPos), prop.vertical, scale, isForeground = true)
            if (prop.secondHandPos != null) {
                drawSingleDumbbell(pt(prop.secondHandPos), prop.vertical, scale, isForeground = false)
            }
        }

        is ExerciseProp.LatPulldownStation -> {
            val left = pt(prop.leftGrip)
            val right = pt(prop.rightGrip)
            val center = pt(prop.barCenter)
            val barPath = Path().apply {
                moveTo(left.x - scale * 0.025f, left.y + scale * 0.012f)
                lineTo(left.x, left.y)
                lineTo(center.x, center.y)
                lineTo(right.x, right.y)
                lineTo(right.x + scale * 0.025f, right.y + scale * 0.012f)
            }
            drawPath(
                path = barPath,
                color = AmberLight,
                style = Stroke(
                    width = (scale * 0.018f).coerceIn(2f, 4.5f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        is ExerciseProp.ChestPressMachine -> {
            val handle = pt(prop.handlePos)
            drawLine(
                color = AmberLight,
                start = handle + Offset(0f, -scale * 0.036f),
                end = handle + Offset(0f, scale * 0.036f),
                strokeWidth = (scale * 0.020f).coerceIn(2f, 5f),
                cap = StrokeCap.Round
            )
        }

        is ExerciseProp.CableStation -> {
            val h1 = pt(prop.handlePos)
            drawCircle(color = AmberLight, radius = scale * 0.018f, center = h1)
            if (prop.splitHandlePos != null) {
                drawCircle(color = AmberReward, radius = scale * 0.016f, center = pt(prop.splitHandlePos))
            }
        }

        is ExerciseProp.LegPressSled -> {
            val plate = pt(prop.footPlateCenter)
            drawLine(
                color = SteelLightColor,
                start = plate + Offset(scale * 0.02f, -scale * 0.11f),
                end = plate + Offset(scale * 0.02f, scale * 0.045f),
                strokeWidth = (scale * 0.032f).coerceIn(4f, 9f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = AmberReward,
                radius = scale * 0.044f,
                center = plate + Offset(scale * 0.068f, -scale * 0.035f)
            )
            drawCircle(
                color = CharcoalOutline,
                radius = scale * 0.014f,
                center = plate + Offset(scale * 0.068f, -scale * 0.035f)
            )
        }

        is ExerciseProp.ErgRower -> {
            val handle = pt(prop.handlePos)
            drawLine(
                color = AmberLight,
                start = handle + Offset(0f, -scale * 0.025f),
                end = handle + Offset(0f, scale * 0.025f),
                strokeWidth = (scale * 0.016f).coerceIn(2f, 4f),
                cap = StrokeCap.Round
            )
        }

        is ExerciseProp.PunchBurst -> {
            val origin = pt(prop.origin)
            drawLine(
                color = AmberLight.copy(alpha = 0.72f),
                start = origin,
                end = origin + Offset(scale * 0.055f, 0f),
                strokeWidth = (scale * 0.008f).coerceIn(1.5f, 2.5f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = EmeraldLight.copy(alpha = 0.5f),
                start = origin + Offset(-scale * 0.01f, -scale * 0.018f),
                end = origin + Offset(scale * 0.04f, -scale * 0.025f),
                strokeWidth = (scale * 0.006f).coerceIn(1.2f, 2f),
                cap = StrokeCap.Round
            )
        }

        else -> Unit
    }
}

private fun DrawScope.drawSingleDumbbell(
    center: Offset,
    vertical: Boolean,
    scale: Float,
    isForeground: Boolean
) {
    val barColor = if (isForeground) SteelLightColor else SteelColor
    val plateColor = if (isForeground) AmberReward else AmberReward.copy(alpha = 0.65f)
    val plateWidth = scale * 0.026f
    val plateHeight = scale * 0.058f
    val span = scale * 0.032f

    if (vertical) {
        drawLine(
            color = barColor,
            start = center + Offset(0f, -span),
            end = center + Offset(0f, span),
            strokeWidth = (scale * 0.014f).coerceIn(2f, 3.5f)
        )
        drawRoundRect(
            color = plateColor,
            topLeft = center + Offset(-plateHeight * 0.5f, -span - plateWidth * 0.6f),
            size = Size(plateHeight, plateWidth),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = plateColor,
            topLeft = center + Offset(-plateHeight * 0.5f, span - plateWidth * 0.4f),
            size = Size(plateHeight, plateWidth),
            cornerRadius = CornerRadius(4f, 4f)
        )
    } else {
        drawLine(
            color = barColor,
            start = center + Offset(-span, 0f),
            end = center + Offset(span, 0f),
            strokeWidth = (scale * 0.014f).coerceIn(2f, 3.5f)
        )
        drawRoundRect(
            color = plateColor,
            topLeft = center + Offset(-span - plateWidth * 0.6f, -plateHeight * 0.5f),
            size = Size(plateWidth, plateHeight),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = plateColor,
            topLeft = center + Offset(span - plateWidth * 0.4f, -plateHeight * 0.5f),
            size = Size(plateWidth, plateHeight),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

private fun DrawScope.drawAthleticTorso(
    pose: AthletePose,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    val s = pt(pose.shoulderCenter)
    val h = pt(pose.hipCenter)
    val dir = s - h
    val len = hypot(dir.x, dir.y).coerceAtLeast(1f)
    val perp = Offset(-dir.y / len, dir.x / len)

    val isFrontView = pose.facing == 0f
    val shoulderHalf = scale * (if (isFrontView) pose.frontViewTorsoWidth else 0.056f)
    val waistHalf = scale * (if (isFrontView) pose.frontViewTorsoWidth * 0.68f else 0.041f)
    val chestHalf = scale * (if (isFrontView) pose.frontViewTorsoWidth * 0.94f else 0.054f)

    val sLeft = s - perp * shoulderHalf
    val sRight = s + perp * shoulderHalf
    val chestLeft = lerpOffset(s, h, 0.34f) - perp * chestHalf
    val chestRight = lerpOffset(s, h, 0.34f) + perp * chestHalf
    val hRight = h + perp * waistHalf
    val hLeft = h - perp * waistHalf

    // Organic sculpted torso silhouette with rounded deltoid cap & V-taper
    val torsoPath = Path().apply {
        moveTo(sLeft.x, sLeft.y)
        quadraticTo(s.x, s.y - scale * 0.015f, sRight.x, sRight.y)
        quadraticTo(chestRight.x, chestRight.y, hRight.x, hRight.y)
        lineTo(hLeft.x, hLeft.y)
        quadraticTo(chestLeft.x, chestLeft.y, sLeft.x, sLeft.y)
        close()
    }
    drawPath(
        path = torsoPath,
        brush = Brush.linearGradient(
            colors = listOf(TorsoJerseyHighlight, TorsoJerseyDark),
            start = s,
            end = h
        )
    )
    drawPath(
        path = torsoPath,
        color = EmeraldPrimary.copy(alpha = 0.55f),
        style = Stroke(width = (scale * 0.008f).coerceIn(1f, 2f), join = StrokeJoin.Round)
    )

    // Emerald compression jersey seam across upper chest
    drawLine(
        color = EmeraldLight.copy(alpha = 0.78f),
        start = lerpOffset(sLeft, hLeft, 0.24f),
        end = lerpOffset(sRight, hRight, 0.24f),
        strokeWidth = (scale * 0.01f).coerceIn(1.2f, 2.5f),
        cap = StrokeCap.Round
    )

    // Amber RPG champion waistband
    drawLine(
        color = AmberReward,
        start = hLeft,
        end = hRight,
        strokeWidth = (scale * 0.016f).coerceIn(2f, 4f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawAthleticHead(
    pose: AthletePose,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    val neckStart = pt(pose.neck)
    val headCenter = pt(pose.head)
    val headRadius = scale * 0.055f

    // Neck
    drawTaperedLimb(
        a = pt(pose.shoulderCenter),
        b = headCenter,
        rStart = scale * 0.025f,
        rEnd = scale * 0.020f,
        color = FrontLimbSkin
    )

    // Head base
    drawCircle(
        color = FrontLimbSkin,
        radius = headRadius,
        center = headCenter
    )

    // Compute true oriented head coordinate basis (crown direction = headUp)
    val upVec = pose.headUp.normalized()
    val upScreen = Offset(upVec.x, upVec.y)
    // Angle of crown direction in Android Canvas degrees (0 = right, -90 = up, +90 = down)
    val crownDeg = Math.toDegrees(atan2(upScreen.y.toDouble(), upScreen.x.toDouble())).toFloat()

    // Hair cap centered around the crown & back of head
    val hairCenterAngle = if (pose.facing == 0f) {
        crownDeg
    } else {
        // Shift hair slightly toward back of head away from facing direction
        val gaze = pose.eyeDirection ?: Vec2(pose.facing, 0f)
        val backVec = (upVec * 0.85f) - (gaze.normalized() * 0.55f)
        Math.toDegrees(atan2(backVec.y.toDouble(), backVec.x.toDouble())).toFloat()
    }
    drawArc(
        color = HairColor,
        startAngle = hairCenterAngle - 75f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headRadius * 0.90f, headCenter.y - headRadius * 0.90f),
        size = Size(headRadius * 1.80f, headRadius * 1.80f),
        style = Stroke(width = headRadius * 0.42f, cap = StrokeCap.Round)
    )

    // Rotated emerald sweatband perpendicular to headUp
    val rightPerp = Offset(-upScreen.y, upScreen.x)
    val bandCenter = headCenter + upScreen * (headRadius * 0.28f)
    val bandHalf = headRadius * 0.88f
    drawLine(
        color = EmeraldPrimary,
        start = bandCenter - rightPerp * bandHalf,
        end = bandCenter + rightPerp * bandHalf,
        strokeWidth = (scale * 0.014f).coerceIn(1.8f, 3.5f),
        cap = StrokeCap.Round
    )

    // Eye / visor dot aligned with true gaze direction
    if (pose.facing != 0f || pose.eyeDirection != null) {
        val gaze = (pose.eyeDirection ?: Vec2(pose.facing, 0f)).normalized()
        val eyePos = headCenter + Offset(gaze.x, gaze.y) * (headRadius * 0.46f) - upScreen * (headRadius * 0.06f)
        drawCircle(
            color = TorsoJerseyDark,
            radius = (scale * 0.008f).coerceIn(1.2f, 2.5f),
            center = eyePos
        )
    } else {
        // Front view: twin subtle athletic visor eyes
        val eyeY = headCenter - upScreen * (headRadius * 0.05f)
        drawCircle(
            color = TorsoJerseyDark,
            radius = (scale * 0.0065f).coerceIn(1f, 2f),
            center = eyeY - rightPerp * (headRadius * 0.30f)
        )
        drawCircle(
            color = TorsoJerseyDark,
            radius = (scale * 0.0065f).coerceIn(1f, 2f),
            center = eyeY + rightPerp * (headRadius * 0.30f)
        )
    }
    // Keep neckStart referenced smoothly
    drawCircle(color = FrontLimbSkin, radius = scale * 0.014f, center = neckStart)
}

private fun DrawScope.drawAthleticArm(
    shoulder: Vec2,
    elbow: Vec2,
    wrist: Vec2,
    isForeground: Boolean,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    val s = pt(shoulder)
    val e = pt(elbow)
    val w = pt(wrist)
    val sleeveColor = if (isForeground) TorsoJerseyHighlight else BackLimbApparel
    val skinColor = if (isForeground) FrontLimbSkin else BackLimbSkin

    // Deltoid shoulder cap + short jersey sleeve
    val sleeveMid = lerpOffset(s, e, 0.44f)
    drawTaperedLimb(s, sleeveMid, scale * 0.032f, scale * 0.027f, sleeveColor)
    // Bicep/tricep lower half
    drawTaperedLimb(sleeveMid, e, scale * 0.026f, scale * 0.021f, skinColor)
    // Forearm taper
    drawTaperedLimb(e, w, scale * 0.022f, scale * 0.015f, skinColor)
    // Elbow joint + athletic emerald wristband + hand
    drawCircle(color = skinColor, radius = scale * 0.020f, center = e)
    drawCircle(
        color = if (isForeground) EmeraldPrimary else EmeraldContainer,
        radius = scale * 0.016f,
        center = lerpOffset(e, w, 0.88f)
    )
    drawCircle(color = skinColor, radius = scale * 0.020f, center = w)
}

private fun DrawScope.drawAthleticLeg(
    hip: Vec2,
    knee: Vec2,
    ankle: Vec2,
    toe: Vec2,
    isForeground: Boolean,
    pt: (Vec2) -> Offset,
    scale: Float
) {
    val h = pt(hip)
    val k = pt(knee)
    val a = pt(ankle)
    val t = pt(toe)
    val shortsColor = if (isForeground) FrontShortsColor else BackLimbApparel
    val legColor = if (isForeground) FrontLimbSkin else BackLimbSkin
    val shoeColor = if (isForeground) TextPrimary else TextSecondary

    // Thigh: athletic shorts upper 62%, tapered quad below
    val shortsEnd = lerpOffset(h, k, 0.62f)
    drawTaperedLimb(h, shortsEnd, scale * 0.044f, scale * 0.035f, shortsColor)
    drawTaperedLimb(shortsEnd, k, scale * 0.033f, scale * 0.026f, legColor)

    // Calf taper
    drawTaperedLimb(k, a, scale * 0.027f, scale * 0.017f, legColor)
    drawCircle(color = legColor, radius = scale * 0.025f, center = k)

    // Athletic sneaker: wedge body + crisp flat sole
    drawTaperedLimb(a, t, scale * 0.021f, scale * 0.013f, shoeColor)
    drawLine(
        color = if (isForeground) EmeraldPrimary else ShoeSoleColor.copy(alpha = 0.55f),
        start = a + Offset(0f, scale * 0.016f),
        end = t + Offset(0f, scale * 0.011f),
        strokeWidth = (scale * 0.009f).coerceIn(1.5f, 3f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawTaperedLimb(
    a: Offset,
    b: Offset,
    rStart: Float,
    rEnd: Float,
    color: Color
) {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    val path = Path().apply {
        moveTo(a.x + nx * rStart, a.y + ny * rStart)
        lineTo(b.x + nx * rEnd, b.y + ny * rEnd)
        lineTo(b.x - nx * rEnd, b.y - ny * rEnd)
        lineTo(a.x - nx * rStart, a.y - ny * rStart)
        close()
    }
    drawPath(path = path, color = color)
    drawCircle(color = color, radius = rStart, center = a)
    drawCircle(color = color, radius = rEnd, center = b)
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
