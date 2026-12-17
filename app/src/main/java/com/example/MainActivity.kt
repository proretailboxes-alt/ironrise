package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.IronRiseRepository
import com.example.data.local.IronRiseDatabase
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.ui.AppUiState
import com.example.ui.IronRiseViewModel
import com.example.ui.components.IronRiseIcons
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DietScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IronRiseTheme
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_COACH = "coach"

enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", IronRiseIcons.Crest),
    WORKOUT("workout", "Workout", IronRiseIcons.Dumbbell),
    DIET("diet", "Diet", IronRiseIcons.Bowl),
    PROGRESS("progress", "Progress", IronRiseIcons.ProgressBars),
    PROFILE("profile", "Profile", IronRiseIcons.Shield)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run before UI or any Firebase/ViewModel calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            IronRiseTheme {
                IronRiseRoot()
            }
        }
    }
}

@Composable
fun IronRiseRoot() {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var offlineBypassed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = this
            )
        }
    }

    val user = currentUser
    if (user == null && !offlineBypassed) {
        AuthScreen(
            onAuthSuccess = { offlineBypassed = false },
            onContinueOffline = { offlineBypassed = true }
        )
    } else {
        val sessionKey = user?.uid ?: "offline"
        key(sessionKey) {
            val viewModel: IronRiseViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        val cloudSync = FirestoreSyncRepository(firestore, Firebase.auth)
                        val dao = IronRiseDatabase.getInstance(app).ironRiseDao()
                        val repository = IronRiseRepository(dao, cloudSync)
                        IronRiseViewModel(
                            repository = repository,
                            cloudSync = cloudSync,
                            currentUserId = user?.uid,
                            userEmail = user?.email
                        )
                    }
                }
            )

            IronRiseApp(
                viewModel = viewModel,
                onSignedOutOrDeleted = { offlineBypassed = false }
            )
        }
    }
}

@Composable
fun IronRiseApp(
    viewModel: IronRiseViewModel,
    onSignedOutOrDeleted: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDayIndex by viewModel.selectedDayIndex.collectAsStateWithLifecycle()
    val mealSwapIndices by viewModel.mealSwapIndices.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val coachLanguageMode by viewModel.coachLanguageMode.collectAsStateWithLifecycle()
    val weeklyChestDialog by viewModel.weeklyChestClaimedDialog.collectAsStateWithLifecycle()
    val accountActionState by viewModel.accountActionState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        AppUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
        }

        AppUiState.NeedsOnboarding -> {
            OnboardingScreen(
                onComplete = { profile -> viewModel.completeOnboarding(profile) }
            )
        }

        is AppUiState.Ready -> {
            val context = LocalContext.current
            val credentialManager = remember(context) { CredentialManager.create(context) }

            MainNavigationShell(
                state = state,
                selectedDayIndex = selectedDayIndex,
                mealSwapIndices = mealSwapIndices,
                syncStatus = syncStatus,
                weeklyChestDialogVisible = weeklyChestDialog,
                coachMessages = coachMessages,
                coachUiState = coachUiState,
                coachLanguageMode = coachLanguageMode,
                accountActionState = accountActionState,
                viewModel = viewModel,
                onUpdateDailyReminder = { enabled, hour, minute ->
                    viewModel.updateDailyReminder(context, enabled, hour, minute)
                },
                onSendTestReminder = {
                    viewModel.sendTestReminder(context)
                },
                onSignOut = {
                    viewModel.signOut(
                        credentialManager = credentialManager,
                        clearLocal = true,
                        onSignedOut = onSignedOutOrDeleted
                    )
                },
                onDeleteAccount = {
                    viewModel.deleteAccount(
                        context = context,
                        credentialManager = credentialManager,
                        onAccountDeleted = onSignedOutOrDeleted
                    )
                }
            )
        }
    }
}

@Composable
private fun MainNavigationShell(
    state: AppUiState.Ready,
    selectedDayIndex: Int,
    mealSwapIndices: Map<String, Int>,
    syncStatus: com.example.ui.CloudSyncStatus,
    weeklyChestDialogVisible: Boolean,
    coachMessages: List<com.example.data.remote.CoachChatMessage>,
    coachUiState: com.example.ui.CoachUiState,
    coachLanguageMode: com.example.data.remote.CoachLanguageMode,
    accountActionState: com.example.ui.AccountActionState,
    viewModel: IronRiseViewModel,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BottomNavDestination.HOME.route
    val showNavigationChrome = currentRoute != ROUTE_COACH

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CharcoalBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavigationChrome && !useRail) {
                    NavigationBar(
                        containerColor = CharcoalSurface,
                        tonalElevation = 0.dp
                    ) {
                        BottomNavDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldLight,
                                    selectedTextColor = EmeraldLight,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavigationChrome && useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        BottomNavDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldLight,
                                    selectedTextColor = EmeraldLight,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BottomNavDestination.HOME.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BottomNavDestination.HOME.route) {
                        HomeScreen(
                            state = state,
                            syncStatus = syncStatus,
                            weeklyChestDialogVisible = weeklyChestDialogVisible,
                            onToggleQuest = viewModel::toggleQuest,
                            onAddSteps = viewModel::addSteps,
                            onAddWater = viewModel::addWater,
                            onClaimWeeklyChest = viewModel::claimWeeklyChest,
                            onDismissWeeklyChestDialog = viewModel::dismissWeeklyChestDialog,
                            onOpenAiCoach = {
                                navController.navigate(ROUTE_COACH) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToTab = ::navigateTo
                        )
                    }
                    composable(BottomNavDestination.WORKOUT.route) {
                        WorkoutScreen(
                            state = state,
                            selectedDayIndex = selectedDayIndex,
                            onSelectDay = viewModel::selectDayIndex,
                            onCompleteWorkoutSession = viewModel::completeWorkoutSession,
                            onCompleteQuickExercise = viewModel::completeQuickExercise,
                            onCompleteRestDay = viewModel::completeRestDay,
                            onReduceDifficulty = viewModel::reduceDifficultyEarly,
                            onLogCustomWorkout = viewModel::logCustomWorkout
                        )
                    }
                    composable(BottomNavDestination.DIET.route) {
                        DietScreen(
                            state = state,
                            dailyMealPlan = viewModel.getDailyMealPlan(
                                state.profile.foodPreference,
                                mealSwapIndices
                            ),
                            onSwapMealSlot = viewModel::swapMealSlot,
                            onAddWater = viewModel::addWater,
                            onLogMeal = viewModel::logMeal,
                            onDeleteMeal = viewModel::deleteMeal
                        )
                    }
                    composable(BottomNavDestination.PROGRESS.route) {
                        ProgressScreen(
                            state = state,
                            onLogWeight = viewModel::logWeight,
                            onDeleteWeight = viewModel::deleteWeightLog,
                            onLogMeasurements = viewModel::logBodyMeasurement,
                            onDeleteMeasurement = viewModel::deleteBodyMeasurement
                        )
                    }
                    composable(BottomNavDestination.PROFILE.route) {
                        ProfileScreen(
                            state = state,
                            syncStatus = syncStatus,
                            accountActionState = accountActionState,
                            onUpdateProfile = viewModel::updateProfile,
                            onUpdateDailyReminder = onUpdateDailyReminder,
                            onSendTestReminder = onSendTestReminder,
                            onSyncNow = viewModel::syncNow,
                            onSignInSuccess = {},
                            onSignOut = onSignOut,
                            onDeleteAccount = onDeleteAccount,
                            onDismissAccountError = viewModel::clearAccountActionError
                        )
                    }
                    composable(ROUTE_COACH) {
                        AiCoachScreen(
                            state = state,
                            messages = coachMessages,
                            coachUiState = coachUiState,
                            languageMode = coachLanguageMode,
                            onSelectLanguage = viewModel::setCoachLanguageMode,
                            onSendMessage = { msg -> viewModel.sendCoachMessage(msg, state) },
                            onDismissError = viewModel::clearCoachError,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
