package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.DateUtils

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val age: Int,
    val gender: String,
    val heightCm: Float,
    val weightKg: Float,
    val goalWeightKg: Float,
    val goal: String,
    val fitnessLevel: String,
    val equipment: String,
    val daysPerWeek: Int,
    val foodPreference: String,
    val injuries: String,
    val totalXp: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDate: String = "",
    val onboardingCompleted: Boolean = false,
    val strengthBonus: Int = 0,
    val staminaBonus: Int = 0,
    val agilityBonus: Int = 0,
    val disciplineBonus: Int = 0,
    val difficultyModifier: Int = 0,
    val completedWorkoutsCount: Int = 0,
    val isPregnantOrBreastfeeding: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val date: String,
    val workoutDone: Boolean = false,
    val stepsDone: Boolean = false,
    val waterDone: Boolean = false,
    val mealsDone: Boolean = false,
    val restDayDone: Boolean = false,
    val stepsCount: Int = 0,
    val waterMl: Int = 0,
    val streakAwarded: Boolean = false,
    val fullDayBonusAwarded: Boolean = false
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = DateUtils.generateSyncId("wl"),
    val date: String,
    val title: String,
    val focusArea: String,
    val durationMinutes: Int,
    val exercisesSummary: String,
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = DateUtils.generateSyncId("ml"),
    val date: String,
    val mealType: String,
    val name: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val portionLabel: String = "1 serving",
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = DateUtils.generateSyncId("wt"),
    val date: String,
    val weightKg: Float,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = DateUtils.generateSyncId("bm"),
    val date: String,
    val waistCm: Float,
    val chestCm: Float,
    val hipsCm: Float,
    val armsCm: Float,
    val thighsCm: Float,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: String,
    val unlockedDate: String,
    val xpAwarded: Int,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reward_chests")
data class RewardChestEntity(
    @PrimaryKey val weekKey: String,
    val xpAwarded: Int,
    val claimedDate: String,
    val claimedAt: Long = System.currentTimeMillis()
)
