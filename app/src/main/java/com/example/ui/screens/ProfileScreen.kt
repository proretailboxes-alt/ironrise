package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.RpgEngine
import com.example.data.local.UserProfileEntity
import com.example.data.model.EquipmentType
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.FoodPreference
import com.example.data.model.StatAttribute
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.AccountActionState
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
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.StatAgilityColor
import com.example.ui.theme.StatDisciplineColor
import com.example.ui.theme.StatStaminaColor
import com.example.ui.theme.StatStrengthColor
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: AppUiState.Ready,
    syncStatus: CloudSyncStatus,
    accountActionState: AccountActionState,
    onUpdateProfile: (UserProfileEntity) -> Unit,
    onUpdateDailyReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onSyncNow: () -> Unit,
    onSignInSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onDismissAccountError: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var notificationNote by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationNote = null
            onUpdateDailyReminder(true, state.profile.reminderHour, state.profile.reminderMinute)
        } else {
            notificationNote = "Notification permission denied. Enable notifications in Android Settings."
            onUpdateDailyReminder(false, state.profile.reminderHour, state.profile.reminderMinute)
        }
    }

    val profile = state.profile
    val levelInfo = state.levelProgress
    val stats = state.stats
    val rankColor = rankAccentColor(levelInfo.rank)
    val unlockedMap = remember(state.achievements) {
        state.achievements.associateBy { it.achievementId }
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
                    title = stringResource(R.string.player_card),
                    subtitle = "Your RPG attributes grow from completed activity",
                    trailing = {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = EmeraldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", color = EmeraldLight)
                        }
                    }
                )
            }

            // Player Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalCard,
                    border = BorderStroke(1.5.dp, rankColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        EmeraldContainer.copy(alpha = 0.45f),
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = rankColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.5.dp, rankColor),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = IronRiseIcons.Shield,
                                            contentDescription = "Player Crest",
                                            tint = rankColor,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.name.uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RankChip(rank = levelInfo.rank)
                                        Text(
                                            text = "LV ${levelInfo.level}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerMetaPill(
                                    label = "GOAL",
                                    value = FitnessGoal.fromName(profile.goal).label,
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerMetaPill(
                                    label = "STREAK",
                                    value = "${profile.currentStreak}d (Best ${profile.bestStreak}d)",
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerMetaPill(
                                    label = "TOTAL XP",
                                    value = "${levelInfo.totalXp}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Achievements Showcase
            item {
                val unlockedCount = state.achievements.size
                SectionHeader(
                    title = stringResource(R.string.achievements_title).uppercase(),
                    subtitle = "$unlockedCount of ${RpgEngine.achievementCatalog.size} milestones unlocked",
                    trailing = {
                        RewardBadge(
                            text = "$unlockedCount/${RpgEngine.achievementCatalog.size}",
                            icon = IronRiseIcons.Trophy
                        )
                    }
                )
            }

            item {
                IronCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RpgEngine.achievementCatalog.forEach { def ->
                            val unlocked = unlockedMap[def.id]
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (unlocked != null) EmeraldContainer.copy(alpha = 0.25f) else CharcoalElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (unlocked != null) EmeraldPrimary.copy(alpha = 0.65f) else CharcoalOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("achievement_${def.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (unlocked != null) AmberContainer else CharcoalCard),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = IronRiseIcons.Trophy,
                                            contentDescription = def.title,
                                            tint = if (unlocked != null) AmberLight else TextMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = def.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (unlocked != null) TextPrimary else TextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (unlocked != null) {
                                                "${def.description} (Unlocked ${unlocked.unlockedDate})"
                                            } else {
                                                def.description
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RewardBadge(
                                        text = if (unlocked != null) "+${def.xpReward} XP" else def.badge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Core Attributes
            item {
                SectionHeader(
                    title = stringResource(R.string.core_attributes),
                    subtitle = "Earned through workouts, steps, hydration, and streaks"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AttributeRowCard(
                        attribute = StatAttribute.STRENGTH,
                        value = stats.strength,
                        icon = IronRiseIcons.Dumbbell,
                        accentColor = StatStrengthColor,
                        testTag = "stat_card_strength"
                    )
                    AttributeRowCard(
                        attribute = StatAttribute.STAMINA,
                        value = stats.stamina,
                        icon = IronRiseIcons.Droplet,
                        accentColor = StatStaminaColor,
                        testTag = "stat_card_stamina"
                    )
                    AttributeRowCard(
                        attribute = StatAttribute.AGILITY,
                        value = stats.agility,
                        icon = IronRiseIcons.BoltSteps,
                        accentColor = StatAgilityColor,
                        testTag = "stat_card_agility"
                    )
                    AttributeRowCard(
                        attribute = StatAttribute.DISCIPLINE,
                        value = stats.discipline,
                        icon = IronRiseIcons.Shield,
                        accentColor = StatDisciplineColor,
                        testTag = "stat_card_discipline"
                    )
                }
            }

            // Daily Reminders
            item {
                SectionHeader(
                    title = stringResource(R.string.daily_reminders_title).uppercase(),
                    subtitle = "Stay on track without losing momentum"
                )
            }

            item {
                IronCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = IronRiseIcons.Bell,
                                    contentDescription = "Daily Reminder",
                                    tint = if (profile.reminderEnabled) EmeraldLight else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Daily Quest Notification",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val timeStr = String.format(
                                        Locale.US,
                                        "%02d:%02d",
                                        profile.reminderHour,
                                        profile.reminderMinute
                                    )
                                    Text(
                                        text = if (profile.reminderEnabled) "Scheduled around $timeStr" else "Off",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = profile.reminderEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        notificationNote = null
                                        onUpdateDailyReminder(false, profile.reminderHour, profile.reminderMinute)
                                    } else {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                onUpdateDailyReminder(true, profile.reminderHour, profile.reminderMinute)
                                            } else {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            onUpdateDailyReminder(true, profile.reminderHour, profile.reminderMinute)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("daily_reminder_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldOnPrimary,
                                    checkedTrackColor = EmeraldPrimary
                                )
                            )
                        }

                        val presetTimes = listOf(
                            8 to 0 to "08:00 AM",
                            14 to 0 to "02:00 PM",
                            19 to 0 to "07:00 PM",
                            21 to 0 to "09:00 PM"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presetTimes.forEach { (pair, label) ->
                                val selected = profile.reminderHour == pair.first && profile.reminderMinute == pair.second
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateDailyReminder(profile.reminderEnabled, pair.first, pair.second)
                                    },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldContainer,
                                        selectedLabelColor = EmeraldLight,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestReminder()
                                    notificationNote = "Test reminder sent!"
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CharcoalOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_reminder_button")
                        ) {
                            Text("Send Test Reminder", color = AmberLight)
                        }

                        if (notificationNote != null) {
                            Text(
                                text = notificationNote ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldLight
                            )
                        }
                    }
                }
            }

            // Training Loadout & Bio
            item {
                SectionHeader(title = "LOADOUT & BIO")
            }

            item {
                IronCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BioRow("Age / Gender", "${profile.age} yrs • ${profile.gender}")
                        BioRow("Height", "${profile.heightCm.toInt()} cm")
                        BioRow(
                            "Weight -> Goal",
                            "${"%.1f".format(profile.weightKg)} kg -> ${"%.1f".format(profile.goalWeightKg)} kg"
                        )
                        BioRow("Fitness Level", FitnessLevel.fromName(profile.fitnessLevel).label)
                        BioRow("Equipment", EquipmentType.fromName(profile.equipment).label)
                        BioRow("Schedule", "${profile.daysPerWeek} days / week")
                        BioRow("Food Preference", FoodPreference.fromName(profile.foodPreference).label)
                        BioRow("Injuries", profile.injuries)
                    }
                }
            }

            // Cloud Account & Sync + Delete My Account
            item {
                SectionHeader(
                    title = "CLOUD SYNC & ACCOUNT",
                    subtitle = "Private backup isolated to your Google account"
                )
            }

            item {
                IronCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (syncStatus) {
                            CloudSyncStatus.Offline -> {
                                Text(
                                    text = "Currently using Offline Local Mode. Sign in with Google anytime to back up and sync your local progress to the cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Button(
                                    onClick = {
                                        authError = null
                                        authBusy = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                authBusy = false
                                                onSignInSuccess()
                                            },
                                            onAuthError = { msg ->
                                                authBusy = false
                                                authError = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = { authBusy = false }
                                        )
                                    },
                                    enabled = !authBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = EmeraldOnPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("profile_google_sign_in_button")
                                ) {
                                    if (authBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = EmeraldOnPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Sign in with Google to Sync", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            CloudSyncStatus.Syncing,
                            is CloudSyncStatus.Synced,
                            is CloudSyncStatus.Error -> {
                                val emailText = (syncStatus as? CloudSyncStatus.Synced)?.email
                                val statusText = when (syncStatus) {
                                    CloudSyncStatus.Syncing -> "Syncing with Cloud Firestore..."
                                    is CloudSyncStatus.Synced -> "Signed in & Synced" + if (!emailText.isNullOrBlank()) " ($emailText)" else ""
                                    is CloudSyncStatus.Error -> "Sync issue: ${syncStatus.message}"
                                    else -> ""
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (syncStatus is CloudSyncStatus.Error) ErrorRed else EmeraldLight,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = onSyncNow,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sync_now_button")
                                    ) {
                                        Text("Sync Now", color = EmeraldLight)
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CharcoalOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sign_out_button")
                                    ) {
                                        Text("Sign Out", color = TextPrimary)
                                    }
                                }
                            }
                        }

                        if (authError != null) {
                            Text(
                                text = authError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed
                            )
                        }

                        if (accountActionState is AccountActionState.Error) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = accountActionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissAccountError) {
                                    Text("Dismiss", color = TextPrimary)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showDeleteConfirmDialog = true },
                            enabled = accountActionState !is AccountActionState.InProgress,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_account_button")
                        ) {
                            if (accountActionState is AccountActionState.InProgress) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = ErrorRed,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.delete_my_account),
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onUpdateProfile(updated)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = CharcoalCard,
            titleContentColor = ErrorRed,
            title = {
                Text("DELETE ACCOUNT & DATA?", style = MaterialTheme.typography.headlineSmall)
            },
            text = {
                Text(
                    text = "This permanently deletes your cloud Firestore data, your Firebase Auth account (if signed in), and all local fitness logs on this device. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete Permanently", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlayerMetaPill(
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
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AttributeRowCard(
    attribute: StatAttribute,
    value: Int,
    icon: ImageVector,
    accentColor: Color,
    testTag: String
) {
    IronCard(modifier = Modifier.testTag(testTag)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = attribute.label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = attribute.label.uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    RewardBadge(text = "$value", icon = IronRiseIcons.Spark)
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmoothProgressBar(
                    progress = (value.toFloat() / 100f).coerceIn(0.05f, 1f),
                    height = 8.dp,
                    startColor = accentColor,
                    endColor = AmberLight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = attribute.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun BioRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfileEntity,
    onDismiss: () -> Unit,
    onSave: (UserProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var ageText by remember { mutableStateOf(profile.age.toString()) }
    var weightText by remember { mutableStateOf(profile.weightKg.toString()) }
    var goalWeightText by remember { mutableStateOf(profile.goalWeightKg.toString()) }
    var goalName by remember { mutableStateOf(profile.goal) }
    var levelName by remember { mutableStateOf(profile.fitnessLevel) }
    var equipmentName by remember { mutableStateOf(profile.equipment) }
    var daysPerWeek by remember { mutableIntStateOf(profile.daysPerWeek) }
    var foodPrefName by remember { mutableStateOf(profile.foodPreference) }
    var injuries by remember { mutableStateOf(profile.injuries) }
    var isPregnantOrBreastfeeding by remember { mutableStateOf(profile.isPregnantOrBreastfeeding) }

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
            Text("EDIT PROFILE", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Age") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = goalWeightText,
                    onValueChange = { goalWeightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Goal Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Goal", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessGoal.entries.forEach { goal ->
                        FilterChip(
                            selected = goalName == goal.name,
                            onClick = { goalName = goal.name },
                            label = { Text(goal.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Text("Fitness Level", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessLevel.entries.forEach { level ->
                        FilterChip(
                            selected = levelName == level.name,
                            onClick = { levelName = level.name },
                            label = { Text(level.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Text("Equipment", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EquipmentType.entries.forEach { eq ->
                        FilterChip(
                            selected = equipmentName == eq.name,
                            onClick = { equipmentName = eq.name },
                            label = { Text(eq.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Text("Days / Week: $daysPerWeek", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = daysPerWeek == day,
                            onClick = { daysPerWeek = day },
                            label = { Text("$day") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Text("Food Preference", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FoodPreference.entries.forEach { pref ->
                        FilterChip(
                            selected = foodPrefName == pref.name,
                            onClick = { foodPrefName = pref.name },
                            label = { Text(pref.label) },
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
                    value = injuries,
                    onValueChange = { injuries = it },
                    label = { Text("Injuries / Limitations") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                FilterChip(
                    selected = isPregnantOrBreastfeeding,
                    onClick = { isPregnantOrBreastfeeding = !isPregnantOrBreastfeeding },
                    label = { Text("Pregnant or breastfeeding") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberLight.copy(alpha = 0.16f),
                        selectedLabelColor = AmberLight,
                        containerColor = CharcoalElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            name = name.trim().ifBlank { profile.name },
                            age = ageText.toIntOrNull()?.coerceIn(13, 100) ?: profile.age,
                            weightKg = weightText.toFloatOrNull()?.coerceIn(30f, 300f) ?: profile.weightKg,
                            goalWeightKg = goalWeightText.toFloatOrNull()?.coerceIn(30f, 300f) ?: profile.goalWeightKg,
                            goal = goalName,
                            fitnessLevel = levelName,
                            equipment = equipmentName,
                            daysPerWeek = daysPerWeek,
                            foodPreference = foodPrefName,
                            injuries = injuries.trim().ifBlank { "None" },
                            isPregnantOrBreastfeeding = isPregnantOrBreastfeeding
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
