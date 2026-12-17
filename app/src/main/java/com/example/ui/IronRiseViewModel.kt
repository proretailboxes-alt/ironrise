package com.example.ui

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DateUtils
import com.example.data.ExerciseDefinition
import com.example.data.IronRiseRepository
import com.example.data.LevelProgress
import com.example.data.NutritionCatalog
import com.example.data.NutritionTargets
import com.example.data.PlannedMealOption
import com.example.data.PlayerStats
import com.example.data.RpgEngine
import com.example.data.WeeklyDayPlan
import com.example.data.local.AchievementEntity
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.MealLogEntity
import com.example.data.local.RewardChestEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.model.FoodPreference
import com.example.data.model.QuestType
import com.example.data.model.StatAttribute
import com.example.data.model.WorkoutFeedback
import com.example.data.remote.AiCoachService
import com.example.data.remote.CoachChatMessage
import com.example.data.remote.CoachLanguageMode
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.reauthenticateCurrentUserWithGoogle
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AppUiState {
    data object Loading : AppUiState
    data object NeedsOnboarding : AppUiState
    data class Ready(
        val profile: UserProfileEntity,
        val levelProgress: LevelProgress,
        val stats: PlayerStats,
        val targets: NutritionTargets,
        val todayActivity: DailyActivityEntity,
        val recentActivities: List<DailyActivityEntity>,
        val weeklyPlan: List<WeeklyDayPlan>,
        val workoutLogs: List<WorkoutLogEntity>,
        val todayMeals: List<MealLogEntity>,
        val weightLogs: List<WeightLogEntity>,
        val bodyMeasurements: List<BodyMeasurementEntity>,
        val achievements: List<AchievementEntity>,
        val weeklyChest: RpgEngine.WeeklyChestProgress
    ) : AppUiState
}

sealed interface CloudSyncStatus {
    data object Offline : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Synced(val email: String?) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val partialText: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

sealed interface AccountActionState {
    data object Idle : AccountActionState
    data object InProgress : AccountActionState
    data class Error(val message: String) : AccountActionState
}

class IronRiseViewModel(
    private val repository: IronRiseRepository,
    private val cloudSync: FirestoreSyncRepository,
    val currentUserId: String?,
    val userEmail: String?
) : ViewModel() {

    private companion object {
        const val TAG = "IronRiseVM"
    }

    private val aiCoachService = AiCoachService()

    private val _selectedDayIndex = MutableStateFlow(DateUtils.todayWeekdayIndex())
    val selectedDayIndex: StateFlow<Int> = _selectedDayIndex.asStateFlow()

    private val _mealSwapIndices = MutableStateFlow(
        mapOf("Breakfast" to 0, "Lunch" to 0, "Dinner" to 0, "Snack" to 0)
    )
    val mealSwapIndices: StateFlow<Map<String, Int>> = _mealSwapIndices.asStateFlow()

    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(
        if (currentUserId != null) CloudSyncStatus.Syncing else CloudSyncStatus.Offline
    )
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    private val _coachMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Assalam-o-Alaikum & welcome! I am your IronRise AI Coach. Ask me for workout adjustments, injury-safe swaps, or Pakistani meal changes in English or Roman Urdu."
            )
        )
    )
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _coachLanguageMode = MutableStateFlow(CoachLanguageMode.AUTO)
    val coachLanguageMode: StateFlow<CoachLanguageMode> = _coachLanguageMode.asStateFlow()

    private val _weeklyChestClaimedDialog = MutableStateFlow(false)
    val weeklyChestClaimedDialog: StateFlow<Boolean> = _weeklyChestClaimedDialog.asStateFlow()

    private val _accountActionState = MutableStateFlow<AccountActionState>(AccountActionState.Idle)
    val accountActionState: StateFlow<AccountActionState> = _accountActionState.asStateFlow()

    init {
        val signedIn = !currentUserId.isNullOrBlank()
        repository.setCloudSignedIn(signedIn)
        if (signedIn && currentUserId != null) {
            startCloudSyncAndListener(currentUserId)
        }
    }

    private fun startCloudSyncAndListener(uid: String) {
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val syncResult = repository.syncInitialCloudState()
            _syncStatus.value = syncResult.fold(
                onSuccess = { CloudSyncStatus.Synced(userEmail) },
                onFailure = { CloudSyncStatus.Error(it.localizedMessage ?: "Cloud sync failed") }
            )
        }

        viewModelScope.launch {
            cloudSync.observeRemoteProfile(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing remote profile", rootError)
                    _syncStatus.value = CloudSyncStatus.Error(
                        rootError.localizedMessage ?: "Cloud listener error"
                    )
                }
                .collect { remoteProfile ->
                    if (remoteProfile != null) {
                        repository.applyRemoteProfileSnapshot(remoteProfile)
                        _syncStatus.value = CloudSyncStatus.Synced(userEmail)
                    }
                }
        }
    }

    fun syncNow() {
        if (currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            _syncStatus.value = CloudSyncStatus.Syncing
            val res = repository.syncInitialCloudState()
            _syncStatus.value = res.fold(
                onSuccess = { CloudSyncStatus.Synced(userEmail) },
                onFailure = { CloudSyncStatus.Error(it.localizedMessage ?: "Sync failed") }
            )
        }
    }

    val uiState: StateFlow<AppUiState> = combine(
        repository.observeProfile(),
        repository.observeTodayActivity(),
        repository.observeRecentDailyActivities(),
        repository.observeWorkoutLogs(),
        repository.observeTodayMeals(),
        repository.observeWeightLogs(),
        repository.observeBodyMeasurements(),
        repository.observeAchievements(),
        repository.observeRewardChests()
    ) { values ->
        val profile = values[0] as UserProfileEntity?
        @Suppress("UNCHECKED_CAST")
        val todayActivity = values[1] as DailyActivityEntity
        @Suppress("UNCHECKED_CAST")
        val recentActivities = values[2] as List<DailyActivityEntity>
        @Suppress("UNCHECKED_CAST")
        val workoutLogs = values[3] as List<WorkoutLogEntity>
        @Suppress("UNCHECKED_CAST")
        val todayMeals = values[4] as List<MealLogEntity>
        @Suppress("UNCHECKED_CAST")
        val weightLogs = values[5] as List<WeightLogEntity>
        @Suppress("UNCHECKED_CAST")
        val bodyMeasurements = values[6] as List<BodyMeasurementEntity>
        @Suppress("UNCHECKED_CAST")
        val achievements = values[7] as List<AchievementEntity>
        @Suppress("UNCHECKED_CAST")
        val rewardChests = values[8] as List<RewardChestEntity>

        if (profile == null || !profile.onboardingCompleted) {
            AppUiState.NeedsOnboarding
        } else {
            val weekKey = DateUtils.currentWeekKey()
            val weekDates = DateUtils.currentWeekDates()
            val isChestClaimed = rewardChests.any { it.weekKey == weekKey }
            AppUiState.Ready(
                profile = profile,
                levelProgress = RpgEngine.calculateLevelProgress(profile.totalXp),
                stats = RpgEngine.calculateStats(profile),
                targets = RpgEngine.calculateNutritionTargets(profile),
                todayActivity = todayActivity,
                recentActivities = recentActivities,
                weeklyPlan = RpgEngine.generateWeeklyPlan(profile),
                workoutLogs = workoutLogs,
                todayMeals = todayMeals,
                weightLogs = weightLogs,
                bodyMeasurements = bodyMeasurements,
                achievements = achievements,
                weeklyChest = RpgEngine.calculateWeeklyChestProgress(
                    weekKey = weekKey,
                    weekDates = weekDates,
                    recentActivities = recentActivities,
                    workoutLogs = workoutLogs,
                    isClaimed = isChestClaimed
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState.Loading
    )

    fun completeOnboarding(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveOnboardingProfile(profile)
        }
    }

    fun updateProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile)
        }
    }

    fun updateDailyReminder(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        viewModelScope.launch {
            repository.updateReminderSettings(enabled, hour, minute)
            if (enabled) {
                ReminderScheduler.scheduleDailyReminder(context, hour, minute)
            } else {
                ReminderScheduler.cancelDailyReminder(context)
            }
        }
    }

    fun sendTestReminder(context: Context) {
        ReminderScheduler.sendTestNotification(context)
    }

    fun toggleQuest(questType: QuestType) {
        viewModelScope.launch {
            repository.toggleQuest(questType)
        }
    }

    fun addSteps(delta: Int) {
        viewModelScope.launch {
            repository.addSteps(delta)
        }
    }

    fun addWater(deltaMl: Int) {
        viewModelScope.launch {
            repository.addWater(deltaMl)
        }
    }

    fun selectDayIndex(dayIndex: Int) {
        _selectedDayIndex.value = dayIndex.coerceIn(0, 6)
    }

    fun swapMealSlot(slot: String) {
        val current = _mealSwapIndices.value.toMutableMap()
        current[slot] = (current[slot] ?: 0) + 1
        _mealSwapIndices.value = current
    }

    fun getDailyMealPlan(
        foodPrefName: String,
        swapMap: Map<String, Int>
    ): List<PlannedMealOption> {
        val optionsBySlot = NutritionCatalog.mealPlanOptionsBySlot(FoodPreference.fromName(foodPrefName))
        return listOf("Breakfast", "Lunch", "Dinner", "Snack").mapNotNull { slot ->
            val options = optionsBySlot[slot].orEmpty()
            if (options.isEmpty()) null else options[(swapMap[slot] ?: 0) % options.size]
        }
    }

    fun completeWorkoutSession(
        plan: WeeklyDayPlan,
        elapsedMinutes: Int,
        completedExercisesCount: Int,
        xpEarned: Int,
        feedback: WorkoutFeedback
    ) {
        viewModelScope.launch {
            val summary = "${completedExercisesCount}/${plan.exercises.size} exercises • ${feedback.label}"
            repository.logWorkoutSession(
                title = plan.title,
                focusArea = plan.focusArea,
                durationMinutes = elapsedMinutes.coerceAtLeast(1),
                exercisesSummary = summary,
                sessionXp = xpEarned,
                feedback = feedback
            )
        }
    }

    fun completeQuickExercise(
        exercise: ExerciseDefinition,
        elapsedMinutes: Int,
        xpEarned: Int,
        feedback: WorkoutFeedback
    ) {
        viewModelScope.launch {
            repository.logWorkoutSession(
                title = exercise.name,
                focusArea = exercise.focusStat,
                durationMinutes = elapsedMinutes.coerceAtLeast(1),
                exercisesSummary = "Library drill • ${feedback.label}",
                sessionXp = xpEarned,
                feedback = feedback
            )
        }
    }

    fun completeRestDay() {
        viewModelScope.launch {
            repository.completeRestDay()
        }
    }

    fun reduceDifficultyEarly() {
        viewModelScope.launch {
            repository.reportSessionTooHardOnly()
        }
    }

    fun logCustomWorkout(
        title: String,
        focusArea: StatAttribute,
        durationMinutes: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.logWorkoutSession(
                title = title,
                focusArea = focusArea,
                durationMinutes = durationMinutes,
                exercisesSummary = notes.ifBlank { "Custom training session" },
                sessionXp = 90,
                feedback = WorkoutFeedback.JUST_RIGHT
            )
        }
    }

    fun logMeal(
        mealType: String,
        name: String,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        portionLabel: String = "1 serving"
    ) {
        viewModelScope.launch {
            repository.logMeal(
                mealType = mealType,
                name = name,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                portionLabel = portionLabel
            )
        }
    }

    fun deleteMeal(meal: MealLogEntity) {
        viewModelScope.launch {
            repository.deleteMeal(meal)
        }
    }

    fun logWeight(weightKg: Float, note: String) {
        viewModelScope.launch {
            repository.logWeight(weightKg, note)
        }
    }

    fun deleteWeightLog(entry: WeightLogEntity) {
        viewModelScope.launch {
            repository.deleteWeightLog(entry)
        }
    }

    fun logBodyMeasurement(
        waistCm: Float,
        chestCm: Float,
        hipsCm: Float,
        armsCm: Float,
        thighsCm: Float
    ) {
        viewModelScope.launch {
            repository.logBodyMeasurement(waistCm, chestCm, hipsCm, armsCm, thighsCm)
        }
    }

    fun deleteBodyMeasurement(entry: BodyMeasurementEntity) {
        viewModelScope.launch {
            repository.deleteBodyMeasurement(entry)
        }
    }

    fun claimWeeklyChest() {
        viewModelScope.launch {
            val claimed = repository.claimWeeklyRewardChest()
            if (claimed) {
                _weeklyChestClaimedDialog.value = true
            }
        }
    }

    fun dismissWeeklyChestDialog() {
        _weeklyChestClaimedDialog.value = false
    }

    fun setCoachLanguageMode(mode: CoachLanguageMode) {
        _coachLanguageMode.value = mode
    }

    fun clearCoachError() {
        if (_coachUiState.value is CoachUiState.Error) {
            _coachUiState.value = CoachUiState.Idle
        }
    }

    fun sendCoachMessage(rawText: String, readyState: AppUiState.Ready) {
        val question = rawText.trim()
        if (question.isEmpty() || _coachUiState.value is CoachUiState.Loading || _coachUiState.value is CoachUiState.Streaming) {
            return
        }

        val priorHistory = _coachMessages.value.filter { it.id != "welcome" }
        val userMsg = CoachChatMessage(
            id = DateUtils.generateSyncId("u"),
            isFromUser = true,
            text = question
        )
        _coachMessages.value = _coachMessages.value + userMsg
        _coachUiState.value = CoachUiState.Loading

        val contextSummary = aiCoachService.buildUserContextSummary(
            profile = readyState.profile,
            targets = readyState.targets,
            recentWorkouts = readyState.workoutLogs,
            todayMeals = readyState.todayMeals,
            languageMode = _coachLanguageMode.value
        )

        viewModelScope.launch {
            try {
                val reply = aiCoachService.streamCoachReply(
                    priorHistory = priorHistory,
                    userQuestion = question,
                    userContextSummary = contextSummary,
                    onPartialText = { partial ->
                        _coachUiState.value = CoachUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    _coachMessages.value = _coachMessages.value + CoachChatMessage(
                        id = DateUtils.generateSyncId("m"),
                        isFromUser = false,
                        text = reply.trim()
                    )
                    _coachUiState.value = CoachUiState.Idle
                } else {
                    _coachUiState.value = CoachUiState.Error("Coach returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out after fallback attempt", e)
                _coachUiState.value = CoachUiState.Error(
                    "Coach request timed out. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach generation failed", e)
                _coachUiState.value = CoachUiState.Error(
                    e.localizedMessage ?: "AI Coach failed to respond. Please try again."
                )
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        clearLocal: Boolean = true,
        onSignedOut: () -> Unit
    ) {
        viewModelScope.launch {
            _accountActionState.value = AccountActionState.InProgress
            withContext(NonCancellable) {
                try {
                    if (clearLocal) {
                        repository.clearAllLocalData()
                    }
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Sign-out cleanup warning: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    _accountActionState.value = AccountActionState.Idle
                    onSignedOut()
                }
            }
        }
    }

    fun deleteAccount(
        context: Context,
        credentialManager: CredentialManager,
        onAccountDeleted: () -> Unit
    ) {
        viewModelScope.launch {
            _accountActionState.value = AccountActionState.InProgress
            try {
                val user = Firebase.auth.currentUser
                if (user != null) {
                    val cloudResult = repository.deleteCloudAccountData()
                    if (cloudResult.isFailure) {
                        val err = cloudResult.exceptionOrNull()
                        _accountActionState.value = AccountActionState.Error(
                            err?.localizedMessage ?: "Failed to delete cloud data."
                        )
                        return@launch
                    }

                    try {
                        user.delete().await()
                    } catch (_: FirebaseAuthRecentLoginRequiredException) {
                        val reauthResult = reauthenticateCurrentUserWithGoogle(context, credentialManager)
                        if (reauthResult.isFailure) {
                            _accountActionState.value = AccountActionState.Error(
                                "Please verify with Google Sign-In to complete account deletion."
                            )
                            return@launch
                        }
                        user.delete().await()
                    }

                    withContext(NonCancellable) {
                        try {
                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to clear credential state on account deletion: ${e.message}")
                        }
                        Firebase.auth.signOut()
                    }
                }

                ReminderScheduler.cancelDailyReminder(context)
                repository.clearAllLocalData()
                _accountActionState.value = AccountActionState.Idle
                onAccountDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account deletion failed", e)
                _accountActionState.value = AccountActionState.Error(
                    e.localizedMessage ?: "Failed to delete account."
                )
            }
        }
    }

    fun clearAccountActionError() {
        if (_accountActionState.value is AccountActionState.Error) {
            _accountActionState.value = AccountActionState.Idle
        }
    }
}
