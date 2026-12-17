package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseLibrary
import com.example.data.PlannedExercise
import com.example.data.WeeklyDayPlan
import com.example.data.model.ExerciseCategory
import com.example.data.model.WorkoutFeedback
import com.example.ui.components.ExerciseIllustration
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.RewardBadge
import com.example.ui.components.SmoothProgressBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberReward
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private enum class PlayerPhase {
    WARMUP,
    EXERCISE,
    REST,
    COOLDOWN,
    SUMMARY
}

@Composable
fun WorkoutPlayerOverlay(
    plan: WeeklyDayPlan,
    workoutQuestAlreadyDone: Boolean,
    onExit: () -> Unit,
    onFinishSave: (elapsedMinutes: Int, completedExercisesCount: Int, xpEarned: Int, feedback: WorkoutFeedback) -> Unit
) {
    val warmups = remember(plan) { plan.warmups.ifEmpty { ExerciseLibrary.warmupMovements } }
    val cooldowns = remember(plan) { plan.cooldowns.ifEmpty { ExerciseLibrary.cooldownMovements } }
    val exercises = plan.exercises

    var phase by remember {
        mutableStateOf(if (warmups.isNotEmpty()) PlayerPhase.WARMUP else PlayerPhase.EXERCISE)
    }
    var warmupIdx by remember { mutableIntStateOf(0) }
    var exerciseIdx by remember { mutableIntStateOf(0) }
    var currentSet by remember { mutableIntStateOf(1) }
    var cooldownIdx by remember { mutableIntStateOf(0) }

    var isPaused by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var timerSecondsLeft by remember {
        mutableIntStateOf(warmups.firstOrNull()?.durationSeconds ?: 45)
    }
    var timerTotalSeconds by remember {
        mutableIntStateOf(warmups.firstOrNull()?.durationSeconds ?: 45)
    }

    var completedSetsCount by remember { mutableIntStateOf(0) }
    var completedExercisesCount by remember { mutableIntStateOf(0) }
    var selectedFeedback by remember { mutableStateOf(WorkoutFeedback.JUST_RIGHT) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var slowFormMode by remember { mutableStateOf(false) }

    BackHandler {
        if (phase == PlayerPhase.SUMMARY) {
            onExit()
        } else {
            showExitConfirm = true
        }
    }

    fun startExerciseStep(index: Int, setNum: Int) {
        if (index >= exercises.size) {
            if (cooldowns.isNotEmpty()) {
                phase = PlayerPhase.COOLDOWN
                cooldownIdx = 0
                timerSecondsLeft = cooldowns[0].durationSeconds
                timerTotalSeconds = cooldowns[0].durationSeconds
            } else {
                phase = PlayerPhase.SUMMARY
            }
            return
        }
        val ex = exercises[index]
        phase = PlayerPhase.EXERCISE
        exerciseIdx = index
        currentSet = setNum
        if (ex.definition.isTimed) {
            timerSecondsLeft = ex.repsOrSeconds
            timerTotalSeconds = ex.repsOrSeconds
        } else {
            timerSecondsLeft = 0
            timerTotalSeconds = 1
        }
    }

    fun advanceFromWarmup() {
        if (warmupIdx + 1 < warmups.size) {
            warmupIdx++
            timerSecondsLeft = warmups[warmupIdx].durationSeconds
            timerTotalSeconds = warmups[warmupIdx].durationSeconds
        } else {
            startExerciseStep(0, 1)
        }
    }

    fun advanceFromCooldown() {
        if (cooldownIdx + 1 < cooldowns.size) {
            cooldownIdx++
            timerSecondsLeft = cooldowns[cooldownIdx].durationSeconds
            timerTotalSeconds = cooldowns[cooldownIdx].durationSeconds
        } else {
            phase = PlayerPhase.SUMMARY
        }
    }

    fun completeCurrentSet() {
        val ex = exercises.getOrNull(exerciseIdx) ?: return
        completedSetsCount++
        if (currentSet < ex.sets) {
            phase = PlayerPhase.REST
            timerSecondsLeft = ex.restSeconds
            timerTotalSeconds = ex.restSeconds
        } else {
            completedExercisesCount++
            if (exerciseIdx + 1 < exercises.size) {
                phase = PlayerPhase.REST
                timerSecondsLeft = ex.restSeconds
                timerTotalSeconds = ex.restSeconds
                currentSet = ex.sets + 1 // marker that next step advances exercise
            } else {
                if (cooldowns.isNotEmpty()) {
                    phase = PlayerPhase.COOLDOWN
                    cooldownIdx = 0
                    timerSecondsLeft = cooldowns[0].durationSeconds
                    timerTotalSeconds = cooldowns[0].durationSeconds
                } else {
                    phase = PlayerPhase.SUMMARY
                }
            }
        }
    }

    fun finishRest() {
        val ex = exercises.getOrNull(exerciseIdx)
        if (ex != null && currentSet <= ex.sets) {
            startExerciseStep(exerciseIdx, currentSet + 1)
        } else {
            startExerciseStep(exerciseIdx + 1, 1)
        }
    }

    fun skipCurrentStep() {
        when (phase) {
            PlayerPhase.WARMUP -> advanceFromWarmup()
            PlayerPhase.EXERCISE -> startExerciseStep(exerciseIdx + 1, 1)
            PlayerPhase.REST -> finishRest()
            PlayerPhase.COOLDOWN -> advanceFromCooldown()
            PlayerPhase.SUMMARY -> Unit
        }
    }

    // Session & countdown ticker
    LaunchedEffect(phase, isPaused) {
        while (!isPaused && phase != PlayerPhase.SUMMARY) {
            delay(1000L)
            elapsedSeconds++
            val hasCountdown = when (phase) {
                PlayerPhase.WARMUP, PlayerPhase.REST, PlayerPhase.COOLDOWN -> true
                PlayerPhase.EXERCISE -> exercises.getOrNull(exerciseIdx)?.definition?.isTimed == true
                PlayerPhase.SUMMARY -> false
            }
            if (hasCountdown && timerSecondsLeft > 0) {
                timerSecondsLeft--
                if (timerSecondsLeft == 0 && phase == PlayerPhase.REST) {
                    finishRest()
                }
            }
        }
    }

    val totalSteps = warmups.size + exercises.size + cooldowns.size
    val completedSteps = when (phase) {
        PlayerPhase.WARMUP -> warmupIdx
        PlayerPhase.EXERCISE, PlayerPhase.REST -> warmups.size + exerciseIdx
        PlayerPhase.COOLDOWN -> warmups.size + exercises.size + cooldownIdx
        PlayerPhase.SUMMARY -> totalSteps
    }
    val overallProgress = if (totalSteps > 0) completedSteps.toFloat() / totalSteps.toFloat() else 1f

    val earnedXp = remember(completedSetsCount, completedExercisesCount, exercises.size, plan.xpReward) {
        val ratio = if (exercises.isNotEmpty()) {
            (completedExercisesCount.toFloat() / exercises.size.toFloat()).coerceIn(0.4f, 1f)
        } else 1f
        (plan.xpReward * ratio).toInt().coerceAtLeast(35)
    }

    Scaffold(
        containerColor = CharcoalBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Player Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (phase == PlayerPhase.SUMMARY) onExit() else showExitConfirm = true
                        },
                        modifier = Modifier.testTag("player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Exit workout player",
                            tint = TextPrimary
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = plan.title.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = formatSeconds(elapsedSeconds) + if (isPaused) " • PAUSED" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPaused) AmberLight else EmeraldLight
                        )
                    }

                    if (phase != PlayerPhase.SUMMARY) {
                        IconButton(
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier.testTag("player_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) "Resume workout" else "Pause workout",
                                tint = if (isPaused) AmberLight else TextPrimary
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SmoothProgressBar(progress = overallProgress, height = 8.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // Pain safety banner during active movement phases
                if (phase != PlayerPhase.SUMMARY) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                text = "Stop immediately if you feel sharp pain, dizziness, or joint pinching.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (phase) {
                        PlayerPhase.WARMUP -> {
                            val prep = warmups[warmupIdx]
                            PrepPhaseCard(
                                prepId = prep.id,
                                badge = "WARM-UP ${warmupIdx + 1}/${warmups.size}",
                                title = prep.name,
                                cue = prep.cue,
                                secondsLeft = timerSecondsLeft,
                                totalSeconds = timerTotalSeconds,
                                isPaused = isPaused
                            )
                        }

                        PlayerPhase.EXERCISE -> {
                            val ex = exercises.getOrNull(exerciseIdx)
                            if (ex != null) {
                                ActiveExerciseCard(
                                    planned = ex,
                                    exerciseNumber = exerciseIdx + 1,
                                    totalExercises = exercises.size,
                                    currentSet = currentSet,
                                    timedSecondsLeft = timerSecondsLeft,
                                    timedTotalSeconds = timerTotalSeconds,
                                    isPaused = isPaused,
                                    slowFormMode = slowFormMode,
                                    onToggleSlowForm = { slowFormMode = !slowFormMode }
                                )
                            }
                        }

                        PlayerPhase.REST -> {
                            val nextEx = exercises.getOrNull(
                                if (currentSet <= (exercises.getOrNull(exerciseIdx)?.sets ?: 0)) exerciseIdx
                                else exerciseIdx + 1
                            )
                            val nextText = nextEx?.definition?.name ?: "Cool-Down"
                            RestTimerCard(
                                secondsLeft = timerSecondsLeft,
                                totalSeconds = timerTotalSeconds,
                                nextUpLabel = nextText,
                                nextCategory = nextEx?.definition?.category,
                                nextExerciseId = nextEx?.definition?.id,
                                isPaused = isPaused,
                                onAddFifteen = {
                                    timerSecondsLeft += 15
                                    timerTotalSeconds = maxOf(timerTotalSeconds, timerSecondsLeft)
                                }
                            )
                        }

                        PlayerPhase.COOLDOWN -> {
                            val prep = cooldowns[cooldownIdx]
                            PrepPhaseCard(
                                prepId = prep.id,
                                badge = "COOL-DOWN ${cooldownIdx + 1}/${cooldowns.size}",
                                title = prep.name,
                                cue = prep.cue,
                                secondsLeft = timerSecondsLeft,
                                totalSeconds = timerTotalSeconds,
                                isPaused = isPaused
                            )
                        }

                        PlayerPhase.SUMMARY -> {
                            FinishSummaryCard(
                                plan = plan,
                                elapsedSeconds = elapsedSeconds,
                                completedSetsCount = completedSetsCount,
                                completedExercisesCount = completedExercisesCount,
                                earnedXp = earnedXp,
                                workoutQuestAlreadyDone = workoutQuestAlreadyDone,
                                selectedFeedback = selectedFeedback,
                                onSelectFeedback = { selectedFeedback = it }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Controls
                when (phase) {
                    PlayerPhase.WARMUP -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { skipCurrentStep() },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("player_skip_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CharcoalOutline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Skip", color = TextSecondary)
                            }
                            Button(
                                onClick = { advanceFromWarmup() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("player_primary_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = EmeraldOnPrimary
                                )
                            ) {
                                Text("Done Warm-Up", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    PlayerPhase.EXERCISE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { skipCurrentStep() },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("player_skip_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CharcoalOutline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Skip", color = TextSecondary)
                            }
                            Button(
                                onClick = { completeCurrentSet() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("player_primary_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = EmeraldOnPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val ex = exercises.getOrNull(exerciseIdx)
                                val label = if (ex != null && currentSet < ex.sets) {
                                    "Complete Set $currentSet"
                                } else {
                                    "Finish Exercise"
                                }
                                Text(label, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    PlayerPhase.REST -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isPaused = !isPaused },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("player_rest_pause_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CharcoalOutline)
                            ) {
                                Text(
                                    text = if (isPaused) "Resume" else "Pause",
                                    color = TextPrimary
                                )
                            }
                            Button(
                                onClick = { finishRest() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("player_skip_rest_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = EmeraldOnPrimary
                                )
                            ) {
                                Text("Skip Rest -> Next Set", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    PlayerPhase.COOLDOWN -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { skipCurrentStep() },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("player_skip_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CharcoalOutline)
                            ) {
                                Text("Skip", color = TextSecondary)
                            }
                            Button(
                                onClick = { advanceFromCooldown() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("player_primary_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = EmeraldOnPrimary
                                )
                            ) {
                                val last = cooldownIdx + 1 >= cooldowns.size
                                Text(
                                    text = if (last) "Finish Workout" else "Next Stretch",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    PlayerPhase.SUMMARY -> {
                        Button(
                            onClick = {
                                val mins = (elapsedSeconds / 60).coerceAtLeast(1)
                                onFinishSave(
                                    mins,
                                    completedExercisesCount,
                                    earnedXp,
                                    selectedFeedback
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("player_claim_xp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = EmeraldOnPrimary
                            )
                        ) {
                            Text(
                                text = "Claim +$earnedXp XP & Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = CharcoalCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("EXIT WORKOUT?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text("No penalties for stopping early. Do you want to end this session now?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRed,
                        contentColor = TextPrimary
                    )
                ) {
                    Text("End Session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Keep Training", color = EmeraldLight)
                }
            }
        )
    }
}

@Composable
private fun PrepPhaseCard(
    prepId: String,
    badge: String,
    title: String,
    cue: String,
    secondsLeft: Int,
    totalSeconds: Int,
    isPaused: Boolean
) {
    IronCard(borderColor = EmeraldPrimary.copy(alpha = 0.5f)) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldLight
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        ExerciseIllustration(
            category = ExerciseCategory.CORE,
            exerciseId = prepId,
            animate = true,
            isPaused = isPaused,
            showFormGuide = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatSeconds(secondsLeft),
                style = MaterialTheme.typography.displayMedium,
                color = if (isPaused) AmberLight else EmeraldLight
            )
            if (secondsLeft == 0) {
                RewardBadge(text = "Done — Next")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val progress = if (totalSeconds > 0) {
            (totalSeconds - secondsLeft).toFloat() / totalSeconds.toFloat()
        } else 1f
        SmoothProgressBar(progress = progress, height = 10.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = cue,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    planned: PlannedExercise,
    exerciseNumber: Int,
    totalExercises: Int,
    currentSet: Int,
    timedSecondsLeft: Int,
    timedTotalSeconds: Int,
    isPaused: Boolean,
    slowFormMode: Boolean,
    onToggleSlowForm: () -> Unit
) {
    val def = planned.definition
    IronCard(borderColor = EmeraldPrimary.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXERCISE $exerciseNumber OF $totalExercises • ${def.category.label.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldLight
            )
            RewardBadge(text = "Set $currentSet / ${planned.sets}")
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = def.name.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Text(
            text = def.targetMuscles,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))
        ExerciseIllustration(
            category = def.category,
            exerciseId = def.id,
            animate = true,
            isPaused = isPaused,
            speedMultiplier = if (slowFormMode) 0.6f else 1f,
            showFormGuide = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .testTag("active_exercise_animation")
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (def.isTimed) "HOLD / INTERVAL" else "TARGET REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = if (def.isTimed) {
                        if (timedSecondsLeft == 0) "0s • Complete!" else "${timedSecondsLeft}s"
                    } else {
                        "${planned.repsOrSeconds} reps"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (def.isTimed && timedSecondsLeft == 0) AmberLight else EmeraldLight,
                    fontWeight = FontWeight.Bold
                )
                if (!def.isTimed) {
                    Text(
                        text = "Rest after set: ${planned.restSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleSlowForm,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (slowFormMode) AmberReward else CharcoalOutline
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("toggle_slow_form_button")
            ) {
                Text(
                    text = if (slowFormMode) "Slow Form 0.6x" else "Pro Pace 1.0x",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (slowFormMode) AmberLight else TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (def.isTimed) {
            Spacer(modifier = Modifier.height(8.dp))
            val frac = if (timedTotalSeconds > 0) {
                (timedTotalSeconds - timedSecondsLeft).toFloat() / timedTotalSeconds.toFloat()
            } else 1f
            SmoothProgressBar(progress = frac, height = 8.dp)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "FORM INSTRUCTIONS",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            def.instructions.forEachIndexed { idx, step ->
                Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun RestTimerCard(
    secondsLeft: Int,
    totalSeconds: Int,
    nextUpLabel: String,
    nextCategory: ExerciseCategory?,
    nextExerciseId: String?,
    isPaused: Boolean,
    onAddFifteen: () -> Unit
) {
    IronCard(borderColor = AmberReward.copy(alpha = 0.55f)) {
        Text(
            text = "REST & RECOVER",
            style = MaterialTheme.typography.labelMedium,
            color = AmberLight
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = formatSeconds(secondsLeft),
            style = MaterialTheme.typography.displayLarge,
            color = if (isPaused) AmberLight else TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        val progress = if (totalSeconds > 0) {
            (totalSeconds - secondsLeft).toFloat() / totalSeconds.toFloat()
        } else 1f
        SmoothProgressBar(
            progress = progress,
            height = 10.dp,
            startColor = AmberReward,
            endColor = EmeraldLight
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (nextCategory != null && nextExerciseId != null) {
                ExerciseIllustration(
                    category = nextCategory,
                    exerciseId = nextExerciseId,
                    animate = true,
                    isPaused = isPaused,
                    speedMultiplier = 0.65f,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NEXT UP",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = nextUpLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            OutlinedButton(
                onClick = onAddFifteen,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CharcoalOutline),
                modifier = Modifier.height(48.dp)
            ) {
                Text("+15s", color = AmberLight, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FinishSummaryCard(
    plan: WeeklyDayPlan,
    elapsedSeconds: Int,
    completedSetsCount: Int,
    completedExercisesCount: Int,
    earnedXp: Int,
    workoutQuestAlreadyDone: Boolean,
    selectedFeedback: WorkoutFeedback,
    onSelectFeedback: (WorkoutFeedback) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IronCard(borderColor = EmeraldPrimary) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldContainer,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IronRiseIcons.Crest,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SESSION COMPLETE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EmeraldLight
                    )
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                RewardBadge(text = "+$earnedXp XP")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatBox("DURATION", formatSeconds(elapsedSeconds), Modifier.weight(1f))
                SummaryStatBox("SETS DONE", "$completedSetsCount", Modifier.weight(1f))
                SummaryStatBox("EXERCISES", "$completedExercisesCount/${plan.exercises.size}", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            val questNote = if (!workoutQuestAlreadyDone) {
                "Completing this also clears Today's Workout Quest (+120 bonus XP) and grows ${plan.focusArea.label} (+2) & Discipline (+1)."
            } else {
                "Grows ${plan.focusArea.label} (+2) & Discipline (+1)."
            }
            Text(
                text = questNote,
                style = MaterialTheme.typography.bodySmall,
                color = AmberLight
            )
        }

        IronCard {
            Text(
                text = "HOW DID IT FEEL?",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "IronRise automatically scales future workouts based on your feedback.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkoutFeedback.entries.forEach { fb ->
                    val selected = selectedFeedback == fb
                    val subtitle = when (fb) {
                        WorkoutFeedback.TOO_HARD -> "Reduce difficulty for your next session"
                        WorkoutFeedback.JUST_RIGHT -> "Gradual progression as you complete sessions"
                        WorkoutFeedback.TOO_EASY -> "Increase difficulty for your next session"
                    }
                    Surface(
                        onClick = { onSelectFeedback(fb) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) EmeraldContainer else CharcoalElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) EmeraldPrimary else CharcoalOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_${fb.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fb.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) EmeraldLight else TextSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = EmeraldLight
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalOutline)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
