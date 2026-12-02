package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppLanguage
import com.example.data.model.Permission
import com.example.data.model.UserRole
import com.example.domain.auth.AccessPolicy
import com.example.domain.util.LocaleFormatter.toLocale
import com.example.ui.components.DemoBanner
import com.example.ui.components.TopControlBar
import com.example.ui.screens.*
import com.example.ui.theme.CivicNexusTheme
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.CivicNexusViewModel
import com.example.ui.viewmodel.Routes
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CivicNexusApp).container
        setContent {
            val viewModel: CivicNexusViewModel = viewModel(
                factory = CivicNexusViewModel.Factory(container.repository)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LocalizedContextWrapper(language = uiState.language) {
                CivicNexusTheme {
                    val session = uiState.authSession
                    when {
                        uiState.authUiState.isCheckingSession -> {
                            AuthSplashScreen()
                        }
                        session == null -> {
                            var showRegister by remember { mutableStateOf(false) }
                            if (showRegister) {
                                BackHandler {
                                    viewModel.cancelOtpFlow()
                                    showRegister = false
                                }
                                RegistrationScreen(
                                    authState = uiState.authUiState,
                                    panchayats = uiState.panchayats,
                                    villages = uiState.villages,
                                    selectedLanguage = uiState.language,
                                    onSelectLanguage = viewModel::switchLanguage,
                                    onSelectPanchayat = viewModel::selectPanchayat,
                                    onRegisterCitizen = viewModel::registerCitizen,
                                    onRegisterPartner = viewModel::registerPartnerOrOfficial,
                                    onVerifyOtp = viewModel::verifyOtp,
                                    onResendOtp = viewModel::resendOtp,
                                    onCancelOtp = viewModel::cancelOtpFlow,
                                    onBackToLogin = { showRegister = false }
                                )
                            } else {
                                AuthEntryScreen(
                                    authState = uiState.authUiState,
                                    panchayats = uiState.panchayats,
                                    selectedLanguage = uiState.language,
                                    onSelectLanguage = viewModel::switchLanguage,
                                    onLogin = viewModel::login,
                                    onOpenCreateAccount = {
                                        viewModel.clearAuthMessages()
                                        showRegister = true
                                    },
                                    onRequestResetOtp = viewModel::requestPasswordResetOtp,
                                    onResetPassword = viewModel::resetPasswordWithOtp,
                                    onContinueAsPublicViewer = viewModel::continueAsPublicViewer,
                                    onDemoRoleLogin = viewModel::loginWithDemoRole,
                                    onClearError = viewModel::clearAuthMessages
                                )
                            }
                        }
                        else -> {
                            CivicNexusAppShell(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalizedContextWrapper(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, language) {
        val locale = language.toLocale()
        Locale.setDefault(locale)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        baseContext.createConfigurationContext(config)
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration
    ) {
        content()
    }
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicNexusAppShell(
    uiState: CivicNexusUiState,
    viewModel: CivicNexusViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val session = uiState.authSession

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val allTabs = remember {
        listOf(
            BottomTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomTab(Routes.PROBLEMS, R.string.nav_problems, Icons.Filled.ReportProblem, Icons.Outlined.ReportProblem, "nav_problems"),
            BottomTab(Routes.MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map, "nav_map"),
            BottomTab(Routes.DECISIONLAB, R.string.nav_decisionlab, Icons.Filled.Science, Icons.Outlined.Science, "nav_decisionlab"),
            BottomTab(Routes.REPORTS, R.string.nav_reports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
            BottomTab(Routes.MORE, R.string.nav_more, Icons.Filled.Menu, Icons.Outlined.Menu, "nav_more")
        )
    }

    val topTabs = remember(session) {
        allTabs.filter { tab ->
            when (tab.route) {
                Routes.PROBLEMS -> session == null || Permission.VIEW_PROBLEMS in session.permissions
                Routes.DECISIONLAB -> session == null || Permission.RUN_DECISIONLAB in session.permissions
                else -> true
            }
        }
    }

    val topTabRoutes = remember(topTabs) { topTabs.map { it.route }.toSet() }
    val isSecondaryScreen = currentRoute !in topTabRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToAny(route: String) {
        if (session != null && !AccessPolicy.canAccessRoute(session, route)) {
            return
        }
        if (route in topTabRoutes) {
            navigateTopLevel(route)
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    if (isSecondaryScreen) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = routeTitle(currentRoute),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back)
                                    )
                                }
                            }
                        )
                    } else {
                        TopControlBar(
                            panchayats = uiState.panchayats,
                            activePanchayatId = uiState.activePanchayatId,
                            activeRoleMode = uiState.roleMode,
                            isLive = uiState.connectionStatus.isLive,
                            authSession = uiState.authSession,
                            syncStatus = uiState.syncStatus,
                            pendingSyncCount = uiState.pendingSyncCount,
                            unreadNotificationsCount = uiState.unreadNotificationsCount,
                            selectedLanguage = uiState.language,
                            onSelectLanguage = viewModel::switchLanguage,
                            onSelectPanchayat = viewModel::selectPanchayat,
                            onSelectRoleMode = viewModel::switchRoleMode,
                            onOpenServerSettings = { navigateToAny(Routes.SERVER) },
                            onOpenNotifications = { navigateToAny(Routes.NOTIFICATIONS) },
                            onOpenProfile = { navigateToAny(Routes.PROFILE) }
                        )
                    }
                    DemoBanner(
                        demoState = uiState.demoState,
                        onPrevious = { viewModel.previousDemoStep(::navigateToAny) },
                        onNext = { viewModel.nextDemoStep(::navigateToAny) },
                        onExit = viewModel::stopDemo
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isSecondaryScreen) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useRail && !isSecondaryScreen) {
                    NavigationRail {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onNavigate = ::navigateToAny,
                                onStartDemo = { viewModel.startDemo(::navigateToAny) },
                                onOpenWard3InDecisionLab = {
                                    val ward3 = uiState.issues.firstOrNull { it.id == "issue-001" }
                                        ?: uiState.issues.firstOrNull()
                                    if (ward3 != null) viewModel.openProblemInDecisionLab(ward3)
                                    navigateTopLevel(Routes.DECISIONLAB)
                                },
                                onUpdateCaseStatus = viewModel::updateCaseStatus,
                                onSubmitCitizenFeedback = viewModel::submitCitizenFeedback
                            )
                        }
                        composable(Routes.PROBLEMS) {
                            if (session == null || Permission.VIEW_PROBLEMS in session.permissions) {
                                ProblemsScreen(
                                    uiState = uiState,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onSelectIssueDetail = viewModel::openIssueDetail,
                                    onSimulateInDecisionLab = { issue ->
                                        viewModel.openProblemInDecisionLab(issue)
                                        navigateTopLevel(Routes.DECISIONLAB)
                                    },
                                    onApproveOrModifyPriority = viewModel::approveOrModifyPriority
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.MAP) {
                            MapScreen(
                                uiState = uiState,
                                onToggleLayer = viewModel::toggleGisLayer,
                                onSelectHotspot = viewModel::selectHotspot,
                                onOpenHotspotInDecisionLab = { cluster ->
                                    if (session == null || Permission.RUN_DECISIONLAB in session.permissions) {
                                        val matching = uiState.issues.firstOrNull {
                                            it.wardNumber == cluster.wardNumber && it.category == cluster.category
                                        } ?: uiState.issues.firstOrNull()
                                        if (matching != null) viewModel.openProblemInDecisionLab(matching)
                                        navigateTopLevel(Routes.DECISIONLAB)
                                    }
                                }
                            )
                        }
                        composable(Routes.DECISIONLAB) {
                            if (AccessPolicy.canAccessRoute(session, Routes.DECISIONLAB)) {
                                DecisionLabScreen(
                                    uiState = uiState,
                                    onSelectProblem = viewModel::selectDecisionLabProblem,
                                    onBudgetChange = viewModel::updateDecisionLabBudget,
                                    onWorkforceChange = viewModel::updateDecisionLabWorkforce,
                                    onDaysChange = viewModel::updateDecisionLabDays,
                                    onToggleIntervention = viewModel::toggleIntervention,
                                    onRunSimulation = { viewModel.runSimulation(save = false) },
                                    onSaveSimulation = { viewModel.runSimulation(save = true) }
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                uiState = uiState,
                                onOpenDecisionLab = {
                                    if (AccessPolicy.canAccessRoute(session, Routes.DECISIONLAB)) {
                                        navigateTopLevel(Routes.DECISIONLAB)
                                    }
                                }
                            )
                        }
                        composable(Routes.MORE) {
                            MoreHubScreen(
                                uiState = uiState,
                                onNavigate = ::navigateToAny
                            )
                        }
                        composable(Routes.GOV_WORKS) {
                            GovernmentWorksScreen(uiState = uiState)
                        }
                        composable(Routes.PREDICTIONS) {
                            if (AccessPolicy.canAccessRoute(session, Routes.PREDICTIONS)) {
                                PredictionsScreen(uiState = uiState)
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.RESOLVERS) {
                            if (AccessPolicy.canAccessRoute(session, Routes.RESOLVERS)) {
                                ResolversScreen(
                                    uiState = uiState,
                                    onApproveResolver = viewModel::approveResolver
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.EVIDENCE) {
                            if (AccessPolicy.canAccessRoute(session, Routes.EVIDENCE)) {
                                EvidenceScreen(
                                    uiState = uiState,
                                    onVerifyEvidence = viewModel::verifyEvidence
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.EMERGENCY) {
                            EmergencyContactsScreen(uiState = uiState)
                        }
                        composable(Routes.DATA_SOURCES) {
                            DataSourcesScreen(uiState = uiState)
                        }
                        composable(Routes.SERVER) {
                            if (AccessPolicy.canAccessRoute(session, Routes.SERVER)) {
                                ServerConfigScreen(
                                    uiState = uiState,
                                    onTestConnection = viewModel::testServerConnection
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onSelectLanguage = viewModel::switchLanguage
                            )
                        }
                        composable(Routes.ABOUT) {
                            AboutScreen()
                        }
                        composable(Routes.COMMUNITY_BOUNTY) {
                            CommunityBountyScreen(uiState = uiState)
                        }
                        composable(Routes.CITIZEN_REPORT) {
                            if (AccessPolicy.canAccessRoute(session, Routes.CITIZEN_REPORT)) {
                                CitizenReportFormScreen(
                                    uiState = uiState,
                                    onSubmitReport = viewModel::submitCitizenReport,
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.PANCHAYAT_PROFILE) {
                            PanchayatProfileScreen(
                                uiState = uiState,
                                onNavigate = ::navigateToAny
                            )
                        }
                        composable(Routes.AUDIT_LOGS) {
                            if (AccessPolicy.canAccessRoute(session, Routes.AUDIT_LOGS)) {
                                AuditLogsScreen(uiState = uiState)
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                uiState = uiState,
                                onMarkRead = viewModel::markNotificationRead
                            )
                        }
                        composable(Routes.USER_MANAGEMENT) {
                            if (AccessPolicy.canAccessRoute(session, Routes.USER_MANAGEMENT)) {
                                SuperAdminUsersAndPanchayatsScreen(
                                    uiState = uiState,
                                    onCreatePanchayat = viewModel::createPanchayat,
                                    onTogglePanchayatStatus = viewModel::togglePanchayatStatus,
                                    onVerifyUser = viewModel::verifyUserAccount
                                )
                            } else {
                                AccessDeniedScreen(onBack = { navigateTopLevel(Routes.HOME) })
                            }
                        }
                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                uiState = uiState,
                                onUpdateProfile = viewModel::updateUserProfile,
                                onChangePassword = viewModel::changePassword,
                                onDeactivateAccount = viewModel::deactivateAccount,
                                onSwitchLanguage = viewModel::switchLanguage,
                                onLogout = viewModel::logout
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessDeniedScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("access_denied_screen"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.access_denied_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.access_denied_body),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) {
            Text(stringResource(R.string.access_denied_back))
        }
    }
}

@Composable
private fun routeTitle(route: String): String = when (route) {
    Routes.GOV_WORKS -> stringResource(R.string.route_gov_works)
    Routes.PREDICTIONS -> stringResource(R.string.route_predictions)
    Routes.RESOLVERS -> stringResource(R.string.route_resolvers)
    Routes.EVIDENCE -> stringResource(R.string.route_evidence)
    Routes.EMERGENCY -> stringResource(R.string.route_emergency)
    Routes.DATA_SOURCES -> stringResource(R.string.route_data_sources)
    Routes.SERVER -> stringResource(R.string.route_server)
    Routes.SETTINGS -> stringResource(R.string.route_settings)
    Routes.ABOUT -> stringResource(R.string.route_about)
    Routes.COMMUNITY_BOUNTY -> stringResource(R.string.route_community_bounty)
    Routes.CITIZEN_REPORT -> stringResource(R.string.route_citizen_report)
    Routes.PANCHAYAT_PROFILE -> stringResource(R.string.route_panchayat_profile)
    Routes.AUDIT_LOGS -> stringResource(R.string.route_audit_logs)
    Routes.NOTIFICATIONS -> stringResource(R.string.route_notifications)
    Routes.USER_MANAGEMENT -> stringResource(R.string.route_user_management)
    Routes.PROFILE -> stringResource(R.string.route_profile)
    else -> stringResource(R.string.app_name)
}
