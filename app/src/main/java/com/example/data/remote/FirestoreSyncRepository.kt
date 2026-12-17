package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.DateUtils
import com.example.data.local.AchievementEntity
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.IronRiseDao
import com.example.data.local.MealLogEntity
import com.example.data.local.RewardChestEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutLogEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeRemoteProfile(uid: String): Flow<UserProfileEntity?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val ref = userDoc(uid)
        emitAll(
            ref.snapshots()
                .map { snapshot -> parseProfile(snapshot) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, ref.path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertProfile(profile: UserProfileEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid)
        return try {
            require(profile.name.trim().isNotEmpty()) { "Name is required" }
            val safeName = profile.name.trim().take(60)
            val safeInjuries = profile.injuries.trim().take(200)
            val commonUpdate = mapOf(
                "name" to safeName,
                "age" to profile.age.coerceIn(13, 110),
                "gender" to profile.gender.take(30),
                "heightCm" to profile.heightCm.toDouble().coerceIn(80.0, 260.0),
                "weightKg" to profile.weightKg.toDouble().coerceIn(25.0, 350.0),
                "goalWeightKg" to profile.goalWeightKg.toDouble().coerceIn(25.0, 350.0),
                "goal" to profile.goal.take(30),
                "fitnessLevel" to profile.fitnessLevel.take(30),
                "equipment" to profile.equipment.take(30),
                "daysPerWeek" to profile.daysPerWeek.coerceIn(1, 7),
                "foodPreference" to profile.foodPreference.take(30),
                "injuries" to safeInjuries,
                "totalXp" to profile.totalXp.coerceAtLeast(0),
                "currentStreak" to profile.currentStreak.coerceAtLeast(0),
                "bestStreak" to profile.bestStreak.coerceAtLeast(0),
                "lastActiveDate" to profile.lastActiveDate.take(20),
                "onboardingCompleted" to profile.onboardingCompleted,
                "strengthBonus" to profile.strengthBonus.coerceAtLeast(0),
                "staminaBonus" to profile.staminaBonus.coerceAtLeast(0),
                "agilityBonus" to profile.agilityBonus.coerceAtLeast(0),
                "disciplineBonus" to profile.disciplineBonus.coerceAtLeast(0),
                "difficultyModifier" to profile.difficultyModifier.coerceIn(-5, 10),
                "completedWorkoutsCount" to profile.completedWorkoutsCount.coerceAtLeast(0),
                "pregnantOrBreastfeeding" to profile.isPregnantOrBreastfeeding,
                "reminderEnabled" to profile.reminderEnabled,
                "reminderHour" to profile.reminderHour.coerceIn(0, 23),
                "reminderMinute" to profile.reminderMinute.coerceIn(0, 59),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                ref.update(commonUpdate).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val createPayload = commonUpdate + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    ref.set(createPayload).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun upsertDailyActivity(activity: DailyActivityEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("dailyActivities").document(activity.date)
        return try {
            val updateMap = mapOf(
                "date" to activity.date.take(20),
                "workoutDone" to activity.workoutDone,
                "stepsDone" to activity.stepsDone,
                "waterDone" to activity.waterDone,
                "mealsDone" to activity.mealsDone,
                "restDayDone" to activity.restDayDone,
                "stepsCount" to activity.stepsCount.coerceIn(0, 100000),
                "waterMl" to activity.waterMl.coerceIn(0, 15000),
                "streakAwarded" to activity.streakAwarded,
                "fullDayBonusAwarded" to activity.fullDayBonusAwarded,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                ref.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val createMap = updateMap + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    ref.set(createMap).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushWorkoutLog(log: WorkoutLogEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = log.syncId.ifBlank { DateUtils.generateSyncId("wl") }
        val ref = userDoc(uid).collection("workoutLogs").document(docId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "date" to log.date.take(20),
                "title" to log.title.ifBlank { "Workout" }.take(120),
                "focusArea" to log.focusArea.ifBlank { "Strength" }.take(40),
                "durationMinutes" to log.durationMinutes.coerceIn(1, 600),
                "exercisesSummary" to log.exercisesSummary.take(500),
                "xpEarned" to log.xpEarned.coerceIn(0, 5000),
                "clientTimestampMs" to log.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushMealLog(meal: MealLogEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = meal.syncId.ifBlank { DateUtils.generateSyncId("ml") }
        val ref = userDoc(uid).collection("mealLogs").document(docId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "date" to meal.date.take(20),
                "mealType" to meal.mealType.ifBlank { "Meal" }.take(30),
                "name" to meal.name.ifBlank { "Meal" }.take(120),
                "calories" to meal.calories.coerceIn(0, 5000),
                "proteinGrams" to meal.proteinGrams.coerceIn(0, 500),
                "carbsGrams" to meal.carbsGrams.coerceIn(0, 500),
                "fatGrams" to meal.fatGrams.coerceIn(0, 500),
                "portionLabel" to meal.portionLabel.ifBlank { "1 serving" }.take(60),
                "xpEarned" to meal.xpEarned.coerceIn(0, 1000),
                "clientTimestampMs" to meal.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMealLog(syncId: String): Result<Unit> {
        if (syncId.isBlank()) return Result.success(Unit)
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("mealLogs").document(syncId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushWeightLog(entry: WeightLogEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = entry.syncId.ifBlank { DateUtils.generateSyncId("wt") }
        val ref = userDoc(uid).collection("weightLogs").document(docId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "date" to entry.date.take(20),
                "weightKg" to entry.weightKg.toDouble().coerceIn(20.0, 400.0),
                "note" to entry.note.take(200),
                "clientTimestampMs" to entry.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWeightLog(syncId: String): Result<Unit> {
        if (syncId.isBlank()) return Result.success(Unit)
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("weightLogs").document(syncId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushBodyMeasurement(entry: BodyMeasurementEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = entry.syncId.ifBlank { DateUtils.generateSyncId("bm") }
        val ref = userDoc(uid).collection("bodyMeasurements").document(docId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "date" to entry.date.take(20),
                "waistCm" to entry.waistCm.toDouble().coerceIn(20.0, 300.0),
                "chestCm" to entry.chestCm.toDouble().coerceIn(20.0, 300.0),
                "hipsCm" to entry.hipsCm.toDouble().coerceIn(20.0, 300.0),
                "armsCm" to entry.armsCm.toDouble().coerceIn(10.0, 150.0),
                "thighsCm" to entry.thighsCm.toDouble().coerceIn(20.0, 200.0),
                "clientTimestampMs" to entry.timestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBodyMeasurement(syncId: String): Result<Unit> {
        if (syncId.isBlank()) return Result.success(Unit)
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("bodyMeasurements").document(syncId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushAchievement(achievement: AchievementEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("achievements").document(achievement.achievementId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "achievementId" to achievement.achievementId.take(60),
                "unlockedDate" to achievement.unlockedDate.take(20),
                "xpAwarded" to achievement.xpAwarded.coerceIn(0, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pushRewardChest(chest: RewardChestEntity): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = userDoc(uid).collection("rewardChests").document(chest.weekKey)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "weekKey" to chest.weekKey.take(20),
                "xpAwarded" to chest.xpAwarded.coerceIn(0, 1000),
                "claimedDate" to chest.claimedDate.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun performInitialCloudSync(dao: IronRiseDao): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userRef = userDoc(uid)
        return try {
            val remoteProfileSnap = userRef.get().await()
            val localProfile = dao.getProfileOnce()

            if (!remoteProfileSnap.exists()) {
                // First cloud sign-in: upload local offline Room data if user already onboarded.
                if (localProfile != null && localProfile.onboardingCompleted) {
                    upsertProfile(localProfile)
                    dao.getAllDailyActivitiesOnce().forEach { upsertDailyActivity(it) }
                    dao.getAllWorkoutLogsOnce().forEach { pushWorkoutLog(it) }
                    dao.getAllMealLogsOnce().forEach { pushMealLog(it) }
                    dao.getAllWeightLogsOnce().forEach { pushWeightLog(it) }
                    dao.getAllBodyMeasurementsOnce().forEach { pushBodyMeasurement(it) }
                    dao.getAllAchievementsOnce().forEach { pushAchievement(it) }
                    dao.getAllRewardChestsOnce().forEach { pushRewardChest(it) }
                }
            } else {
                val remoteProfile = parseProfile(remoteProfileSnap)
                if (remoteProfile != null) {
                    val mergedProfile = if (localProfile == null || !localProfile.onboardingCompleted || remoteProfile.totalXp >= localProfile.totalXp) {
                        remoteProfile
                    } else {
                        upsertProfile(localProfile)
                        localProfile
                    }
                    dao.upsertProfile(mergedProfile)
                }

                // Merge daily activities
                val remoteActivities = userRef.collection("dailyActivities").get().await()
                val remoteDates = mutableSetOf<String>()
                for (doc in remoteActivities.documents) {
                    val remoteDaily = parseDailyActivity(doc) ?: continue
                    remoteDates.add(remoteDaily.date)
                    val localDaily = dao.getDailyActivityOnce(remoteDaily.date)
                    if (localDaily == null) {
                        dao.upsertDailyActivity(remoteDaily)
                    } else {
                        val merged = DailyActivityEntity(
                            date = remoteDaily.date,
                            workoutDone = localDaily.workoutDone || remoteDaily.workoutDone,
                            stepsDone = localDaily.stepsDone || remoteDaily.stepsDone,
                            waterDone = localDaily.waterDone || remoteDaily.waterDone,
                            mealsDone = localDaily.mealsDone || remoteDaily.mealsDone,
                            restDayDone = localDaily.restDayDone || remoteDaily.restDayDone,
                            stepsCount = maxOf(localDaily.stepsCount, remoteDaily.stepsCount),
                            waterMl = maxOf(localDaily.waterMl, remoteDaily.waterMl),
                            streakAwarded = localDaily.streakAwarded || remoteDaily.streakAwarded,
                            fullDayBonusAwarded = localDaily.fullDayBonusAwarded || remoteDaily.fullDayBonusAwarded
                        )
                        dao.upsertDailyActivity(merged)
                    }
                }
                dao.getAllDailyActivitiesOnce()
                    .filter { it.date !in remoteDates }
                    .forEach { upsertDailyActivity(it) }

                // Merge workout logs
                val remoteWorkouts = userRef.collection("workoutLogs").get().await()
                val remoteWorkoutIds = mutableSetOf<String>()
                for (doc in remoteWorkouts.documents) {
                    remoteWorkoutIds.add(doc.id)
                    if (dao.getWorkoutLogBySyncId(doc.id) == null) {
                        parseWorkoutLog(doc)?.let { dao.insertWorkoutLog(it) }
                    }
                }
                dao.getAllWorkoutLogsOnce()
                    .filter { it.syncId !in remoteWorkoutIds }
                    .forEach { pushWorkoutLog(it) }

                // Merge meal logs
                val remoteMeals = userRef.collection("mealLogs").get().await()
                val remoteMealIds = mutableSetOf<String>()
                for (doc in remoteMeals.documents) {
                    remoteMealIds.add(doc.id)
                    if (dao.getMealLogBySyncId(doc.id) == null) {
                        parseMealLog(doc)?.let { dao.insertMealLog(it) }
                    }
                }
                dao.getAllMealLogsOnce()
                    .filter { it.syncId !in remoteMealIds }
                    .forEach { pushMealLog(it) }

                // Merge weight logs
                val remoteWeights = userRef.collection("weightLogs").get().await()
                val remoteWeightIds = mutableSetOf<String>()
                for (doc in remoteWeights.documents) {
                    remoteWeightIds.add(doc.id)
                    if (dao.getWeightLogBySyncId(doc.id) == null) {
                        parseWeightLog(doc)?.let { dao.insertWeightLog(it) }
                    }
                }
                dao.getAllWeightLogsOnce()
                    .filter { it.syncId !in remoteWeightIds }
                    .forEach { pushWeightLog(it) }

                // Merge body measurements
                val remoteMeasurements = userRef.collection("bodyMeasurements").get().await()
                val remoteMeasIds = mutableSetOf<String>()
                for (doc in remoteMeasurements.documents) {
                    remoteMeasIds.add(doc.id)
                    if (dao.getBodyMeasurementBySyncId(doc.id) == null) {
                        parseBodyMeasurement(doc)?.let { dao.insertBodyMeasurement(it) }
                    }
                }
                dao.getAllBodyMeasurementsOnce()
                    .filter { it.syncId !in remoteMeasIds }
                    .forEach { pushBodyMeasurement(it) }

                // Merge achievements
                val remoteAchievements = userRef.collection("achievements").get().await()
                val remoteAchIds = mutableSetOf<String>()
                for (doc in remoteAchievements.documents) {
                    remoteAchIds.add(doc.id)
                    parseAchievement(doc)?.let { dao.upsertAchievement(it) }
                }
                dao.getAllAchievementsOnce()
                    .filter { it.achievementId !in remoteAchIds }
                    .forEach { pushAchievement(it) }

                // Merge reward chests
                val remoteChests = userRef.collection("rewardChests").get().await()
                val remoteChestKeys = mutableSetOf<String>()
                for (doc in remoteChests.documents) {
                    remoteChestKeys.add(doc.id)
                    parseRewardChest(doc)?.let { dao.upsertRewardChest(it) }
                }
                dao.getAllRewardChestsOnce()
                    .filter { it.weekKey !in remoteChestKeys }
                    .forEach { pushRewardChest(it) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = userDoc(uid)
        val subcollections = listOf(
            "dailyActivities",
            "workoutLogs",
            "mealLogs",
            "weightLogs",
            "bodyMeasurements",
            "achievements",
            "rewardChests"
        )
        return try {
            for (sub in subcollections) {
                val snap = userRef.collection(sub).get().await()
                if (!snap.isEmpty) {
                    for (chunk in snap.documents.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userRef.path)
            Result.failure(e)
        }
    }

    private fun parseProfile(snapshot: DocumentSnapshot): UserProfileEntity? {
        if (!snapshot.exists()) return null
        val data = snapshot.data ?: return null
        return UserProfileEntity(
            id = 1,
            name = (data["name"] as? String).orEmpty().ifBlank { "Athlete" },
            age = (data["age"] as? Number)?.toInt() ?: 25,
            gender = (data["gender"] as? String).orEmpty().ifBlank { "Male" },
            heightCm = (data["heightCm"] as? Number)?.toFloat() ?: 170f,
            weightKg = (data["weightKg"] as? Number)?.toFloat() ?: 70f,
            goalWeightKg = (data["goalWeightKg"] as? Number)?.toFloat() ?: 68f,
            goal = (data["goal"] as? String).orEmpty().ifBlank { "STAY_FIT" },
            fitnessLevel = (data["fitnessLevel"] as? String).orEmpty().ifBlank { "BEGINNER" },
            equipment = (data["equipment"] as? String).orEmpty().ifBlank { "NONE" },
            daysPerWeek = (data["daysPerWeek"] as? Number)?.toInt() ?: 3,
            foodPreference = (data["foodPreference"] as? String).orEmpty().ifBlank { "BALANCED" },
            injuries = (data["injuries"] as? String).orEmpty().ifBlank { "None" },
            totalXp = (data["totalXp"] as? Number)?.toInt() ?: 0,
            currentStreak = (data["currentStreak"] as? Number)?.toInt() ?: 0,
            bestStreak = (data["bestStreak"] as? Number)?.toInt() ?: 0,
            lastActiveDate = (data["lastActiveDate"] as? String).orEmpty(),
            onboardingCompleted = (data["onboardingCompleted"] as? Boolean) ?: false,
            strengthBonus = (data["strengthBonus"] as? Number)?.toInt() ?: 0,
            staminaBonus = (data["staminaBonus"] as? Number)?.toInt() ?: 0,
            agilityBonus = (data["agilityBonus"] as? Number)?.toInt() ?: 0,
            disciplineBonus = (data["disciplineBonus"] as? Number)?.toInt() ?: 0,
            difficultyModifier = (data["difficultyModifier"] as? Number)?.toInt() ?: 0,
            completedWorkoutsCount = (data["completedWorkoutsCount"] as? Number)?.toInt() ?: 0,
            isPregnantOrBreastfeeding = (data["pregnantOrBreastfeeding"] as? Boolean) ?: false,
            reminderEnabled = (data["reminderEnabled"] as? Boolean) ?: false,
            reminderHour = (data["reminderHour"] as? Number)?.toInt() ?: 19,
            reminderMinute = (data["reminderMinute"] as? Number)?.toInt() ?: 0
        )
    }

    private fun parseDailyActivity(snapshot: DocumentSnapshot): DailyActivityEntity? {
        val data = snapshot.data ?: return null
        val date = (data["date"] as? String).orEmpty().ifBlank { snapshot.id }
        if (date.isBlank()) return null
        return DailyActivityEntity(
            date = date,
            workoutDone = (data["workoutDone"] as? Boolean) ?: false,
            stepsDone = (data["stepsDone"] as? Boolean) ?: false,
            waterDone = (data["waterDone"] as? Boolean) ?: false,
            mealsDone = (data["mealsDone"] as? Boolean) ?: false,
            restDayDone = (data["restDayDone"] as? Boolean) ?: false,
            stepsCount = (data["stepsCount"] as? Number)?.toInt() ?: 0,
            waterMl = (data["waterMl"] as? Number)?.toInt() ?: 0,
            streakAwarded = (data["streakAwarded"] as? Boolean) ?: false,
            fullDayBonusAwarded = (data["fullDayBonusAwarded"] as? Boolean) ?: false
        )
    }

    private fun parseWorkoutLog(snapshot: DocumentSnapshot): WorkoutLogEntity? {
        val data = snapshot.data ?: return null
        return WorkoutLogEntity(
            syncId = snapshot.id,
            date = (data["date"] as? String).orEmpty(),
            title = (data["title"] as? String).orEmpty(),
            focusArea = (data["focusArea"] as? String).orEmpty(),
            durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 20,
            exercisesSummary = (data["exercisesSummary"] as? String).orEmpty(),
            xpEarned = (data["xpEarned"] as? Number)?.toInt() ?: 0,
            timestamp = (data["clientTimestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun parseMealLog(snapshot: DocumentSnapshot): MealLogEntity? {
        val data = snapshot.data ?: return null
        return MealLogEntity(
            syncId = snapshot.id,
            date = (data["date"] as? String).orEmpty(),
            mealType = (data["mealType"] as? String).orEmpty(),
            name = (data["name"] as? String).orEmpty(),
            calories = (data["calories"] as? Number)?.toInt() ?: 0,
            proteinGrams = (data["proteinGrams"] as? Number)?.toInt() ?: 0,
            carbsGrams = (data["carbsGrams"] as? Number)?.toInt() ?: 0,
            fatGrams = (data["fatGrams"] as? Number)?.toInt() ?: 0,
            portionLabel = (data["portionLabel"] as? String).orEmpty().ifBlank { "1 serving" },
            xpEarned = (data["xpEarned"] as? Number)?.toInt() ?: 20,
            timestamp = (data["clientTimestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun parseWeightLog(snapshot: DocumentSnapshot): WeightLogEntity? {
        val data = snapshot.data ?: return null
        return WeightLogEntity(
            syncId = snapshot.id,
            date = (data["date"] as? String).orEmpty(),
            weightKg = (data["weightKg"] as? Number)?.toFloat() ?: return null,
            note = (data["note"] as? String).orEmpty(),
            timestamp = (data["clientTimestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun parseBodyMeasurement(snapshot: DocumentSnapshot): BodyMeasurementEntity? {
        val data = snapshot.data ?: return null
        return BodyMeasurementEntity(
            syncId = snapshot.id,
            date = (data["date"] as? String).orEmpty(),
            waistCm = (data["waistCm"] as? Number)?.toFloat() ?: return null,
            chestCm = (data["chestCm"] as? Number)?.toFloat() ?: 90f,
            hipsCm = (data["hipsCm"] as? Number)?.toFloat() ?: 95f,
            armsCm = (data["armsCm"] as? Number)?.toFloat() ?: 32f,
            thighsCm = (data["thighsCm"] as? Number)?.toFloat() ?: 54f,
            timestamp = (data["clientTimestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun parseAchievement(snapshot: DocumentSnapshot): AchievementEntity? {
        val data = snapshot.data ?: return null
        val id = (data["achievementId"] as? String).orEmpty().ifBlank { snapshot.id }
        return AchievementEntity(
            achievementId = id,
            unlockedDate = (data["unlockedDate"] as? String).orEmpty(),
            xpAwarded = (data["xpAwarded"] as? Number)?.toInt() ?: 0,
            unlockedAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    private fun parseRewardChest(snapshot: DocumentSnapshot): RewardChestEntity? {
        val data = snapshot.data ?: return null
        val key = (data["weekKey"] as? String).orEmpty().ifBlank { snapshot.id }
        return RewardChestEntity(
            weekKey = key,
            xpAwarded = (data["xpAwarded"] as? Number)?.toInt() ?: 150,
            claimedDate = (data["claimedDate"] as? String).orEmpty(),
            claimedAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}
