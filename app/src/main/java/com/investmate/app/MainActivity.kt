package com.investmate.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.investmate.app.core.navigation.NavRoutes
import com.investmate.app.core.navigation.Screen
import com.investmate.app.core.security.AppLockManager
import com.investmate.app.core.theme.InvestMateTheme
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.domain.security.AdminAccessPolicy
import com.investmate.app.ui.admin.AdAdminConfigScreen
import com.investmate.app.ui.analytics.AnalyticsReportsScreen
import com.investmate.app.ui.analytics.AnalyticsViewModel
import com.investmate.app.ui.auth.AuthViewModel
import com.investmate.app.ui.auth.LoginScreen
import com.investmate.app.ui.calculators.CalculatorsScreen
import com.investmate.app.ui.crud.CrudViewModel
import com.investmate.app.ui.dashboard.DashboardScreen
import com.investmate.app.ui.dashboard.DashboardViewModel
import com.investmate.app.ui.goals.GoalsScreen
import com.investmate.app.ui.integrations.IntegrationsScreen
import com.investmate.app.ui.integrations.IntegrationsViewModel
import com.investmate.app.ui.investments.InvestmentsScreen
import com.investmate.app.ui.news.LiveNewsSyncBar
import com.investmate.app.ui.news.NewsAdminCmsScreen
import com.investmate.app.ui.news.NewsDetailScreen
import com.investmate.app.ui.news.NewsScreen
import com.investmate.app.ui.news.NewsViewModel
import com.investmate.app.ui.security.AppLockScreen
import com.investmate.app.ui.settings.SettingsScreen
import com.investmate.app.ui.settings.SettingsViewModel
import com.investmate.app.ui.subscription.MonetizationViewModel
import com.investmate.app.ui.subscription.SubscriptionScreen
import com.investmate.app.ui.transactions.TransactionsScreen
import com.investmate.app.ui.transactions.TransactionsViewModel

class MainActivity : ComponentActivity() {

    private lateinit var appLockManager: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as InvestMateApp).container
        appLockManager = appContainer.appLockManager
        appContainer.reminderScheduler.syncSchedule(applicationContext)

        setContent {
            InvestMateTheme {
                val isHindi by appContainer.languageManager.isHindi.collectAsState()
                val isLocked by appContainer.appLockManager.isLocked.collectAsState()

                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(appContainer.authRepository)
                )
                val dashboardViewModel: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.Factory(appContainer.financeRepository, appContainer.syncRepository)
                )
                val newsViewModel: NewsViewModel = viewModel(
                    factory = NewsViewModel.Factory(appContainer.newsRepository)
                )
                val monetizationViewModel: MonetizationViewModel = viewModel(
                    factory = MonetizationViewModel.Factory(appContainer.monetizationRepository)
                )
                val analyticsViewModel: AnalyticsViewModel = viewModel(
                    factory = AnalyticsViewModel.Factory(appContainer.analyticsRepository)
                )
                val integrationsViewModel: IntegrationsViewModel = viewModel(
                    factory = IntegrationsViewModel.Factory(appContainer.integrationRepository)
                )
                val crudViewModel: CrudViewModel = viewModel(
                    factory = CrudViewModel.Factory(appContainer.crudRepository)
                )
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(appContainer.settingsRepository)
                )
                val transactionsViewModel: TransactionsViewModel = viewModel(
                    factory = TransactionsViewModel.Factory(appContainer.transactionRepository)
                )

                val dashboardIsHindi by dashboardViewModel.isHindi.collectAsState()
                LaunchedEffect(isHindi, dashboardIsHindi) {
                    if (dashboardIsHindi != isHindi) {
                        dashboardViewModel.toggleLanguage()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.AUTH
                    ) {
                        composable(NavRoutes.AUTH) {
                            LoginScreen(viewModel = authViewModel) {
                                navController.navigate(NavRoutes.MAIN_DASHBOARD) {
                                    popUpTo(NavRoutes.AUTH) { inclusive = true }
                                }
                            }
                        }
                        composable(NavRoutes.MAIN_DASHBOARD) {
                            val authState by authViewModel.authState.collectAsState()
                            val authUser = (authState as? AuthViewModel.AuthState.Authenticated)?.user
                                ?: UserEntity(
                                    userId = "user_rohan_123",
                                    email = "offline@investmate.local",
                                    displayName = "Investor",
                                    activeWorkspaceId = "ws_personal_rohan_123"
                                )

                            val liveDbUser by settingsViewModel.user.collectAsState()
                            val isAdminUnlocked by settingsViewModel.isAdminUnlocked.collectAsState()
                            val currentUser = liveDbUser ?: authUser

                            val showAdminControls = AdminAccessPolicy.canAccessAdminTools(
                                isDebugBuild = BuildConfig.DEBUG,
                                userEmail = currentUser.email,
                                developerUnlockEnabled = isAdminUnlocked
                            )

                            LaunchedEffect(authUser.userId) {
                                settingsViewModel.observeUser(authUser.userId)
                                dashboardViewModel.initialize(authUser.userId, authUser.activeWorkspaceId)
                                monetizationViewModel.initialize(authUser.userId)
                            }

                            val innerNavController = rememberNavController()
                            val navItems = listOf(
                                Screen.Home,
                                Screen.Goals,
                                Screen.Investments,
                                Screen.News,
                                Screen.Calculators
                            )

                            Scaffold(
                                bottomBar = {
                                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                        val navBackStackEntry by innerNavController.currentBackStackEntryAsState()
                                        val currentRoute = navBackStackEntry?.destination?.route

                                        navItems.forEach { screen ->
                                            val labelText = if (isHindi) {
                                                when (screen) {
                                                    Screen.Home -> "होम"
                                                    Screen.Goals -> "लक्ष्य"
                                                    Screen.Investments -> "निवेश"
                                                    Screen.News -> "खाता"
                                                    Screen.Calculators -> "कैलकुलेटर"
                                                    else -> stringResource(screen.titleResId)
                                                }
                                            } else {
                                                when (screen) {
                                                    Screen.Investments -> "Invest"
                                                    Screen.News -> "History"
                                                    Screen.Calculators -> "Calc"
                                                    else -> stringResource(screen.titleResId)
                                                }
                                            }
                                            NavigationBarItem(
                                                icon = { Icon(if (screen == Screen.News) Icons.Default.DateRange else screen.icon, contentDescription = labelText) },
                                                label = {
                                                    Text(
                                                        text = labelText,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontSize = if (isHindi) 9.5.sp else 10.sp,
                                                        letterSpacing = (-0.2).sp
                                                    )
                                                },
                                                selected = currentRoute == screen.route,
                                                onClick = {
                                                    if (currentRoute != screen.route) {
                                                        innerNavController.navigate(screen.route) {
                                                            popUpTo(innerNavController.graph.findStartDestination().id) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            ) { paddingValues ->
                                NavHost(
                                    navController = innerNavController,
                                    startDestination = Screen.Home.route,
                                    modifier = Modifier.padding(paddingValues)
                                ) {
                                    composable(Screen.Home.route) {
                                        DashboardScreen(
                                            user = currentUser,
                                            viewModel = dashboardViewModel,
                                            monetizationViewModel = monetizationViewModel,
                                            crudViewModel = crudViewModel,
                                            isHindi = isHindi,
                                            onToggleLanguage = { appContainer.languageManager.toggle() },
                                            onOpenSubscriptions = { innerNavController.navigate("subscriptions") },
                                            onOpenAnalytics = { innerNavController.navigate("analytics") },
                                            onOpenIntegrations = { innerNavController.navigate("integrations") },
                                            onOpenTransactions = { innerNavController.navigate("transactions") },
                                            onOpenSettings = { innerNavController.navigate("settings") }
                                        )
                                    }
                                    composable(Screen.Goals.route) {
                                        GoalsScreen(
                                            viewModel = dashboardViewModel,
                                            crudViewModel = crudViewModel
                                        )
                                    }
                                    composable(Screen.Investments.route) {
                                        InvestmentsScreen(
                                            viewModel = dashboardViewModel,
                                            crudViewModel = crudViewModel
                                        )
                                    }
                                    composable(Screen.News.route) {
                                        TransactionsScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            transactionsViewModel = transactionsViewModel,
                                            monetizationViewModel = monetizationViewModel,
                                            isHindi = isHindi,
                                            isRootTab = true,
                                            onBackClick = null
                                        )
                                    }
                                    composable(
                                        route = "news_detail/{articleId}",
                                        arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                                    ) { backStackEntry ->
                                        val articleId = backStackEntry.arguments?.getString("articleId") ?: ""
                                        NewsDetailScreen(
                                            articleId = articleId,
                                            newsViewModel = newsViewModel,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable("news_admin_cms") {
                                        NewsAdminCmsScreen(
                                            newsViewModel = newsViewModel,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable("subscriptions") {
                                        SubscriptionScreen(
                                            viewModel = monetizationViewModel,
                                            onBackClick = { innerNavController.popBackStack() },
                                            showAdminControls = showAdminControls,
                                            onOpenAdAdmin = {
                                                if (showAdminControls) innerNavController.navigate("ad_admin")
                                            }
                                        )
                                    }
                                    composable("ad_admin") {
                                        AdAdminConfigScreen(
                                            viewModel = monetizationViewModel,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable("analytics") {
                                        AnalyticsReportsScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            analyticsViewModel = analyticsViewModel,
                                            monetizationViewModel = monetizationViewModel,
                                            crudViewModel = crudViewModel,
                                            interstitialAdManager = appContainer.interstitialAdManager,
                                            onBeforeExternalFlow = { appContainer.appLockManager.suppressNextRelockOnce() },
                                            onBackClick = { innerNavController.popBackStack() },
                                            onOpenSubscriptions = { innerNavController.navigate("subscriptions") }
                                        )
                                    }
                                    composable("integrations") {
                                        IntegrationsScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            integrationsViewModel = integrationsViewModel,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable("transactions") {
                                        TransactionsScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            transactionsViewModel = transactionsViewModel,
                                            monetizationViewModel = monetizationViewModel,
                                            isHindi = isHindi,
                                            isRootTab = false,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable("settings") {
                                        SettingsScreen(
                                            currentUser = currentUser,
                                            dashboardViewModel = dashboardViewModel,
                                            settingsViewModel = settingsViewModel,
                                            appLockManager = appContainer.appLockManager,
                                            reminderPreferences = appContainer.reminderPreferences,
                                            reminderScheduler = appContainer.reminderScheduler,
                                            isHindi = isHindi,
                                            onToggleLanguage = { appContainer.languageManager.toggle() },
                                            isAdminVisible = showAdminControls,
                                            onBackClick = { innerNavController.popBackStack() }
                                        )
                                    }
                                    composable(Screen.Calculators.route) {
                                        CalculatorsScreen()
                                    }
                                }
                            }
                        }
                    }

                    if (isLocked) {
                        AppLockScreen(
                            appLockManager = appContainer.appLockManager,
                            isHindi = isHindi
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::appLockManager.isInitialized) {
            appLockManager.onAppBackgrounded()
        }
    }

    override fun onStart() {
        super.onStart()
        if (::appLockManager.isInitialized) {
            appLockManager.onAppForegrounded()
        }
    }
}