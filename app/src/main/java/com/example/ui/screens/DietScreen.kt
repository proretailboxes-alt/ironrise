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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.NutritionCatalog
import com.example.data.PakistaniFoodItem
import com.example.data.PlannedMealOption
import com.example.data.local.MealLogEntity
import com.example.data.model.FoodPreference
import com.example.ui.AppUiState
import com.example.ui.components.IronCard
import com.example.ui.components.IronRiseIcons
import com.example.ui.components.SectionHeader
import com.example.ui.components.SmoothProgressBar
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
import com.example.ui.theme.StatAgilityColor
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun DietScreen(
    state: AppUiState.Ready,
    dailyMealPlan: List<PlannedMealOption>,
    onSwapMealSlot: (String) -> Unit,
    onAddWater: (Int) -> Unit,
    onLogMeal: (String, String, Int, Int, Int, Int, String) -> Unit,
    onDeleteMeal: (MealLogEntity) -> Unit
) {
    val targets = state.targets
    val meals = state.todayMeals
    val consumedCals = meals.sumOf { it.calories }
    val consumedProtein = meals.sumOf { it.proteinGrams }
    val consumedCarbs = meals.sumOf { it.carbsGrams }
    val consumedFat = meals.sumOf { it.fatGrams }

    var showCustomMealDialog by remember { mutableStateOf(false) }
    var selectedFoodForPortion by remember { mutableStateOf<PakistaniFoodItem?>(null) }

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
                    title = "NUTRITION & MEALS",
                    subtitle = "${FoodPreference.fromName(state.profile.foodPreference).label} • Mifflin-St Jeor targets",
                    trailing = {
                        Button(
                            onClick = { showCustomMealDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = EmeraldOnPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("log_custom_meal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // BMI + Calorie & Macro Summary Card
            item {
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY TARGET",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "$consumedCals / ${targets.calories} kcal",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                modifier = Modifier.testTag("diet_calories_text")
                            )
                            Text(
                                text = "BMR ${targets.bmr} • TDEE ${targets.maintenanceCalories} kcal",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CharcoalElevated,
                            border = BorderStroke(1.dp, CharcoalOutline),
                            modifier = Modifier.testTag("diet_bmi_badge")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "BMI ${"%.1f".format(targets.bmi)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = targets.bmiCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothProgressBar(
                        progress = consumedCals.toFloat() / targets.calories.toFloat(),
                        height = 10.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = targets.weeklyLossRateNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldLight
                    )

                    if (targets.deficitBlockedReason != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diet_safety_block_banner")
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
                                    text = targets.deficitBlockedReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    } else if (targets.floorApplied) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Minimum calorie safety floor applied (${targets.calories} kcal).",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberLight
                        )
                    }

                    // Never reward eating less than target
                    if (consumedCals in 1 until (targets.calories * 0.75f).roundToInt()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Fuel steadily—aim close to your ${targets.calories} kcal target rather than undereating.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroBar(
                            label = "Protein",
                            current = consumedProtein,
                            target = targets.proteinGrams,
                            color = EmeraldLight,
                            modifier = Modifier.weight(1f)
                        )
                        MacroBar(
                            label = "Carbs",
                            current = consumedCarbs,
                            target = targets.carbsGrams,
                            color = StatAgilityColor,
                            modifier = Modifier.weight(1f)
                        )
                        MacroBar(
                            label = "Fat",
                            current = consumedFat,
                            target = targets.fatGrams,
                            color = AmberLight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Medical Disclaimer Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalCard,
                    border = BorderStroke(1.dp, CharcoalOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diet_medical_disclaimer")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Not medical advice. Nutrition targets are general estimates—consult a doctor or registered dietitian if you have health conditions, are under 18, pregnant, or breastfeeding.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Water Tracker
            item {
                val water = state.todayActivity.waterMl
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = IronRiseIcons.Droplet,
                                contentDescription = null,
                                tint = EmeraldLight,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "WATER TRACKER",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$water / ${targets.waterMl} ml",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onAddWater(-250) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CharcoalOutline),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("-250", color = TextSecondary)
                            }
                            Button(
                                onClick = { onAddWater(250) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = EmeraldOnPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("diet_add_water_button")
                            ) {
                                Text("+250 ml", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothProgressBar(
                        progress = water.toFloat() / targets.waterMl.toFloat(),
                        height = 8.dp
                    )
                }
            }

            // Daily Meal Plan with Swap Option
            item {
                SectionHeader(
                    title = "DAILY MEAL PLAN",
                    subtitle = "Affordable home-style meals • Tap Swap for alternatives"
                )
            }

            items(dailyMealPlan, key = { it.mealType }) { option ->
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.mealType.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldLight
                            )
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = option.portionDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${option.calories} kcal • P ${option.proteinGrams}g • C ${option.carbsGrams}g • F ${option.fatGrams}g",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberLight
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSwapMealSlot(option.mealType) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CharcoalOutline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("swap_meal_${option.mealType.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Swap", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                onLogMeal(
                                    option.mealType,
                                    option.title,
                                    option.calories,
                                    option.proteinGrams,
                                    option.carbsGrams,
                                    option.fatGrams,
                                    option.portionDescription
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("log_planned_${option.mealType.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Meal (+20 XP)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Affordable Pakistani Food Logger
            item {
                SectionHeader(
                    title = "FOOD LOGGER",
                    subtitle = "Tap any staple to choose portion size (0.5x – 2x)"
                )
            }

            items(NutritionCatalog.pakistaniFoods, key = { it.id }) { food ->
                IronCard(onClick = { selectedFoodForPortion = food }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${food.portionUnit} • ${food.calories} kcal (P ${food.proteinGrams}g / C ${food.carbsGrams}g / F ${food.fatGrams}g)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "+ Log",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Today's Logged Meals
            item {
                SectionHeader(
                    title = "TODAY'S FOOD LOG",
                    subtitle = "${meals.size} entries logged today"
                )
            }

            if (meals.isEmpty()) {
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
                                    imageVector = IronRiseIcons.Bowl,
                                    contentDescription = null,
                                    tint = AmberReward,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "No foods logged today",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Log from the Daily Meal Plan or tap any Pakistani food item above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(meals, key = { it.id }) { meal ->
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${meal.mealType.uppercase()} • ${meal.portionLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberLight
                                )
                                Text(
                                    text = meal.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${meal.calories} kcal • P ${meal.proteinGrams}g • C ${meal.carbsGrams}g • F ${meal.fatGrams}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMeal(meal) },
                                modifier = Modifier.testTag("delete_meal_${meal.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete meal",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pickedFood = selectedFoodForPortion
    if (pickedFood != null) {
        PortionPickerDialog(
            food = pickedFood,
            onDismiss = { selectedFoodForPortion = null },
            onConfirm = { mealType, multiplier, portionDesc ->
                onLogMeal(
                    mealType,
                    pickedFood.name,
                    (pickedFood.calories * multiplier).roundToInt(),
                    (pickedFood.proteinGrams * multiplier).roundToInt(),
                    (pickedFood.carbsGrams * multiplier).roundToInt(),
                    (pickedFood.fatGrams * multiplier).roundToInt(),
                    portionDesc
                )
                selectedFoodForPortion = null
            }
        )
    }

    if (showCustomMealDialog) {
        CustomMealDialog(
            onDismiss = { showCustomMealDialog = false },
            onSave = { type, name, portion, cal, p, c, f ->
                onLogMeal(type, name, cal, p, c, f, portion)
                showCustomMealDialog = false
            }
        )
    }
}

@Composable
private fun MacroBar(
    label: String,
    current: Int,
    target: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Text(
            text = "${current}g / ${target}g",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        SmoothProgressBar(
            progress = if (target > 0) current.toFloat() / target.toFloat() else 0f,
            height = 6.dp,
            startColor = color,
            endColor = color
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortionPickerDialog(
    food: PakistaniFoodItem,
    onDismiss: () -> Unit,
    onConfirm: (mealType: String, multiplier: Float, portionDesc: String) -> Unit
) {
    var mealType by remember { mutableStateOf("Lunch") }
    var multiplier by remember { mutableFloatStateOf(1f) }

    val portions = listOf(0.5f to "0.5x", 1f to "1x", 1.5f to "1.5x", 2f to "2x")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(food.name.uppercase(), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Base serving: ${food.portionUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text("Meal Slot", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                        FilterChip(
                            selected = mealType == type,
                            onClick = { mealType = type },
                            label = { Text(type) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldLight,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Text("Portion Size", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    portions.forEach { (value, label) ->
                        FilterChip(
                            selected = multiplier == value,
                            onClick = { multiplier = value },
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
                val cals = (food.calories * multiplier).roundToInt()
                val prot = (food.proteinGrams * multiplier).roundToInt()
                val carbs = (food.carbsGrams * multiplier).roundToInt()
                val fat = (food.fatGrams * multiplier).roundToInt()
                Text(
                    text = "$cals kcal • P ${prot}g • C ${carbs}g • F ${fat}g",
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberLight,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val multLabel = if (multiplier == 1f) food.portionUnit else "${multiplier}x (${food.portionUnit})"
                    onConfirm(mealType, multiplier, multLabel)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Log (+20 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomMealDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, Int, Int) -> Unit
) {
    var mealType by remember { mutableStateOf("Lunch") }
    var name by remember { mutableStateOf("") }
    var portion by remember { mutableStateOf("1 bowl") }
    var caloriesText by remember { mutableStateOf("350") }
    var proteinText by remember { mutableStateOf("20") }
    var carbsText by remember { mutableStateOf("40") }
    var fatText by remember { mutableStateOf("10") }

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
            Text(
                text = "LOG CUSTOM FOOD",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                        FilterChip(
                            selected = mealType == type,
                            onClick = { mealType = type },
                            label = { Text(type) },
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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Food Name") },
                    placeholder = { Text("e.g. Chana Chaat or Haleem") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portion,
                    onValueChange = { portion = it },
                    label = { Text("Portion Size") },
                    placeholder = { Text("e.g. 1 bowl (200g)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Calories") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Carbs (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        mealType,
                        name.trim().ifBlank { "$mealType Entry" },
                        portion.trim().ifBlank { "1 serving" },
                        caloriesText.toIntOrNull() ?: 350,
                        proteinText.toIntOrNull() ?: 20,
                        carbsText.toIntOrNull() ?: 40,
                        fatText.toIntOrNull() ?: 10
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                )
            ) {
                Text("Save (+20 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
