package com.example

import com.example.data.DateUtils
import com.example.data.ExerciseLibrary
import com.example.data.NutritionCatalog
import com.example.data.RpgEngine
import com.example.data.local.DailyActivityEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.model.EquipmentType
import com.example.data.model.ExerciseCategory
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.FoodPreference
import com.example.data.model.RankTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RpgEngineTest {

    private fun sampleProfile(
        age: Int = 27,
        gender: String = "Male",
        heightCm: Float = 178f,
        weightKg: Float = 76f,
        level: FitnessLevel = FitnessLevel.BEGINNER,
        goal: FitnessGoal = FitnessGoal.STAY_FIT,
        equipment: EquipmentType = EquipmentType.NONE,
        daysPerWeek: Int = 4,
        injuries: String = "None",
        totalXp: Int = 0,
        difficultyModifier: Int = 0,
        isPregnantOrBreastfeeding: Boolean = false
    ) = UserProfileEntity(
        name = "Alex",
        age = age,
        gender = gender,
        heightCm = heightCm,
        weightKg = weightKg,
        goalWeightKg = 72f,
        goal = goal.name,
        fitnessLevel = level.name,
        equipment = equipment.name,
        daysPerWeek = daysPerWeek,
        foodPreference = FoodPreference.HIGH_PROTEIN.name,
        injuries = injuries,
        totalXp = totalXp,
        difficultyModifier = difficultyModifier,
        isPregnantOrBreastfeeding = isPregnantOrBreastfeeding,
        onboardingCompleted = true
    )

    @Test
    fun levelAndRankProgressionScalesCorrectly() {
        val lv1 = RpgEngine.calculateLevelProgress(0)
        assertEquals(1, lv1.level)
        assertEquals(RankTier.ROOKIE, lv1.rank)

        val lv2 = RpgEngine.calculateLevelProgress(150)
        assertEquals(2, lv2.level)
        assertEquals(0, lv2.currentLevelXp)
        assertEquals(200, lv2.xpForNextLevel)

        val lv5 = RpgEngine.calculateLevelProgress(900)
        assertEquals(5, lv5.level)
        assertEquals(RankTier.BRONZE, lv5.rank)
    }

    @Test
    fun statsReflectBaseLevelGoalAndEarnedBonuses() {
        val profile = sampleProfile(
            level = FitnessLevel.INTERMEDIATE,
            goal = FitnessGoal.BUILD_MUSCLE
        ).copy(strengthBonus = 4, staminaBonus = 2, agilityBonus = 1, disciplineBonus = 5)

        val stats = RpgEngine.calculateStats(profile)
        assertEquals(18 + 3 + 4, stats.strength)
        assertEquals(18 + 2, stats.stamina)
        assertEquals(18 + 1, stats.agility)
        assertEquals(18 + 5, stats.discipline)
    }

    @Test
    fun weeklyPlanMatchesDaysAndAvoidsInjuries() {
        val profile = sampleProfile(
            equipment = EquipmentType.DUMBBELLS,
            daysPerWeek = 4,
            injuries = "Knee"
        )
        val week = RpgEngine.generateWeeklyPlan(profile)
        assertEquals(7, week.size)
        assertEquals(4, week.count { !it.isRestDay })
        assertEquals(3, week.count { it.isRestDay })

        val allPlannedExercises = week.flatMap { it.exercises }
        assertTrue(allPlannedExercises.isNotEmpty())
        assertTrue(allPlannedExercises.none { "knee" in it.definition.avoidForInjuries })
        assertTrue(week.first { !it.isRestDay }.warmups.isNotEmpty())
        assertTrue(week.first { !it.isRestDay }.cooldowns.isNotEmpty())
    }

    @Test
    fun difficultyModifierScalesRepsAndRest() {
        val exercise = ExerciseLibrary.allExercises.first { !it.isTimed }
        val standard = RpgEngine.adaptExercise(exercise, sampleProfile(difficultyModifier = 0))
        val harder = RpgEngine.adaptExercise(exercise, sampleProfile(difficultyModifier = 2))
        val easier = RpgEngine.adaptExercise(exercise, sampleProfile(difficultyModifier = -2))

        assertTrue(harder.repsOrSeconds > standard.repsOrSeconds)
        assertTrue(easier.repsOrSeconds < standard.repsOrSeconds)
        assertTrue(easier.restSeconds > standard.restSeconds)
    }

    @Test
    fun exerciseLibraryCoversAllFiveCategories() {
        val categories = ExerciseLibrary.allExercises.map { it.category }.toSet()
        assertEquals(ExerciseCategory.entries.toSet(), categories)
    }

    @Test
    fun nutritionRespectsFloorsAndBmiAndSafeLossPace() {
        // Light male trying to lose fat should never drop below 1500 kcal
        val smallMale = RpgEngine.calculateNutritionTargets(
            sampleProfile(
                age = 45,
                gender = "Male",
                heightCm = 165f,
                weightKg = 55f,
                daysPerWeek = 1,
                goal = FitnessGoal.LOSE_FAT
            )
        )
        assertTrue(smallMale.calories >= 1500)

        // Light female trying to lose fat should never drop below 1200 kcal
        val smallFemale = RpgEngine.calculateNutritionTargets(
            sampleProfile(
                age = 45,
                gender = "Female",
                heightCm = 152f,
                weightKg = 46f,
                daysPerWeek = 1,
                goal = FitnessGoal.LOSE_FAT
            )
        )
        assertTrue(smallFemale.calories >= 1200)

        // Safe weekly weight loss rate <= 1% body weight/week
        val standardMale = RpgEngine.calculateNutritionTargets(
            sampleProfile(
                weightKg = 80f,
                heightCm = 175f,
                goal = FitnessGoal.LOSE_FAT
            )
        )
        val weeklyLossKg = ((standardMale.maintenanceCalories - standardMale.calories) * 7f) / 7700f
        assertTrue(weeklyLossKg <= 80f * 0.01f + 0.01f)
        assertEquals("Overweight", standardMale.bmiCategory)
    }

    @Test
    fun deficitBlockedForUnder18UnderweightAndPregnantOrBreastfeeding() {
        val teen = RpgEngine.calculateNutritionTargets(
            sampleProfile(age = 16, weightKg = 72f, goal = FitnessGoal.LOSE_FAT)
        )
        assertTrue(teen.calories >= teen.maintenanceCalories)
        assertNotNull(teen.deficitBlockedReason)

        val underweight = RpgEngine.calculateNutritionTargets(
            sampleProfile(age = 25, heightCm = 180f, weightKg = 54f, goal = FitnessGoal.LOSE_FAT)
        )
        assertEquals("Underweight", underweight.bmiCategory)
        assertTrue(underweight.calories >= underweight.maintenanceCalories)
        assertNotNull(underweight.deficitBlockedReason)

        val pregnant = RpgEngine.calculateNutritionTargets(
            sampleProfile(
                age = 28,
                gender = "Female",
                weightKg = 68f,
                goal = FitnessGoal.LOSE_FAT,
                isPregnantOrBreastfeeding = true
            )
        )
        assertTrue(pregnant.calories >= pregnant.maintenanceCalories)
        assertNotNull(pregnant.deficitBlockedReason)
    }

    @Test
    fun pakistaniFoodCatalogAndMealPlanArePopulated() {
        val names = NutritionCatalog.pakistaniFoods.joinToString(" ") { it.name.lowercase() }
        listOf("roti", "daal", "chawal", "chicken", "eggs", "dahi", "sabzi", "fruit").forEach { staple ->
            assertTrue("Missing staple: $staple", staple in names)
        }
        val slots = NutritionCatalog.mealPlanOptionsBySlot(FoodPreference.BALANCED)
        assertEquals(4, slots.size)
        assertTrue(slots.values.all { it.size >= 3 })
    }

    @Test
    fun achievementEvaluationUnlocksExpectedBadges() {
        val highXpForLv10 = (1..9).sumOf { RpgEngine.xpRequiredForLevel(it) }
        val profile = sampleProfile(totalXp = highXpForLv10).copy(
            currentStreak = 7,
            bestStreak = 7,
            completedWorkoutsCount = 15
        )
        val activities = listOf(
            DailyActivityEntity(
                date = "2026-12-16",
                workoutDone = true,
                stepsDone = true,
                waterDone = true,
                mealsDone = true,
                waterMl = 2500
            )
        )
        val earned = RpgEngine.evaluateEarnedAchievementIds(profile, activities)
        assertEquals(
            setOf(
                "first_quest",
                "full_clear",
                "streak_3",
                "streak_7",
                "workouts_5",
                "workouts_15",
                "hydration_hero",
                "rank_silver"
            ),
            earned
        )
    }

    @Test
    fun weeklyRewardChestCalculatesScoreAndUnlockThreshold() {
        val weekDates = setOf("2026-12-14", "2026-12-15", "2026-12-16")
        val partial = RpgEngine.calculateWeeklyChestProgress(
            weekKey = "2026-W51",
            weekDates = weekDates,
            recentActivities = listOf(
                DailyActivityEntity(date = "2026-12-14", workoutDone = true, waterDone = true),
                DailyActivityEntity(date = "2026-12-01", workoutDone = true, stepsDone = true, waterDone = true, mealsDone = true)
            ),
            workoutLogs = listOf(
                WorkoutLogEntity(date = "2026-12-14", title = "Push", focusArea = "Strength", durationMinutes = 25, exercisesSummary = "Pushups", xpEarned = 90)
            ),
            isClaimed = false
        )
        assertEquals(2, partial.questsThisWeek)
        assertEquals(1, partial.workoutsThisWeek)
        assertEquals(4, partial.currentScore)
        assertFalse(partial.isUnlocked)

        val unlocked = RpgEngine.calculateWeeklyChestProgress(
            weekKey = "2026-W51",
            weekDates = weekDates,
            recentActivities = listOf(
                DailyActivityEntity(date = "2026-12-14", workoutDone = true, stepsDone = true, waterDone = true, mealsDone = true),
                DailyActivityEntity(date = "2026-12-15", restDayDone = true, waterDone = true)
            ),
            workoutLogs = listOf(
                WorkoutLogEntity(date = "2026-12-14", title = "Push", focusArea = "Strength", durationMinutes = 25, exercisesSummary = "Pushups", xpEarned = 90),
                WorkoutLogEntity(date = "2026-12-16", title = "Pull", focusArea = "Stamina", durationMinutes = 25, exercisesSummary = "Rows", xpEarned = 90)
            ),
            isClaimed = false
        )
        assertEquals(6, unlocked.questsThisWeek)
        assertEquals(2, unlocked.workoutsThisWeek)
        assertEquals(10, unlocked.currentScore)
        assertTrue(unlocked.isUnlocked)
        assertFalse(unlocked.isClaimed)
    }

    @Test
    fun weekDateUtilitiesProduceValidFormatAndIds() {
        val weekKey = DateUtils.currentWeekKey()
        assertTrue(Regex("^\\d{4}-W\\d{2}$").matches(weekKey))

        val weekDates = DateUtils.currentWeekDates()
        assertEquals(7, weekDates.size)
        assertTrue(DateUtils.todayIso() in weekDates)

        val syncId = DateUtils.generateSyncId("wl")
        assertTrue(Regex("^wl_[a-zA-Z0-9_\\-]+$").matches(syncId))
    }
}
