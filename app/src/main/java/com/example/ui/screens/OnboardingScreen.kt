package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserProfileEntity
import com.example.data.model.EquipmentType
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.FoodPreference
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.SmoothProgressBar
import com.example.ui.theme.AmberLight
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

@Composable
fun OnboardingScreen(
    onComplete: (UserProfileEntity) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var ageText by rememberSaveable { mutableStateOf("26") }
    var gender by rememberSaveable { mutableStateOf("Male") }
    var heightText by rememberSaveable { mutableStateOf("175") }
    var weightText by rememberSaveable { mutableStateOf("76") }
    var goalWeightText by rememberSaveable { mutableStateOf("72") }

    var goalName by rememberSaveable { mutableStateOf(FitnessGoal.STAY_FIT.name) }
    var levelName by rememberSaveable { mutableStateOf(FitnessLevel.BEGINNER.name) }

    var equipmentName by rememberSaveable { mutableStateOf(EquipmentType.NONE.name) }
    var daysPerWeek by rememberSaveable { mutableIntStateOf(4) }

    var foodPrefName by rememberSaveable { mutableStateOf(FoodPreference.BALANCED.name) }
    var selectedInjuries by rememberSaveable { mutableStateOf(listOf("None")) }
    var customInjuryNote by rememberSaveable { mutableStateOf("") }
    var isPregnantOrBreastfeeding by rememberSaveable { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 0) {
        errorMessage = null
        step--
    }

    val totalSteps = 4

    fun validateAndAdvance() {
        errorMessage = null
        when (step) {
            0 -> {
                val age = ageText.toIntOrNull()
                val height = heightText.toFloatOrNull()
                val weight = weightText.toFloatOrNull()
                val goalWeight = goalWeightText.toFloatOrNull()
                when {
                    name.trim().length < 2 -> errorMessage = "Enter your player name (at least 2 characters)."
                    age == null || age !in 13..100 -> errorMessage = "Enter a valid age between 13 and 100."
                    height == null || height !in 100f..250f -> errorMessage = "Enter height in cm (100 - 250)."
                    weight == null || weight !in 30f..300f -> errorMessage = "Enter current weight in kg (30 - 300)."
                    goalWeight == null || goalWeight !in 30f..300f -> errorMessage = "Enter goal weight in kg (30 - 300)."
                    else -> step = 1
                }
            }
            1 -> step = 2
            2 -> step = 3
            3 -> {
                val injuriesJoined = buildString {
                    val chips = selectedInjuries.filter { it != "None" }
                    append(chips.joinToString(", "))
                    if (customInjuryNote.isNotBlank()) {
                        if (isNotEmpty()) append(", ")
                        append(customInjuryNote.trim())
                    }
                }.ifBlank { "None" }

                onComplete(
                    UserProfileEntity(
                        id = 1,
                        name = name.trim(),
                        age = ageText.toIntOrNull() ?: 26,
                        gender = gender,
                        heightCm = heightText.toFloatOrNull() ?: 175f,
                        weightKg = weightText.toFloatOrNull() ?: 76f,
                        goalWeightKg = goalWeightText.toFloatOrNull() ?: 72f,
                        goal = goalName,
                        fitnessLevel = levelName,
                        equipment = equipmentName,
                        daysPerWeek = daysPerWeek,
                        foodPreference = foodPrefName,
                        injuries = injuriesJoined,
                        isPregnantOrBreastfeeding = isPregnantOrBreastfeeding,
                        onboardingCompleted = true
                    )
                )
            }
        }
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
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        IconButton(
                            onClick = {
                                errorMessage = null
                                step--
                            },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back),
                                tint = TextPrimary
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IronRiseIcons.Crest,
                                    contentDescription = null,
                                    tint = EmeraldLight,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.onboarding_title).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Step ${step + 1} of $totalSteps",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                SmoothProgressBar(
                    progress = (step + 1).toFloat() / totalSteps.toFloat(),
                    height = 8.dp
                )
                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedContent(targetState = step, label = "onboarding_step") { activeStep ->
                        when (activeStep) {
                            0 -> StepIdentityAndMetrics(
                                name = name,
                                onNameChange = { name = it },
                                ageText = ageText,
                                onAgeChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                                gender = gender,
                                onGenderSelect = { gender = it },
                                heightText = heightText,
                                onHeightChange = { heightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                weightText = weightText,
                                onWeightChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                goalWeightText = goalWeightText,
                                onGoalWeightChange = { goalWeightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }
                            )
                            1 -> StepGoalAndLevel(
                                selectedGoal = goalName,
                                onGoalSelect = { goalName = it },
                                selectedLevel = levelName,
                                onLevelSelect = { levelName = it }
                            )
                            2 -> StepEquipmentAndSchedule(
                                selectedEquipment = equipmentName,
                                onEquipmentSelect = { equipmentName = it },
                                daysPerWeek = daysPerWeek,
                                onDaysSelect = { daysPerWeek = it }
                            )
                            else -> StepNutritionAndInjuries(
                                selectedFood = foodPrefName,
                                onFoodSelect = { foodPrefName = it },
                                selectedInjuries = selectedInjuries,
                                onToggleInjury = { injury ->
                                    selectedInjuries = if (injury == "None") {
                                        listOf("None")
                                    } else {
                                        val withoutNone = selectedInjuries.filter { it != "None" }
                                        if (injury in withoutNone) {
                                            val next = withoutNone - injury
                                            next.ifEmpty { listOf("None") }
                                        } else {
                                            withoutNone + injury
                                        }
                                    }
                                },
                                customInjuryNote = customInjuryNote,
                                onCustomInjuryChange = { customInjuryNote = it },
                                isPregnantOrBreastfeeding = isPregnantOrBreastfeeding,
                                onTogglePregnantOrBreastfeeding = {
                                    isPregnantOrBreastfeeding = !isPregnantOrBreastfeeding
                                }
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ErrorRed,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                step--
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("onboarding_prev_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CharcoalOutline)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_back),
                                color = TextPrimary
                            )
                        }
                    }
                    Button(
                        onClick = { validateAndAdvance() },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_next_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = EmeraldOnPrimary
                        )
                    ) {
                        Text(
                            text = if (step < totalSteps - 1) {
                                stringResource(R.string.btn_continue)
                            } else {
                                stringResource(R.string.btn_begin_journey)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepIdentityAndMetrics(
    name: String,
    onNameChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    gender: String,
    onGenderSelect: (String) -> Unit,
    heightText: String,
    onHeightChange: (String) -> Unit,
    weightText: String,
    onWeightChange: (String) -> Unit,
    goalWeightText: String,
    onGoalWeightChange: (String) -> Unit
) {
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = CharcoalOutline,
        focusedLabelColor = EmeraldLight,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = EmeraldPrimary
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "IDENTITY & BASELINE STATS",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = "Used to tailor daily calorie targets, hydration, and rank progression.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Player Name") },
            placeholder = { Text("e.g. Alex Mercer") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            colors = textFieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = ageText,
                onValueChange = onAgeChange,
                label = { Text("Age") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_age_input")
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = onHeightChange,
                label = { Text("Height (cm)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_height_input")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = weightText,
                onValueChange = onWeightChange,
                label = { Text("Weight (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_weight_input")
            )
            OutlinedTextField(
                value = goalWeightText,
                onValueChange = onGoalWeightChange,
                label = { Text("Goal Weight (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_goal_weight_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Gender",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Male", "Female", "Non-binary", "Prefer not to say").forEach { option ->
                    val selected = gender == option
                    FilterChip(
                        selected = selected,
                        onClick = { onGenderSelect(option) },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldLight,
                            containerColor = CharcoalCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CharcoalOutline,
                            selectedBorderColor = EmeraldPrimary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StepGoalAndLevel(
    selectedGoal: String,
    onGoalSelect: (String) -> Unit,
    selectedLevel: String,
    onLevelSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "TRAINING OBJECTIVE",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FitnessGoal.entries.forEach { goal ->
                val selected = selectedGoal == goal.name
                SelectableOptionCard(
                    title = goal.label,
                    subtitle = goal.subtitle,
                    selected = selected,
                    onClick = { onGoalSelect(goal.name) },
                    testTag = "goal_option_${goal.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "FITNESS LEVEL",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FitnessLevel.entries.forEach { level ->
                val selected = selectedLevel == level.name
                val subtitle = when (level) {
                    FitnessLevel.BEGINNER -> "Starting base attributes: 10 • Steady ramp-up"
                    FitnessLevel.INTERMEDIATE -> "Starting base attributes: 18 • Balanced volume"
                    FitnessLevel.ADVANCED -> "Starting base attributes: 26 • High intensity"
                }
                SelectableOptionCard(
                    title = level.label,
                    subtitle = subtitle,
                    selected = selected,
                    onClick = { onLevelSelect(level.name) },
                    testTag = "level_option_${level.name.lowercase()}"
                )
            }
        }
    }
}

@Composable
private fun StepEquipmentAndSchedule(
    selectedEquipment: String,
    onEquipmentSelect: (String) -> Unit,
    daysPerWeek: Int,
    onDaysSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "AVAILABLE EQUIPMENT",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EquipmentType.entries.forEach { eq ->
                val selected = selectedEquipment == eq.name
                val subtitle = when (eq) {
                    EquipmentType.NONE -> "Bodyweight movements anywhere"
                    EquipmentType.DUMBBELLS -> "Home or studio dumbbell routines"
                    EquipmentType.GYM -> "Full access to racks, cables, and machines"
                }
                SelectableOptionCard(
                    title = eq.label,
                    subtitle = subtitle,
                    selected = selected,
                    onClick = { onEquipmentSelect(eq.name) },
                    testTag = "equipment_option_${eq.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "TRAINING DAYS PER WEEK",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        IronCard {
            Text(
                text = "$daysPerWeek days / week",
                style = MaterialTheme.typography.headlineSmall,
                color = EmeraldLight
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { day ->
                    val selected = daysPerWeek == day
                    Surface(
                        onClick = { onDaysSelect(day) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("days_option_$day"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) EmeraldPrimary else CharcoalElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) EmeraldLight else CharcoalOutline
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) EmeraldOnPrimary else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepNutritionAndInjuries(
    selectedFood: String,
    onFoodSelect: (String) -> Unit,
    selectedInjuries: List<String>,
    onToggleInjury: (String) -> Unit,
    customInjuryNote: String,
    onCustomInjuryChange: (String) -> Unit,
    isPregnantOrBreastfeeding: Boolean,
    onTogglePregnantOrBreastfeeding: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "FOOD PREFERENCE",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FoodPreference.entries.forEach { pref ->
                val selected = selectedFood == pref.name
                FilterChip(
                    selected = selected,
                    onClick = { onFoodSelect(pref.name) },
                    label = { Text(pref.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldLight,
                        containerColor = CharcoalCard,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = CharcoalOutline,
                        selectedBorderColor = EmeraldPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "INJURIES OR LIMITATIONS",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = "Workouts will automatically swap sensitive movements.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("None", "Knee", "Lower Back", "Shoulder", "Wrist", "Ankle").forEach { injury ->
                val selected = injury in selectedInjuries
                FilterChip(
                    selected = selected,
                    onClick = { onToggleInjury(injury) },
                    label = { Text(injury) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberLight.copy(alpha = 0.16f),
                        selectedLabelColor = AmberLight,
                        containerColor = CharcoalCard,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = CharcoalOutline,
                        selectedBorderColor = AmberLight
                    )
                )
            }
        }

        OutlinedTextField(
            value = customInjuryNote,
            onValueChange = onCustomInjuryChange,
            label = { Text("Additional notes (optional)") },
            placeholder = { Text("e.g. Avoid high-impact jumping") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldPrimary,
                unfocusedBorderColor = CharcoalOutline,
                focusedLabelColor = EmeraldLight,
                unfocusedLabelColor = TextSecondary,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = EmeraldPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = isPregnantOrBreastfeeding,
            onClick = onTogglePregnantOrBreastfeeding,
            label = { Text("Pregnant or breastfeeding (disables calorie deficit)") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AmberLight.copy(alpha = 0.16f),
                selectedLabelColor = AmberLight,
                containerColor = CharcoalCard,
                labelColor = TextSecondary
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isPregnantOrBreastfeeding,
                borderColor = CharcoalOutline,
                selectedBorderColor = AmberLight
            )
        )
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) EmeraldContainer else CharcoalCard,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) EmeraldPrimary else CharcoalOutline
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) EmeraldLight else TextSecondary
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(EmeraldPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = EmeraldOnPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
