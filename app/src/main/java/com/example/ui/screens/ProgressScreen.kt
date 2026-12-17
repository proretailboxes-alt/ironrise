package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.WeightLogEntity
import com.example.data.model.RankTier
import com.example.ui.AppUiState
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.RewardBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SmoothProgressBar
import com.example.ui.components.rankAccentColor
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberReward
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun ProgressScreen(
    state: AppUiState.Ready,
    onLogWeight: (Float, String) -> Unit,
    onDeleteWeight: (WeightLogEntity) -> Unit,
    onLogMeasurements: (waist: Float, chest: Float, hips: Float, arms: Float, thighs: Float) -> Unit,
    onDeleteMeasurement: (BodyMeasurementEntity) -> Unit
) {
    var showWeightDialog by remember { mutableStateOf(false) }
    var showMeasurementDialog by remember { mutableStateOf(false) }

    val startWeight = state.weightLogs.firstOrNull()?.weightKg ?: state.profile.weightKg
    val currentWeight = state.profile.weightKg
    val goalWeight = state.profile.goalWeightKg
    val totalGoalDelta = abs(startWeight - goalWeight)
    val coveredDelta = abs(startWeight - currentWeight)
    val weightProgress = when {
        abs(currentWeight - goalWeight) <= 0.1f -> 1f
        totalGoalDelta > 0.1f -> (coveredDelta / totalGoalDelta).coerceIn(0f, 1f)
        else -> 1f
    }

    val activityMap = remember(state.recentActivities) {
        state.recentActivities.associateBy { it.date }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "PROGRESS TRACKER",
                    subtitle = "Weight trend, measurements, workout history, and streaks",
                    trailing = {
                        Button(
                            onClick = { showWeightDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = EmeraldOnPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("log_weight_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Weight", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Weight Goal + Trend Chart Toward Goal
            item {
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CURRENT WEIGHT",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${"%.1f".format(currentWeight)} kg",
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "BMI ${"%.1f".format(state.targets.bmi)} (${state.targets.bmiCategory})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "GOAL WEIGHT",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${"%.1f".format(goalWeight)} kg",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldLight
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothProgressBar(progress = weightProgress, height = 10.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    val diff = currentWeight - goalWeight
                    val diffText = when {
                        abs(diff) < 0.2f -> "Goal weight reached"
                        diff > 0f -> "${"%.1f".format(diff)} kg to goal"
                        else -> "${"%.1f".format(abs(diff))} kg to goal"
                    }
                    Text(
                        text = diffText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WEIGHT TREND TOWARD GOAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Dashed line = Goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberLight
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    WeightTrendChart(
                        logs = state.weightLogs,
                        goalWeight = goalWeight
                    )

                    if (state.weightLogs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "RECENT WEIGHT LOGS",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.weightLogs.takeLast(5).reversed().forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.date} • ${"%.1f".format(entry.weightKg)} kg" +
                                            if (entry.note.isNotBlank()) " (${entry.note})" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (state.weightLogs.size > 1) {
                                        IconButton(onClick = { onDeleteWeight(entry) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete weight log",
                                                tint = TextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Body Measurements
            item {
                SectionHeader(
                    title = "MEASUREMENTS",
                    subtitle = "Track body composition changes in cm",
                    trailing = {
                        OutlinedButton(
                            onClick = { showMeasurementDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("log_measurements_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = EmeraldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Measure", color = EmeraldLight)
                        }
                    }
                )
            }

            item {
                val latest = state.bodyMeasurements.firstOrNull()
                val baseline = state.bodyMeasurements.lastOrNull()
                IronCard {
                    if (latest == null) {
                        Text(
                            text = "No measurements recorded yet. Log waist, chest, hips, arms, and thighs to track recomposition beyond the scale.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        Text(
                            text = "LATEST (${latest.date})",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MeasurementPill("Waist", latest.waistCm, baseline?.waistCm, Modifier.weight(1f))
                            MeasurementPill("Chest", latest.chestCm, baseline?.chestCm, Modifier.weight(1f))
                            MeasurementPill("Hips", latest.hipsCm, baseline?.hipsCm, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MeasurementPill("Arms", latest.armsCm, baseline?.armsCm, Modifier.weight(1f))
                            MeasurementPill("Thighs", latest.thighsCm, baseline?.thighsCm, Modifier.weight(1f))
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        if (state.bodyMeasurements.size > 1) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "HISTORY (${state.bodyMeasurements.size} logs)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            state.bodyMeasurements.take(4).forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${m.date} • W ${m.waistCm.toInt()} / C ${m.chestCm.toInt()} / H ${m.hipsCm.toInt()} cm",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    IconButton(onClick = { onDeleteMeasurement(m) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete measurement",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 28-Day Streak Calendar
            item {
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "STREAK CALENDAR (28 DAYS)",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Current: ${state.profile.currentStreak}d • Best: ${state.profile.bestStreak}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        RewardBadge(
                            text = "${state.profile.currentStreak}d",
                            icon = IronRiseIcons.Flame
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    // 4 rows x 7 columns = 28 days ending today
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (week in 0 until 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val daysAgo = (3 - week) * 7 + (6 - col)
                                    val iso = DateUtils.daysAgoIso(daysAgo)
                                    val entry = activityMap[iso]
                                    val questCount = if (entry == null) 0 else listOf(
                                        entry.workoutDone,
                                        entry.stepsDone,
                                        entry.waterDone,
                                        entry.mealsDone
                                    ).count { it }
                                    val isRestChecked = entry?.restDayDone == true
                                    val isActive = questCount > 0 || isRestChecked
                                    val dayNum = iso.takeLast(2).toIntOrNull()?.toString() ?: ""
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            questCount >= 3 -> EmeraldPrimary
                                            questCount in 1..2 -> EmeraldContainer
                                            isRestChecked -> AmberContainer
                                            else -> CharcoalElevated
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (daysAgo == 0) EmeraldLight
                                            else if (isRestChecked && questCount == 0) AmberReward.copy(alpha = 0.6f)
                                            else CharcoalOutline
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = dayNum,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    questCount >= 3 -> EmeraldOnPrimary
                                                    isRestChecked && questCount == 0 -> AmberLight
                                                    isActive -> TextPrimary
                                                    else -> TextMuted
                                                },
                                                fontWeight = if (daysAgo == 0 || isActive) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(EmeraldPrimary, "Active / Quests")
                        LegendDot(AmberReward, "Rest Day Kept")
                        LegendDot(CharcoalElevated, "No Log")
                    }
                }
            }

            // Workout History
            item {
                val totalMinutes = state.workoutLogs.sumOf { it.durationMinutes }
                SectionHeader(
                    title = "WORKOUT HISTORY",
                    subtitle = "${state.workoutLogs.size} sessions • $totalMinutes total min"
                )
            }

            if (state.workoutLogs.isEmpty()) {
                item {
                    IronCard {
                        Text(
                            text = "No workouts logged yet. Complete a session in the Workout tab to populate your training history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(state.workoutLogs.take(10), key = { it.id }) { log ->
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${log.date} • ${log.durationMinutes} min • +${log.focusArea}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldLight
                                )
                                Text(
                                    text = log.exercisesSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            RewardBadge(text = "+${log.xpEarned} XP")
                        }
                    }
                }
            }

            // Rank Ladder
            item {
                SectionHeader(
                    title = "RANK LADDER",
                    subtitle = "Level up by completing daily quests and workouts"
                )
            }

            item {
                IronCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val currentRank = state.levelProgress.rank
                        RankTier.entries.forEach { tier ->
                            val isCurrent = tier == currentRank
                            val isUnlocked = state.levelProgress.level >= tier.minLevel
                            val tierColor = rankAccentColor(tier)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) tierColor.copy(alpha = 0.14f) else CharcoalElevated,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) tierColor else CharcoalOutline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = IronRiseIcons.Crest,
                                            contentDescription = null,
                                            tint = if (isUnlocked) tierColor else TextMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = tier.label.uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isUnlocked) TextPrimary else TextMuted,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Unlocks at Level ${tier.minLevel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isCurrent -> "CURRENT"
                                            isUnlocked -> "UNLOCKED"
                                            else -> "LOCKED"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            isCurrent -> AmberLight
                                            isUnlocked -> EmeraldLight
                                            else -> TextMuted
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeightDialog) {
        LogWeightDialog(
            currentWeight = currentWeight,
            onDismiss = { showWeightDialog = false },
            onSave = { weight, note ->
                onLogWeight(weight, note)
                showWeightDialog = false
            }
        )
    }

    if (showMeasurementDialog) {
        val latest = state.bodyMeasurements.firstOrNull()
        LogMeasurementsDialog(
            initial = latest,
            onDismiss = { showMeasurementDialog = false },
            onSave = { w, c, h, a, t ->
                onLogMeasurements(w, c, h, a, t)
                showMeasurementDialog = false
            }
        )
    }
}

@Composable
private fun MeasurementPill(
    label: String,
    value: Float,
    baseline: Float?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalOutline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${"%.1f".format(value)} cm",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (baseline != null && abs(value - baseline) >= 0.1f) {
                val delta = value - baseline
                val sign = if (delta > 0) "+" else ""
                Text(
                    text = "$sign${"%.1f".format(delta)} cm",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldLight
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun WeightTrendChart(
    logs: List<WeightLogEntity>,
    goalWeight: Float
) {
    if (logs.size < 2) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = IronRiseIcons.TargetArrow,
                    contentDescription = null,
                    tint = EmeraldLight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Log at least 2 weight entries to visualize your trend line toward ${"%.1f".format(goalWeight)} kg.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        return
    }

    val recent = logs.takeLast(12)
    val minVal = minOf(recent.minOf { it.weightKg }, goalWeight) - 1.5f
    val maxVal = maxOf(recent.maxOf { it.weightKg }, goalWeight) + 1.5f
    val span = (maxVal - minVal).coerceAtLeast(1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .background(CharcoalElevated, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridColor = Color(0xFF2F3944)
            listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Goal dashed reference line
            val goalNorm = (goalWeight - minVal) / span
            val goalY = h - (goalNorm * h * 0.8f + h * 0.1f)
            drawLine(
                color = AmberLight.copy(alpha = 0.8f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )

            val points = recent.mapIndexed { idx, entry ->
                val x = if (recent.size == 1) w / 2f else (idx.toFloat() / (recent.size - 1)) * w
                val normY = (entry.weightKg - minVal) / span
                val y = h - (normY * h * 0.8f + h * 0.1f)
                Offset(x, y)
            }

            val linePath = Path().apply {
                points.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        EmeraldPrimary.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                color = EmeraldLight,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            points.forEach { pt ->
                drawCircle(
                    color = AmberLight,
                    radius = 4.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

@Composable
private fun LogWeightDialog(
    currentWeight: Float,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit
) {
    var weightText by remember { mutableStateOf("%.1f".format(currentWeight)) }
    var note by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = CharcoalOutline,
        focusedLabelColor = EmeraldLight,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = EmeraldPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        titleContentColor = TextPrimary,
        title = {
            Text("LOG WEIGHT", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Morning weigh-in") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = weightText.toFloatOrNull()?.coerceIn(30f, 300f) ?: currentWeight
                    onSave(parsed, note.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Save (+15 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun LogMeasurementsDialog(
    initial: BodyMeasurementEntity?,
    onDismiss: () -> Unit,
    onSave: (Float, Float, Float, Float, Float) -> Unit
) {
    var waistText by remember { mutableStateOf((initial?.waistCm ?: 82f).toString()) }
    var chestText by remember { mutableStateOf((initial?.chestCm ?: 96f).toString()) }
    var hipsText by remember { mutableStateOf((initial?.hipsCm ?: 98f).toString()) }
    var armsText by remember { mutableStateOf((initial?.armsCm ?: 33f).toString()) }
    var thighsText by remember { mutableStateOf((initial?.thighsCm ?: 55f).toString()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = CharcoalOutline,
        focusedLabelColor = EmeraldLight,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = EmeraldPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        titleContentColor = TextPrimary,
        title = {
            Text("LOG MEASUREMENTS (CM)", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Waist") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chestText,
                        onValueChange = { chestText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Chest") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hipsText,
                        onValueChange = { hipsText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Hips") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = armsText,
                        onValueChange = { armsText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Arms") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = thighsText,
                    onValueChange = { thighsText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Thighs") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        waistText.toFloatOrNull() ?: 82f,
                        chestText.toFloatOrNull() ?: 96f,
                        hipsText.toFloatOrNull() ?: 98f,
                        armsText.toFloatOrNull() ?: 33f,
                        thighsText.toFloatOrNull() ?: 55f
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Save (+15 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
