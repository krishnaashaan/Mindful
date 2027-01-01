package com.example

import android.animation.ValueAnimator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.AccentPalette
import com.example.domain.model.DetailedStatsTab
import com.example.domain.model.StatsPeriod
import com.example.domain.model.ThemePreference
import com.example.ui.navigation.AchievementsRoute
import com.example.ui.navigation.AppLimitsRoute
import com.example.ui.navigation.AppUsageRoute
import com.example.ui.navigation.ChallengesRoute
import com.example.ui.navigation.DetailedStatisticsRoute
import com.example.ui.navigation.FocusRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.MyProgressRoute
import com.example.ui.navigation.OnboardingRoute
import com.example.ui.navigation.PermissionRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StatisticsRoute
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.components.MindfulFeedbackProvider
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.LocalMotionIntensity
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AppLimitsScreen
import com.example.ui.screens.AppUsageScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.DetailedStatisticsScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyProgressScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.MindfulMotion
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.AchievementsViewModel
import com.example.ui.viewmodel.ChallengesViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.StatisticsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MindfulAppRoot()
        }
    }
}

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun isDestinationSelected(dest: TopLevelDestination, currentDestination: NavDestination?): Boolean {
    return when (dest.route) {
        HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
        StatisticsRoute -> currentDestination?.hasRoute<StatisticsRoute>() == true ||
            currentDestination?.hasRoute<DetailedStatisticsRoute>() == true ||
            currentDestination?.hasRoute<AppUsageRoute>() == true
        ChallengesRoute -> currentDestination?.hasRoute<ChallengesRoute>() == true
        FocusRoute -> currentDestination?.hasRoute<FocusRoute>() == true
        AppLimitsRoute -> currentDestination?.hasRoute<AppLimitsRoute>() == true
        AchievementsRoute -> currentDestination?.hasRoute<AchievementsRoute>() == true
        ProfileRoute -> currentDestination?.hasRoute<ProfileRoute>() == true ||
            currentDestination?.hasRoute<SettingsRoute>() == true ||
            currentDestination?.hasRoute<MyProgressRoute>() == true
        else -> false
    }
}

@Composable
private fun MindfulAppRoot(
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val hasUsagePermission by mainViewModel.hasUsagePermission.collectAsStateWithLifecycle()
    val isAccessibilityEnabled by mainViewModel.isAccessibilityEnabled.collectAsStateWithLifecycle()
    val rewardBanner by mainViewModel.rewardBanner.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAccessibilityDisclosure by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.syncUsageData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val darkTheme = when (settings?.themePreference ?: ThemePreference.DARK) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val accentPalette = settings?.accentPalette ?: AccentPalette.TWILIGHT_LAVENDER

    MindfulTheme(darkTheme = darkTheme, accentPalette = accentPalette) {
        val currentSettings = settings
        if (currentSettings == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
            return@MindfulTheme
        }

        MindfulFeedbackProvider(settings = currentSettings) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

        LaunchedEffect(rewardBanner) {
            val message = rewardBanner
            if (message != null) {
                snackbarHostState.showSnackbar(message)
                mainViewModel.dismissBanner()
            }
        }

        val navHomeLabel = stringResource(R.string.nav_home)
        val navChallengesLabel = stringResource(R.string.nav_challenges)
        val navFocusLabel = stringResource(R.string.nav_focus)
        val navLimitsLabel = stringResource(R.string.nav_limits)
        val navProfileLabel = stringResource(R.string.nav_profile)
        val navStatsLabel = stringResource(R.string.nav_stats)
        val navBadgesLabel = stringResource(R.string.nav_badges)

        val topDestinations = remember(
            navHomeLabel,
            navChallengesLabel,
            navFocusLabel,
            navLimitsLabel,
            navProfileLabel,
            navStatsLabel,
            navBadgesLabel
        ) {
            listOf(
                TopLevelDestination(HomeRoute, navHomeLabel, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                TopLevelDestination(FocusRoute, navFocusLabel, Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_focus"),
                TopLevelDestination(ChallengesRoute, navChallengesLabel, Icons.Rounded.Flag, Icons.Outlined.Flag, "nav_challenges"),
                TopLevelDestination(AppLimitsRoute, navLimitsLabel, Icons.Rounded.HourglassBottom, Icons.Outlined.HourglassBottom, "nav_limits"),
                TopLevelDestination(StatisticsRoute, navStatsLabel, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
                TopLevelDestination(AchievementsRoute, navBadgesLabel, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_achievements"),
                TopLevelDestination(ProfileRoute, navProfileLabel, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
            )
        }

        val showBottomNav = currentDestination != null &&
            !currentDestination.hasRoute<OnboardingRoute>() &&
            !currentDestination.hasRoute<PermissionRoute>()

        val navigateTopLevel: (Any) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val openUsageSettings: () -> Unit = {
            runCatching { context.startActivity(mainViewModel.createUsageAccessIntent()) }
        }

        val requestAccessibilitySetup: () -> Unit = {
            showAccessibilityDisclosure = true
        }

        val startDestination: Any = if (currentSettings.onboardingCompleted) HomeRoute else OnboardingRoute

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp && showBottomNav

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (showBottomNav) WindowInsets.statusBars else WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showBottomNav && !useNavRail) 84.dp else 0.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                topDestinations.forEach { dest ->
                                    val selected = isDestinationSelected(dest, currentDestination)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            unselectedIconColor = MindfulTheme.colors.mutedText,
                                            unselectedTextColor = MindfulTheme.colors.mutedText
                                        )
                                    )
                                }
                            }
                        }

                        val statsViewModel: StatisticsViewModel = hiltViewModel()
                        val challengesViewModel: ChallengesViewModel = hiltViewModel()
                        val profileViewModel: ProfileViewModel = hiltViewModel()

                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            enterTransition = {
                                val duration = MindfulMotion.duration(
                                    220,
                                    currentSettings.motionIntensity,
                                    ValueAnimator.areAnimatorsEnabled()
                                )
                                fadeIn(tween(duration)) +
                                    slideInHorizontally(
                                        initialOffsetX = { it / 28 },
                                        animationSpec = tween(duration)
                                    )
                            },
                            exitTransition = {
                                val duration = MindfulMotion.duration(
                                    180,
                                    currentSettings.motionIntensity,
                                    ValueAnimator.areAnimatorsEnabled()
                                )
                                fadeOut(tween(duration)) +
                                    slideOutHorizontally(
                                        targetOffsetX = { -it / 28 },
                                        animationSpec = tween(duration)
                                    )
                            },
                            popEnterTransition = {
                                val duration = MindfulMotion.duration(
                                    220,
                                    currentSettings.motionIntensity,
                                    ValueAnimator.areAnimatorsEnabled()
                                )
                                fadeIn(tween(duration)) +
                                    slideInHorizontally(
                                        initialOffsetX = { -it / 28 },
                                        animationSpec = tween(duration)
                                    )
                            },
                            popExitTransition = {
                                val duration = MindfulMotion.duration(
                                    180,
                                    currentSettings.motionIntensity,
                                    ValueAnimator.areAnimatorsEnabled()
                                )
                                fadeOut(tween(duration)) +
                                    slideOutHorizontally(
                                        targetOffsetX = { it / 28 },
                                        animationSpec = tween(duration)
                                    )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            composable<OnboardingRoute> {
                                OnboardingScreen(
                                    onGetStarted = { navController.navigate(PermissionRoute) }
                                )
                            }

                            composable<PermissionRoute> {
                                PermissionScreen(
                                    hasPermission = hasUsagePermission,
                                    onBack = { navController.popBackStack() },
                                    onAllowAccess = openUsageSettings,
                                    onContinue = {
                                        mainViewModel.completeOnboarding()
                                        navController.navigate(HomeRoute) {
                                            popUpTo<OnboardingRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<HomeRoute> {
                                val homeViewModel: HomeViewModel = hiltViewModel()
                                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                                HomeScreen(
                                    state = homeState,
                                    onOpenSettings = { navController.navigate(SettingsRoute) },
                                    onOpenStats = { navigateTopLevel(StatisticsRoute) },
                                    onOpenAppUsage = {
                                        statsViewModel.selectPeriod(StatsPeriod.DAY)
                                        navController.navigate(AppUsageRoute)
                                    },
                                    onOpenAppLimits = { navController.navigate(AppLimitsRoute) },
                                    onOpenChallenges = { navigateTopLevel(ChallengesRoute) },
                                    onOpenFocus = { navController.navigate(FocusRoute) },
                                    onGrantUsageAccess = openUsageSettings,
                                    onClaimQuest = homeViewModel::claimQuest
                                )
                            }

                            composable<StatisticsRoute> {
                                val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
                                LaunchedEffect(hasUsagePermission) { statsViewModel.loadData() }
                                StatisticsScreen(
                                    state = statsState,
                                    onSelectPeriod = statsViewModel::selectPeriod,
                                    onStepPeriod = statsViewModel::stepPeriod,
                                    onJumpToToday = statsViewModel::jumpToCurrentPeriod,
                                    onSelectBar = statsViewModel::selectBar,
                                    onOpenDetailedStats = { tab ->
                                        statsViewModel.selectDetailedTab(tab)
                                        navController.navigate(DetailedStatisticsRoute(tab.name))
                                    },
                                    onGrantUsageAccess = openUsageSettings,
                                    onRetry = statsViewModel::loadData
                                )
                            }

                            composable<DetailedStatisticsRoute> { entry ->
                                val args = entry.toRoute<DetailedStatisticsRoute>()
                                val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
                                var appliedInitialTab by rememberSaveable(args.initialTabName) { mutableStateOf(false) }
                                LaunchedEffect(args.initialTabName, appliedInitialTab) {
                                    if (!appliedInitialTab) {
                                        val initialTab = runCatching {
                                            DetailedStatsTab.valueOf(args.initialTabName)
                                        }.getOrDefault(DetailedStatsTab.APPS)
                                        statsViewModel.selectDetailedTab(initialTab)
                                        appliedInitialTab = true
                                    }
                                }
                                DetailedStatisticsScreen(
                                    state = statsState,
                                    onBack = { navController.popBackStack() },
                                    onSelectTab = statsViewModel::selectDetailedTab,
                                    onSelectTrendPoint = statsViewModel::selectTrendPoint,
                                    onSelectHeatmapCell = statsViewModel::selectHeatmapCell,
                                    onSelectDonutCategory = statsViewModel::selectDonutCategory,
                                    onOpenAllApps = { navController.navigate(AppUsageRoute) }
                                )
                            }

                            composable<AppUsageRoute> {
                                val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
                                AppUsageScreen(
                                    state = statsState,
                                    isHardBlockingActive = isAccessibilityEnabled && currentSettings.hardBlockingEnabled,
                                    onBack = { navController.popBackStack() },
                                    onSelectFilter = statsViewModel::selectAppFilter,
                                    onUpdateApp = statsViewModel::updateAppSettings
                                )
                            }

                            composable<ChallengesRoute> {
                                val chState by challengesViewModel.challengesState.collectAsStateWithLifecycle()
                                val manageableApps by challengesViewModel.manageableApps.collectAsStateWithLifecycle()
                                ChallengesScreen(
                                    state = chState,
                                    manageableApps = manageableApps,
                                    onSelectTab = challengesViewModel::selectChallengeTab,
                                    onClaimChallenge = challengesViewModel::claimChallenge,
                                    onTogglePlannedBreak = challengesViewModel::togglePlannedBreak,
                                    onLoadManageableApps = challengesViewModel::loadManageableApps,
                                    onCreateCustomGoal = challengesViewModel::createCustomGoal,
                                    onStartCustomGoal = challengesViewModel::startCustomGoal,
                                    onRequestAccessibilitySetup = requestAccessibilitySetup,
                                    onOpenFocusTimer = { navController.navigate(FocusRoute) }
                                )
                            }

                            composable<FocusRoute> {
                                val focusState by challengesViewModel.focusState.collectAsStateWithLifecycle()
                                val focusShieldActive = isAccessibilityEnabled &&
                                    currentSettings.hardBlockingEnabled &&
                                    currentSettings.blockDistractingDuringFocus
                                FocusScreen(
                                    state = focusState,
                                    showBackButton = true,
                                    isFocusShieldActive = focusShieldActive,
                                    onRequestEnableFocusShield = {
                                        if (isAccessibilityEnabled) {
                                            profileViewModel.setHardBlockingEnabled(true)
                                            profileViewModel.setBlockDistractingDuringFocus(true)
                                        } else {
                                            requestAccessibilitySetup()
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                    onToggleStartPause = challengesViewModel::toggleStartPause,
                                    onReset = challengesViewModel::resetTimer,
                                    onFinishEarly = challengesViewModel::finishEarlyAndLog,
                                    onSelectPreset = challengesViewModel::selectPreset,
                                    onSetCustomMinutes = challengesViewModel::setCustomMinutes,
                                    onSelectSessionType = challengesViewModel::selectSessionType,
                                    onToggleAmbientMode = challengesViewModel::toggleAmbientCalmMode,
                                    onDismissCompletion = challengesViewModel::dismissCompletionDialog
                                )
                            }

                            composable<AchievementsRoute> {
                                val achViewModel: AchievementsViewModel = hiltViewModel()
                                val achState by achViewModel.uiState.collectAsStateWithLifecycle()
                                AchievementsScreen(
                                    state = achState,
                                    onSelectCategory = achViewModel::selectCategory
                                )
                            }

                            composable<ProfileRoute> {
                                val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                                ProfileScreen(
                                    state = profileState,
                                    onOpenSettings = { navController.navigate(SettingsRoute) },
                                    onOpenAppLimits = { navController.navigate(AppLimitsRoute) },
                                    onOpenMyProgress = { navController.navigate(MyProgressRoute) },
                                    onOpenAchievements = { navController.navigate(AchievementsRoute) },
                                    onRedeemStreakFreeze = profileViewModel::redeemStreakFreeze
                                )
                            }

                            composable<SettingsRoute> {
                                val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                                SettingsScreen(
                                    state = profileState,
                                    onBack = { navController.popBackStack() },
                                    onSelectTheme = profileViewModel::setThemePreference,
                                    onSelectPalette = profileViewModel::setAccentPalette,
                                    onSetMotionIntensity = profileViewModel::setMotionIntensity,
                                    onSetSoundEffects = profileViewModel::setSoundEffectsEnabled,
                                    onSetHapticFeedback = profileViewModel::setHapticFeedbackEnabled,
                                    onSetCelebrationFrequency = profileViewModel::setCelebrationFrequency,
                                    onUpdateGoals = { daily, social, adaptive ->
                                        profileViewModel.updateGoals(daily, social, adaptive)
                                    },
                                    onToggleNotifications = profileViewModel::setNotificationsEnabled,
                                    onUpdateReminderHour = profileViewModel::setReminderHour,
                                    onToggleHardBlocking = profileViewModel::setHardBlockingEnabled,
                                    onToggleBlockDuringFocus = profileViewModel::setBlockDistractingDuringFocus,
                                    onToggleStrictMode = profileViewModel::setStrictBlockMode,
                                    onRequestAccessibilitySetup = requestAccessibilitySetup,
                                    onOpenUsageAccess = openUsageSettings,
                                    onResetData = profileViewModel::resetAllData
                                )
                            }

                            composable<AppLimitsRoute> {
                                val apps by profileViewModel.manageableApps.collectAsStateWithLifecycle()
                                AppLimitsScreen(
                                    apps = apps,
                                    isAccessibilityEnabled = isAccessibilityEnabled,
                                    hardBlockingEnabled = currentSettings.hardBlockingEnabled,
                                    strictModeEnabled = currentSettings.strictBlockMode,
                                    onLoadApps = profileViewModel::loadManageableApps,
                                    onRequestHardBlocking = {
                                        if (isAccessibilityEnabled) {
                                            profileViewModel.setHardBlockingEnabled(true)
                                        } else {
                                            requestAccessibilitySetup()
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                    onUpdateApp = profileViewModel::updateAppLimitAndCategory
                                )
                            }

                            composable<MyProgressRoute> {
                                val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                                MyProgressScreen(
                                    state = profileState,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    // Material 3 Expressive Floating Pill Navigation Bar (with explicit navigationBarsPadding)
                    if (showBottomNav && !useNavRail) {
                        ExpressiveFloatingNavBar(
                            destinations = topDestinations,
                            currentDestination = currentDestination,
                            onNavigate = navigateTopLevel,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (showAccessibilityDisclosure) {
            AccessibilityDisclosureDialog(
                onDismiss = { showAccessibilityDisclosure = false },
                onContinueToSettings = {
                    showAccessibilityDisclosure = false
                    mainViewModel.acceptAccessibilityDisclosureAndEnable()
                    runCatching { context.startActivity(mainViewModel.createAccessibilitySettingsIntent()) }
                }
            )
        }
        }
    }
}

@Composable
private fun ExpressiveFloatingNavBar(
    destinations: List<TopLevelDestination>,
    currentDestination: NavDestination?,
    onNavigate: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalMindfulFeedback.current
    val motionIntensity = LocalMotionIntensity.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
        shadowElevation = 8.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = isDestinationSelected(dest, currentDestination)
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween((220 * motionIntensity.scale).toInt()),
                    label = "nav_pill_bg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MindfulTheme.colors.mutedText
                    },
                    animationSpec = tween(220),
                    label = "nav_pill_fg"
                )
                val pillPadding by animateDpAsState(
                    targetValue = if (selected) 14.dp else 8.dp,
                    animationSpec = MindfulMotion.interactiveSpring(motionIntensity),
                    label = "nav_pill_pad"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .testTag(dest.testTag)
                        .clickable(role = Role.Tab) {
                            feedback?.perform(MindfulFeedbackEvent.TAP)
                            onNavigate(dest.route)
                        }
                        .padding(horizontal = pillPadding / 2, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    if (selected) {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
