package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AiPlannerService
import com.example.data.ChallengeStatus
import com.example.data.DinacharyaCatalog
import com.example.data.DinacharyaRepository
import com.example.data.UserProfile
import com.example.notifications.ChallengeNotifier
import com.example.ui.components.DinacharyaTab
import com.example.ui.components.InAppPurchaseSheet
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.HistoryMetricsScreen
import com.example.ui.screens.MealPlanAiScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileHealthScreen
import com.example.ui.screens.SupplementsStoreScreen
import com.example.ui.screens.TodayRoutineScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_STORE = "store"
private const val ROUTE_COACH = "coach"
private const val ROUTE_ADMIN = "admin"
private const val VERIFIED_ADMIN_EMAIL = "deven.ascent@gmail.com"

@Composable
fun DinacharyaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var pendingGuestProfile by remember { mutableStateOf(UserProfile()) }
    var guestStoreOpen by remember { mutableStateOf(false) }
    var guestCheckoutItem by remember { mutableStateOf<CheckoutItem?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val startInteractiveSignIn: () -> Unit = {
        authError = null
        isAuthLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAuthLoading = false
                currentUser = Firebase.auth.currentUser
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isAuthLoading = false
            }
        )
    }

    if (currentUser == null) {
        if (guestStoreOpen) {
            SupplementsStoreScreen(
                onBack = { guestStoreOpen = false },
                onOpenCheckout = { guestCheckoutItem = it },
                onWebStoreClick = { _, _, _ -> }
            )
        } else {
            OnboardingScreen(
                isSignedIn = false,
                userDisplayName = null,
                userEmail = null,
                initialProfile = pendingGuestProfile,
                isAuthLoading = isAuthLoading,
                isSaving = false,
                authError = authError,
                onGoogleSignInClick = startInteractiveSignIn,
                onOpenStore = { guestStoreOpen = true },
                onOpenCheckout = { guestCheckoutItem = it },
                onWebStoreClick = { _, _, _ -> },
                onSaveAndStart = { draft ->
                    pendingGuestProfile = draft
                    startInteractiveSignIn()
                }
            )
        }

        guestCheckoutItem?.let { item ->
            InAppPurchaseSheet(
                item = item,
                isConfirmed = false,
                isSaving = isAuthLoading,
                requireSignInHint = true,
                onConfirm = {
                    guestCheckoutItem = null
                    startInteractiveSignIn()
                },
                onDismiss = { guestCheckoutItem = null }
            )
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        val isEmailVerifiedAdmin = user.isEmailVerified &&
            user.email.equals(VERIFIED_ADMIN_EMAIL, ignoreCase = true)
        key(uid) {
            val viewModel: DinacharyaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        DinacharyaViewModel(
                            userId = uid,
                            defaultDisplayName = user.displayName.orEmpty(),
                            isEmailVerifiedAdmin = isEmailVerifiedAdmin,
                            repository = DinacharyaRepository(context.applicationContext),
                            aiPlannerService = AiPlannerService()
                        )
                    }
                }
            )
            AuthenticatedDinacharyaShell(
                userDisplayName = user.displayName,
                userEmail = user.email,
                draftProfileFallback = pendingGuestProfile,
                viewModel = viewModel,
                onSignOutClick = {
                    signOut(credentialManager = credentialManager, scope = scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedDinacharyaShell(
    userDisplayName: String?,
    userEmail: String?,
    draftProfileFallback: UserProfile,
    viewModel: DinacharyaViewModel,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val measurementsState by viewModel.measurementsState.collectAsStateWithLifecycle()
    val challengesState by viewModel.challengesState.collectAsStateWithLifecycle()
    val savedAiPlanState by viewModel.savedAiPlanState.collectAsStateWithLifecycle()
    val aiPlannerUiState by viewModel.aiPlannerUiState.collectAsStateWithLifecycle()
    val specialistsState by viewModel.specialistsState.collectAsStateWithLifecycle()
    val myCoachRequestsState by viewModel.myCoachRequestsState.collectAsStateWithLifecycle()
    val allCoachRequestsState by viewModel.allCoachRequestsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val checkoutItem by viewModel.checkoutItem.collectAsStateWithLifecycle()
    val purchaseConfirmed by viewModel.purchaseConfirmed.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        }
        pendingNotificationAction = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ChallengeNotifier.hasNotificationPermission(context)) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    val loadedProfile = (profileState as? DataUiState.Success)?.data
    val effectiveProfile = loadedProfile ?: draftProfileFallback.copy(
        displayName = userDisplayName?.ifBlank { draftProfileFallback.displayName } ?: draftProfileFallback.displayName
    )

    LaunchedEffect(
        loadedProfile?.wakeTime,
        loadedProfile?.sleepTime,
        loadedProfile?.notificationsEnabled
    ) {
        val p = loadedProfile ?: return@LaunchedEffect
        ChallengeNotifier.scheduleDailyReminders(
            context = context,
            wakeTimeLabel = p.wakeTime.ifBlank { p.alarmTime },
            sleepTimeLabel = p.sleepTime.ifBlank { "10:30 PM" },
            enabled = p.notificationsEnabled
        )
    }

    val measurements = (measurementsState as? DataUiState.Success)?.data.orEmpty()
    val challenges = (challengesState as? DataUiState.Success)?.data.orEmpty()
    val savedAiPlan = (savedAiPlanState as? DataUiState.Success)?.data
    val todayKey = remember { DinacharyaCatalog.todayDateKey() }
    val todayStatus = challenges.firstOrNull { it.dateKey == todayKey }?.let {
        ChallengeStatus.fromKey(it.status)
    } ?: ChallengeStatus.DUE

    val navigateToTab: (DinacharyaTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(DinacharyaTab.TODAY.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (profileState) {
                is DataUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    val startDestination = if (loadedProfile?.onboardingDone == true) {
                        DinacharyaTab.TODAY.route
                    } else {
                        ROUTE_ONBOARDING
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable(ROUTE_ONBOARDING) {
                            OnboardingScreen(
                                isSignedIn = true,
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                initialProfile = effectiveProfile,
                                isAuthLoading = false,
                                isSaving = isSaving,
                                authError = null,
                                onGoogleSignInClick = {},
                                onOpenStore = { navController.navigate(ROUTE_STORE) },
                                onOpenCheckout = { viewModel.openCheckout(it) },
                                onWebStoreClick = { id, name, price ->
                                    viewModel.logWebsiteStoreVisit(id, name, price)
                                },
                                onSaveAndStart = { updated ->
                                    viewModel.completeOnboarding(updated) {
                                        if (updated.notificationsEnabled) {
                                            runWithNotificationPermission {
                                                ChallengeNotifier.scheduleDailyReminders(
                                                    context = context,
                                                    wakeTimeLabel = updated.wakeTime,
                                                    sleepTimeLabel = updated.sleepTime,
                                                    enabled = true
                                                )
                                            }
                                        }
                                        navController.navigate(DinacharyaTab.TODAY.route) {
                                            popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable(DinacharyaTab.TODAY.route) {
                            TodayRoutineScreen(
                                profile = effectiveProfile,
                                todayStatus = todayStatus,
                                isAdmin = isAdmin,
                                onSelectTab = navigateToTab,
                                onUpdateChallengeStatus = { status ->
                                    viewModel.updateTodayChallengeStatus(status)
                                    if (effectiveProfile.notificationsEnabled) {
                                        runWithNotificationPermission {
                                            ChallengeNotifier.notifyChallengeStatus(
                                                context = context,
                                                status = status,
                                                wakeTime = effectiveProfile.wakeTime.ifBlank { effectiveProfile.alarmTime },
                                                goesToGym = effectiveProfile.goesToGym
                                            )
                                        }
                                    }
                                },
                                onSelectExerciseLevel = { viewModel.updateExerciseLevel(it) },
                                onToggleGymMode = { gym ->
                                    viewModel.updateGymPreference(gym, effectiveProfile.gymFocus)
                                },
                                onSendPendingNotification = {
                                    runWithNotificationPermission {
                                        viewModel.updateNotificationsEnabled(true)
                                        ChallengeNotifier.scheduleDailyReminders(
                                            context = context,
                                            wakeTimeLabel = effectiveProfile.wakeTime.ifBlank { effectiveProfile.alarmTime },
                                            sleepTimeLabel = effectiveProfile.sleepTime.ifBlank { "10:30 PM" },
                                            enabled = true
                                        )
                                        ChallengeNotifier.notifyNotCompletedReminder(
                                            context = context,
                                            sleepTime = effectiveProfile.sleepTime.ifBlank { "10:30 PM" },
                                            goesToGym = effectiveProfile.goesToGym
                                        )
                                    }
                                },
                                onOpenMealsTab = { navigateToTab(DinacharyaTab.MEALS) },
                                onOpenStore = { navController.navigate(ROUTE_STORE) },
                                onOpenCoaches = { navController.navigate(ROUTE_COACH) },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) }
                            )
                        }

                        composable(DinacharyaTab.PROFILE.route) {
                            ProfileHealthScreen(
                                profile = effectiveProfile,
                                isSaving = isSaving,
                                isAdmin = isAdmin,
                                onSelectTab = navigateToTab,
                                onSaveProfile = { updated ->
                                    viewModel.saveProfileMeasurements(updated)
                                    if (updated.notificationsEnabled) {
                                        runWithNotificationPermission {
                                            ChallengeNotifier.scheduleDailyReminders(
                                                context = context,
                                                wakeTimeLabel = updated.wakeTime,
                                                sleepTimeLabel = updated.sleepTime,
                                                enabled = true
                                            )
                                        }
                                    } else {
                                        ChallengeNotifier.scheduleDailyReminders(
                                            context = context,
                                            wakeTimeLabel = updated.wakeTime,
                                            sleepTimeLabel = updated.sleepTime,
                                            enabled = false
                                        )
                                    }
                                },
                                onToggleNotifications = { enabled ->
                                    if (enabled) {
                                        runWithNotificationPermission {
                                            viewModel.updateNotificationsEnabled(true)
                                            ChallengeNotifier.scheduleDailyReminders(
                                                context = context,
                                                wakeTimeLabel = effectiveProfile.wakeTime.ifBlank { effectiveProfile.alarmTime },
                                                sleepTimeLabel = effectiveProfile.sleepTime.ifBlank { "10:30 PM" },
                                                enabled = true
                                            )
                                        }
                                    } else {
                                        viewModel.updateNotificationsEnabled(false)
                                        ChallengeNotifier.scheduleDailyReminders(
                                            context = context,
                                            wakeTimeLabel = effectiveProfile.wakeTime.ifBlank { effectiveProfile.alarmTime },
                                            sleepTimeLabel = effectiveProfile.sleepTime.ifBlank { "10:30 PM" },
                                            enabled = false
                                        )
                                    }
                                },
                                onOpenCoaches = { navController.navigate(ROUTE_COACH) },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) },
                                onSignOutClick = onSignOutClick
                            )
                        }

                        composable(DinacharyaTab.MEALS.route) {
                            MealPlanAiScreen(
                                profile = effectiveProfile,
                                savedAiPlan = savedAiPlan,
                                aiPlannerUiState = aiPlannerUiState,
                                onSelectTab = navigateToTab,
                                onSelectDiet = { viewModel.updateDietPreference(it) },
                                onGenerateAiPlan = { viewModel.generateAiDayPlan(effectiveProfile) }
                            )
                        }

                        composable(DinacharyaTab.HISTORY.route) {
                            HistoryMetricsScreen(
                                profile = effectiveProfile,
                                challenges = challenges,
                                measurements = measurements,
                                isSaving = isSaving,
                                onSelectTab = navigateToTab,
                                onLogMeasurement = { w, waist, onDone ->
                                    viewModel.logMeasurementEntry(w, waist, onDone)
                                }
                            )
                        }

                        composable(ROUTE_STORE) {
                            SupplementsStoreScreen(
                                onBack = { navController.popBackStack() },
                                onOpenCheckout = { viewModel.openCheckout(it) },
                                onWebStoreClick = { id, name, price ->
                                    viewModel.logWebsiteStoreVisit(id, name, price)
                                }
                            )
                        }

                        composable(ROUTE_COACH) {
                            CoachScreen(
                                specialistsState = specialistsState,
                                myRequestsState = myCoachRequestsState,
                                isAdmin = isAdmin,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) },
                                onSubmitRequest = { specialist, notes, onDone ->
                                    viewModel.requestCoachAssignment(specialist, notes, onDone)
                                },
                                onCancelRequest = { id ->
                                    viewModel.cancelCoachRequest(id)
                                }
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            AdminPanelScreen(
                                isAdmin = isAdmin,
                                specialistsState = specialistsState,
                                allRequestsState = allCoachRequestsState,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onSaveSpecialist = { specialist, onDone ->
                                    viewModel.saveSpecialist(specialist, onDone)
                                },
                                onToggleSpecialistActive = { id, active ->
                                    viewModel.toggleSpecialistActive(id, active)
                                },
                                onDeleteSpecialist = { id ->
                                    viewModel.deleteSpecialist(id)
                                },
                                onUpdateRequestStatus = { id, status ->
                                    viewModel.updateCoachRequestStatus(id, status)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    checkoutItem?.let { item ->
        InAppPurchaseSheet(
            item = item,
            isConfirmed = purchaseConfirmed,
            isSaving = isSaving,
            requireSignInHint = false,
            onConfirm = { viewModel.completeInAppPurchase() },
            onDismiss = { viewModel.dismissCheckout() }
        )
    }
}
