package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.AppPreferencesState
import com.example.core.common.AppSessionMode
import com.example.core.common.GUEST_LOCAL_USER_ID
import com.example.core.common.UiState
import com.example.core.common.configureAppCheck
import com.example.core.notifications.ReminderScheduler
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageTheme
import com.example.core.design.InflumanageThemeTokens
import com.example.core.navigation.Routes
import com.example.data.local.InflumanageDatabase
import com.example.data.migration.GuestDataMigrationService
import com.example.data.migration.MigrationResult
import com.example.data.models.CreatorProfile
import com.example.data.repositories.BrandDealDataSource
import com.example.data.repositories.BrandDealRepository
import com.example.data.repositories.ConversationDataSource
import com.example.data.repositories.ConversationRepository
import com.example.data.repositories.CreatorProfileDataSource
import com.example.data.repositories.CreatorProfileRepository
import com.example.data.repositories.FinanceDataSource
import com.example.data.repositories.FinanceRepository
import com.example.data.repositories.GrowthDataSource
import com.example.data.repositories.GrowthRepository
import com.example.data.repositories.GuestBrandDealRepository
import com.example.data.repositories.GuestConversationRepository
import com.example.data.repositories.GuestCreatorProfileRepository
import com.example.data.repositories.GuestFinanceRepository
import com.example.data.repositories.GuestGrowthRepository
import com.example.data.repositories.GuestIdeaRepository
import com.example.data.repositories.GuestPlannerRepository
import com.example.data.repositories.GuestScriptRepository
import com.example.data.repositories.GuestTaskRepository
import com.example.data.repositories.IdeaDataSource
import com.example.data.repositories.IdeaRepository
import com.example.data.repositories.PlannerDataSource
import com.example.data.repositories.PlannerRepository
import com.example.data.repositories.ScriptDataSource
import com.example.data.repositories.ScriptRepository
import com.example.data.repositories.TaskDataSource
import com.example.data.repositories.TaskRepository
import com.example.feature.auth.AuthScreen
import com.example.feature.auth.UpgradeAccountDialog
import com.example.feature.auth.signOutFromApp
import com.example.feature.business.BusinessHubScreen
import com.example.feature.creatorbrain.CreatorBrainScreen
import com.example.feature.home.HomeScreen
import com.example.feature.hubs.CreateHubScreen
import com.example.feature.ideas.IdeaStudioScreen
import com.example.feature.onboarding.GuestWelcomeScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.planner.ContentPlannerScreen
import com.example.feature.profile.EditProfileScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.SettingsScreen
import com.example.feature.scripts.ScriptEditorScreen
import com.example.feature.scripts.ScriptListScreen
import com.example.feature.splash.SplashScreen
import com.example.feature.teleprompter.TeleprompterScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme as M3Theme
import androidx.compose.runtime.rememberUpdatedState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainNavItems = listOf(
    BottomNavItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavItem(Routes.CREATE, "Create", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_create"),
    BottomNavItem(Routes.PLANNER, "Planner", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_planner"),
    BottomNavItem(Routes.GROWTH, "Growth", Icons.Filled.TrendingUp, Icons.Outlined.TrendingUp, "nav_growth"),
    BottomNavItem(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val preferencesRepository = AppPreferencesRepository(applicationContext)
        val localDatabase = InflumanageDatabase.getInstance(applicationContext)

        setContent {
            val nullablePrefs by preferencesRepository.preferences
                .map<AppPreferencesState, AppPreferencesState?> { it }
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = nullablePrefs ?: AppPreferencesState()
            InflumanageTheme(themeMode = prefs.themeMode) {
                InflumanageRoot(
                    localDatabase = localDatabase,
                    preferencesRepository = preferencesRepository,
                    preferences = nullablePrefs
                )
            }
        }
    }
}

@Composable
private fun InflumanageRoot(
    localDatabase: InflumanageDatabase,
    preferencesRepository: AppPreferencesRepository,
    preferences: AppPreferencesState?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSavingGuestWelcome by remember { mutableStateOf(false) }

    // Migration state when transitioning from Guest Mode -> Registered Account
    var isMigrating by remember { mutableStateOf(false) }
    var migrationError by remember { mutableStateOf<String?>(null) }
    var migrationSuccessBanner by remember { mutableStateOf<String?>(null) }
    var migrationSkippedForUid by remember { mutableStateOf<String?>(null) }
    var showUpgradeDialog by remember { mutableStateOf(false) }

    val migrationService = remember(context, localDatabase, preferencesRepository) {
        GuestDataMigrationService(context.applicationContext, preferencesRepository)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val prefs = preferences
    val sessionMode = when {
        currentUser != null -> AppSessionMode.AUTHENTICATED
        prefs?.isGuestSession == true -> AppSessionMode.GUEST
        else -> AppSessionMode.UNAUTHENTICATED
    }

    val runGuestMigration: (String) -> Unit = { uid ->
        if (!isMigrating) {
            isMigrating = true
            migrationError = null
            scope.launch {
                when (val result = migrationService.migrateGuestDataToAccount(uid)) {
                    is MigrationResult.Success -> {
                        migrationSuccessBanner = if (result.migratedItemsCount > 0) {
                            "Welcome! Migrated ${result.migratedItemsCount} item(s) from your guest workspace."
                        } else {
                            "Your creator profile has been migrated to your account."
                        }
                        showUpgradeDialog = false
                    }
                    is MigrationResult.NothingToMigrate -> {
                        showUpgradeDialog = false
                    }
                    is MigrationResult.Failure -> {
                        migrationError = result.message
                    }
                }
                isMigrating = false
            }
        }
    }

    // Automatically run safe migration when an authenticated user has pending guest data.
    LaunchedEffect(currentUser?.uid, prefs?.isGuestSession, prefs?.pendingGuestMigration) {
        val uid = currentUser?.uid ?: return@LaunchedEffect
        val loadedPrefs = prefs ?: return@LaunchedEffect
        if (migrationSkippedForUid == uid) return@LaunchedEffect
        if ((loadedPrefs.isGuestSession || loadedPrefs.pendingGuestMigration) && !isMigrating && migrationError == null) {
            runGuestMigration(uid)
        }
    }

    when {
        showSplash || prefs == null -> SplashScreen(onFinished = { showSplash = false })

        sessionMode == AppSessionMode.UNAUTHENTICATED -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onContinueAsGuest = {
                    scope.launch {
                        preferencesRepository.startGuestSession()
                    }
                }
            )
        }

        sessionMode == AppSessionMode.AUTHENTICATED && isMigrating -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                InflumanageLoadingState(message = "Migrating your guest workspace safely...")
            }
        }

        sessionMode == AppSessionMode.AUTHENTICATED && migrationError != null -> {
            val uid = currentUser!!.uid
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Migration could not finish",
                        style = M3Theme.typography.headlineMedium,
                        color = M3Theme.colorScheme.onBackground
                    )
                    Text(
                        text = migrationError.orEmpty(),
                        style = M3Theme.typography.bodyMedium,
                        color = M3Theme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "All of your local guest records are still safely preserved on this device.",
                        style = M3Theme.typography.bodySmall,
                        color = InflumanageThemeTokens.colors.champagneGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    InflumanagePrimaryButton(
                        text = "Retry Migration",
                        onClick = { runGuestMigration(uid) },
                        testTag = "retry_migration_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    InflumanageSecondaryButton(
                        text = "Continue to Account (Keep Local Data)",
                        onClick = {
                            migrationError = null
                            migrationSkippedForUid = uid
                            scope.launch {
                                preferencesRepository.exitGuestSession(preserveData = true)
                            }
                        },
                        testTag = "skip_migration_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        sessionMode == AppSessionMode.GUEST && !prefs.guestOnboardingCompleted -> {
            GuestWelcomeScreen(
                defaultCurrency = prefs.currencyCode,
                isSaving = isSavingGuestWelcome,
                onStartExploring = { guestProfile ->
                    isSavingGuestWelcome = true
                    scope.launch {
                        val repo = GuestCreatorProfileRepository(localDatabase)
                        repo.createProfile(guestProfile)
                        preferencesRepository.setGuestOnboardingCompleted(true)
                        isSavingGuestWelcome = false
                    }
                }
            )
        }

        sessionMode == AppSessionMode.GUEST -> {
            key(GUEST_LOCAL_USER_ID) {
                CreatorWorkspace(
                    userId = GUEST_LOCAL_USER_ID,
                    userEmail = null,
                    initialDisplayName = "Creator",
                    initialPhotoUrl = null,
                    isGuest = true,
                    localDatabase = localDatabase,
                    preferencesRepository = preferencesRepository,
                    preferences = prefs,
                    initialBannerMessage = null,
                    onConsumeInitialBanner = {},
                    onRequestCreateAccount = { showUpgradeDialog = true },
                    onExitGuestMode = {
                        ReminderScheduler.cancelAllReminders(context.applicationContext)
                        scope.launch {
                            preferencesRepository.exitGuestSession(preserveData = true)
                        }
                    },
                    onClearGuestData = {
                        ReminderScheduler.cancelAllReminders(context.applicationContext)
                        scope.launch {
                            localDatabase.clearAllGuestData()
                            preferencesRepository.resetGuestPreferencesAfterClearOrMigration()
                        }
                    }
                )
            }
        }

        else -> {
            val user = currentUser!!
            key(user.uid) {
                CreatorWorkspace(
                    userId = user.uid,
                    userEmail = user.email,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString(),
                    isGuest = false,
                    localDatabase = localDatabase,
                    preferencesRepository = preferencesRepository,
                    preferences = prefs,
                    initialBannerMessage = migrationSuccessBanner,
                    onConsumeInitialBanner = { migrationSuccessBanner = null },
                    onRequestCreateAccount = {},
                    onExitGuestMode = {},
                    onClearGuestData = {}
                )
            }
        }
    }

    if (showUpgradeDialog && sessionMode == AppSessionMode.GUEST) {
        UpgradeAccountDialog(
            onBeforeAuthStart = {
                preferencesRepository.setPendingGuestMigration(true)
            },
            onAuthCompleted = {
                showUpgradeDialog = false
                currentUser = Firebase.auth.currentUser
            },
            onDismiss = { showUpgradeDialog = false }
        )
    }
}

@Composable
private fun CreatorWorkspace(
    userId: String,
    userEmail: String?,
    initialDisplayName: String,
    initialPhotoUrl: String?,
    isGuest: Boolean,
    localDatabase: InflumanageDatabase,
    preferencesRepository: AppPreferencesRepository,
    preferences: AppPreferencesState,
    initialBannerMessage: String?,
    onConsumeInitialBanner: () -> Unit,
    onRequestCreateAccount: () -> Unit,
    onExitGuestMode: () -> Unit,
    onClearGuestData: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentGuestUsage by rememberUpdatedState(preferences.guestAiUsageCount)

    val profileSource: CreatorProfileDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestCreatorProfileRepository(localDatabase) else CreatorProfileRepository(context.applicationContext)
    }
    val ideaSource: IdeaDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestIdeaRepository(localDatabase) else IdeaRepository(context.applicationContext)
    }
    val scriptSource: ScriptDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestScriptRepository(localDatabase) else ScriptRepository(context.applicationContext)
    }
    val conversationSource: ConversationDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestConversationRepository(localDatabase) else ConversationRepository(context.applicationContext)
    }
    val plannerSource: PlannerDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestPlannerRepository(localDatabase) else PlannerRepository(context.applicationContext)
    }
    val taskSource: TaskDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestTaskRepository(localDatabase) else TaskRepository(context.applicationContext)
    }
    val growthSource: GrowthDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestGrowthRepository(localDatabase) else GrowthRepository(context.applicationContext)
    }
    val dealSource: BrandDealDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestBrandDealRepository(localDatabase) else BrandDealRepository(context.applicationContext)
    }
    val financeSource: FinanceDataSource = remember(isGuest, context, localDatabase) {
        if (isGuest) GuestFinanceRepository(localDatabase) else FinanceRepository(context.applicationContext)
    }

    val appViewModel: AppViewModel = viewModel(
        key = "${userId}_${isGuest}_app",
        factory = viewModelFactory {
            initializer {
                AppViewModel(
                    userId = userId,
                    profileRepository = profileSource,
                    preferencesRepository = preferencesRepository
                )
            }
        }
    )

    val studioViewModel: CreatorStudioViewModel = viewModel(
        key = "${userId}_${isGuest}_studio",
        factory = viewModelFactory {
            initializer {
                CreatorStudioViewModel(
                    userId = userId,
                    ideaRepository = ideaSource,
                    scriptRepository = scriptSource,
                    conversationRepository = conversationSource,
                    isGuest = isGuest,
                    guestAiUsageLimit = preferences.guestAiUsageLimit,
                    guestAiUsageCountProvider = { currentGuestUsage },
                    onIncrementGuestAiUsage = { preferencesRepository.incrementGuestAiUsage() }
                )
            }
        }
    )

    val productivityViewModel: ProductivityViewModel = viewModel(
        key = "${userId}_${isGuest}_productivity",
        factory = viewModelFactory {
            initializer {
                ProductivityViewModel(
                    appContext = context.applicationContext,
                    userId = userId,
                    plannerRepository = plannerSource,
                    taskRepository = taskSource,
                    ideaRepository = ideaSource
                )
            }
        }
    )

    val businessViewModel: BusinessViewModel = viewModel(
        key = "${userId}_${isGuest}_business",
        factory = viewModelFactory {
            initializer {
                BusinessViewModel(
                    userId = userId,
                    growthRepository = growthSource,
                    dealRepository = dealSource,
                    financeRepository = financeSource
                )
            }
        }
    )

    val profileState by appViewModel.profileState.collectAsStateWithLifecycle()
    val isSaving by appViewModel.isSaving.collectAsStateWithLifecycle()
    val actionError by appViewModel.actionError.collectAsStateWithLifecycle()
    val actionSuccess by appViewModel.actionSuccess.collectAsStateWithLifecycle()
    val studioToast by studioViewModel.toastMessage.collectAsStateWithLifecycle()
    val productivityToast by productivityViewModel.toastMessage.collectAsStateWithLifecycle()
    val businessToast by businessViewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.contentRemindersEnabled) {
        productivityViewModel.updateGlobalRemindersEnabled(preferences.contentRemindersEnabled)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val guestAiLimitReached by studioViewModel.guestAiLimitReached.collectAsStateWithLifecycle()

    LaunchedEffect(initialBannerMessage) {
        if (initialBannerMessage != null) {
            snackbarHostState.showSnackbar(initialBannerMessage)
            onConsumeInitialBanner()
        }
    }
    LaunchedEffect(actionSuccess) {
        if (actionSuccess != null) {
            snackbarHostState.showSnackbar(actionSuccess.orEmpty())
            appViewModel.clearFeedback()
        }
    }
    LaunchedEffect(studioToast) {
        if (studioToast != null) {
            snackbarHostState.showSnackbar(studioToast.orEmpty())
            studioViewModel.consumeToast()
        }
    }
    LaunchedEffect(productivityToast) {
        if (productivityToast != null) {
            snackbarHostState.showSnackbar(productivityToast.orEmpty())
            productivityViewModel.consumeToast()
        }
    }
    LaunchedEffect(businessToast) {
        if (businessToast != null) {
            snackbarHostState.showSnackbar(businessToast.orEmpty())
            businessViewModel.consumeToast()
        }
    }

    val performSignOut: () -> Unit = {
        ReminderScheduler.cancelAllReminders(context.applicationContext)
        signOutFromApp(credentialManager = credentialManager, scope = scope)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                InflumanageLoadingState(message = "Loading your creator workspace...")
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
            ) {
                InflumanageErrorState(
                    message = state.message,
                    onRetry = if (isGuest) onExitGuestMode else performSignOut
                )
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (!isGuest && (profile == null || !profile.onboardingCompleted)) {
                OnboardingScreen(
                    initialFullName = initialDisplayName,
                    initialPhotoUrl = initialPhotoUrl,
                    defaultCurrency = preferences.currencyCode,
                    isSaving = isSaving,
                    errorMessage = actionError,
                    onComplete = { created -> appViewModel.completeOnboarding(created) },
                    onSignOut = performSignOut
                )
            } else {
                val effectiveProfile = profile ?: CreatorProfile(
                    id = GUEST_LOCAL_USER_ID,
                    userId = GUEST_LOCAL_USER_ID,
                    fullName = "Creator",
                    username = "guest_creator",
                    currencyCode = preferences.currencyCode,
                    onboardingCompleted = true
                )
                MainScaffold(
                    profile = effectiveProfile,
                    userEmail = userEmail,
                    isGuest = isGuest,
                    preferences = preferences,
                    isSaving = isSaving,
                    actionError = actionError,
                    studioViewModel = studioViewModel,
                    productivityViewModel = productivityViewModel,
                    businessViewModel = businessViewModel,
                    snackbarHostState = snackbarHostState,
                    onUpdateGoals = appViewModel::updateGoals,
                    onUpdateProfile = appViewModel::updateProfile,
                    onSelectTheme = appViewModel::setThemeMode,
                    onSelectCurrency = appViewModel::setCurrency,
                    onToggleGoalReminders = { appViewModel.setNotificationPreference(goalReminders = it) },
                    onToggleContentReminders = { appViewModel.setNotificationPreference(contentReminders = it) },
                    onToggleDealReminders = { appViewModel.setNotificationPreference(dealReminders = it) },
                    onToggleWeeklySummary = { appViewModel.setNotificationPreference(weeklySummary = it) },
                    onCreateAccount = onRequestCreateAccount,
                    onExitGuestMode = onExitGuestMode,
                    onClearGuestData = onClearGuestData,
                    onLogout = performSignOut,
                    onDeleteAccountData = {
                        appViewModel.deleteAccountData(
                            onDeleted = performSignOut,
                            onError = { /* Error is surfaced via actionError or retry */ }
                        )
                    }
                )
            }
        }
    }

    if (isGuest && guestAiLimitReached) {
        InflumanageConfirmDialog(
            title = "Guest AI Limit Reached",
            message = "You've reached the current guest AI usage limit. Create a free account to continue.",
            confirmText = "Create Free Account",
            dismissText = "Maybe Later",
            onConfirm = {
                studioViewModel.dismissGuestAiLimit()
                onRequestCreateAccount()
            },
            onDismiss = {
                studioViewModel.dismissGuestAiLimit()
            }
        )
    }
}

@Composable
private fun MainScaffold(
    profile: CreatorProfile,
    userEmail: String?,
    isGuest: Boolean,
    preferences: AppPreferencesState,
    isSaving: Boolean,
    actionError: String?,
    studioViewModel: CreatorStudioViewModel,
    productivityViewModel: ProductivityViewModel,
    businessViewModel: BusinessViewModel,
    snackbarHostState: SnackbarHostState,
    onUpdateGoals: (Long, Long, String, () -> Unit) -> Unit,
    onUpdateProfile: (CreatorProfile, () -> Unit) -> Unit,
    onSelectTheme: (com.example.core.design.ThemeMode) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onToggleGoalReminders: (Boolean) -> Unit,
    onToggleContentReminders: (Boolean) -> Unit,
    onToggleDealReminders: (Boolean) -> Unit,
    onToggleWeeklySummary: (Boolean) -> Unit,
    onCreateAccount: () -> Unit,
    onExitGuestMode: () -> Unit,
    onClearGuestData: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccountData: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val ext = InflumanageThemeTokens.colors
    val topLevelRoutes = remember { mainNavItems.map { it.route }.toSet() }
    val showNavigation = currentRoute in topLevelRoutes

    val ideasState by studioViewModel.ideasState.collectAsStateWithLifecycle()
    val scriptsState by studioViewModel.scriptsState.collectAsStateWithLifecycle()
    val messagesState by studioViewModel.messagesState.collectAsStateWithLifecycle()
    val ideaGenState by studioViewModel.ideaGenState.collectAsStateWithLifecycle()
    val scriptGenState by studioViewModel.scriptGenState.collectAsStateWithLifecycle()
    val scriptEditAiState by studioViewModel.scriptEditAiState.collectAsStateWithLifecycle()
    val activeEditAction by studioViewModel.activeEditAction.collectAsStateWithLifecycle()
    val brainStreamingState by studioViewModel.brainStreamingState.collectAsStateWithLifecycle()

    val ideas = (ideasState as? UiState.Success)?.data.orEmpty()
    val scripts = (scriptsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val plannerState by productivityViewModel.plannerState.collectAsStateWithLifecycle()
    val tasksState by productivityViewModel.tasksState.collectAsStateWithLifecycle()
    val isSavingPlanner by productivityViewModel.isSaving.collectAsStateWithLifecycle()
    val plannerItems = (plannerState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

    val snapshotsState by businessViewModel.snapshotsState.collectAsStateWithLifecycle()
    val dealsState by businessViewModel.dealsState.collectAsStateWithLifecycle()
    val financeState by businessViewModel.financeState.collectAsStateWithLifecycle()
    val isSavingBusiness by businessViewModel.isSaving.collectAsStateWithLifecycle()
    val brandDeals = (dealsState as? UiState.Success)?.data.orEmpty()
    val financeEntries = (financeState as? UiState.Success)?.data.orEmpty()
    var businessInitialTab by remember { mutableStateOf(0) }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavigation && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ext.champagneGold,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = ext.goldTint,
                                    unselectedIconColor = ext.mutedText,
                                    unselectedTextColor = ext.mutedText
                                ),
                                modifier = Modifier.testTag(item.testTag)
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
                if (showNavigation && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ext.champagneGold,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = ext.goldTint,
                                    unselectedIconColor = ext.mutedText,
                                    unselectedTextColor = ext.mutedText
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            profile = profile,
                            recentIdeas = ideas,
                            recentScripts = scripts,
                            plannerItems = plannerItems,
                            tasks = tasks,
                            brandDeals = brandDeals,
                            financeEntries = financeEntries,
                            currencyCode = preferences.currencyCode,
                            isSavingGoals = isSaving,
                            onNavigateCreate = { navigateToTab(Routes.CREATE) },
                            onOpenIdeaStudio = { navController.navigate(Routes.IDEA_STUDIO) },
                            onOpenScriptStudio = { navController.navigate(Routes.SCRIPT_STUDIO) },
                            onOpenScriptEditor = { id -> navController.navigate(Routes.scriptEditor(id)) },
                            onOpenCreatorBrain = { navController.navigate(Routes.CREATOR_BRAIN) },
                            onOpenTeleprompter = { navController.navigate(Routes.TELEPROMPTER) },
                            onToggleTask = productivityViewModel::toggleTaskCompleted,
                            onNavigatePlanner = { navigateToTab(Routes.PLANNER) },
                            onNavigateBusinessTab = { tabIdx ->
                                businessInitialTab = tabIdx
                                navigateToTab(Routes.GROWTH)
                            },
                            onNavigateProfile = { navigateToTab(Routes.PROFILE) },
                            onNavigateSettings = { navController.navigate(Routes.SETTINGS) },
                            onUpdateGoals = onUpdateGoals
                        )
                    }
                    composable(Routes.CREATE) {
                        CreateHubScreen(
                            profile = profile,
                            ideas = ideas,
                            scripts = scripts,
                            messageCount = messages.size,
                            onOpenIdeaStudio = { navController.navigate(Routes.IDEA_STUDIO) },
                            onOpenScriptStudio = { navController.navigate(Routes.SCRIPT_STUDIO) },
                            onOpenScriptEditor = { id -> navController.navigate(Routes.scriptEditor(id)) },
                            onOpenCreatorBrain = { navController.navigate(Routes.CREATOR_BRAIN) }
                        )
                    }
                    composable(Routes.IDEA_STUDIO) {
                        IdeaStudioScreen(
                            profile = profile,
                            ideasState = ideasState,
                            genState = ideaGenState,
                            onGenerateIdea = studioViewModel::generateIdea,
                            onSaveGeneratedIdea = { payload, req ->
                                studioViewModel.saveGeneratedIdea(payload, req)
                            },
                            onUpdateIdea = studioViewModel::updateIdea,
                            onToggleFavorite = studioViewModel::toggleIdeaFavorite,
                            onTogglePlannerQueue = studioViewModel::toggleIdeaPlannerQueue,
                            onDeleteIdea = studioViewModel::deleteIdea,
                            onConvertToScript = { idea ->
                                studioViewModel.convertIdeaToScript(idea) { scriptId ->
                                    navController.navigate(Routes.scriptEditor(scriptId))
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.SCRIPT_STUDIO) {
                        ScriptListScreen(
                            profile = profile,
                            scriptsState = scriptsState,
                            scriptGenState = scriptGenState,
                            onOpenScript = { id -> navController.navigate(Routes.scriptEditor(id)) },
                            onCreateBlankScript = studioViewModel::createBlankScript,
                            onGenerateScript = studioViewModel::generateAndCreateScript,
                            onResetGeneration = studioViewModel::resetScriptGeneration,
                            onToggleFavorite = studioViewModel::toggleScriptFavorite,
                            onDuplicate = { script -> studioViewModel.duplicateScript(script) },
                            onDelete = { id -> studioViewModel.deleteScript(id) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = Routes.SCRIPT_EDITOR,
                        arguments = listOf(navArgument("scriptId") { type = NavType.StringType })
                    ) { entry ->
                        val scriptId = entry.arguments?.getString("scriptId").orEmpty()
                        val targetScript = scripts.firstOrNull { it.id == scriptId }
                        if (targetScript == null) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                                InflumanageLoadingState(message = "Opening script...")
                            }
                        } else {
                            ScriptEditorScreen(
                                script = targetScript,
                                aiEditState = scriptEditAiState,
                                activeEditAction = activeEditAction,
                                onSaveSuspend = studioViewModel::saveScriptSuspend,
                                onToggleFavorite = studioViewModel::toggleScriptFavorite,
                                onDuplicate = { copy ->
                                    studioViewModel.duplicateScript(copy) { newId ->
                                        navController.navigate(Routes.scriptEditor(newId))
                                    }
                                },
                                onDelete = studioViewModel::deleteScript,
                                onRunAiEdit = studioViewModel::runScriptEditAction,
                                onDismissAiPreview = studioViewModel::dismissScriptEditPreview,
                                onOpenTeleprompter = { sId -> navController.navigate(Routes.teleprompterScript(sId)) },
                                onBack = {
                                    studioViewModel.dismissScriptEditPreview()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                    composable(Routes.CREATOR_BRAIN) {
                        CreatorBrainScreen(
                            profile = profile,
                            messagesState = messagesState,
                            streamingState = brainStreamingState,
                            onSendMessage = { msg -> studioViewModel.sendBrainMessage(msg, profile) },
                            onToggleSave = studioViewModel::toggleMessageSaved,
                            onDeleteMessage = studioViewModel::deleteMessage,
                            onClearConversation = studioViewModel::clearConversation,
                            onConvertToIdea = { msg -> studioViewModel.convertMessageToIdea(msg, profile) },
                            onConvertToScript = { msg ->
                                studioViewModel.convertMessageToScript(msg, profile) { scriptId ->
                                    navController.navigate(Routes.scriptEditor(scriptId))
                                }
                            },
                            onDismissError = studioViewModel::dismissBrainError,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.PLANNER) {
                        ContentPlannerScreen(
                            profile = profile,
                            plannerState = plannerState,
                            tasksState = tasksState,
                            queuedIdeas = ideas.filter { it.queuedForPlanner },
                            scripts = scripts,
                            isSaving = isSavingPlanner,
                            onCreateItem = productivityViewModel::createPlannerItem,
                            onUpdateItem = productivityViewModel::updatePlannerItem,
                            onAdvanceStatus = productivityViewModel::advancePlannerStatus,
                            onDeleteItem = productivityViewModel::deletePlannerItem,
                            onImportQueuedIdea = productivityViewModel::importQueuedIdea,
                            onCreateTask = productivityViewModel::createTask,
                            onToggleTask = productivityViewModel::toggleTaskCompleted,
                            onDeleteTask = productivityViewModel::deleteTask,
                            onOpenTeleprompter = { scriptId ->
                                if (scriptId.isNullOrBlank()) {
                                    navController.navigate(Routes.TELEPROMPTER)
                                } else {
                                    navController.navigate(Routes.teleprompterScript(scriptId))
                                }
                            }
                        )
                    }
                    composable(Routes.TELEPROMPTER) {
                        TeleprompterScreen(
                            scripts = scripts,
                            initialScriptId = null,
                            onOpenScriptStudio = { navController.navigate(Routes.SCRIPT_STUDIO) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = Routes.TELEPROMPTER_SCRIPT,
                        arguments = listOf(navArgument("scriptId") { type = NavType.StringType })
                    ) { entry ->
                        val scriptId = entry.arguments?.getString("scriptId")
                        TeleprompterScreen(
                            scripts = scripts,
                            initialScriptId = scriptId,
                            onOpenScriptStudio = { navController.navigate(Routes.SCRIPT_STUDIO) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.GROWTH) {
                        BusinessHubScreen(
                            profile = profile,
                            currencyCode = preferences.currencyCode,
                            initialTabIndex = businessInitialTab,
                            snapshotsState = snapshotsState,
                            dealsState = dealsState,
                            financeState = financeState,
                            isSaving = isSavingBusiness,
                            onSaveSnapshot = businessViewModel::saveSnapshot,
                            onDeleteSnapshot = businessViewModel::deleteSnapshot,
                            onCreateDeal = businessViewModel::createDeal,
                            onUpdateDeal = businessViewModel::updateDeal,
                            onAdvanceDealStage = businessViewModel::advanceDealStage,
                            onRecordDealPayment = businessViewModel::recordDealPayment,
                            onDeleteDeal = businessViewModel::deleteDeal,
                            onCreateFinanceEntry = businessViewModel::createFinanceEntry,
                            onDeleteFinanceEntry = businessViewModel::deleteFinanceEntry,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                        )
                    }
                    composable(Routes.PROFILE) {
                        val growthSnapshots = (snapshotsState as? UiState.Success)?.data.orEmpty()
                        ProfileScreen(
                            profile = profile,
                            userEmail = userEmail,
                            isGuest = isGuest,
                            currencyCode = preferences.currencyCode,
                            ideasCount = ideas.size,
                            scriptsCount = scripts.size,
                            publishedCount = plannerItems.count { it.status == "Published" },
                            growthSnapshots = growthSnapshots,
                            brandDeals = brandDeals,
                            financeEntries = financeEntries,
                            onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                            onCreateAccount = onCreateAccount,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                        )
                    }
                    composable(Routes.EDIT_PROFILE) {
                        EditProfileScreen(
                            profile = profile,
                            isSaving = isSaving,
                            errorMessage = actionError,
                            onSave = { updated ->
                                onUpdateProfile(updated) {
                                    navController.popBackStack()
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            preferences = preferences,
                            userEmail = userEmail,
                            isGuest = isGuest,
                            onSelectTheme = onSelectTheme,
                            onSelectCurrency = onSelectCurrency,
                            onToggleGoalReminders = onToggleGoalReminders,
                            onToggleContentReminders = onToggleContentReminders,
                            onToggleDealReminders = onToggleDealReminders,
                            onToggleWeeklySummary = onToggleWeeklySummary,
                            onCreateAccount = onCreateAccount,
                            onExitGuestMode = onExitGuestMode,
                            onClearGuestData = onClearGuestData,
                            onLogout = onLogout,
                            onDeleteAccountData = onDeleteAccountData,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
