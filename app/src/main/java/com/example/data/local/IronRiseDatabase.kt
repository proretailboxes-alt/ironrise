package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        DailyActivityEntity::class,
        WorkoutLogEntity::class,
        MealLogEntity::class,
        WeightLogEntity::class,
        BodyMeasurementEntity::class,
        AchievementEntity::class,
        RewardChestEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class IronRiseDatabase : RoomDatabase() {
    abstract fun ironRiseDao(): IronRiseDao

    companion object {
        @Volatile
        private var INSTANCE: IronRiseDatabase? = null

        fun getInstance(context: Context): IronRiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IronRiseDatabase::class.java,
                    "ironrise_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
