package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.RpgEngine
import com.example.data.model.QuestType
import com.example.ui.AppUiState
import com.example.ui.CloudSyncStatus
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.RankChip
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: AppUiState.Ready,
    syncStatus: CloudSyncStatus,
    weeklyChestDialogVisible: Boolean,
    onToggleQuest: (QuestType) -> Unit,
    onAddSteps: (Int) -> Unit,
    onAddWater: (Int) -> Unit,
    onClaimWeeklyChest: () -> Unit,
    onDismissWeeklyChestDialog: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onNavigateToTab: (String) -> Unit
) {
    val daily = state.todayActivity
    val levelInfo = state.levelProgress
    val rankColor = rankAccentColor(levelInfo.rank)
    val completedCount = listOf(
        daily.workoutDone,
        daily.stepsDone,
        daily.waterDone,
        daily.mealsDone
    ).count { it }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.readableToday().uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                        Text(
                            text = "WELCOME, ${state.profile.name.uppercase()}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        val syncLabel = when (syncStatus) {
                            CloudSyncStatus.Offline -> "Offline Mode (Local)"
                            CloudSyncStatus.Syncing -> "Syncing to Cloud..."
                            is CloudSyncStatus.Synced -> "Cloud Synced"
                            is CloudSyncStatus.Error -> "Offline / Sync Pending"
                        }
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (syncStatus is CloudSyncStatus.Synced) EmeraldLight else TextSecondary
                        )
                    }
                    // Streak pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("home_streak_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = IronRiseIcons.Flame,
                                contentDescription = "Streak",
                                tint = AmberLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.profile.currentStreak}d Streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Hero Level + XP + Rank Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalCard,
                    border = BorderStroke(1.dp, CharcoalOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        EmeraldContainer.copy(alpha = 0.55f),
                                        CharcoalCard,
                                        AmberContainer.copy(alpha = 0.25f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = rankColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.5.dp, rankColor.copy(alpha = 0.65f)),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = IronRiseIcons.Crest,
                                                contentDescription = "${levelInfo.rank.label} Rank",
                                                tint = rankColor,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        RankChip(rank = levelInfo.rank)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "LEVEL ${levelInfo.level}",
                                            style = MaterialTheme.typography.displaySmall,
                                            color = TextPrimary,
                                            modifier = Modifier.testTag("home_level_text")
                                        )
                                    }
                                }

                                RewardBadge(
                                    text = "${levelInfo.totalXp} XP",
                                    modifier = Modifier.testTag("home_total_xp_badge")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "LEVEL PROGRESS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${levelInfo.currentLevelXp} / ${levelInfo.xpForNextLevel} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                SmoothProgressBar(
                                    progress = levelInfo.progress,
                                    height = 12.dp,
                                    startColor = EmeraldPrimary,
                                    endColor = AmberLight
                                )
                            }
                        }
                    }
                }
            }

            // AI Coach Banner Card
            item {
                IronCard(
                    onClick = onOpenAiCoach,
                    borderColor = EmeraldPrimary.copy(alpha = 0.6f),
                    containerColor = EmeraldContainer.copy(alpha = 0.22f),
                    modifier = Modifier.testTag("open_ai_coach_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IronRiseIcons.CoachHex,
                                contentDescription = "AI Coach",
                                tint = EmeraldLight,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ASK AI COACH",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Workout & Pakistani meal tweaks in English or Roman Urdu",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        RewardBadge(text = "Chat", icon = IronRiseIcons.Spark)
                    }
                }
            }

            // Weekly Reward Chest Card
            item {
                val chest = state.weeklyChest
                IronCard(
                    borderColor = when {
                        chest.isClaimed -> CharcoalOutline
                        chest.isUnlocked -> AmberReward
                        else -> CharcoalOutline
                    },
                    containerColor = if (chest.isUnlocked && !chest.isClaimed) {
                        AmberContainer.copy(alpha = 0.55f)
                    } else {
                        CharcoalCard
                    },
                    modifier = Modifier.testTag("weekly_reward_chest_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IronRiseIcons.Chest,
                                    contentDescription = "Weekly Reward Chest",
                                    tint = if (chest.isClaimed) TextSecondary else AmberLight,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.weekly_chest_title).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${chest.weekKey} • ${chest.currentScore}/${chest.targetScore} pts (${chest.questsThisWeek} quests, ${chest.workoutsThisWeek} workouts)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        RewardBadge(text = "+${chest.rewardXp} XP")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothProgressBar(
                        progress = chest.progressFraction,
                        height = 8.dp,
                        startColor = AmberReward,
                        endColor = EmeraldLight
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (chest.isClaimed) {
                        Text(
                            text = "This week's chest is opened! Keep training for next week's chest.",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                    } else if (chest.isUnlocked) {
                        Button(
                            onClick = onClaimWeeklyChest,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberReward,
                                contentColor = CharcoalCard
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_weekly_chest_button")
                        ) {
                            Text(
                                text = "Open Weekly Chest (+${chest.rewardXp} XP & +1 All Stats)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = "Earn ${chest.targetScore - chest.currentScore} more pts this week (+1 per quest, +2 per workout) to unlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Quests Section Header
            item {
                SectionHeader(
                    title = stringResource(R.string.daily_quests),
                    subtitle = "$completedCount of 4 quests completed today",
                    trailing = {
                        RewardBadge(text = "+${RpgEngine.FULL_DAY_BONUS_XP} Full Clear")
                    }
                )
            }

            // Full clear banner
            item {
                AnimatedVisibility(visible = completedCount == 4) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberReward),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = IronRiseIcons.Spark,
                                contentDescription = null,
                                tint = AmberLight,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "DAILY CLEAR ACHIEVED",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "+${RpgEngine.FULL_DAY_BONUS_XP} XP and +3 Discipline awarded!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Quest 1: Workout
            item {
                QuestCard(
                    title = stringResource(R.string.quest_workout),
                    subtitle = if (daily.workoutDone) "Training completed today" else "Tap Start in Workout or check when done",
                    xpReward = QuestType.WORKOUT.xpReward,
                    checked = daily.workoutDone,
                    icon = IronRiseIcons.Dumbbell,
                    accentColor = EmeraldPrimary,
                    onCheckedChange = { onToggleQuest(QuestType.WORKOUT) },
                    testTag = "quest_checkbox_workout",
                    footerContent = {
                        TextButton(
                            onClick = { onNavigateToTab("workout") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Open Workout Plan",
                                color = EmeraldLight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                )
            }

            // Quest 2: Steps
            item {
                val stepsTarget = state.targets.stepsTarget
                val stepsProgress = (daily.stepsCount.toFloat() / stepsTarget.toFloat()).coerceIn(0f, 1f)
                QuestCard(
                    title = stringResource(R.string.quest_steps),
                    subtitle = "${daily.stepsCount} / $stepsTarget steps",
                    xpReward = QuestType.STEPS.xpReward,
                    checked = daily.stepsDone,
                    icon = IronRiseIcons.BoltSteps,
                    accentColor = EmeraldLight,
                    onCheckedChange = { onToggleQuest(QuestType.STEPS) },
                    testTag = "quest_checkbox_steps",
                    footerContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmoothProgressBar(progress = stepsProgress, height = 6.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickStepChip(
                                    label = "+1,000 steps",
                                    onClick = { onAddSteps(1000) },
                                    testTag = "add_1000_steps_button"
                                )
                                QuickStepChip(
                                    label = "+2,500 steps",
                                    onClick = { onAddSteps(2500) },
                                    testTag = "add_2500_steps_button"
                                )
                            }
                        }
                    }
                )
            }

            // Quest 3: Water
            item {
                val waterTarget = state.targets.waterMl
                val waterProgress = (daily.waterMl.toFloat() / waterTarget.toFloat()).coerceIn(0f, 1f)
                QuestCard(
                    title = stringResource(R.string.quest_water),
                    subtitle = "${daily.waterMl} / $waterTarget ml",
                    xpReward = QuestType.WATER.xpReward,
                    checked = daily.waterDone,
                    icon = IronRiseIcons.Droplet,
                    accentColor = EmeraldLight,
                    onCheckedChange = { onToggleQuest(QuestType.WATER) },
                    testTag = "quest_checkbox_water",
                    footerContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmoothProgressBar(progress = waterProgress, height = 6.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickStepChip(
                                    label = "+250 ml",
                                    onClick = { onAddWater(250) },
                                    testTag = "add_250_water_button"
                                )
                                QuickStepChip(
                                    label = "+500 ml",
                                    onClick = { onAddWater(500) },
                                    testTag = "add_500_water_button"
                                )
                            }
                        }
                    }
                )
            }

            // Quest 4: Meals
            item {
                val loggedMeals = state.todayMeals.size
                val mealCalories = state.todayMeals.sumOf { it.calories }
                QuestCard(
                    title = stringResource(R.string.quest_meals),
                    subtitle = "$loggedMeals / 3 meals logged • $mealCalories kcal",
                    xpReward = QuestType.MEALS.xpReward,
                    checked = daily.mealsDone,
                    icon = IronRiseIcons.Bowl,
                    accentColor = AmberReward,
                    onCheckedChange = { onToggleQuest(QuestType.MEALS) },
                    testTag = "quest_checkbox_meals",
                    footerContent = {
                        TextButton(
                            onClick = { onNavigateToTab("diet") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Log Meals in Diet",
                                color = EmeraldLight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (weeklyChestDialogVisible) {
        AlertDialog(
            onDismissRequest = onDismissWeeklyChestDialog,
            containerColor = CharcoalCard,
            titleContentColor = AmberLight,
            title = {
                Text("WEEKLY CHEST OPENED!", style = MaterialTheme.typography.headlineSmall)
            },
            text = {
                Text(
                    text = "You claimed +${RpgEngine.WEEKLY_CHEST_XP} XP and +1 to Strength, Stamina, Agility, and Discipline! Keep stacking weekly quests.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissWeeklyChestDialog,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = EmeraldOnPrimary
                    )
                ) {
                    Text("Awesome")
                }
            }
        )
    }
}

@Composable
private fun QuestCard(
    title: String,
    subtitle: String,
    xpReward: Int,
    checked: Boolean,
    icon: ImageVector,
    accentColor: Color,
    onCheckedChange: () -> Unit,
    testTag: String,
    footerContent: (@Composable () -> Unit)? = null
) {
    IronCard(
        borderColor = if (checked) EmeraldPrimary.copy(alpha = 0.65f) else CharcoalOutline,
        containerColor = if (checked) EmeraldContainer.copy(alpha = 0.25f) else CharcoalCard,
        onClick = onCheckedChange
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (checked) EmeraldPrimary.copy(alpha = 0.2f)
                        else CharcoalElevated
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) EmeraldLight else accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (checked) TextSecondary else TextPrimary,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            RewardBadge(text = "+$xpReward XP")

            Checkbox(
                checked = checked,
                onCheckedChange = { onCheckedChange() },
                modifier = Modifier.testTag(testTag),
                colors = CheckboxDefaults.colors(
                    checkedColor = EmeraldPrimary,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = EmeraldOnPrimary
                )
            )
        }

        if (footerContent != null) {
            Spacer(modifier = Modifier.height(10.dp))
            footerContent()
        }
    }
}

@Composable
private fun QuickStepChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalOutline),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldLight
            )
        }
    }
}
