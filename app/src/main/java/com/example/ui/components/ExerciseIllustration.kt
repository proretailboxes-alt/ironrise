package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExerciseCategory
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberLight
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary

@Composable
fun ExerciseIllustration(
    category: ExerciseCategory,
    exerciseId: String = "",
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    isPaused: Boolean = false,
    speedMultiplier: Float = 1f,
    showFormGuide: Boolean = false
) {
    // Exercise-specific athletic tempo duration per full rep / alternating pair cycle
    val baseCycleSeconds = remember(exerciseId, category) {
        when (exerciseId) {
            "cardio_march_intervals" -> 1.25f
            "cardio_shadowbox" -> 1.55f
            "cardio_skater_steps" -> 1.75f
            "cardio_gym_erg" -> 2.4f
            "core_dead_bug", "core_bird_dog", "pull_prone_yt", "legs_glute_bridge", "warmup_hinge" -> 4.4f
            "cooldown_chest", "cooldown_hamstring" -> 4.6f
            "core_forearm_plank" -> 3.6f
            "core_db_suitcase_carry" -> 1.5f
            "warmup_shoulders" -> 2.6f
            else -> 2.9f
        }
    }

    var cycleProgress by remember(exerciseId, category) { mutableFloatStateOf(0.18f) }

    LaunchedEffect(animate, isPaused, speedMultiplier, baseCycleSeconds) {
        if (!animate || isPaused) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastNanos = nowNanos
            val delta = (dtSec * speedMultiplier.coerceIn(0.35f, 1.5f)) / baseCycleSeconds
            cycleProgress = (cycleProgress + delta) % 1f
        }
    }

    val pose = ExercisePoseCatalog.poseFor(
        exerciseId = exerciseId,
        category = category,
        cycleTime = cycleProgress
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        EmeraldContainer.copy(alpha = 0.42f),
                        CharcoalElevated,
                        CharcoalBg
                    )
                )
            )
            .border(1.dp, CharcoalOutline, RoundedCornerShape(16.dp))
            .padding(if (showFormGuide) 10.dp else 6.dp)
    ) {
        if (showFormGuide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CharcoalBg.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = if (isPaused) "PAUSED" else pose.phaseCue,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaused) AmberLight else EmeraldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (speedMultiplier < 0.9f) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberContainer.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, AmberLight.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "SLOW FORM",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAthleteStage(
                    pose = pose,
                    showFormDetails = showFormGuide
                )
            }
        }
    }
}
