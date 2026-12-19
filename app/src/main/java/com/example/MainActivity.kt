package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import com.example.data.fcm.AppVisibilityTracker
import com.example.data.firebase.ensureFirebaseInitialized
import com.example.data.firebase.safeAuthStateFlow
import com.example.data.firebase.safeFirebaseAuth
import com.example.data.firebase.safeFirebaseUser
import com.example.data.firebase.signOutGoogleAndFirebase
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.ApiError
import com.example.domain.model.MarketDataSanitizer
import com.example.ui.components.GlacierAlertHost
import com.example.ui.components.WinCelebrationOverlay
import com.example.ui.components.MaintenanceScreen
import com.example.ui.components.OfflineErrorScreen
import com.example.ui.components.ProModalDialog
import com.example.ui.components.QuitConfirmDialog
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalAnimatedSnackbarHost
import com.example.ui.components.RoyalBottomNavBar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalNavigationRail
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalSystemPopupDialog
import com.example.ui.components.RoyalGlobalLoader
import com.example.ui.components.RoyalVipDrawerContent
import com.example.ui.components.SessionExpiredSheet
import com.example.data.update.AppUpdateInstaller
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.admin.AdminLoginScreen
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.screens.announcements.AnnouncementCenterScreen
import com.example.ui.screens.auth.BiometricScreen
import com.example.ui.screens.auth.FastSignupScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.auth.MpinScreen
import com.example.ui.screens.auth.ResetMpinScreen
import com.example.ui.screens.auth.SetPasswordScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.funds.AddBankDetailsScreen
import com.example.ui.screens.funds.AddFundsScreen
import com.example.ui.screens.funds.AddUpiDetailsScreen
import com.example.ui.screens.funds.BidHistoryScreen
import com.example.ui.screens.funds.FundDepositHistoryScreen
import com.example.ui.screens.funds.FundWithdrawHistoryScreen
import com.example.ui.screens.funds.FundsHubScreen
import com.example.ui.screens.funds.MyBidsScreen
import com.example.ui.screens.funds.PassbookScreen
import com.example.ui.screens.funds.WithdrawalScreen
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.SCREEN_MARKET_PLAY
import com.example.domain.model.SCREEN_MODE_DETAIL
import com.example.domain.model.clampModeIndex
import com.example.ui.screens.legal.PrivacyPolicyScreen
import com.example.ui.screens.legal.TermsScreen
import com.example.ui.screens.menu.ChangeMpinMenuScreen
import com.example.ui.screens.menu.GamesRatesMenuScreen
import com.example.ui.screens.menu.HowToPlayMenuScreen
import com.example.ui.screens.menu.MenuSettingScreen
import com.example.ui.screens.menu.MyProfileMenuScreen
import com.example.ui.screens.menu.NotificationsMenuScreen
import com.example.ui.screens.menu.PrivacyPolicyMenuScreen
import com.example.ui.screens.menu.TermsMenuScreen
import com.example.ui.screens.menu.UserIdeaMenuScreen
import com.example.ui.screens.notifications.NotificationCenterScreen
import com.example.ui.screens.play.ChartsSelectionModal
import com.example.ui.screens.play.GameRatesScreen
import com.example.ui.screens.play.GameTimingScreen
import com.example.ui.screens.play.MarketChartsScreen
import com.example.ui.screens.play.MarketResultsScreen
import com.example.ui.screens.play.buildDedicatedModeDetailScreen
import com.example.ui.screens.play.buildMarketPlayPage
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.support.CustomerSupportScreen
import com.example.ui.screens.ai.AiAssistantScreen
import com.example.data.ai.configureAppCheck
import com.example.ui.screens.support.FaqScreen
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.HomeNavyDeep
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.RoyalThemeMode
import com.example.ui.i18n.AppLocale
import com.example.ui.theme.HomePeachBottom
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalClubProTheme
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.TickerPeach
import com.example.ui.viewmodel.ConfirmActionKind
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import com.example.ui.i18n.tr

private const val MAIN_ACTIVITY_TAG = "RoyalClubMainActivity"

private fun findMainActivityWindow(context: Context): android.view.Window? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current.window
        current = current.baseContext
    }
    return (current as? Activity)?.window
}

private fun findFragmentActivity(context: Context): FragmentActivity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return current as? FragmentActivity
}

private sealed interface StartupBootState {
    data class Ready(val viewModel: MainViewModel) : StartupBootState
    data class Failed(val errorMessage: String) : StartupBootState
}

class MainActivity : FragmentActivity() {
    private var mainViewModelRef: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        runCatching { enableEdgeToEdge() }
            .onFailure { Log.w(MAIN_ACTIVITY_TAG, "enableEdgeToEdge warning: ${it.message}") }
        runCatching { configureCoilImageLoader(applicationContext) }
            .onFailure { Log.w(MAIN_ACTIVITY_TAG, "Coil image loader setup skipped: ${it.message}", it) }

        val startNotifications = runCatching {
            val openedFromAlert = intent?.action == "OPEN_ROYAL_ALERTS"
            val wantsNotifications = intent?.getStringExtra("navigate_to") == "notifications"
            val hasPushData = intent?.hasExtra("type") == true || intent?.hasExtra("click_action") == true
            openedFromAlert || wantsNotifications || hasPushData
        }.getOrDefault(false)
        // A support reply push opens the Support screen directly.
        val startAtSupport = runCatching {
            intent?.getStringExtra("navigate_to") == "support"
        }.getOrDefault(false)
        // When the push carries a thread id, open that exact chat thread.
        val startSupportThreadId = runCatching {
            if (intent?.getStringExtra("navigate_to") == "support") {
                intent?.getStringExtra("thread_id")?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        }.getOrNull()

        setContent {
            RoyalClubProTheme {
                val appContext = LocalContext.current.applicationContext
                var retryAttempt by remember { mutableIntStateOf(0) }
                var safeFallbackLoginMode by rememberSaveable { mutableStateOf(false) }

                val bootState = remember(retryAttempt) {
                    initializeStartupDependencies(appContext)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                when (bootState) {
                    is StartupBootState.Ready -> {
                        val firebaseUser by remember(appContext) {
                            safeAuthStateFlow(appContext)
                        }.collectAsStateWithLifecycle(initialValue = safeFirebaseUser(appContext))

                        RoyalClubProApp(
                            startAtNotifications = startNotifications,
                            startAtSupport = startAtSupport,
                            startSupportThreadId = startSupportThreadId,
                            firebaseUid = firebaseUser?.uid,
                            viewModel = bootState.viewModel
                        )
                    }
                    is StartupBootState.Failed -> {
                        if (safeFallbackLoginMode) {
                            LoginScreen(
                                isLoading = false,
                                activeError = ApiError.ValidationError(
                                    tr("Safe Mode: {0}. Tap Retry Startup or go back to retry.", bootState.errorMessage)
                                ),
                                onDismissError = { safeFallbackLoginMode = false },
                                onSignIn = { _, _ -> safeFallbackLoginMode = false },
                                onNavigateSignup = { safeFallbackLoginMode = false },
                                onNavigateSetPassword = { safeFallbackLoginMode = false },
                                onNavigateMpin = { safeFallbackLoginMode = false },
                                onNavigateBiometric = { safeFallbackLoginMode = false },
                                onNavigateAdminPanel = { safeFallbackLoginMode = false }
                            )
                        } else {
                            RoyalClubStartupFallbackScreen(
                                diagnosticReason = bootState.errorMessage,
                                onRetryStartup = {
                                    safeFallbackLoginMode = false
                                    retryAttempt += 1
                                },
                                onContinueToSafeLogin = {
                                    safeFallbackLoginMode = true
                                }
                            )
                        }
                    }
                }

                GlacierAlertHost(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibilityTracker.isVisible = true
    }

    /** A push alert was tapped while the app was already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openedFromAlert = intent.action == "OPEN_ROYAL_ALERTS" ||
            intent.getStringExtra("navigate_to") != null ||
            intent.hasExtra("type") || intent.hasExtra("click_action")
        if (openedFromAlert) {
            // Recreate so the new intent is read and navigation happens.
            runCatching { recreate() }
        }
    }

    override fun onStop() {
        AppVisibilityTracker.isVisible = false
        mainViewModelRef?.lockAdminSession()
        super.onStop()
    }

    private fun initializeStartupDependencies(appContext: android.content.Context): StartupBootState {
        return try {
            ensureFirebaseInitialized(appContext)
            val mainViewModel = ViewModelProvider(this)[MainViewModel::class.java]
            mainViewModelRef = mainViewModel
            StartupBootState.Ready(mainViewModel)
        } catch (t: Throwable) {
            Log.e(MAIN_ACTIVITY_TAG, "Startup initialization failed, rendering fallback UI", t)
            val detail = t.localizedMessage?.takeIf { it.isNotBlank() }
                ?: t::class.java.simpleName
            StartupBootState.Failed(detail)
        }
    }
}

private var coilConfigured = false

private fun configureCoilImageLoader(appContext: android.content.Context) {
    if (coilConfigured) return
    synchronized(MainActivity::class.java) {
        if (coilConfigured) return
        val loader = ImageLoader.Builder(appContext)
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(25L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .allowHardware(true)
            .build()
        Coil.setImageLoader(loader)
        coilConfigured = true
    }
}

@Composable
fun RoyalClubStartupFallbackScreen(
    diagnosticReason: String,
    onRetryStartup: () -> Unit,
    onContinueToSafeLogin: () -> Unit
) {
    Surface(
        color = MainBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("startup_fallback_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RcpLogoBadge(size = 76.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "ROYAL CLUB PRO",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = DarkPurple,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                RoyalCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = RoseContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = tr("Startup warning"),
                                    tint = RoseError
                                )
                            }
                        }
                        Text(
                            text = tr("Safe Startup Recovery"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MainText
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr("Some background services failed to initialize during launch. You can retry startup safely without losing your account."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    if (diagnosticReason.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = TickerPeach,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = diagnosticReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkPurple,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    RoyalPrimaryButton(
                        text = tr("Retry Startup"),
                        icon = Icons.Rounded.Refresh,
                        onClick = onRetryStartup,
                        modifier = Modifier.testTag("startup_retry_button")
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalOutlinedButton(
                        text = tr("Open Login Preview"),
                        onClick = onContinueToSafeLogin,
                        modifier = Modifier.testTag("startup_safe_login_button")
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun RoyalClubProApp(
    startAtNotifications: Boolean = false,
    startAtSupport: Boolean = false,
    startSupportThreadId: String? = null,
    firebaseUid: String? = safeFirebaseUser()?.uid,
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authSuccessEvent by viewModel.authActionSuccessEvent.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var showAppUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showInviteDrawerDialog by rememberSaveable { mutableStateOf(false) }
    var showExitConfirmDialog by rememberSaveable { mutableStateOf(false) }
    // A tap that lands right after back must not reopen the page we just left.
    var lastBackHandledAt by remember { mutableStateOf(0L) }
    // The page opened from the side menu. Back returns to the side menu, not home.
    var menuOpenedRoute by remember { mutableStateOf<AppRoute?>(null) }
    var chartModalMarketId by rememberSaveable { mutableStateOf<String?>(null) }
    val safeMarkets = remember(uiState.markets) {
        MarketDataSanitizer.sanitizeList(uiState.markets)
    }
    val chartModalMarket = remember(chartModalMarketId, safeMarkets) {
        chartModalMarketId?.let { id ->
            safeMarkets.firstOrNull { it.id == id } ?: safeMarkets.firstOrNull()
        }
    }

    // Ensure firebaseUid keeps active listeners healthy after unlock without bypassing MPIN lock
    LaunchedEffect(firebaseUid, uiState.isSessionChecking, uiState.isAuthenticated) {
        val currentUser = safeFirebaseUser(context.applicationContext)
        if (!uiState.isSessionChecking && uiState.isAuthenticated &&
            currentUser != null && currentUser.uid == firebaseUid
        ) {
            viewModel.onGoogleFirebaseAuthenticated(currentUser)
        }
    }

    // Request POST_NOTIFICATIONS permission on Android 13+ on first launch
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.markNotificationPermissionPrompted() }
    )

    LaunchedEffect(uiState.preferences.notificationPermissionPrompted) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !uiState.preferences.notificationPermissionPrompted
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.markNotificationPermissionPrompted()
            }
        }
    }

    // A 401 on a member screen (dead token) swaps the app to the session sheet.
    // Wrong OTP or MPIN on a login/signup screen is only an input error.
    LaunchedEffect(uiState.activeError, uiState.isAuthenticated) {
        val err = uiState.activeError
        if (err is ApiError.Unauthorized && uiState.isAuthenticated) {
            val dest = navController.currentBackStackEntry?.destination
            val onAuthScreen = dest == null ||
                dest.hasRoute<AppRoute.SplashRoute>() ||
                dest.hasRoute<AppRoute.LoginRoute>() ||
                dest.hasRoute<AppRoute.SignupRoute>() ||
                dest.hasRoute<AppRoute.SetPasswordRoute>() ||
                dest.hasRoute<AppRoute.ResetMpinRoute>() ||
                dest.hasRoute<AppRoute.MpinRoute>() ||
                dest.hasRoute<AppRoute.BiometricRoute>()
            if (!onAuthScreen) viewModel.markSessionExpired()
        }
    }

    LaunchedEffect(uiState.transientMessage) {
        val msg = uiState.transientMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(tr(msg))
            viewModel.clearTransientMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val backStackEntries by navController.currentBackStack.collectAsStateWithLifecycle()

    // The menu mark stays only while its page is still on the back stack.
    LaunchedEffect(backStackEntries, menuOpenedRoute) {
        val origin = menuOpenedRoute
        if (origin != null && backStackEntries.none { it.destination.hasRoute(origin::class) }) {
            menuOpenedRoute = null
        }
    }

    // Strict Route Auth Guard: block unauthenticated access to protected member or admin destinations
    LaunchedEffect(
        navBackStackEntry,
        uiState.isSessionChecking,
        uiState.isAuthenticated,
        uiState.isAdminAuthenticated,
        uiState.pendingQuickUnlock,
        uiState.pendingMpinVerify,
        uiState.mpinSetOnServer
    ) {
        val dest = navBackStackEntry?.destination ?: return@LaunchedEffect
        if (uiState.isSessionChecking) return@LaunchedEffect

        // MPIN verify/setup screen is the gate after password login.
        if (dest.hasRoute<AppRoute.MpinRoute>()) {
            if (!uiState.isAuthenticated && !uiState.pendingQuickUnlock) {
                navController.navigate(AppRoute.LoginRoute) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
            return@LaunchedEffect
        }

        val isMpinSetup = dest.hasRoute<AppRoute.MpinRoute>() &&
            runCatching { navBackStackEntry?.toRoute<AppRoute.MpinRoute>()?.isSetupMode == true }
                .getOrDefault(false)

        val isProtectedMemberRoute =
            dest.hasRoute<AppRoute.DashboardRoute>() ||
                dest.hasRoute<AppRoute.MyBidsRoute>() ||
                dest.hasRoute<AppRoute.BidHistoryRoute>() ||
                dest.hasRoute<AppRoute.PassbookRoute>() ||
                dest.hasRoute<AppRoute.AddFundsRoute>() ||
                dest.hasRoute<AppRoute.AddFundDetailRoute>() ||
                dest.hasRoute<AppRoute.WithdrawalRoute>() ||
                dest.hasRoute<AppRoute.BankDetailsRoute>() ||
                dest.hasRoute<AppRoute.UpiDetailsRoute>() ||
                dest.hasRoute<AppRoute.DepositHistoryRoute>() ||
                dest.hasRoute<AppRoute.WithdrawHistoryRoute>() ||
                dest.hasRoute<AppRoute.GameTimingRoute>() ||
                dest.hasRoute<AppRoute.GameRatesRoute>() ||
                dest.hasRoute<AppRoute.ProfileRoute>() ||
                dest.hasRoute<AppRoute.SettingsRoute>() ||
                dest.hasRoute<AppRoute.ChangeMpinRoute>() ||
                dest.hasRoute<AppRoute.HowToPlayRoute>() ||
                dest.hasRoute<AppRoute.UserIdeaRoute>() ||
                dest.hasRoute<AppRoute.GamesRatesRoute>() ||
                dest.hasRoute<AppRoute.NotificationsRoute>() ||
                dest.hasRoute<AppRoute.SupportRoute>() ||
                dest.hasRoute<AppRoute.FaqRoute>() ||
                dest.hasRoute<AppRoute.AnnouncementsRoute>() ||
                dest.hasRoute<AppRoute.MarketResultsRoute>() ||
                dest.hasRoute<AppRoute.MarketChartsRoute>() ||
                dest.hasRoute<AppRoute.MarketPlayRoute>() ||
                dest.hasRoute<AppRoute.ModeDetailRoute>() ||
                isMpinSetup

        if (isProtectedMemberRoute && (!uiState.isAuthenticated || uiState.pendingMpinVerify)) {
            val targetRoute = when {
                uiState.pendingMpinVerify -> AppRoute.LoginRoute
                uiState.pendingQuickUnlock -> {
                    if (uiState.preferences.biometricEnabled) AppRoute.BiometricRoute
                    else AppRoute.MpinRoute(isSetupMode = false)
                }
                else -> AppRoute.LoginRoute
            }
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else if (dest.hasRoute<AppRoute.AdminPanelRoute>() && !uiState.isAdminAuthenticated) {
            navController.navigate(AppRoute.AdminLoginRoute) {
                popUpTo<AppRoute.AdminPanelRoute> { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val activeMainTab: AppRoute? = when {
        currentDestination?.hasRoute<AppRoute.MyBidsRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.BidHistoryRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.MarketResultsRoute>() == true -> AppRoute.MyBidsRoute
        currentDestination?.hasRoute<AppRoute.PassbookRoute>() == true -> AppRoute.PassbookRoute
        currentDestination?.hasRoute<AppRoute.DashboardRoute>() == true -> AppRoute.DashboardRoute
        currentDestination?.hasRoute<AppRoute.AddFundsRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.AddFundDetailRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.WithdrawalRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.BankDetailsRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.UpiDetailsRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.DepositHistoryRoute>() == true ||
            currentDestination?.hasRoute<AppRoute.WithdrawHistoryRoute>() == true -> AppRoute.AddFundsRoute
        currentDestination?.hasRoute<AppRoute.SupportRoute>() == true -> AppRoute.SupportRoute
        else -> null
    }

    val supportChatOpen = currentDestination?.hasRoute<AppRoute.SupportRoute>() == true &&
        uiState.activeSupportChat != null
    // The bottom bar belongs to the Home screen only. Other pages hide it.
    val showNavigationChrome = uiState.isAuthenticated &&
        currentDestination?.hasRoute<AppRoute.DashboardRoute>() == true &&
        !supportChatOpen

    // A support reply push that arrived while MPIN lock was showing stays
    // pending here, so the unlock flow lands on that exact chat thread.
    var pendingSupportThreadId by rememberSaveable(startSupportThreadId) {
        mutableStateOf(startSupportThreadId)
    }

    fun clearPendingSupportThread() {
        pendingSupportThreadId = null
    }

    fun consumePendingSupportThread(): Boolean {
        val threadId = pendingSupportThreadId?.takeIf { it.isNotBlank() } ?: return false
        pendingSupportThreadId = null
        viewModel.openSupportChat(threadId)
        navController.navigate(AppRoute.SupportRoute) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
        return true
    }

    fun navigateToDashboardClearingAuth() {
        if (consumePendingSupportThread()) return
        navController.navigate(AppRoute.DashboardRoute) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    // Turning fingerprint login on from any switch asks the phone for
    // fingerprint confirmation first. Turning it off needs no prompt.
    fun changeFingerprintLogin(enabled: Boolean) {
        if (!enabled) {
            viewModel.setBiometricEnabled(false)
            return
        }
        val activity = findFragmentActivity(context)
        val biometricReady = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
        if (activity == null || !biometricReady) {
            viewModel.setBiometricEnabled(true)
            return
        }
        try {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        viewModel.setBiometricEnabled(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        // User cancelled or closed the prompt: keep fingerprint login off.
                    }
                }
            )
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(tr("Enable fingerprint login"))
                    .setSubtitle(tr("Scan your fingerprint to confirm"))
                    .setNegativeButtonText(tr("Not now"))
                    .build()
            )
        } catch (_: Throwable) {
            viewModel.setBiometricEnabled(true)
        }
    }

    // After MPIN unlock (or MPIN setup), ask for fingerprint once so the next
    // login can use fingerprint. Skip silently when the phone cannot support it.
    fun continueAfterMpinWithFingerprintPrompt() {
        val activity = findFragmentActivity(context)
        val biometricReady = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
        if (uiState.preferences.biometricEnabled || activity == null || !biometricReady) {
            navigateToDashboardClearingAuth()
            return
        }
        try {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        viewModel.setBiometricEnabled(true)
                        navigateToDashboardClearingAuth()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        navigateToDashboardClearingAuth()
                    }
                }
            )
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(tr("Enable fingerprint login"))
                    .setSubtitle(tr("Scan your fingerprint to log in quickly next time"))
                    .setNegativeButtonText(tr("Not now"))
                    .build()
            )
        } catch (_: Throwable) {
            navigateToDashboardClearingAuth()
        }
    }

    fun navigateMainTab(route: AppRoute) {
        if (currentDestination?.hasRoute(route::class) == true) return
        val isReturningToActiveParent = activeMainTab == route
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = !isReturningToActiveParent
            }
            launchSingleTop = true
            restoreState = !isReturningToActiveParent
        }
    }

    fun safeNavigateSingleTop(route: AppRoute) {
        if (System.currentTimeMillis() - lastBackHandledAt < 400L) return
        runCatching {
            navController.navigate(route) { launchSingleTop = true }
        }.onFailure { err ->
            Log.w(MAIN_ACTIVITY_TAG, "Navigation failed safely for $route: ${err.message}")
        }
    }

    fun safePopBackStack(): Boolean {
        return runCatching {
            val popped = navController.popBackStack()
            if (popped) lastBackHandledAt = System.currentTimeMillis()
            popped
        }.getOrElse { err ->
            Log.w(MAIN_ACTIVITY_TAG, "popBackStack failed safely: ${err.message}")
            false
        }
    }

    fun navigateFromDrawer(route: AppRoute) {
        menuOpenedRoute = route
        coroutineScope.launch { drawerState.close() }
        safeNavigateSingleTop(route)
    }

    fun isMenuOpenedDestination(): Boolean {
        val origin = menuOpenedRoute ?: return false
        return currentDestination?.hasRoute(origin::class) == true
    }

    // Back from a side-menu page opens the side menu again, not the home page.
    fun returnToMenuDrawer() {
        lastBackHandledAt = System.currentTimeMillis()
        if (!safePopBackStack()) navigateToDashboardClearingAuth()
        menuOpenedRoute = null
        coroutineScope.launch { drawerState.open() }
    }

    // Top bar back arrow: a side-menu page returns to the menu, other pages pop as before.
    fun leaveMenuPageOrPop() {
        if (isMenuOpenedDestination()) {
            returnToMenuDrawer()
        } else if (!safePopBackStack()) {
            navigateToDashboardClearingAuth()
        }
    }

    // A menu button tap opens the drawer at once, even if a close is still running.
    fun openMenuDrawer() {
        coroutineScope.launch { drawerState.open() }
    }

    // Phone back button: inner screens go back, root tabs go home, home asks to quit.
    val isRootBackDestination = currentDestination == null ||
        currentDestination.hasRoute<AppRoute.DashboardRoute>() ||
        currentDestination.hasRoute<AppRoute.MyBidsRoute>() ||
        currentDestination.hasRoute<AppRoute.PassbookRoute>() ||
        currentDestination.hasRoute<AppRoute.AddFundsRoute>() ||
        currentDestination.hasRoute<AppRoute.SupportRoute>() ||
        currentDestination.hasRoute<AppRoute.LoginRoute>() ||
        currentDestination.hasRoute<AppRoute.SplashRoute>()
    val isHomeDestination = currentDestination?.hasRoute<AppRoute.DashboardRoute>() == true

    BackHandler {
        if (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) {
            coroutineScope.launch { drawerState.close() }
        } else if (supportChatOpen) {
            viewModel.leaveSupportChat()
        } else if (currentDestination?.hasRoute<AppRoute.MpinRoute>() == true && uiState.pendingMpinVerify) {
            // Back from the MPIN verify screen goes to login, never to the dashboard.
            lastBackHandledAt = System.currentTimeMillis()
            clearPendingSupportThread()
            viewModel.cancelPendingMpinVerification()
            navController.navigate(AppRoute.LoginRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else if (currentDestination?.hasRoute<AppRoute.ResetMpinRoute>() == true) {
            lastBackHandledAt = System.currentTimeMillis()
            viewModel.clearMpinResetOtpState()
            if (!safePopBackStack()) {
                navController.navigate(AppRoute.MpinRoute(isSetupMode = false)) {
                    launchSingleTop = true
                }
            }
        } else if (currentDestination?.hasRoute<AppRoute.AdminPanelRoute>() == true) {
            viewModel.lockAdminSession()
            lastBackHandledAt = System.currentTimeMillis()
            if (!safePopBackStack()) navigateToDashboardClearingAuth()
        } else if (isHomeDestination || !uiState.isAuthenticated) {
            // Home screen (or login): the next back press asks to quit.
            showExitConfirmDialog = true
        } else if (isRootBackDestination) {
            // Other tabs (My Bids, Passbook, Funds, Support): back goes home first.
            navigateToDashboardClearingAuth()
        } else if (isMenuOpenedDestination()) {
            returnToMenuDrawer()
        } else {
            lastBackHandledAt = System.currentTimeMillis()
            if (!safePopBackStack()) navigateToDashboardClearingAuth()
        }
    }

    fun handleSignOut() {
        coroutineScope.launch { drawerState.close() }
        val cm = credentialManager
        if (cm == null) {
            viewModel.stopFirestoreListenersBeforeSignOut()
            runCatching { safeFirebaseAuth(context.applicationContext)?.signOut() }
            viewModel.signOut()
            navController.navigate(AppRoute.LoginRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            signOutGoogleAndFirebase(
                credentialManager = cm,
                scope = coroutineScope,
                onCleanupBeforeSignOut = { viewModel.stopFirestoreListenersBeforeSignOut() },
                onSignOutComplete = {
                    viewModel.signOut()
                    navController.navigate(AppRoute.LoginRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (uiState.simulatedOfflineMode ||
            (uiState.isAuthenticated && !uiState.isOnline && uiState.activeError is ApiError.NetworkOffline)
        ) {
            OfflineErrorScreen(
                isOffline = !uiState.isOnline,
                onRetry = {
                    if (uiState.simulatedOfflineMode) {
                        viewModel.toggleSimulatedOffline(false)
                    }
                    viewModel.refreshDashboardData()
                }
            )
            return@BoxWithConstraints
        }

        // Admin panel App Feature Controls: Maintenance Mode blocks the app for players.
        if (uiState.isAuthenticated && uiState.maintenanceMode) {
            MaintenanceScreen(
                message = uiState.maintenanceMessage,
                onRetry = { viewModel.refreshDashboardData() }
            )
            return@BoxWithConstraints
        }

        // The ring loader belongs to auto refresh only, after sign in:
        // first auto load and auto refresh when the server sends new data
        // (for example an admin change). Login, signup, manual refresh and
        // quiet 15 second polls with no change never show it.
        val globalLoaderVisible = uiState.isAuthenticated &&
            uiState.isRefreshing &&
            uiState.isAutoSyncing &&
            !uiState.sessionExpired

        // Keep the phone's status and navigation bars in step with dark mode on every screen.
        // The system navigation bar uses the same colour as the app bottom navigation bar,
        // so the strip below the icons matches it in light and dark mode.
        val rootView = LocalView.current
        val barsDark = uiState.preferences.darkModeEnabled
        val bottomNavVisible = showNavigationChrome && !useNavigationRail
        val systemNavBarColor = when {
            bottomNavVisible && barsDark -> Color(0xFF0D0A24)
            bottomNavVisible -> Color(0xFFFFF8F1)
            barsDark -> Color(0xFF0D1226)
            else -> Color.White
        }
        DisposableEffect(rootView, barsDark, systemNavBarColor, bottomNavVisible) {
            val window = findMainActivityWindow(rootView.context)
            if (window != null) {
                runCatching {
                    window.statusBarColor = if (barsDark) HomeNavyDeep.toArgb() else HomePeachTop.toArgb()
                    window.navigationBarColor = systemNavBarColor.toArgb()
                    val controller = WindowCompat.getInsetsController(window, rootView)
                    controller.isAppearanceLightStatusBars = !barsDark
                    controller.isAppearanceLightNavigationBars = !barsDark
                }
            }
            onDispose { }
        }

        androidx.compose.runtime.SideEffect {
            AppLocale.language = uiState.preferences.appLanguage
            RoyalThemeMode.dark = uiState.preferences.darkModeEnabled
        }
        CompositionLocalProvider(LocalDarkMode provides uiState.preferences.darkModeEnabled) {
        ModalNavigationDrawer(
            modifier = if (globalLoaderVisible) Modifier.blur(8.dp) else Modifier,
            drawerState = drawerState,
            // Swiping the page must never open the menu. When the menu is open, swipe left to close it.
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                RoyalVipDrawerContent(
                    walletDisplay = uiState.walletDisplay,
                    unreadCount = uiState.unreadNotificationCount,
                    activeRoute = activeMainTab,
                    isAdminAuthenticated = uiState.isAdminAuthenticated,
                    memberName = uiState.memberProfile?.fullName.orEmpty(),
                    memberPhone = uiState.memberProfile?.phone.orEmpty(),
                    darkModeEnabled = uiState.preferences.darkModeEnabled,
                    versionName = BuildConfig.VERSION_NAME,
                    isOpen = drawerState.targetValue == DrawerValue.Open,
                    onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                    onNavigate = ::navigateFromDrawer,
                    onOpenCharts = { navigateFromDrawer(AppRoute.MarketResultsRoute) },
                    onShareApp = {
                        coroutineScope.launch { drawerState.close() }
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "ROYAL CLUB PRO")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    tr("Play on ROYAL CLUB PRO. Get the app here: {0}", "https://royalclubpro.com")
                                )
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "Share ROYAL CLUB PRO")
                            )
                        }
                    },
                    onToggleDarkMode = viewModel::setDarkMode,
                    onSignOut = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.requestLogoutConfirmation()
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = if (uiState.preferences.darkModeEnabled) HomeNavyDeep else HomePeachTop,
                snackbarHost = { RoyalAnimatedSnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showNavigationChrome && !useNavigationRail) {
                        RoyalBottomNavBar(
                            currentRoute = activeMainTab ?: AppRoute.DashboardRoute,
                            unreadCount = uiState.unreadSupportCount,
                            dark = uiState.preferences.darkModeEnabled,
                            onNavigate = ::navigateMainTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (showNavigationChrome && !useNavigationRail) innerPadding.calculateBottomPadding() else 0.dp)
                ) {
                    if (showNavigationChrome && useNavigationRail) {
                        RoyalNavigationRail(
                            currentRoute = activeMainTab ?: AppRoute.DashboardRoute,
                            unreadCount = uiState.unreadSupportCount,
                            dark = uiState.preferences.darkModeEnabled,
                            onNavigate = ::navigateMainTab
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.SplashRoute,
                            // Plain, fast screen change: no slide or scale that makes pages feel shaky.
                            enterTransition = { fadeIn(tween(120, easing = LinearEasing)) },
                            exitTransition = { fadeOut(tween(120, easing = LinearEasing)) },
                            popEnterTransition = { fadeIn(tween(120, easing = LinearEasing)) },
                            popExitTransition = { fadeOut(tween(120, easing = LinearEasing)) }
                        ) {
                            composable<AppRoute.SplashRoute> {
                                SplashScreen(
                                    isSessionChecking = uiState.isSessionChecking,
                                    isAuthenticated = uiState.isAuthenticated,
                                    pendingQuickUnlock = uiState.pendingQuickUnlock,
                                    preferBiometricUnlock = uiState.preferences.biometricEnabled,
                                    onNavigateDashboard = {
                                        if (uiState.pendingMpinVerify) {
                                            navController.navigate(AppRoute.LoginRoute) {
                                                popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        } else if (consumePendingSupportThread()) {
                                            // Support reply notification opened this app; chat is opening.
                                        } else if (startAtSupport) {
                                            navController.navigate(AppRoute.SupportRoute) {
                                                popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        } else if (startAtNotifications) {
                                            navController.navigate(AppRoute.NotificationsRoute) {
                                                popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        } else {
                                            navigateToDashboardClearingAuth()
                                        }
                                    },
                                    onNavigateMpinUnlock = {
                                        navController.navigate(AppRoute.MpinRoute(isSetupMode = false)) {
                                            popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateBiometricUnlock = {
                                        navController.navigate(AppRoute.BiometricRoute) {
                                            popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateLogin = {
                                        navController.navigate(AppRoute.LoginRoute) {
                                            popUpTo<AppRoute.SplashRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.LoginRoute> {
                                LoginScreen(
                                    isLoading = uiState.isLoading,
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onSignIn = { identifier, password ->
                                        viewModel.signInWithEmail(identifier, password) {
                                            // Pending MPIN verify stays on this same Login page.
                                            // All other logins open the dashboard directly.
                                            val state = viewModel.uiState.value
                                            if (!state.pendingMpinVerify) {
                                                navigateToDashboardClearingAuth()
                                            }
                                        }
                                    },
                                    onNavigateSignup = {
                                        viewModel.clearError()
                                        navController.navigate(AppRoute.SignupRoute)
                                    },
                                    onNavigateSetPassword = {
                                        viewModel.clearError()
                                        navController.navigate(AppRoute.SetPasswordRoute)
                                    },
                                    onNavigateMpin = {
                                        viewModel.clearError()
                                        navController.navigate(AppRoute.MpinRoute(isSetupMode = false))
                                    },
                                    onNavigateBiometric = {
                                        viewModel.clearError()
                                        navController.navigate(AppRoute.BiometricRoute)
                                    },
                                    onNavigateAdminPanel = {
                                        viewModel.clearError()
                                        if (uiState.isAdminAuthenticated) {
                                            navController.navigate(AppRoute.AdminPanelRoute)
                                        } else {
                                            navController.navigate(AppRoute.AdminLoginRoute)
                                        }
                                    },
                                    pendingMpinVerify = uiState.pendingMpinVerify,
                                    linkedAccountLabel = uiState.memberProfile?.let { member ->
                                        member.email.ifBlank { member.phone.ifBlank { member.fullName } }
                                    },
                                    mpinFailedAttempts = uiState.mpinFailedAttempts,
                                    mpinMaxAttempts = uiState.mpinMaxAttempts,
                                    mpinLockedOut = uiState.mpinLockedOut,
                                    onSubmitMpin = { mpin ->
                                        viewModel.submitMpin(mpin, isSetupMode = false) {
                                            continueAfterMpinWithFingerprintPrompt()
                                        }
                                    },
                                    onNavigateForgotMpin = {
                                        viewModel.clearError()
                                        viewModel.clearMpinResetOtpState()
                                        navController.navigate(AppRoute.ResetMpinRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onCancelPendingMpin = {
                                        viewModel.clearError()
                                        clearPendingSupportThread()
                                        viewModel.cancelPendingMpinVerification()
                                    }
                                )
                            }

                            composable<AppRoute.SignupRoute> {
                                FastSignupScreen(
                                    isLoading = uiState.isLoading,
                                    otpCooldownSeconds = uiState.otpCooldownSeconds,
                                    biometricEnabled = uiState.preferences.biometricEnabled,
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onBack = {
                                        viewModel.clearError()
                                        navController.popBackStack()
                                    },
                                    onRequestOtp = { phone, onSent ->
                                        viewModel.requestSignupOtp(phone) { onSent() }
                                    },
                                    onVerifyOtp = { contact, otp, onVerified ->
                                        viewModel.verifyOtp(contact, otp, "SIGNUP") { onVerified() }
                                    },
                                    onSendEmailOtp = { email, onSent ->
                                        viewModel.sendSignupEmailOtp(email) { onSent() }
                                    },
                                    onVerifyEmailOtp = { email, otp, onVerified ->
                                        viewModel.verifySignupEmailOtp(email, otp) { onVerified() }
                                    },
                                    onLookupPincode = { pincode, onFound ->
                                        viewModel.lookupPincode(pincode, onFound)
                                    },
                                    onSaveProfile = { fullName, email, phone, address, pincode, city, state, inviteCode, password, onSaved ->
                                        viewModel.saveSignupProfile(
                                            fullName = fullName,
                                            email = email,
                                            phone = phone,
                                            address = address,
                                            pincode = pincode,
                                            city = city,
                                            state = state,
                                            inviteCode = inviteCode,
                                            password = password,
                                            onSaved = onSaved
                                        )
                                    },
                                    onSubmitMpin = { mpin, onSuccess ->
                                        viewModel.submitMpin(mpin, isSetupMode = true) {
                                            viewModel.dismissSystemPopup()
                                            onSuccess()
                                        }
                                    },
                                    onBiometricChange = { enabled -> changeFingerprintLogin(enabled) },
                                    onFinish = { navigateToDashboardClearingAuth() },
                                    onOpenTerms = { navController.navigate(AppRoute.TermsRoute) },
                                    onOpenPrivacy = { navController.navigate(AppRoute.PrivacyPolicyRoute) },
                                    appLanguage = uiState.preferences.appLanguage,
                                    onSelectLanguage = viewModel::setAppLanguage
                                )
                            }

                            composable<AppRoute.SetPasswordRoute> {
                                SetPasswordScreen(
                                    isLoading = uiState.isLoading,
                                    resetOtpCooldownSeconds = uiState.resetOtpCooldownSeconds,
                                    resetOtpSentContact = uiState.resetOtpSentContact,
                                    activeError = uiState.activeError,
                                    successMessage = authSuccessEvent,
                                    onDismissError = viewModel::clearError,
                                    onBack = {
                                        viewModel.clearError()
                                        viewModel.consumeAuthActionSuccess()
                                        navController.popBackStack()
                                    },
                                    onSendResetCode = { contact ->
                                        viewModel.requestPasswordResetOtp(contact)
                                    },
                                    onResetPassword = { phoneOrEmail, otp, newPwd, confirmPwd ->
                                        viewModel.resetPasswordWithOtp(
                                            phoneOrEmail = phoneOrEmail,
                                            otp = otp,
                                            newPassword = newPwd,
                                            confirmPassword = confirmPwd
                                        ) {
                                            navController.navigate(AppRoute.LoginRoute) {
                                                popUpTo<AppRoute.LoginRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.ResetMpinRoute> {
                                ResetMpinScreen(
                                    isLoading = uiState.isLoading,
                                    otpCooldownSeconds = uiState.mpinResetOtpCooldownSeconds,
                                    otpSentContact = uiState.mpinResetOtpSentContact,
                                    initialPhone = uiState.memberProfile?.phone.orEmpty(),
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onBack = {
                                        viewModel.clearError()
                                        viewModel.clearMpinResetOtpState()
                                        if (!navController.popBackStack()) {
                                            navController.navigate(AppRoute.MpinRoute(isSetupMode = false)) {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onSendResetCode = { phone ->
                                        viewModel.requestMpinResetOtp(phone)
                                    },
                                    onResetMpin = { phone, otp, newMpin, confirmMpin ->
                                        viewModel.resetMpinWithOtp(phone, otp, newMpin, confirmMpin) {
                                            viewModel.clearMpinResetOtpState()
                                            val state = viewModel.uiState.value
                                            val hasSession = state.hasPersistedUnlockSession || state.isAuthenticated
                                            navController.navigate(
                                                if (state.pendingMpinVerify || !hasSession) AppRoute.LoginRoute
                                                else AppRoute.MpinRoute(isSetupMode = false)
                                            ) {
                                                popUpTo(navController.graph.id) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.MpinRoute> { entry ->
                                val args = remember(entry) {
                                    runCatching { entry.toRoute<AppRoute.MpinRoute>() }
                                        .getOrElse { AppRoute.MpinRoute(isSetupMode = false) }
                                }
                                val linkedLabel = uiState.memberProfile?.let { member ->
                                    member.email.ifBlank { member.phone.ifBlank { member.fullName } }
                                }
                                var mpinSetupSaved by rememberSaveable { mutableStateOf(false) }
                                MpinScreen(
                                    isSetupMode = args.isSetupMode,
                                    isLoading = uiState.isLoading,
                                    hasPersistedUnlockSession = uiState.hasPersistedUnlockSession,
                                    linkedAccountLabel = linkedLabel,
                                    failedAttempts = uiState.mpinFailedAttempts,
                                    maxAttempts = uiState.mpinMaxAttempts,
                                    isLockedOut = uiState.mpinLockedOut,
                                    isPendingVerify = uiState.pendingMpinVerify,
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onBack = {
                                        viewModel.clearError()
                                        if (uiState.pendingMpinVerify) {
                                            clearPendingSupportThread()
                                            viewModel.cancelPendingMpinVerification()
                                            navController.navigate(AppRoute.LoginRoute) {
                                                popUpTo(navController.graph.id) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        } else if (!navController.popBackStack()) {
                                            navController.navigate(AppRoute.LoginRoute) {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onSubmitMpin = { mpin ->
                                        viewModel.submitMpin(mpin, args.isSetupMode) {
                                            if (args.isSetupMode) {
                                                viewModel.dismissSystemPopup()
                                                mpinSetupSaved = true
                                            } else {
                                                continueAfterMpinWithFingerprintPrompt()
                                            }
                                        }
                                    },
                                    isSetupSaved = mpinSetupSaved,
                                    onGoToLogin = {
                                        mpinSetupSaved = false
                                        viewModel.clearError()
                                        continueAfterMpinWithFingerprintPrompt()
                                    },
                                    onNavigateBiometric = {
                                        navController.navigate(AppRoute.BiometricRoute)
                                    },
                                    onNavigateForgotMpin = {
                                        viewModel.clearError()
                                        viewModel.clearMpinResetOtpState()
                                        navController.navigate(AppRoute.ResetMpinRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onSignOutSession = viewModel::requestLogoutConfirmation
                                )
                            }

                            composable<AppRoute.BiometricRoute> {
                                BiometricScreen(
                                    isLoading = uiState.isLoading,
                                    hasPersistedUnlockSession = uiState.hasPersistedUnlockSession,
                                    isLockedOut = uiState.mpinLockedOut,
                                    failedAttempts = uiState.mpinFailedAttempts,
                                    maxAttempts = uiState.mpinMaxAttempts,
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onVerifyMpin = { mpin ->
                                        viewModel.submitMpin(mpin, isSetupMode = false) {
                                            continueAfterMpinWithFingerprintPrompt()
                                        }
                                    },
                                    onAuthenticated = {
                                        viewModel.onBiometricHardwareSuccess {
                                            navigateToDashboardClearingAuth()
                                        }
                                    },
                                    onNavigateForgotMpin = {
                                        viewModel.clearError()
                                        viewModel.clearMpinResetOtpState()
                                        navController.navigate(AppRoute.ResetMpinRoute) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.DashboardRoute> {
                                DashboardScreen(
                                    uiState = uiState,
                                    onOpenDrawer = { openMenuDrawer() },
                                    onRefresh = viewModel::refreshDashboardData,
                                    onDismissError = viewModel::clearError,
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenWithdrawal = {
                                        navController.navigate(AppRoute.WithdrawalRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onOpenAnnouncements = { navController.navigate(AppRoute.AnnouncementsRoute) },
                                    onOpenGameTiming = { navController.navigate(AppRoute.GameTimingRoute) },
                                    onOpenGameRates = { navController.navigate(AppRoute.GameRatesRoute) },
                                    onOpenMarketResults = { navController.navigate(AppRoute.MarketResultsRoute) },
                                    onOpenMarketCharts = { market ->
                                        chartModalMarketId = market.id.ifBlank { safeMarkets.firstOrNull()?.id }
                                    },
                                    onOpenMarketPlay = { market ->
                                        if (market.isOpen && viewModel.isMarketLiveNow(market)) {
                                            val targetId = market.id.ifBlank { safeMarkets.firstOrNull()?.id.orEmpty() }
                                            if (targetId.isNotBlank()) {
                                                viewModel.openMarketPlayPage(targetId)
                                                safeNavigateSingleTop(
                                                    AppRoute.MarketPlayRoute(
                                                        marketId = targetId,
                                                        screenId = SCREEN_MARKET_PLAY
                                                    )
                                                )
                                            }
                                        } else {
                                            viewModel.showMarketClosedPopup(market)
                                        }
                                    },
                                    onExternalLaunchFallback = { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(tr(msg)) }
                                    }
                                )
                            }

                            composable<AppRoute.AnnouncementsRoute> {
                                AnnouncementCenterScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = viewModel::refreshDashboardData,
                                    onDismissError = viewModel::clearError,
                                    onOpenMarketResults = { navController.navigate(AppRoute.MarketResultsRoute) }
                                )
                            }

                            composable<AppRoute.MarketResultsRoute> {
                                MarketResultsScreen(
                                    uiState = uiState,
                                    onRefresh = viewModel::refreshDashboardData,
                                    onDismissError = viewModel::clearError,
                                    onOpenMarketCharts = { market ->
                                        chartModalMarketId = market.id.ifBlank { safeMarkets.firstOrNull()?.id }
                                    },
                                    onOpenMarketPlay = { market ->
                                        if (market.isOpen && viewModel.isMarketLiveNow(market)) {
                                            val targetId = market.id.ifBlank { safeMarkets.firstOrNull()?.id.orEmpty() }
                                            if (targetId.isNotBlank()) {
                                                viewModel.openMarketPlayPage(targetId)
                                                safeNavigateSingleTop(
                                                    AppRoute.MarketPlayRoute(
                                                        marketId = targetId,
                                                        screenId = SCREEN_MARKET_PLAY
                                                    )
                                                )
                                            }
                                        } else {
                                            viewModel.showMarketClosedPopup(market)
                                        }
                                    },
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { safeNavigateSingleTop(AppRoute.NotificationsRoute) },
                                    onBack = { leaveMenuPageOrPop() }
                                )
                            }

                            composable<AppRoute.GameTimingRoute> {
                                GameTimingScreen(
                                    uiState = uiState,
                                    onOpenMarketPlay = { market ->
                                        if (market.isOpen && viewModel.isMarketLiveNow(market)) {
                                            val targetId = market.id.ifBlank { safeMarkets.firstOrNull()?.id.orEmpty() }
                                            if (targetId.isNotBlank()) {
                                                viewModel.openMarketPlayPage(targetId)
                                                safeNavigateSingleTop(
                                                    AppRoute.MarketPlayRoute(
                                                        marketId = targetId,
                                                        screenId = SCREEN_MARKET_PLAY
                                                    )
                                                )
                                            }
                                        } else {
                                            viewModel.showMarketClosedPopup(market)
                                        }
                                    },
                                    onOpenMarketCharts = { market ->
                                        chartModalMarketId = market.id.ifBlank { safeMarkets.firstOrNull()?.id }
                                    },
                                    onOpenMarketResults = { safeNavigateSingleTop(AppRoute.MarketResultsRoute) },
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { safeNavigateSingleTop(AppRoute.NotificationsRoute) },
                                    onBack = { if (!safePopBackStack()) navigateToDashboardClearingAuth() }
                                )
                            }

                            composable<AppRoute.GameRatesRoute> {
                                GameRatesScreen(
                                    uiState = uiState,
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.MarketChartsRoute> { entry ->
                                val args = remember(entry) {
                                    runCatching { entry.toRoute<AppRoute.MarketChartsRoute>() }
                                        .getOrElse {
                                            AppRoute.MarketChartsRoute(
                                                marketId = uiState.selectedPlayMarketId.ifBlank {
                                                    safeMarkets.firstOrNull()?.id.orEmpty()
                                                },
                                                initialTab = 0
                                            )
                                        }
                                }
                                MarketChartsScreen(
                                    uiState = uiState,
                                    initialMarketId = args.marketId,
                                    initialTab = args.initialTab,
                                    onBack = { if (!safePopBackStack()) navigateToDashboardClearingAuth() }
                                )
                            }

                            composable<AppRoute.MarketPlayRoute> { entry ->
                                val args = remember(entry) {
                                    runCatching { entry.toRoute<AppRoute.MarketPlayRoute>() }
                                        .getOrElse {
                                            AppRoute.MarketPlayRoute(
                                                marketId = uiState.selectedPlayMarketId.ifBlank {
                                                    safeMarkets.firstOrNull()?.id.orEmpty()
                                                },
                                                screenId = SCREEN_MARKET_PLAY
                                            )
                                        }
                                }
                                buildMarketPlayPage(
                                    uiState = uiState,
                                    initialMarketId = args.marketId,
                                    onOpenModeDetail = { marketId, modeIndex ->
                                        val safeIdx = clampModeIndex(modeIndex)
                                        val safeId = marketId.ifBlank { safeMarkets.firstOrNull()?.id.orEmpty() }
                                        viewModel.openModeDetailScreen(safeId, safeIdx)
                                        safeNavigateSingleTop(
                                            AppRoute.ModeDetailRoute(
                                                marketId = safeId,
                                                modeIndex = safeIdx,
                                                screenId = SCREEN_MODE_DETAIL
                                            )
                                        )
                                    },
                                    onMarketClosed = viewModel::showMarketClosedPopup,
                                    onModeBlocked = { msg ->
                                        viewModel.showValidationPopup("Not Available Now", msg)
                                    },
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { safeNavigateSingleTop(AppRoute.NotificationsRoute) },
                                    onBack = { if (!safePopBackStack()) navigateToDashboardClearingAuth() }
                                )
                            }

                            composable<AppRoute.ModeDetailRoute> { entry ->
                                val args = remember(entry) {
                                    runCatching { entry.toRoute<AppRoute.ModeDetailRoute>() }
                                        .getOrElse {
                                            AppRoute.ModeDetailRoute(
                                                marketId = uiState.selectedPlayMarketId.ifBlank {
                                                    safeMarkets.firstOrNull()?.id.orEmpty()
                                                },
                                                modeIndex = clampModeIndex(uiState.selectedModeIndex),
                                                screenId = SCREEN_MODE_DETAIL
                                            )
                                        }
                                }
                                buildDedicatedModeDetailScreen(
                                    uiState = uiState,
                                    marketId = args.marketId,
                                    initialModeIndex = args.modeIndex,
                                    onModeChanged = { newIndex ->
                                        viewModel.openModeDetailScreen(args.marketId, newIndex)
                                    },
                                    onPlaceBids = viewModel::placeBids,
                                    onMarketClosed = viewModel::showMarketClosedPopup,
                                    onShowMessage = { msg ->
                                        viewModel.showValidationPopup("Check Bid Input", msg)
                                    },
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { safeNavigateSingleTop(AppRoute.NotificationsRoute) },
                                    onBack = { if (!safePopBackStack()) navigateToDashboardClearingAuth() }
                                )
                            }

                            composable<AppRoute.MyBidsRoute> {
                                MyBidsScreen(
                                    uiState = uiState,
                                    onBack = { navigateToDashboardClearingAuth() },
                                    onOpenDrawer = { openMenuDrawer() },
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onOpenBidHistory = {
                                        navController.navigate(AppRoute.BidHistoryRoute) { launchSingleTop = true }
                                    },
                                    onOpenGameResults = {
                                        navController.navigate(AppRoute.MarketResultsRoute) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable<AppRoute.BidHistoryRoute> {
                                BidHistoryScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onDismissError = viewModel::clearError,
                                    onLoadDate = viewModel::loadBidHistoryForDate,
                                    onFetchForPdf = viewModel::fetchBidsForHistoryPdf
                                )
                            }

                            composable<AppRoute.PassbookRoute> {
                                PassbookScreen(
                                    uiState = uiState,
                                    onBack = { navigateToDashboardClearingAuth() },
                                    onOpenDrawer = { openMenuDrawer() },
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onRefresh = viewModel::refreshPassbook,
                                    onLoadDate = viewModel::loadPassbookHistoryForDate,
                                    onFetchForPdf = viewModel::fetchPassbookForHistoryPdf
                                )
                            }

                            composable<AppRoute.AddFundsRoute> {
                                FundsHubScreen(
                                    uiState = uiState,
                                    onBack = { navigateToDashboardClearingAuth() },
                                    onOpenDrawer = { openMenuDrawer() },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onOpenAddFund = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenWithdrawFund = {
                                        navController.navigate(AppRoute.WithdrawalRoute) { launchSingleTop = true }
                                    },
                                    onOpenAddBankDetails = {
                                        navController.navigate(AppRoute.BankDetailsRoute) { launchSingleTop = true }
                                    },
                                    onOpenAddUpiDetails = {
                                        navController.navigate(AppRoute.UpiDetailsRoute) { launchSingleTop = true }
                                    },
                                    onOpenDepositHistory = {
                                        navController.navigate(AppRoute.DepositHistoryRoute) { launchSingleTop = true }
                                    },
                                    onOpenWithdrawHistory = {
                                        navController.navigate(AppRoute.WithdrawHistoryRoute) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable<AppRoute.AddFundDetailRoute> {
                                AddFundsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenDrawer = { openMenuDrawer() },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onDismissError = viewModel::clearError,
                                    onLoadPaymentGateways = viewModel::loadPaymentGateways,
                                    onStartUpiPayment = { amount, gatewayId ->
                                        viewModel.startUpiPayment(amount, gatewayId)
                                    },
                                    onCancelUpiPayment = viewModel::cancelUpiPayment,
                                    onAutoCheckUpiPayment = viewModel::autoCheckUpiPaymentStatus
                                )
                            }

                            composable<AppRoute.WithdrawalRoute> {
                                WithdrawalScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onRequestWithdrawal = viewModel::submitWithdrawal,
                                    onSendWithdrawOtp = viewModel::sendWithdrawOtp,
                                    onSendEmailOtp = { email, onSent ->
                                        viewModel.sendSignupEmailOtp(email) { onSent() }
                                    },
                                    onVerifyEmailOtp = { email, otp, onVerified ->
                                        viewModel.verifySignupEmailOtp(email, otp) { onVerified() }
                                    },
                                    onDismissError = viewModel::clearError
                                )
                            }

                            composable<AppRoute.BankDetailsRoute> {
                                AddBankDetailsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onSaveBankDetails = { accountNo, holderName, bankName, ifscCode ->
                                        viewModel.saveBankDetails(
                                            accountNumber = accountNo,
                                            holderName = holderName,
                                            bankName = bankName,
                                            ifscCode = ifscCode
                                        )
                                    },
                                    onLookupIfsc = { ifscCode, onResult ->
                                        viewModel.lookupIfsc(ifscCode, onResult)
                                    },
                                    onDismissError = viewModel::clearError
                                )
                            }

                            composable<AppRoute.UpiDetailsRoute> {
                                AddUpiDetailsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onSaveUpiDetails = { holderName, upiId ->
                                        viewModel.saveUpiDetails(
                                            holderName = holderName,
                                            upiId = upiId
                                        )
                                    },
                                    onDismissError = viewModel::clearError
                                )
                            }

                            composable<AppRoute.DepositHistoryRoute> {
                                FundDepositHistoryScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) }
                                )
                            }

                            composable<AppRoute.WithdrawHistoryRoute> {
                                FundWithdrawHistoryScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenAddFunds = {
                                        navController.navigate(AppRoute.AddFundDetailRoute) { launchSingleTop = true }
                                    },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) }
                                )
                            }

                            composable<AppRoute.ProfileRoute> {
                                MyProfileMenuScreen(
                                    member = uiState.memberProfile,
                                    language = uiState.preferences.appLanguage,
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() }
                                )
                            }

                            composable<AppRoute.ChangeMpinRoute> {
                                ChangeMpinMenuScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = {
                                        viewModel.clearError()
                                        viewModel.clearMpinResetOtpState()
                                        leaveMenuPageOrPop()
                                    },
                                    onSave = { oldMpin, newMpin ->
                                        viewModel.changeMpin(oldMpin, newMpin) {
                                            leaveMenuPageOrPop()
                                        }
                                    },
                                    phone = uiState.memberProfile?.phone.orEmpty(),
                                    isLoading = uiState.isLoading,
                                    otpSentContact = uiState.mpinResetOtpSentContact,
                                    otpCooldownSeconds = uiState.mpinResetOtpCooldownSeconds,
                                    activeError = uiState.activeError,
                                    onDismissError = viewModel::clearError,
                                    onSendResetCode = { phone -> viewModel.requestMpinResetOtp(phone) },
                                    onResetMpin = { phone, otp, newMpin, confirmMpin ->
                                        viewModel.resetMpinWithOtp(phone, otp, newMpin, confirmMpin) {
                                            viewModel.clearMpinResetOtpState()
                                            leaveMenuPageOrPop()
                                        }
                                    },
                                    onClearResetState = {
                                        viewModel.clearMpinResetOtpState()
                                        viewModel.clearError()
                                    }
                                )
                            }

                            composable<AppRoute.SettingsRoute> {
                                MenuSettingScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() },
                                    mainNotification = uiState.preferences.announcementsPushEnabled,
                                    marketNotification = uiState.preferences.marketPushEnabled,
                                    biometricEnabled = uiState.preferences.biometricEnabled,
                                    language = uiState.preferences.appLanguage,
                                    onToggleMainNotification = viewModel::setAnnouncementsPush,
                                    onToggleMarketNotification = viewModel::setMarketPush,
                                    onToggleBiometric = { enabled -> changeFingerprintLogin(enabled) },
                                    onSelectLanguage = viewModel::setAppLanguage
                                )
                            }

                            composable<AppRoute.NotificationsRoute> {
                                LaunchedEffect(Unit) { viewModel.openNotifications() }
                                NotificationsMenuScreen(
                                    notifications = uiState.notifications,
                                    isLoading = uiState.isLoading || uiState.isRefreshing,
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() },
                                    onOpenSupportChat = { threadId ->
                                        viewModel.openSupportChat(threadId)
                                        navController.navigate(AppRoute.SupportRoute) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.HowToPlayRoute> {
                                HowToPlayMenuScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() },
                                    initialLanguage = uiState.preferences.appLanguage,
                                    onSelectLanguage = viewModel::setAppLanguage
                                )
                            }

                            composable<AppRoute.UserIdeaRoute> {
                                UserIdeaMenuScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = {
                                        viewModel.clearUserIdeaState()
                                        leaveMenuPageOrPop()
                                    },
                                    isSubmitting = uiState.ideaSubmitting,
                                    submitSuccess = uiState.ideaSubmitted,
                                    submitError = uiState.ideaSubmitError,
                                    onSubmitIdea = { topic, message ->
                                        viewModel.submitUserIdea(topic, message)
                                    },
                                    onEditIdea = viewModel::clearUserIdeaState
                                )
                            }

                            composable<AppRoute.GamesRatesRoute> {
                                GamesRatesMenuScreen(
                                    markets = safeMarkets,
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() }
                                )
                            }

                            composable<AppRoute.SupportRoute> {
                                CustomerSupportScreen(
                                    uiState = uiState,
                                    onBack = { navigateToDashboardClearingAuth() },
                                    onOpenDrawer = { openMenuDrawer() },
                                    onOpenAddFunds = { navigateMainTab(AppRoute.AddFundsRoute) },
                                    onOpenNotifications = { navController.navigate(AppRoute.NotificationsRoute) },
                                    onDismissError = viewModel::clearError,
                                    onLoadChats = viewModel::loadSupportChats,
                                    onOpenChat = viewModel::openSupportChat,
                                    onStartChat = viewModel::startSupportChat,
                                    onSendChatMessage = viewModel::sendSupportChatMessage,
                                    onRefreshChat = viewModel::refreshActiveSupportChat,
                                    onLeaveChat = viewModel::leaveSupportChat,
                                    onCloseChat = viewModel::closeSupportChat,
                                    onRateChat = viewModel::rateSupportChat,
                                    onOpenFaq = { navController.navigate(AppRoute.FaqRoute) },
                                    onExternalLaunchFallback = { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(tr(msg)) }
                                    }
                                )
                            }

                            composable<AppRoute.AiAssistantRoute> {
                                AiAssistantScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.FaqRoute> {
                                FaqScreen(
                                    faqs = uiState.faqs,
                                    onBack = { navController.popBackStack() },
                                    onContactSupport = {
                                        navController.navigate(AppRoute.SupportRoute) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.PrivacyPolicyRoute> {
                                PrivacyPolicyMenuScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() }
                                )
                            }

                            composable<AppRoute.TermsRoute> {
                                TermsMenuScreen(
                                    dark = uiState.preferences.darkModeEnabled,
                                    onBack = { leaveMenuPageOrPop() }
                                )
                            }

                            composable<AppRoute.AdminLoginRoute> {
                                AdminLoginScreen(
                                    isLoading = uiState.isLoading,
                                    backendConfigured = uiState.backendConfigured,
                                    activeError = uiState.activeError,
                                    biometricAvailable = uiState.isAdminBiometricAvailable,
                                    onDismissError = viewModel::clearError,
                                    onBack = {
                                        viewModel.clearError()
                                        navController.popBackStack()
                                    },
                                    onSignInAdmin = { email, password ->
                                        viewModel.signInAsAdmin(email, password) {
                                            navController.navigate(AppRoute.AdminPanelRoute) {
                                                popUpTo<AppRoute.AdminLoginRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onBiometricUnlock = {
                                        viewModel.unlockAdminWithBiometric {
                                            navController.navigate(AppRoute.AdminPanelRoute) {
                                                popUpTo<AppRoute.AdminLoginRoute> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.AdminPanelRoute> {
                                AdminPanelScreen(
                                    uiState = uiState,
                                    onBack = {
                                        viewModel.lockAdminSession()
                                        navController.popBackStack()
                                    },
                                    onRequireAdminLogin = {
                                        viewModel.clearError()
                                        navController.navigate(AppRoute.AdminLoginRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onDismissError = viewModel::clearError,
                                    onUpdateMarketSchedule = viewModel::adminUpdateMarketSchedule,
                                    onToggleUserStatus = viewModel::adminToggleUserStatus,
                                    onAddAnnouncement = viewModel::adminAddAnnouncement,
                                    onBroadcastNotification = viewModel::adminBroadcastNotification,
                                    onAdvanceTicketStatus = viewModel::adminAdvanceTicketStatus,
                                    onReplyToTicket = viewModel::adminReplyToTicket,
                                    onLoadPaymentGateways = viewModel::adminLoadPaymentGateways,
                                    onConnectPaymentGateway = viewModel::adminCreatePaymentGateway,
                                    onTogglePaymentGateway = { gateway, active ->
                                        viewModel.adminSetPaymentGatewayActive(gateway.id, active)
                                    },
                                    onDeletePaymentGateway = viewModel::adminDeletePaymentGateway,
                                    onToggleSimulatedOffline = viewModel::toggleSimulatedOffline,
                                    onAdminSignOut = {
                                        viewModel.adminSignOut()
                                        navController.navigate(AppRoute.AdminLoginRoute) {
                                            popUpTo<AppRoute.AdminPanelRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        if (showExitConfirmDialog) {
            QuitConfirmDialog(
                onDismiss = {
                    // NO: stay inside the app, on the home page.
                    showExitConfirmDialog = false
                    if (uiState.isAuthenticated &&
                        currentDestination?.hasRoute<AppRoute.DashboardRoute>() != true
                    ) {
                        navigateToDashboardClearingAuth()
                    }
                },
                onConfirm = {
                    // YES: leave the app.
                    showExitConfirmDialog = false
                    (context as? Activity)?.finish()
                }
            )
        }

        if (showAppUpdateDialog) {
            ProModalDialog(
                badge = tr("APP UPDATE"),
                title = "ROYAL CLUB PRO",
                description = tr("Installed build version: v{0}. You are running the latest VIP release.", BuildConfig.VERSION_NAME),
                confirmText = tr("OK"),
                showCancel = false,
                onDismiss = { showAppUpdateDialog = false },
                onConfirm = { showAppUpdateDialog = false }
            )
        }

        if (showInviteDrawerDialog) {
            ProModalDialog(
                badge = tr("INVITE FRIENDS"),
                title = tr("Share ROYAL CLUB PRO"),
                description = tr("Share your member referral code with friends to join ROYAL CLUB PRO."),
                confirmText = tr("Share Link"),
                cancelText = tr("Close"),
                onDismiss = { showInviteDrawerDialog = false },
                onConfirm = {
                    showInviteDrawerDialog = false
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            tr("Join ROYAL CLUB PRO with my referral code {0}!", uiState.memberProfile?.memberId?.ifBlank { "ROYALCLUBPRO" } ?: "ROYALCLUBPRO")
                        )
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(Intent.createChooser(shareIntent, tr("Invite via")))
                    } catch (_: Exception) {
                        viewModel.showTransientMessage(tr("No share app available on this device."))
                    }
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TickerPeach,
                    border = BorderStroke(1.dp, RoyalGold)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Referral Code"), style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text(
                            text = uiState.memberProfile?.memberId?.ifBlank { "Unassigned" } ?: "Unassigned",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = DarkPurple
                        )
                    }
                }
            }
        }
        chartModalMarket?.let { selectedMarket ->
            val safeMarketId = selectedMarket.id.ifBlank { safeMarkets.firstOrNull()?.id.orEmpty() }
            ChartsSelectionModal(
                marketName = selectedMarket.marketName,
                onDismiss = { chartModalMarketId = null },
                onSelectJodi = {
                    chartModalMarketId = null
                    if (safeMarketId.isNotBlank()) {
                        safeNavigateSingleTop(
                            AppRoute.MarketChartsRoute(marketId = safeMarketId, initialTab = 0)
                        )
                    }
                },
                onSelectPanna = {
                    chartModalMarketId = null
                    if (safeMarketId.isNotBlank()) {
                        safeNavigateSingleTop(
                            AppRoute.MarketChartsRoute(marketId = safeMarketId, initialTab = 1)
                        )
                    }
                }
            )
        }
        val popupContext = LocalContext.current
        uiState.systemPopup?.let { popup ->
            RoyalSystemPopupDialog(
                popup = popup,
                onDismiss = viewModel::dismissSystemPopup,
                onConfirmAction = { kind ->
                    when (kind) {
                        ConfirmActionKind.LOGOUT -> {
                            viewModel.dismissSystemPopup()
                            handleSignOut()
                        }
                        ConfirmActionKind.OPEN_APP_UPDATE -> {
                            val url = uiState.updateDownloadUrl
                            val sha256 = uiState.updateSha256
                            viewModel.dismissSystemPopup()
                            if (url.isNotBlank()) {
                                // Download inside the app, verify its checksum, then hand the APK to the phone installer.
                                viewModel.showTransientMessage(tr("Downloading update..."))
                                coroutineScope.launch {
                                    AppUpdateInstaller
                                        .downloadAndInstall(popupContext.applicationContext, url, sha256)
                                        .onSuccess {
                                            viewModel.showTransientMessage(tr("Opening installer..."))
                                        }
                                        .onFailure {
                                            viewModel.showTransientMessage(
                                                tr("Update download failed. Check your internet and try again.")
                                            )
                                        }
                                }
                            }
                        }
                    }
                },
                onAddFunds = {
                    viewModel.dismissSystemPopup()
                    navController.navigate(AppRoute.AddFundDetailRoute) {
                        launchSingleTop = true
                    }
                },
                onRetry = viewModel::retryFailedSystemPopup
            )
        }

        // A winning result shows this full-screen congratulation popup.
        uiState.winCelebration?.let { celebration ->
            WinCelebrationOverlay(
                celebration = celebration,
                onDismiss = viewModel::dismissWinCelebration
            )
        }

        // One loader for every page and every API call.
        RoyalGlobalLoader(visible = globalLoaderVisible)

        if (uiState.sessionExpired) {
            SessionExpiredSheet(
                visible = true,
                onLogin = {
                    // Drop the dead token, then open the login page.
                    viewModel.confirmSessionExpiredLogin()
                    navController.navigate(AppRoute.LoginRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

    }
}
