package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IronRiseDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM daily_activity WHERE date = :date LIMIT 1")
    fun observeDailyActivity(date: String): Flow<DailyActivityEntity?>

    @Query("SELECT * FROM daily_activity WHERE date = :date LIMIT 1")
    suspend fun getDailyActivityOnce(date: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activity ORDER BY date DESC LIMIT 35")
    fun observeRecentDailyActivities(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity")
    suspend fun getAllDailyActivitiesOnce(): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC LIMIT 30")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    suspend fun getAllWorkoutLogsOnce(): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs WHERE syncId = :syncId LIMIT 1")
    suspend fun getWorkoutLogBySyncId(syncId: String): WorkoutLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteWorkoutLog(id: Long)

    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY timestamp DESC")
    fun observeMealsForDate(date: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY timestamp DESC")
    suspend fun getMealsForDateOnce(date: String): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC")
    suspend fun getAllMealLogsOnce(): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE syncId = :syncId LIMIT 1")
    suspend fun getMealLogBySyncId(syncId: String): MealLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(meal: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun deleteMealLog(id: Long)

    @Query("DELETE FROM meal_logs WHERE syncId = :syncId")
    suspend fun deleteMealLogBySyncId(syncId: String)

    @Query("SELECT * FROM weight_logs ORDER BY timestamp ASC")
    fun observeWeightLogs(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY timestamp ASC")
    suspend fun getAllWeightLogsOnce(): List<WeightLogEntity>

    @Query("SELECT * FROM weight_logs WHERE syncId = :syncId LIMIT 1")
    suspend fun getWeightLogBySyncId(syncId: String): WeightLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(entry: WeightLogEntity)

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLog(id: Long)

    @Query("DELETE FROM weight_logs WHERE syncId = :syncId")
    suspend fun deleteWeightLogBySyncId(syncId: String)

    @Query("SELECT * FROM body_measurements ORDER BY timestamp DESC")
    fun observeBodyMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY timestamp DESC")
    suspend fun getAllBodyMeasurementsOnce(): List<BodyMeasurementEntity>

    @Query("SELECT * FROM body_measurements WHERE syncId = :syncId LIMIT 1")
    suspend fun getBodyMeasurementBySyncId(syncId: String): BodyMeasurementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyMeasurement(entry: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteBodyMeasurement(id: Long)

    @Query("DELETE FROM body_measurements WHERE syncId = :syncId")
    suspend fun deleteBodyMeasurementBySyncId(syncId: String)

    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM reward_chests ORDER BY claimedAt DESC")
    fun observeRewardChests(): Flow<List<RewardChestEntity>>

    @Query("SELECT * FROM reward_chests WHERE weekKey = :weekKey LIMIT 1")
    suspend fun getRewardChestOnce(weekKey: String): RewardChestEntity?

    @Query("SELECT * FROM reward_chests")
    suspend fun getAllRewardChestsOnce(): List<RewardChestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardChest(chest: RewardChestEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearProfiles()

    @Query("DELETE FROM daily_activity")
    suspend fun clearDailyActivities()

    @Query("DELETE FROM workout_logs")
    suspend fun clearWorkoutLogs()

    @Query("DELETE FROM meal_logs")
    suspend fun clearMealLogs()

    @Query("DELETE FROM weight_logs")
    suspend fun clearWeightLogs()

    @Query("DELETE FROM body_measurements")
    suspend fun clearBodyMeasurements()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM reward_chests")
    suspend fun clearRewardChests()
}
