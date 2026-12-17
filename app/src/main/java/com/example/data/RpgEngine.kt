package com.example.data

import com.example.data.local.UserProfileEntity
import com.example.data.model.EquipmentType
import com.example.data.model.ExerciseCategory
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.FoodPreference
import com.example.data.model.RankTier
import com.example.data.model.StatAttribute
import kotlin.math.roundToInt

data class LevelProgress(
    val level: Int,
    val currentLevelXp: Int,
    val xpForNextLevel: Int,
    val progress: Float,
    val rank: RankTier,
    val totalXp: Int
)

data class PlayerStats(
    val strength: Int,
    val stamina: Int,
    val agility: Int,
    val discipline: Int
)

data class NutritionTargets(
    val bmi: Float,
    val bmiCategory: String,
    val bmr: Int,
    val maintenanceCalories: Int,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val waterMl: Int,
    val stepsTarget: Int,
    val deficitBlockedReason: String? = null,
    val weeklyLossRateNote: String = "",
    val floorApplied: Boolean = false
)

data class PlannedExercise(
    val definition: ExerciseDefinition,
    val sets: Int,
    val repsOrSeconds: Int,
    val restSeconds: Int
) {
    val targetLabel: String
        get() = if (definition.isTimed) {
            "$sets sets x ${repsOrSeconds}s"
        } else {
            "$sets sets x $repsOrSeconds reps"
        }
}

data class WeeklyDayPlan(
    val dayIndex: Int,
    val dayLabel: String,
    val isRestDay: Boolean,
    val title: String,
    val focusArea: StatAttribute,
    val durationMinutes: Int,
    val xpReward: Int,
    val warmups: List<PrepMovement>,
    val exercises: List<PlannedExercise>,
    val cooldowns: List<PrepMovement>
)

data class MealSuggestion(
    val mealType: String,
    val name: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
)

object RpgEngine {
    const val FULL_DAY_BONUS_XP = 50
    const val REST_DAY_XP = 40

    fun xpRequiredForLevel(level: Int): Int {
        return 150 + (level - 1).coerceAtLeast(0) * 50
    }

    fun calculateLevelProgress(totalXp: Int): LevelProgress {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        while (remaining >= xpRequiredForLevel(level)) {
            remaining -= xpRequiredForLevel(level)
            level++
        }
        val needed = xpRequiredForLevel(level)
        val fraction = if (needed > 0) (remaining.toFloat() / needed.toFloat()).coerceIn(0f, 1f) else 0f
        return LevelProgress(
            level = level,
            currentLevelXp = remaining,
            xpForNextLevel = needed,
            progress = fraction,
            rank = RankTier.forLevel(level),
            totalXp = totalXp.coerceAtLeast(0)
        )
    }

    fun calculateStats(profile: UserProfileEntity): PlayerStats {
        val base = FitnessLevel.fromName(profile.fitnessLevel).baseStat
        val goalBoostStr = if (profile.goal == FitnessGoal.BUILD_MUSCLE.name) 3 else 0
        val goalBoostSta = if (profile.goal == FitnessGoal.LOSE_FAT.name) 3 else 0
        val goalBoostAgi = if (profile.goal == FitnessGoal.STAY_FIT.name) 3 else 0
        return PlayerStats(
            strength = (base + goalBoostStr + profile.strengthBonus).coerceAtLeast(1),
            stamina = (base + goalBoostSta + profile.staminaBonus).coerceAtLeast(1),
            agility = (base + goalBoostAgi + profile.agilityBonus).coerceAtLeast(1),
            discipline = (base + profile.disciplineBonus).coerceAtLeast(1)
        )
    }

    fun calculateNutritionTargets(profile: UserProfileEntity): NutritionTargets {
        val heightMeters = (profile.heightCm / 100f).coerceAtLeast(0.5f)
        val bmi = profile.weightKg / (heightMeters * heightMeters)
        val bmiCategory = when {
            bmi < 18.5f -> "Underweight"
            bmi < 25.0f -> "Normal"
            bmi < 30.0f -> "Overweight"
            else -> "Obese"
        }

        val genderOffset = when (profile.gender) {
            "Male" -> 5f
            "Female" -> -161f
            else -> -78f
        }
        val bmr = ((10f * profile.weightKg) + (6.25f * profile.heightCm) - (5f * profile.age) + genderOffset)
            .roundToInt()
            .coerceAtLeast(900)

        val activityFactor = when {
            profile.daysPerWeek <= 1 -> 1.2f
            profile.daysPerWeek <= 3 -> 1.375f
            profile.daysPerWeek <= 5 -> 1.55f
            else -> 1.725f
        }
        val maintenance = (bmr * activityFactor).roundToInt()

        val minCalorieFloor = when (profile.gender) {
            "Male" -> 1500
            "Female" -> 1200
            else -> 1350
        }

        val isUnder18 = profile.age < 18
        val isUnderweight = bmi < 18.5f
        val isPregnantOrNursing = profile.isPregnantOrBreastfeeding
        val deficitBlocked = isUnder18 || isUnderweight || isPregnantOrNursing

        val blockReason = when {
            isPregnantOrNursing -> "Calorie deficit disabled while pregnant or breastfeeding. Focus on steady nourishment."
            isUnder18 -> "Calorie deficit disabled for ages under 18 to support healthy growth."
            isUnderweight -> "Calorie deficit disabled because current BMI is Underweight (<18.5)."
            else -> null
        }

        // Safe weekly loss rate: 0.5% to 1.0% of body weight per week (1 kg ~ 7700 kcal)
        val minSafeDailyDeficit = ((profile.weightKg * 0.005f * 7700f) / 7f).roundToInt()
        val maxSafeDailyDeficit = ((profile.weightKg * 0.01f * 7700f) / 7f).roundToInt()
        val targetDailyDeficit = ((profile.weightKg * 0.0075f * 7700f) / 7f).roundToInt()
            .coerceIn(minSafeDailyDeficit.coerceAtLeast(150), maxSafeDailyDeficit.coerceAtLeast(200))

        val goal = FitnessGoal.fromName(profile.goal)
        var floorApplied = false
        val calories = when (goal) {
            FitnessGoal.LOSE_FAT -> {
                if (deficitBlocked) {
                    val safeMaintenance = if (isUnderweight || isPregnantOrNursing) maintenance + 200 else maintenance
                    safeMaintenance.coerceAtLeast(minCalorieFloor)
                } else {
                    val raw = maintenance - targetDailyDeficit
                    if (raw < minCalorieFloor) {
                        floorApplied = true
                        minCalorieFloor
                    } else {
                        raw
                    }
                }
            }
            FitnessGoal.BUILD_MUSCLE -> (maintenance + 250).coerceAtLeast(minCalorieFloor)
            FitnessGoal.STAY_FIT -> {
                val baseTarget = if (isPregnantOrNursing || isUnderweight) maintenance + 200 else maintenance
                baseTarget.coerceAtLeast(minCalorieFloor)
            }
        }

        val weeklyLossNote = when {
            goal == FitnessGoal.LOSE_FAT && !deficitBlocked -> {
                val actualDeficit = (maintenance - calories).coerceAtLeast(0)
                val weeklyKg = (actualDeficit * 7f) / 7700f
                val pct = ((weeklyKg / profile.weightKg.coerceAtLeast(1f)) * 100f).coerceIn(0f, 1.0f)
                "Safe pace: ~${"%.2f".format(weeklyKg)} kg/wk (${"%.1f".format(pct)}% body weight, max 1%/wk)"
            }
            goal == FitnessGoal.BUILD_MUSCLE -> "Gentle +250 kcal lean surplus for strength & recovery"
            else -> "Maintenance nourishment target"
        }

        val pref = FoodPreference.fromName(profile.foodPreference)
        val proteinRatio = when {
            pref == FoodPreference.HIGH_PROTEIN || goal == FitnessGoal.BUILD_MUSCLE -> 0.30f
            pref == FoodPreference.LOW_CARB -> 0.28f
            else -> 0.24f
        }
        val fatRatio = if (pref == FoodPreference.LOW_CARB) 0.40f else 0.27f
        val carbsRatio = (1f - proteinRatio - fatRatio).coerceAtLeast(0.20f)

        val proteinGrams = ((calories * proteinRatio) / 4f).roundToInt()
        val carbsGrams = ((calories * carbsRatio) / 4f).roundToInt()
        val fatGrams = ((calories * fatRatio) / 9f).roundToInt()
        val waterMl = (profile.weightKg * 35f).roundToInt().coerceIn(2000, 4000)
        val stepsTarget = when (goal) {
            FitnessGoal.LOSE_FAT -> 10000
            FitnessGoal.STAY_FIT -> 8500
            FitnessGoal.BUILD_MUSCLE -> 7500
        }
        return NutritionTargets(
            bmi = bmi,
            bmiCategory = bmiCategory,
            bmr = bmr,
            maintenanceCalories = maintenance,
            calories = calories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            waterMl = waterMl,
            stepsTarget = stepsTarget,
            deficitBlockedReason = blockReason,
            weeklyLossRateNote = weeklyLossNote,
            floorApplied = floorApplied
        )
    }

    fun scheduledTrainingIndices(daysPerWeek: Int): Set<Int> {
        return when (daysPerWeek.coerceIn(1, 7)) {
            1 -> setOf(0)
            2 -> setOf(0, 3)
            3 -> setOf(0, 2, 4)
            4 -> setOf(0, 1, 3, 4)
            5 -> setOf(0, 1, 2, 4, 5)
            6 -> setOf(0, 1, 2, 3, 4, 5)
            else -> setOf(0, 1, 2, 3, 4, 5, 6)
        }
    }

    fun adaptExercise(
        definition: ExerciseDefinition,
        profile: UserProfileEntity
    ): PlannedExercise {
        val level = FitnessLevel.fromName(profile.fitnessLevel)
        val mod = profile.difficultyModifier.coerceIn(-3, 6)
        val levelTier = when (level) {
            FitnessLevel.BEGINNER -> 0
            FitnessLevel.INTERMEDIATE -> 1
            FitnessLevel.ADVANCED -> 2
        }

        val sets = (definition.baseSets +
            (if (mod >= 3 || levelTier >= 2) 1 else 0) -
            (if (mod <= -2) 1 else 0))
            .coerceIn(2, 5)

        val repsOrSeconds = if (definition.isTimed) {
            (definition.baseReps + mod * 5 + levelTier * 10).coerceIn(20, 90)
        } else {
            (definition.baseReps + mod * 2 + levelTier * 2).coerceIn(6, 20)
        }

        val rest = (definition.restSeconds + (if (mod < 0) 15 else 0)).coerceIn(30, 120)

        return PlannedExercise(
            definition = definition,
            sets = sets,
            repsOrSeconds = repsOrSeconds,
            restSeconds = rest
        )
    }

    fun generateWeeklyPlan(profile: UserProfileEntity): List<WeeklyDayPlan> {
        val trainingDays = scheduledTrainingIndices(profile.daysPerWeek)
        val equipment = EquipmentType.fromName(profile.equipment)
        val goal = FitnessGoal.fromName(profile.goal)
        val injuriesLower = profile.injuries.lowercase()
        val activeInjuryKeywords = listOf("knee", "lower back", "back", "shoulder", "wrist", "ankle")
            .filter { it in injuriesLower }

        fun pickSafeExercises(category: ExerciseCategory, count: Int, offset: Int): List<PlannedExercise> {
            val allowedEquipment = when (equipment) {
                EquipmentType.NONE -> setOf(EquipmentType.NONE)
                EquipmentType.DUMBBELLS -> setOf(EquipmentType.DUMBBELLS, EquipmentType.NONE)
                EquipmentType.GYM -> setOf(EquipmentType.GYM, EquipmentType.DUMBBELLS, EquipmentType.NONE)
            }
            val safePool = ExerciseLibrary.allExercises.filter { ex ->
                ex.category == category &&
                    ex.equipment in allowedEquipment &&
                    ex.avoidForInjuries.none { tag -> activeInjuryKeywords.any { inj -> tag in inj || inj in tag } }
            }.sortedByDescending { it.equipment == equipment }

            val fallbackPool = safePool.ifEmpty {
                ExerciseLibrary.allExercises.filter { ex ->
                    ex.category == category &&
                        ex.avoidForInjuries.none { tag -> activeInjuryKeywords.any { inj -> tag in inj || inj in tag } }
                }.ifEmpty {
                    ExerciseLibrary.allExercises.filter { it.category == category }
                }
            }

            return List(count) { idx ->
                val chosen = fallbackPool[(idx + offset) % fallbackPool.size]
                adaptExercise(chosen, profile)
            }
        }

        val templates = when {
            profile.daysPerWeek <= 2 -> listOf(
                Triple("Full Body Foundation", StatAttribute.STRENGTH, listOf(ExerciseCategory.PUSH, ExerciseCategory.PULL, ExerciseCategory.LEGS, ExerciseCategory.CORE)),
                Triple("Full Body Conditioning", StatAttribute.STAMINA, listOf(ExerciseCategory.LEGS, ExerciseCategory.PUSH, ExerciseCategory.CORE, ExerciseCategory.CARDIO))
            )
            profile.daysPerWeek == 3 -> listOf(
                Triple("Push & Core Forge", StatAttribute.STRENGTH, listOf(ExerciseCategory.PUSH, ExerciseCategory.PUSH, ExerciseCategory.CORE, ExerciseCategory.CARDIO)),
                Triple("Pull & Stamina Builder", StatAttribute.STAMINA, listOf(ExerciseCategory.PULL, ExerciseCategory.PULL, ExerciseCategory.CORE, ExerciseCategory.CARDIO)),
                Triple("Legs & Agility Power", StatAttribute.AGILITY, listOf(ExerciseCategory.LEGS, ExerciseCategory.LEGS, ExerciseCategory.CORE, ExerciseCategory.CARDIO))
            )
            else -> listOf(
                Triple("Upper Push & Core", StatAttribute.STRENGTH, listOf(ExerciseCategory.PUSH, ExerciseCategory.PUSH, ExerciseCategory.CORE, ExerciseCategory.CARDIO)),
                Triple("Lower Body Strength", StatAttribute.STRENGTH, listOf(ExerciseCategory.LEGS, ExerciseCategory.LEGS, ExerciseCategory.CORE)),
                Triple("Upper Pull & Posture", StatAttribute.STAMINA, listOf(ExerciseCategory.PULL, ExerciseCategory.PULL, ExerciseCategory.CORE, ExerciseCategory.CARDIO)),
                Triple("Conditioning & Agility", StatAttribute.AGILITY, listOf(ExerciseCategory.CARDIO, ExerciseCategory.CARDIO, ExerciseCategory.LEGS, ExerciseCategory.CORE)),
                Triple("Full Body Iron Circuit", StatAttribute.STRENGTH, listOf(ExerciseCategory.PUSH, ExerciseCategory.PULL, ExerciseCategory.LEGS, ExerciseCategory.CORE))
            )
        }

        var sessionSlot = 0
        return (0..6).map { dayIdx ->
            val label = DateUtils.weekdayShortName(dayIdx)
            if (dayIdx !in trainingDays) {
                WeeklyDayPlan(
                    dayIndex = dayIdx,
                    dayLabel = label,
                    isRestDay = true,
                    title = "Rest & Active Recovery",
                    focusArea = StatAttribute.STAMINA,
                    durationMinutes = 15,
                    xpReward = REST_DAY_XP,
                    warmups = emptyList(),
                    exercises = emptyList(),
                    cooldowns = ExerciseLibrary.cooldownMovements
                )
            } else {
                val template = templates[sessionSlot % templates.size]
                val currentSlot = sessionSlot
                sessionSlot++

                val categories = if (goal == FitnessGoal.LOSE_FAT && ExerciseCategory.CARDIO !in template.third) {
                    template.third + ExerciseCategory.CARDIO
                } else {
                    template.third
                }

                val usedIds = mutableSetOf<String>()
                val picked = mutableListOf<PlannedExercise>()
                categories.forEachIndexed { idx, cat ->
                    val candidates = pickSafeExercises(cat, 3, currentSlot + idx)
                    val unique = candidates.firstOrNull { it.definition.id !in usedIds } ?: candidates.first()
                    usedIds.add(unique.definition.id)
                    picked.add(unique)
                }

                val estMinutes = (picked.sumOf { it.sets * 2 } + 8).coerceIn(20, 60)
                val xp = (90 + (profile.difficultyModifier.coerceAtLeast(0) * 5)).coerceIn(80, 140)

                WeeklyDayPlan(
                    dayIndex = dayIdx,
                    dayLabel = label,
                    isRestDay = false,
                    title = template.first,
                    focusArea = template.second,
                    durationMinutes = estMinutes,
                    xpReward = xp,
                    warmups = ExerciseLibrary.warmupMovements,
                    exercises = picked,
                    cooldowns = ExerciseLibrary.cooldownMovements
                )
            }
        }
    }

    fun getMealSuggestions(preference: FoodPreference): List<MealSuggestion> {
        return when (preference) {
            FoodPreference.VEGAN -> listOf(
                MealSuggestion("Breakfast", "Tofu Scramble & Oats", 460, 28, 52, 14),
                MealSuggestion("Lunch", "Lentil Quinoa Power Bowl", 590, 32, 74, 16),
                MealSuggestion("Dinner", "Tempeh Stir-Fry & Brown Rice", 620, 38, 68, 18),
                MealSuggestion("Snack", "Roasted Edamame & Almond Shake", 290, 22, 18, 12)
            )
            FoodPreference.VEGETARIAN -> listOf(
                MealSuggestion("Breakfast", "Greek Yogurt, Berries & Chia", 410, 30, 44, 12),
                MealSuggestion("Lunch", "Paneer & Chickpea Grain Bowl", 610, 36, 60, 22),
                MealSuggestion("Dinner", "Cottage Cheese & Roasted Veggie Pasta", 580, 34, 66, 16),
                MealSuggestion("Snack", "Whey Smoothie & Almonds", 280, 26, 16, 11)
            )
            FoodPreference.LOW_CARB -> listOf(
                MealSuggestion("Breakfast", "3-Egg Avocado Omelette", 470, 30, 8, 34),
                MealSuggestion("Lunch", "Grilled Chicken Caesar Salad", 540, 46, 12, 32),
                MealSuggestion("Dinner", "Baked Salmon & Garlic Asparagus", 600, 44, 14, 38),
                MealSuggestion("Snack", "Mixed Nuts & Greek Yogurt", 270, 18, 9, 19)
            )
            FoodPreference.HIGH_PROTEIN -> listOf(
                MealSuggestion("Breakfast", "Egg Whites, Oats & Whey Bowl", 490, 44, 50, 11),
                MealSuggestion("Lunch", "Chicken Breast, Rice & Broccoli", 620, 54, 64, 12),
                MealSuggestion("Dinner", "Lean Beef / Turkey & Sweet Potato", 650, 52, 58, 18),
                MealSuggestion("Snack", "Double Scoop Protein & Banana", 310, 40, 28, 3)
            )
            FoodPreference.BALANCED -> listOf(
                MealSuggestion("Breakfast", "Eggs, Whole-Grain Toast & Fruit", 450, 26, 48, 16),
                MealSuggestion("Lunch", "Grilled Chicken Quinoa Bowl", 580, 40, 58, 18),
                MealSuggestion("Dinner", "Seared Salmon, Rice & Greens", 630, 42, 60, 22),
                MealSuggestion("Snack", "Greek Yogurt & Apple Slices", 240, 16, 28, 6)
            )
        }
    }

    const val WEEKLY_CHEST_XP = 150
    const val WEEKLY_CHEST_TARGET_SCORE = 10

    data class AchievementDefinition(
        val id: String,
        val title: String,
        val description: String,
        val xpReward: Int,
        val badge: String
    )

    data class WeeklyChestProgress(
        val weekKey: String,
        val currentScore: Int,
        val targetScore: Int,
        val questsThisWeek: Int,
        val workoutsThisWeek: Int,
        val isUnlocked: Boolean,
        val isClaimed: Boolean,
        val rewardXp: Int = WEEKLY_CHEST_XP
    ) {
        val progressFraction: Float
            get() = (currentScore.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    val achievementCatalog: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            id = "first_quest",
            title = "First Spark",
            description = "Complete your very first daily quest.",
            xpReward = 30,
            badge = "Quest"
        ),
        AchievementDefinition(
            id = "full_clear",
            title = "Daily Champion",
            description = "Complete all 4 daily quests in a single day.",
            xpReward = 60,
            badge = "4/4 Clear"
        ),
        AchievementDefinition(
            id = "streak_3",
            title = "Momentum Builder",
            description = "Maintain a 3-day active streak.",
            xpReward = 50,
            badge = "3d Streak"
        ),
        AchievementDefinition(
            id = "streak_7",
            title = "Iron Discipline",
            description = "Maintain a 7-day active streak.",
            xpReward = 100,
            badge = "7d Streak"
        ),
        AchievementDefinition(
            id = "workouts_5",
            title = "Forge Apprentice",
            description = "Complete 5 training sessions.",
            xpReward = 75,
            badge = "5 Workouts"
        ),
        AchievementDefinition(
            id = "workouts_15",
            title = "Iron Veteran",
            description = "Complete 15 training sessions.",
            xpReward = 150,
            badge = "15 Workouts"
        ),
        AchievementDefinition(
            id = "hydration_hero",
            title = "Hydration Guardian",
            description = "Drink at least 2,000 ml of water in one day.",
            xpReward = 40,
            badge = "2L Water"
        ),
        AchievementDefinition(
            id = "rank_silver",
            title = "Silver Ascendant",
            description = "Reach Level 10 and unlock Silver rank.",
            xpReward = 120,
            badge = "Level 10"
        )
    )

    fun evaluateEarnedAchievementIds(
        profile: UserProfileEntity,
        recentActivities: List<com.example.data.local.DailyActivityEntity>
    ): Set<String> {
        val earned = mutableSetOf<String>()
        val anyQuestCompleted = recentActivities.any {
            it.workoutDone || it.stepsDone || it.waterDone || it.mealsDone || it.restDayDone
        }
        val anyFullClear = recentActivities.any {
            it.workoutDone && it.stepsDone && it.waterDone && it.mealsDone
        }
        val anyHydration2L = recentActivities.any { it.waterMl >= 2000 || it.waterDone }
        val level = calculateLevelProgress(profile.totalXp).level

        if (anyQuestCompleted) earned.add("first_quest")
        if (anyFullClear) earned.add("full_clear")
        if (profile.bestStreak >= 3 || profile.currentStreak >= 3) earned.add("streak_3")
        if (profile.bestStreak >= 7 || profile.currentStreak >= 7) earned.add("streak_7")
        if (profile.completedWorkoutsCount >= 5) earned.add("workouts_5")
        if (profile.completedWorkoutsCount >= 15) earned.add("workouts_15")
        if (anyHydration2L) earned.add("hydration_hero")
        if (level >= 10) earned.add("rank_silver")

        return earned
    }

    fun calculateWeeklyChestProgress(
        weekKey: String,
        weekDates: Set<String>,
        recentActivities: List<com.example.data.local.DailyActivityEntity>,
        workoutLogs: List<com.example.data.local.WorkoutLogEntity>,
        isClaimed: Boolean
    ): WeeklyChestProgress {
        val weekActivities = recentActivities.filter { it.date in weekDates }
        val questsThisWeek = weekActivities.sumOf { d ->
            listOf(d.workoutDone, d.stepsDone, d.waterDone, d.mealsDone).count { it } +
                if (d.restDayDone) 1 else 0
        }
        val workoutsThisWeek = workoutLogs.count { it.date in weekDates }
        val score = questsThisWeek + (workoutsThisWeek * 2)
        return WeeklyChestProgress(
            weekKey = weekKey,
            currentScore = score,
            targetScore = WEEKLY_CHEST_TARGET_SCORE,
            questsThisWeek = questsThisWeek,
            workoutsThisWeek = workoutsThisWeek,
            isUnlocked = score >= WEEKLY_CHEST_TARGET_SCORE,
            isClaimed = isClaimed
        )
    }
}
