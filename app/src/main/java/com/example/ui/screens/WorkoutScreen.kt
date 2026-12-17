package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.ExerciseDefinition
import com.example.data.ExerciseLibrary
import com.example.data.RpgEngine
import com.example.data.WeeklyDayPlan
import com.example.data.model.EquipmentType
import com.example.data.model.ExerciseCategory
import com.example.data.model.StatAttribute
import com.example.data.model.WorkoutFeedback
import com.example.ui.AppUiState
import com.example.ui.components.ExerciseIllustration
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.RewardBadge
import com.example.ui.components.SectionHeader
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutScreen(
    state: AppUiState.Ready,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    onCompleteWorkoutSession: (WeeklyDayPlan, Int, Int, Int, WorkoutFeedback) -> Unit,
    onCompleteQuickExercise: (ExerciseDefinition, Int, Int, WorkoutFeedback) -> Unit,
    onCompleteRestDay: () -> Unit,
    onReduceDifficulty: () -> Unit,
    onLogCustomWorkout: (String, StatAttribute, Int, String) -> Unit
) {
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Weekly Plan, 1 = Exercise Library
    var activeLibraryCategory by remember { mutableStateOf<ExerciseCategory?>(null) }
    var inspectedExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }
    var activePlayerPlan by remember { mutableStateOf<WeeklyDayPlan?>(null) }
    var quickDrillExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val todayWeekday = remember { DateUtils.todayWeekdayIndex() }
    val selectedPlan = state.weeklyPlan.getOrNull(selectedDayIndex.coerceIn(0, 6))
        ?: state.weeklyPlan.firstOrNull()

    val difficultyLabel = when {
        state.profile.difficultyModifier > 0 -> "Difficulty +${state.profile.difficultyModifier}"
        state.profile.difficultyModifier < 0 -> "Difficulty ${state.profile.difficultyModifier} (Eased)"
        else -> "Standard Pace"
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
                    title = "WORKOUT HUB",
                    subtitle = "${EquipmentType.fromName(state.profile.equipment).label} • ${state.profile.daysPerWeek} days/wk • $difficultyLabel",
                    trailing = {
                        OutlinedButton(
                            onClick = { showCustomDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("custom_workout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = EmeraldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom", color = EmeraldLight)
                        }
                    }
                )
            }

            // Segmented Switch: Weekly Plan vs Exercise Library
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Weekly Plan", "Exercise Library").forEachIndexed { idx, label ->
                        val selected = activeSubTab == idx
                        Surface(
                            onClick = { activeSubTab = idx },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("workout_subtab_$idx"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) EmeraldPrimary else CharcoalCard,
                            border = BorderStroke(
                                1.dp,
                                if (selected) EmeraldLight else CharcoalOutline
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) EmeraldOnPrimary else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (activeSubTab == 0) {
                // 7-Day Weekly Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.weeklyPlan.forEach { dayPlan ->
                            val isSelected = dayPlan.dayIndex == selectedDayIndex
                            val isToday = dayPlan.dayIndex == todayWeekday
                            Surface(
                                onClick = { onSelectDay(dayPlan.dayIndex) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("week_day_${dayPlan.dayIndex}"),
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> EmeraldContainer
                                    else -> CharcoalCard
                                },
                                border = BorderStroke(
                                    width = if (isSelected || isToday) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> EmeraldPrimary
                                        isToday -> AmberReward.copy(alpha = 0.7f)
                                        else -> CharcoalOutline
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = dayPlan.dayLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) EmeraldLight else TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (dayPlan.isRestDay) "Rest" else "Train",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dayPlan.isRestDay) AmberLight else TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Day Plan Detail
                if (selectedPlan != null) {
                    if (selectedPlan.isRestDay) {
                        item {
                            val restDone = state.todayActivity.restDayDone
                            IronCard(borderColor = AmberReward.copy(alpha = 0.5f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selectedPlan.dayLabel.uppercase()} • RECOVERY",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AmberLight
                                        )
                                        Text(
                                            text = selectedPlan.title.uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = TextPrimary
                                        )
                                    }
                                    RewardBadge(text = "+${RpgEngine.REST_DAY_XP} XP")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Rest days keep your streak intact while your muscles rebuild. No punishment exercises if you miss a training day.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "OPTIONAL RECOVERY STRETCHES",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldLight
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                selectedPlan.cooldowns.forEach { stretch ->
                                    Text(
                                        text = "• ${stretch.name} (${stretch.durationLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onCompleteRestDay,
                                    enabled = !restDone,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("complete_rest_day_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberReward,
                                        contentColor = CharcoalCard,
                                        disabledContainerColor = CharcoalElevated,
                                        disabledContentColor = EmeraldLight
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (restDone) {
                                            "Rest Day Checked In (Streak Protected)"
                                        } else {
                                            "Complete Rest Day (+${RpgEngine.REST_DAY_XP} XP)"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            IronCard(borderColor = EmeraldPrimary.copy(alpha = 0.55f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selectedPlan.dayLabel.uppercase()} • ${selectedPlan.focusArea.label.uppercase()} FOCUS",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldLight
                                        )
                                        Text(
                                            text = selectedPlan.title.uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${selectedPlan.durationMinutes} min • Warm-up + ${selectedPlan.exercises.size} drills + Cool-down",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    RewardBadge(text = "+${selectedPlan.xpReward} XP")
                                }

                                if (!state.profile.injuries.equals("None", ignoreCase = true)) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Injury-safe plan adapted for: ${state.profile.injuries}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberLight
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Pain safety banner
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AmberContainer.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = AmberLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Stop immediately if you feel sharp pain. Missed days never add penalty exercises.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "WARM-UP (${selectedPlan.warmups.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldLight
                                )
                                selectedPlan.warmups.forEach { prep ->
                                    Text(
                                        text = "• ${prep.name} (${prep.durationLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "EXERCISES",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldLight
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    selectedPlan.exercises.forEach { planned ->
                                        Surface(
                                            onClick = { inspectedExercise = planned.definition },
                                            shape = RoundedCornerShape(14.dp),
                                            color = CharcoalElevated,
                                            border = BorderStroke(1.dp, CharcoalOutline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ExerciseIllustration(
                                                    category = planned.definition.category,
                                                    exerciseId = planned.definition.id,
                                                    animate = true,
                                                    modifier = Modifier.size(60.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = planned.definition.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "${planned.targetLabel} • Rest ${planned.restSeconds}s",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = EmeraldLight
                                                    )
                                                    Text(
                                                        text = "Tap for instructions",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "COOL-DOWN (${selectedPlan.cooldowns.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldLight
                                )
                                selectedPlan.cooldowns.forEach { prep ->
                                    Text(
                                        text = "• ${prep.name} (${prep.durationLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { activePlayerPlan = selectedPlan },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("start_workout_player_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = EmeraldOnPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Start Workout Player",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(
                                    onClick = onReduceDifficulty,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("reduce_difficulty_button")
                                ) {
                                    Text(
                                        text = "Feeling too hard? Lower difficulty",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Sessions
                item {
                    SectionHeader(
                        title = "RECENT SESSIONS",
                        subtitle = "${state.workoutLogs.size} total logged"
                    )
                }

                if (state.workoutLogs.isEmpty()) {
                    item {
                        IronCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(CharcoalElevated, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = IronRiseIcons.Dumbbell,
                                        contentDescription = null,
                                        tint = EmeraldLight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "No workouts logged yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Start today's Workout Player above to earn XP and scale stats.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(state.workoutLogs, key = { it.id }) { log ->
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
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${log.date} • ${log.durationMinutes} min • +${log.focusArea}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                RewardBadge(text = "+${log.xpEarned} XP")
                            }
                        }
                    }
                }
            } else {
                // Exercise Library View
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeLibraryCategory == null,
                            onClick = { activeLibraryCategory = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalCard,
                                labelColor = TextSecondary
                            )
                        )
                        ExerciseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = activeLibraryCategory == cat,
                                onClick = { activeLibraryCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag("library_filter_${cat.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldLight,
                                    containerColor = CharcoalCard,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                val filteredExercises = ExerciseLibrary.allExercises.filter {
                    activeLibraryCategory == null || it.category == activeLibraryCategory
                }

                items(filteredExercises, key = { it.id }) { exercise ->
                    val adapted = RpgEngine.adaptExercise(exercise, state.profile)
                    IronCard(onClick = { inspectedExercise = exercise }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseIllustration(
                                category = exercise.category,
                                exerciseId = exercise.id,
                                animate = true,
                                modifier = Modifier.size(68.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${exercise.category.label.uppercase()} • ${exercise.equipment.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldLight
                                )
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${adapted.targetLabel} • ${exercise.targetMuscles}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Exercise Detail Modal with illustration + instructions + pain note + Practice button
    val detailExercise = inspectedExercise
    if (detailExercise != null) {
        val adapted = RpgEngine.adaptExercise(detailExercise, state.profile)
        var slowPreview by remember(detailExercise.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { inspectedExercise = null },
            containerColor = CharcoalCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = detailExercise.name.uppercase(),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExerciseIllustration(
                        category = detailExercise.category,
                        exerciseId = detailExercise.id,
                        animate = true,
                        speedMultiplier = if (slowPreview) 0.6f else 1f,
                        showFormGuide = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${detailExercise.category.label} • ${adapted.targetLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldLight
                            )
                            Text(
                                text = detailExercise.targetMuscles,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = { slowPreview = !slowPreview },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (slowPreview) AmberReward else CharcoalOutline
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = if (slowPreview) "0.6x Form" else "1.0x Pace",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (slowPreview) AmberLight else TextSecondary
                            )
                        }
                    }

                    Text(
                        text = "HOW TO PERFORM",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    detailExercise.instructions.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = detailExercise.painNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberLight,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        quickDrillExercise = detailExercise
                        inspectedExercise = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = EmeraldOnPrimary
                    )
                ) {
                    Text("Run in Player")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedExercise = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // Full-screen Workout Player for Weekly Plan
    val playerPlan = activePlayerPlan
    if (playerPlan != null) {
        WorkoutPlayerOverlay(
            plan = playerPlan,
            workoutQuestAlreadyDone = state.todayActivity.workoutDone,
            onExit = { activePlayerPlan = null },
            onFinishSave = { mins, completedEx, xp, feedback ->
                onCompleteWorkoutSession(playerPlan, mins, completedEx, xp, feedback)
                activePlayerPlan = null
            }
        )
    }

    // Full-screen Workout Player for single Library Exercise
    val drillEx = quickDrillExercise
    if (drillEx != null) {
        val adapted = RpgEngine.adaptExercise(drillEx, state.profile)
        val drillPlan = WeeklyDayPlan(
            dayIndex = todayWeekday,
            dayLabel = DateUtils.weekdayShortName(todayWeekday),
            isRestDay = false,
            title = drillEx.name,
            focusArea = drillEx.focusStat,
            durationMinutes = 10,
            xpReward = 55,
            warmups = ExerciseLibrary.warmupMovements.take(1),
            exercises = listOf(adapted),
            cooldowns = ExerciseLibrary.cooldownMovements.take(1)
        )
        WorkoutPlayerOverlay(
            plan = drillPlan,
            workoutQuestAlreadyDone = state.todayActivity.workoutDone,
            onExit = { quickDrillExercise = null },
            onFinishSave = { mins, _, xp, feedback ->
                onCompleteQuickExercise(drillEx, mins, xp, feedback)
                quickDrillExercise = null
            }
        )
    }

    if (showCustomDialog) {
        CustomWorkoutDialog(
            onDismiss = { showCustomDialog = false },
            onSave = { title, focus, mins, notes ->
                onLogCustomWorkout(title, focus, mins, notes)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomWorkoutDialog(
    onDismiss: () -> Unit,
    onSave: (String, StatAttribute, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("35") }
    var notes by remember { mutableStateOf("") }
    var focus by remember { mutableStateOf(StatAttribute.STRENGTH) }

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
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "LOG CUSTOM WORKOUT",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Workout Name") },
                    placeholder = { Text("e.g. Evening Run or Kettlebell") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Primary Stat Growth",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        StatAttribute.STRENGTH,
                        StatAttribute.STAMINA,
                        StatAttribute.AGILITY
                    ).forEach { attr ->
                        val selected = focus == attr
                        FilterChip(
                            selected = selected,
                            onClick = { focus = attr },
                            label = { Text(attr.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = durationText.toIntOrNull()?.coerceIn(5, 300) ?: 30
                    onSave(title.trim().ifBlank { "${focus.label} Session" }, focus, mins, notes.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Save (+90 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
