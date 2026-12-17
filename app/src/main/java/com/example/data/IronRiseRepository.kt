package com.example.data

import com.example.data.local.AchievementEntity
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.IronRiseDao
import com.example.data.local.MealLogEntity
import com.example.data.local.RewardChestEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.model.QuestType
import com.example.data.model.StatAttribute
import com.example.data.model.WorkoutFeedback
import com.example.data.remote.FirestoreSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IronRiseRepository(
    private val dao: IronRiseDao,
    private val cloudSync: FirestoreSyncRepository? = null
) {
    private var isCloudSignedIn: Boolean = false

    fun setCloudSignedIn(signedIn: Boolean) {
        isCloudSignedIn = signedIn
    }

    fun observeProfile(): Flow<UserProfileEntity?> = dao.observeProfile()

    fun observeTodayActivity(): Flow<DailyActivityEntity> {
        val today = DateUtils.todayIso()
        return dao.observeDailyActivity(today).map { it ?: DailyActivityEntity(date = today) }
    }

    fun observeRecentDailyActivities(): Flow<List<DailyActivityEntity>> =
        dao.observeRecentDailyActivities()

    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogs()

    fun observeTodayMeals(): Flow<List<MealLogEntity>> =
        dao.observeMealsForDate(DateUtils.todayIso())

    fun observeWeightLogs(): Flow<List<WeightLogEntity>> = dao.observeWeightLogs()

    fun observeBodyMeasurements(): Flow<List<BodyMeasurementEntity>> = dao.observeBodyMeasurements()

    fun observeAchievements(): Flow<List<AchievementEntity>> = dao.observeAchievements()

    fun observeRewardChests(): Flow<List<RewardChestEntity>> = dao.observeRewardChests()

    suspend fun syncInitialCloudState(): Result<Unit> {
        val sync = cloudSync ?: return Result.success(Unit)
        if (!isCloudSignedIn) return Result.success(Unit)
        return sync.performInitialCloudSync(dao)
    }

    suspend fun applyRemoteProfileSnapshot(remoteProfile: UserProfileEntity) {
        val local = dao.getProfileOnce()
        if (local == null || !local.onboardingCompleted || remoteProfile.totalXp >= local.totalXp) {
            dao.upsertProfile(remoteProfile)
        }
    }

    suspend fun saveOnboardingProfile(profile: UserProfileEntity) {
        val completed = profile.copy(
            id = 1,
            onboardingCompleted = true,
            lastActiveDate = ""
        )
        dao.upsertProfile(completed)
        val today = DateUtils.todayIso()
        val daily = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today).also {
            dao.upsertDailyActivity(it)
        }
        val initialWeight = WeightLogEntity(
            syncId = DateUtils.generateSyncId("wt"),
            date = today,
            weightKg = profile.weightKg,
            note = "Starting weight"
        )
        dao.insertWeightLog(initialWeight)

        if (isCloudSignedIn) {
            cloudSync?.upsertProfile(completed)
            cloudSync?.upsertDailyActivity(daily)
            cloudSync?.pushWeightLog(initialWeight)
        }
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        val updated = profile.copy(id = 1, onboardingCompleted = true)
        dao.upsertProfile(updated)
        if (isCloudSignedIn) {
            cloudSync?.upsertProfile(updated)
        }
    }

    suspend fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        val current = dao.getProfileOnce() ?: return
        val updated = current.copy(
            reminderEnabled = enabled,
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
        dao.upsertProfile(updated)
        if (isCloudSignedIn) {
            cloudSync?.upsertProfile(updated)
        }
    }

    suspend fun toggleQuest(questType: QuestType) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val targets = RpgEngine.calculateNutritionTargets(profile)
        val current = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)

        val wasDone = when (questType) {
            QuestType.WORKOUT -> current.workoutDone
            QuestType.STEPS -> current.stepsDone
            QuestType.WATER -> current.waterDone
            QuestType.MEALS -> current.mealsDone
        }
        val nowDone = !wasDone

        var updatedDaily = when (questType) {
            QuestType.WORKOUT -> current.copy(workoutDone = nowDone)
            QuestType.STEPS -> current.copy(
                stepsDone = nowDone,
                stepsCount = if (nowDone && current.stepsCount < targets.stepsTarget) {
                    targets.stepsTarget
                } else {
                    current.stepsCount
                }
            )
            QuestType.WATER -> current.copy(
                waterDone = nowDone,
                waterMl = if (nowDone && current.waterMl < targets.waterMl) {
                    targets.waterMl
                } else {
                    current.waterMl
                }
            )
            QuestType.MEALS -> current.copy(mealsDone = nowDone)
        }

        val xpDelta = if (nowDone) questType.xpReward else -questType.xpReward
        var strDelta = 0
        var staDelta = 0
        var agiDelta = 0
        var disDelta = 0

        val sign = if (nowDone) 1 else -1
        when (questType) {
            QuestType.WORKOUT -> {
                strDelta += sign
                disDelta += sign
            }
            QuestType.STEPS -> {
                staDelta += sign
                agiDelta += sign
            }
            QuestType.WATER -> {
                staDelta += sign
            }
            QuestType.MEALS -> {
                disDelta += sign
            }
        }

        val allFourDone = updatedDaily.workoutDone &&
            updatedDaily.stepsDone &&
            updatedDaily.waterDone &&
            updatedDaily.mealsDone

        var fullDayXpDelta = 0
        if (allFourDone && !updatedDaily.fullDayBonusAwarded) {
            updatedDaily = updatedDaily.copy(fullDayBonusAwarded = true)
            fullDayXpDelta = RpgEngine.FULL_DAY_BONUS_XP
            disDelta += 3
        } else if (!allFourDone && updatedDaily.fullDayBonusAwarded) {
            updatedDaily = updatedDaily.copy(fullDayBonusAwarded = false)
            fullDayXpDelta = -RpgEngine.FULL_DAY_BONUS_XP
            disDelta -= 3
        }

        var updatedProfile = applyStreakIfNeeded(
            profile = profile,
            daily = updatedDaily,
            today = today,
            onStreakGranted = { updatedDaily = updatedDaily.copy(streakAwarded = true) }
        )

        updatedProfile = updatedProfile.copy(
            totalXp = (updatedProfile.totalXp + xpDelta + fullDayXpDelta).coerceAtLeast(0),
            strengthBonus = (updatedProfile.strengthBonus + strDelta).coerceAtLeast(0),
            staminaBonus = (updatedProfile.staminaBonus + staDelta).coerceAtLeast(0),
            agilityBonus = (updatedProfile.agilityBonus + agiDelta).coerceAtLeast(0),
            disciplineBonus = (updatedProfile.disciplineBonus + disDelta).coerceAtLeast(0)
        )

        dao.upsertDailyActivity(updatedDaily)
        val finalProfile = evaluateAndAwardAchievements(updatedProfile)
        if (isCloudSignedIn) {
            cloudSync?.upsertDailyActivity(updatedDaily)
            cloudSync?.upsertProfile(finalProfile)
        }
    }

    suspend fun addSteps(delta: Int) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val targets = RpgEngine.calculateNutritionTargets(profile)
        val current = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)

        val newSteps = (current.stepsCount + delta).coerceIn(0, 50000)
        val updatedDaily = current.copy(stepsCount = newSteps)
        dao.upsertDailyActivity(updatedDaily)
        if (isCloudSignedIn) {
            cloudSync?.upsertDailyActivity(updatedDaily)
        }

        if (!current.stepsDone && newSteps >= targets.stepsTarget) {
            toggleQuest(QuestType.STEPS)
        } else if (current.stepsDone && newSteps < targets.stepsTarget) {
            toggleQuest(QuestType.STEPS)
        }
    }

    suspend fun addWater(deltaMl: Int) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val targets = RpgEngine.calculateNutritionTargets(profile)
        val current = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)

        val newWater = (current.waterMl + deltaMl).coerceIn(0, 8000)
        val updatedDaily = current.copy(waterMl = newWater)
        dao.upsertDailyActivity(updatedDaily)

        if (!current.waterDone && newWater >= targets.waterMl) {
            toggleQuest(QuestType.WATER)
        } else if (current.waterDone && newWater < targets.waterMl) {
            toggleQuest(QuestType.WATER)
        } else {
            val finalProfile = evaluateAndAwardAchievements(profile)
            if (isCloudSignedIn) {
                cloudSync?.upsertDailyActivity(updatedDaily)
                cloudSync?.upsertProfile(finalProfile)
            }
        }
    }

    suspend fun logWorkoutSession(
        title: String,
        focusArea: StatAttribute,
        durationMinutes: Int,
        exercisesSummary: String,
        sessionXp: Int,
        feedback: WorkoutFeedback = WorkoutFeedback.JUST_RIGHT
    ) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return

        val workoutLog = WorkoutLogEntity(
            syncId = DateUtils.generateSyncId("wl"),
            date = today,
            title = title,
            focusArea = focusArea.label,
            durationMinutes = durationMinutes,
            exercisesSummary = exercisesSummary,
            xpEarned = sessionXp
        )
        dao.insertWorkoutLog(workoutLog)

        val nextCount = profile.completedWorkoutsCount + 1
        val nextDifficulty = when (feedback) {
            WorkoutFeedback.TOO_HARD -> (profile.difficultyModifier - 1).coerceAtLeast(-3)
            WorkoutFeedback.TOO_EASY -> (profile.difficultyModifier + 1).coerceAtMost(6)
            WorkoutFeedback.JUST_RIGHT -> {
                if (nextCount % 2 == 0) (profile.difficultyModifier + 1).coerceAtMost(6)
                else profile.difficultyModifier
            }
        }

        val currentDaily = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)
        var updatedProfile = profile.copy(
            totalXp = profile.totalXp + sessionXp,
            strengthBonus = profile.strengthBonus + if (focusArea == StatAttribute.STRENGTH) 2 else 0,
            staminaBonus = profile.staminaBonus + if (focusArea == StatAttribute.STAMINA) 2 else 0,
            agilityBonus = profile.agilityBonus + if (focusArea == StatAttribute.AGILITY) 2 else 0,
            disciplineBonus = profile.disciplineBonus + 1,
            completedWorkoutsCount = nextCount,
            difficultyModifier = nextDifficulty
        )
        dao.upsertProfile(updatedProfile)
        if (isCloudSignedIn) {
            cloudSync?.pushWorkoutLog(workoutLog)
        }

        if (!currentDaily.workoutDone) {
            toggleQuest(QuestType.WORKOUT)
        } else {
            var daily = currentDaily
            updatedProfile = applyStreakIfNeeded(
                profile = updatedProfile,
                daily = daily,
                today = today,
                onStreakGranted = { daily = daily.copy(streakAwarded = true) }
            )
            dao.upsertDailyActivity(daily)
            val finalProfile = evaluateAndAwardAchievements(updatedProfile)
            if (isCloudSignedIn) {
                cloudSync?.upsertDailyActivity(daily)
                cloudSync?.upsertProfile(finalProfile)
            }
        }
    }

    suspend fun completeRestDay() {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val currentDaily = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)
        if (currentDaily.restDayDone) return

        var updatedDaily = currentDaily.copy(restDayDone = true)
        var updatedProfile = applyStreakIfNeeded(
            profile = profile,
            daily = updatedDaily,
            today = today,
            onStreakGranted = { updatedDaily = updatedDaily.copy(streakAwarded = true) }
        )
        updatedProfile = updatedProfile.copy(
            totalXp = updatedProfile.totalXp + RpgEngine.REST_DAY_XP,
            staminaBonus = updatedProfile.staminaBonus + 1,
            disciplineBonus = updatedProfile.disciplineBonus + 1
        )
        dao.upsertDailyActivity(updatedDaily)
        val finalProfile = evaluateAndAwardAchievements(updatedProfile)
        if (isCloudSignedIn) {
            cloudSync?.upsertDailyActivity(updatedDaily)
            cloudSync?.upsertProfile(finalProfile)
        }
    }

    suspend fun reportSessionTooHardOnly() {
        val profile = dao.getProfileOnce() ?: return
        val updated = profile.copy(difficultyModifier = (profile.difficultyModifier - 1).coerceAtLeast(-3))
        dao.upsertProfile(updated)
        if (isCloudSignedIn) {
            cloudSync?.upsertProfile(updated)
        }
    }

    suspend fun logMeal(
        mealType: String,
        name: String,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        portionLabel: String = "1 serving"
    ) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val mealXp = 20

        val meal = MealLogEntity(
            syncId = DateUtils.generateSyncId("ml"),
            date = today,
            mealType = mealType,
            name = name,
            calories = calories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            portionLabel = portionLabel,
            xpEarned = mealXp
        )
        dao.insertMealLog(meal)

        val updatedProfile = profile.copy(totalXp = profile.totalXp + mealXp)
        val finalProfile = evaluateAndAwardAchievements(updatedProfile)

        if (isCloudSignedIn) {
            cloudSync?.pushMealLog(meal)
            cloudSync?.upsertProfile(finalProfile)
        }

        val todaysMeals = dao.getMealsForDateOnce(today)
        val currentDaily = dao.getDailyActivityOnce(today) ?: DailyActivityEntity(date = today)
        if (!currentDaily.mealsDone && todaysMeals.size >= 3) {
            toggleQuest(QuestType.MEALS)
        }
    }

    suspend fun deleteMeal(meal: MealLogEntity) {
        dao.deleteMealLog(meal.id)
        val profile = dao.getProfileOnce() ?: return
        val updated = profile.copy(totalXp = (profile.totalXp - meal.xpEarned).coerceAtLeast(0))
        dao.upsertProfile(updated)
        if (isCloudSignedIn) {
            cloudSync?.deleteMealLog(meal.syncId)
            cloudSync?.upsertProfile(updated)
        }
    }

    suspend fun logWeight(weightKg: Float, note: String) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val entry = WeightLogEntity(
            syncId = DateUtils.generateSyncId("wt"),
            date = today,
            weightKg = weightKg,
            note = note
        )
        dao.insertWeightLog(entry)
        val updated = profile.copy(
            weightKg = weightKg,
            totalXp = profile.totalXp + 15,
            disciplineBonus = profile.disciplineBonus + 1
        )
        val finalProfile = evaluateAndAwardAchievements(updated)
        if (isCloudSignedIn) {
            cloudSync?.pushWeightLog(entry)
            cloudSync?.upsertProfile(finalProfile)
        }
    }

    suspend fun deleteWeightLog(entry: WeightLogEntity) {
        dao.deleteWeightLog(entry.id)
        if (isCloudSignedIn) {
            cloudSync?.deleteWeightLog(entry.syncId)
        }
    }

    suspend fun logBodyMeasurement(
        waistCm: Float,
        chestCm: Float,
        hipsCm: Float,
        armsCm: Float,
        thighsCm: Float
    ) {
        val today = DateUtils.todayIso()
        val profile = dao.getProfileOnce() ?: return
        val entry = BodyMeasurementEntity(
            syncId = DateUtils.generateSyncId("bm"),
            date = today,
            waistCm = waistCm,
            chestCm = chestCm,
            hipsCm = hipsCm,
            armsCm = armsCm,
            thighsCm = thighsCm
        )
        dao.insertBodyMeasurement(entry)
        val updated = profile.copy(
            totalXp = profile.totalXp + 15,
            disciplineBonus = profile.disciplineBonus + 1
        )
        val finalProfile = evaluateAndAwardAchievements(updated)
        if (isCloudSignedIn) {
            cloudSync?.pushBodyMeasurement(entry)
            cloudSync?.upsertProfile(finalProfile)
        }
    }

    suspend fun deleteBodyMeasurement(entry: BodyMeasurementEntity) {
        dao.deleteBodyMeasurement(entry.id)
        if (isCloudSignedIn) {
            cloudSync?.deleteBodyMeasurement(entry.syncId)
        }
    }

    suspend fun claimWeeklyRewardChest(): Boolean {
        val profile = dao.getProfileOnce() ?: return false
        val weekKey = DateUtils.currentWeekKey()
        if (dao.getRewardChestOnce(weekKey) != null) return false

        val weekDates = DateUtils.currentWeekDates()
        val recent = dao.getAllDailyActivitiesOnce()
        val workouts = dao.getAllWorkoutLogsOnce()
        val progress = RpgEngine.calculateWeeklyChestProgress(
            weekKey = weekKey,
            weekDates = weekDates,
            recentActivities = recent,
            workoutLogs = workouts,
            isClaimed = false
        )
        if (!progress.isUnlocked) return false

        val today = DateUtils.todayIso()
        val chest = RewardChestEntity(
            weekKey = weekKey,
            xpAwarded = progress.rewardXp,
            claimedDate = today
        )
        dao.upsertRewardChest(chest)

        val boosted = profile.copy(
            totalXp = profile.totalXp + progress.rewardXp,
            strengthBonus = profile.strengthBonus + 1,
            staminaBonus = profile.staminaBonus + 1,
            agilityBonus = profile.agilityBonus + 1,
            disciplineBonus = profile.disciplineBonus + 1
        )
        val finalProfile = evaluateAndAwardAchievements(boosted)
        if (isCloudSignedIn) {
            cloudSync?.pushRewardChest(chest)
            cloudSync?.upsertProfile(finalProfile)
        }
        return true
    }

    suspend fun deleteCloudAccountData(): Result<Unit> {
        return cloudSync?.deleteAllUserCloudData() ?: Result.success(Unit)
    }

    suspend fun clearAllLocalData() {
        dao.clearProfiles()
        dao.clearDailyActivities()
        dao.clearWorkoutLogs()
        dao.clearMealLogs()
        dao.clearWeightLogs()
        dao.clearBodyMeasurements()
        dao.clearAchievements()
        dao.clearRewardChests()
    }

    private suspend fun evaluateAndAwardAchievements(profile: UserProfileEntity): UserProfileEntity {
        val recent = dao.getAllDailyActivitiesOnce()
        val earnedIds = RpgEngine.evaluateEarnedAchievementIds(profile, recent)
        val existingIds = dao.getAllAchievementsOnce().map { it.achievementId }.toSet()
        val newlyUnlockedIds = earnedIds - existingIds

        if (newlyUnlockedIds.isEmpty()) {
            dao.upsertProfile(profile)
            return profile
        }

        val today = DateUtils.todayIso()
        var bonusXp = 0
        for (def in RpgEngine.achievementCatalog) {
            if (def.id in newlyUnlockedIds) {
                val entity = AchievementEntity(
                    achievementId = def.id,
                    unlockedDate = today,
                    xpAwarded = def.xpReward
                )
                dao.upsertAchievement(entity)
                bonusXp += def.xpReward
                if (isCloudSignedIn) {
                    cloudSync?.pushAchievement(entity)
                }
            }
        }
        val updated = profile.copy(totalXp = profile.totalXp + bonusXp)
        dao.upsertProfile(updated)
        return updated
    }

    private fun applyStreakIfNeeded(
        profile: UserProfileEntity,
        daily: DailyActivityEntity,
        today: String,
        onStreakGranted: () -> Unit
    ): UserProfileEntity {
        val hasActivity = daily.workoutDone ||
            daily.stepsDone ||
            daily.waterDone ||
            daily.mealsDone ||
            daily.restDayDone
        if (!hasActivity || daily.streakAwarded) return profile

        onStreakGranted()
        val daysGap = DateUtils.daysBetween(profile.lastActiveDate, today)
        val trainingDays = RpgEngine.scheduledTrainingIndices(profile.daysPerWeek)
        val todayWeekday = DateUtils.todayWeekdayIndex()

        // Rest days keep the streak intact without punishment!
        val keptViaRestDays = if (daysGap > 1 && daysGap <= 7) {
            (1 until daysGap).all { backOffset ->
                val dayIndex = (todayWeekday - backOffset).mod(7)
                dayIndex !in trainingDays
            }
        } else {
            false
        }

        val nextStreak = when {
            profile.lastActiveDate.isBlank() -> 1
            profile.lastActiveDate == today -> profile.currentStreak.coerceAtLeast(1)
            daysGap == 1 || keptViaRestDays -> profile.currentStreak + 1
            else -> 1
        }
        return profile.copy(
            currentStreak = nextStreak,
            bestStreak = maxOf(profile.bestStreak, nextStreak),
            lastActiveDate = today,
            disciplineBonus = profile.disciplineBonus + 1
        )
    }
}
