package com.shike.fasting.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.core.security.BiometricLockManager
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.ShikeBrandEmblem
import com.shike.fasting.designSystem.theme.ShikeTheme
import com.shike.fasting.ui.bodystages.BodyStagesScreen
import com.shike.fasting.ui.calendar.CalendarScreen
import com.shike.fasting.ui.learn.ArticleDetailScreen
import com.shike.fasting.ui.learn.LearnScreen
import com.shike.fasting.ui.onboarding.OnboardingScreen
import com.shike.fasting.ui.plans.PlansScreen
import com.shike.fasting.ui.settings.SettingsScreen
import com.shike.fasting.ui.shared.MainTabsViewModel
import com.shike.fasting.ui.today.TodayScreen
import com.shike.fasting.ui.today.TodayViewModel
import com.shike.fasting.ui.trends.TrendsScreen
import com.shike.fasting.ui.water.WaterScreen
import com.shike.fasting.ui.weight.WeightScreen

object ShikeRoutes {
    const val HOME_TABS = "home_tabs"
    const val TODAY = "today"
    const val CALENDAR = "calendar"
    const val TRENDS = "trends"
    const val LEARN = "learn"
    const val PLANS = "plans"
    const val BODY_STAGES = "body_stages"
    const val WEIGHT = "weight"
    const val WATER = "water"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"
    const val ARTICLE = "article/{articleId}"
    fun article(id: String) = "article/$id"
}

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector
) {
    TODAY(ShikeRoutes.TODAY, "今天", Icons.Outlined.Today, Icons.Filled.Today),
    CALENDAR(ShikeRoutes.CALENDAR, "日历", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    TRENDS(ShikeRoutes.TRENDS, "趋势", Icons.Outlined.Insights, Icons.Filled.Insights),
    LEARN(ShikeRoutes.LEARN, "学习", Icons.Outlined.AutoStories, Icons.Filled.AutoStories)
}

@Composable
fun ShikeApp(
    container: AppContainer,
    windowSizeClass: WindowSizeClass,
    hostActivity: FragmentActivity,
    initialShortcutTarget: String?,
    onConsumeShortcut: () -> Unit
) {
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = null)
    val effectivePrefs = prefs ?: QuickPrefsSnapshot()

    ShikeTheme(
        themeMode = effectivePrefs.themeMode,
        useDynamicColor = effectivePrefs.useDynamicColor,
        brandPalette = effectivePrefs.brandPalette,
        fontScaleMultiplier = effectivePrefs.fontScaleMultiplier,
        reducedMotion = effectivePrefs.reducedMotion
    ) {
        if (prefs == null) {
            // Brief splash placeholder while DataStore loads first frame
            Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ShikeBrandEmblem(size = 84.dp)
                }
            }
            return@ShikeTheme
        }

        // Optional Biometric Lock Gate
        var unlocked by remember(effectivePrefs.biometricLockEnabled) {
            mutableStateOf(!effectivePrefs.biometricLockEnabled)
        }
        if (effectivePrefs.biometricLockEnabled && !unlocked) {
            LaunchedEffect(Unit) {
                BiometricLockManager.authenticate(
                    activity = hostActivity,
                    onSuccess = { unlocked = true },
                    onError = {}
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ShikeBrandEmblem(size = 88.dp)
                    Text("已启用生物识别隐私锁", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
                    ExpressivePillButton(
                        text = "验证身份解锁",
                        onClick = {
                            BiometricLockManager.authenticate(
                                activity = hostActivity,
                                onSuccess = { unlocked = true },
                                onError = {}
                            )
                        }
                    )
                }
            }
            return@ShikeTheme
        }

        if (!effectivePrefs.onboardingCompleted) {
            OnboardingScreen(container = container, onCompleted = {})
            return@ShikeTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showPrimaryNav = currentRoute == null || currentRoute == ShikeRoutes.HOME_TABS
        val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

        val pagerState = rememberPagerState(initialPage = 0, pageCount = { TopLevelDestination.entries.size })
        val navScope = rememberCoroutineScope()
        val todayViewModel = remember { TodayViewModel(container) }
        val mainTabsViewModel = remember { MainTabsViewModel(container) }
        var todayAction by remember { mutableStateOf<String?>(null) }

        fun selectTopLevelTab(dest: TopLevelDestination) {
            navScope.launch {
                pagerState.scrollToPage(dest.ordinal)
            }
            if (currentRoute != ShikeRoutes.HOME_TABS) {
                navController.popBackStack(ShikeRoutes.HOME_TABS, inclusive = false)
            }
        }

        LaunchedEffect(initialShortcutTarget) {
            when (initialShortcutTarget) {
                "start_fast", "daily_checkin" -> {
                    todayAction = initialShortcutTarget
                    pagerState.scrollToPage(TopLevelDestination.TODAY.ordinal)
                    navController.popBackStack(ShikeRoutes.HOME_TABS, inclusive = false)
                    onConsumeShortcut()
                }
                "log_water" -> {
                    navController.navigate(ShikeRoutes.WATER) { launchSingleTop = true }
                    onConsumeShortcut()
                }
                "log_weight" -> {
                    navController.navigate(ShikeRoutes.WEIGHT) { launchSingleTop = true }
                    onConsumeShortcut()
                }
                "trends" -> {
                    pagerState.scrollToPage(TopLevelDestination.TRENDS.ordinal)
                    navController.popBackStack(ShikeRoutes.HOME_TABS, inclusive = false)
                    onConsumeShortcut()
                }
                "today" -> {
                    pagerState.scrollToPage(TopLevelDestination.TODAY.ordinal)
                    navController.popBackStack(ShikeRoutes.HOME_TABS, inclusive = false)
                    onConsumeShortcut()
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showPrimaryNav) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    TopLevelDestination.entries.forEach { dest ->
                        val selected = pagerState.currentPage == dest.ordinal
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectTopLevelTab(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = {
                                Text(
                                    dest.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useNavRail && showPrimaryNav) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 0.dp
                            ) {
                                TopLevelDestination.entries.forEach { dest ->
                                    val selected = pagerState.currentPage == dest.ordinal
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectTopLevelTab(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ShikeRoutes.HOME_TABS,
                    enterTransition = { fadeIn(animationSpec = tween(150)) },
                    exitTransition = { fadeOut(animationSpec = tween(110)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(130)) },
                    popExitTransition = { fadeOut(animationSpec = tween(110)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ShikeRoutes.HOME_TABS) {
                        val mainTabsState by mainTabsViewModel.uiState.collectAsState()
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = false,
                            beyondViewportPageCount = 3,
                            key = { it },
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> TodayScreen(
                                    viewModel = todayViewModel,
                                    isVisibleProvider = { showPrimaryNav && pagerState.currentPage == 0 },
                                    initialAction = todayAction,
                                    onConsumeInitialAction = { todayAction = null },
                                    onOpenPlans = { navController.navigate(ShikeRoutes.PLANS) },
                                    onOpenBodyStages = { navController.navigate(ShikeRoutes.BODY_STAGES) },
                                    onOpenWater = { navController.navigate(ShikeRoutes.WATER) },
                                    onOpenWeight = { navController.navigate(ShikeRoutes.WEIGHT) },
                                    onOpenArticle = { id -> navController.navigate(ShikeRoutes.article(id)) },
                                    onOpenSettings = { navController.navigate(ShikeRoutes.SETTINGS) },
                                    onOpenNotifications = { navController.navigate(ShikeRoutes.NOTIFICATIONS) }
                                )
                                1 -> CalendarScreen(
                                    container = container,
                                    sharedState = mainTabsState
                                )
                                2 -> TrendsScreen(
                                    container = container,
                                    sharedState = mainTabsState,
                                    onOpenWeight = { navController.navigate(ShikeRoutes.WEIGHT) },
                                    onOpenWater = { navController.navigate(ShikeRoutes.WATER) }
                                )
                                else -> LearnScreen(
                                    sharedState = mainTabsState,
                                    onOpenArticle = { id -> navController.navigate(ShikeRoutes.article(id)) }
                                )
                            }
                        }
                    }
                    composable(ShikeRoutes.PLANS) {
                        PlansScreen(
                            container = container,
                            onBack = { navController.popBackStack() },
                            onOpenAdvancedKnowledge = { navController.navigate(ShikeRoutes.article("art_02")) }
                        )
                    }
                    composable(ShikeRoutes.BODY_STAGES) {
                        BodyStagesScreen(
                            container = container,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ShikeRoutes.WEIGHT) {
                        WeightScreen(
                            container = container,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ShikeRoutes.WATER) {
                        WaterScreen(
                            container = container,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ShikeRoutes.SETTINGS) {
                        SettingsScreen(
                            container = container,
                            focusNotifications = false,
                            onBack = { navController.popBackStack() },
                            onOpenPlans = { navController.navigate(ShikeRoutes.PLANS) },
                            onOpenWater = { navController.navigate(ShikeRoutes.WATER) }
                        )
                    }
                    composable(ShikeRoutes.NOTIFICATIONS) {
                        SettingsScreen(
                            container = container,
                            focusNotifications = true,
                            onBack = { navController.popBackStack() },
                            onOpenPlans = { navController.navigate(ShikeRoutes.PLANS) },
                            onOpenWater = { navController.navigate(ShikeRoutes.WATER) }
                        )
                    }
                    composable(
                        route = ShikeRoutes.ARTICLE,
                        arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                    ) { entry ->
                        val articleId = entry.arguments?.getString("articleId") ?: "art_01"
                        ArticleDetailScreen(
                            articleId = articleId,
                            container = container,
                            onBack = { navController.popBackStack() },
                            onOpenRelated = { nextId -> navController.navigate(ShikeRoutes.article(nextId)) }
                        )
                    }
                }
            }
        }
    }
}
