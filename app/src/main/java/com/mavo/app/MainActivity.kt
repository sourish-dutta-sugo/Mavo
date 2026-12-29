package com.mavo.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mavo.app.data.AppPreferences
import com.mavo.app.data.ChangelogData
import com.mavo.app.data.ChangelogLoader
import com.mavo.app.ui.AdaptiveNavigationBar
import com.mavo.app.ui.AdaptiveNavigationRail
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppNavigationDestination
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.BrandColors
import com.mavo.app.ui.DashboardViewModel
import com.mavo.app.ui.DimensionTokens
import com.mavo.app.ui.FloatingSearchButton
import com.mavo.app.ui.LayoutTokens
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalTabActive
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MavoTheme
import com.mavo.app.ui.MorphOrigins
import com.mavo.app.ui.NavTransitionKind
import com.mavo.app.ui.SearchContext
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.ThemeRuntime
import com.mavo.app.ui.ThemeViewModel
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UniversalSearchOverlay
import com.mavo.app.ui.UniversalSearchResultsContent
import com.mavo.app.ui.captureMorphOrigin
import com.mavo.app.ui.dialogEnter
import com.mavo.app.ui.dialogExit
import com.mavo.app.ui.enterTransition
import com.mavo.app.ui.exitTransition
import com.mavo.app.ui.morphEnterTransition
import com.mavo.app.ui.morphExitTransition
import com.mavo.app.ui.navigationTransitionKind
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.screens.BankCashScreen
import com.mavo.app.ui.screens.BillingScreen
import com.mavo.app.ui.screens.DashboardScreen
import com.mavo.app.ui.screens.ExpensesScreen
import com.mavo.app.ui.screens.FirstRunFlow
import com.mavo.app.ui.screens.IncomesScreen
import com.mavo.app.ui.screens.InvoiceScreen
import com.mavo.app.ui.screens.LedgerListScreen
import com.mavo.app.ui.screens.LowStockScreen
import com.mavo.app.ui.screens.NewVoucherScreen
import com.mavo.app.ui.screens.PartiesScreen
import com.mavo.app.ui.screens.PartyDetailScreen
import com.mavo.app.ui.screens.ProductsScreen
import com.mavo.app.ui.screens.ReportsScreen
import com.mavo.app.ui.screens.SettingsScreen
import com.mavo.app.ui.screens.SplashScreen
import com.mavo.app.ui.screens.VoucherDetailScreen
import com.mavo.app.ui.screens.VouchersScreen
import com.mavo.app.ui.tabEnterTransition
import com.mavo.app.ui.tabExitTransition
import com.mavo.app.ui.usesTwoPaneLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object Routes {
    const val Dashboard = "dashboard"
    const val Vouchers = "vouchers"
    const val Parties = "parties"
    const val Settings = "settings"
    const val Reports = "reports"
    const val LedgerBooks = "ledger_books"
    const val Expenses = "expenses"
    const val Incomes = "incomes"
    const val CounterSale = "counter_sale"
    const val Products = "products"
    const val LowStock = "lowstock"
    const val BankCash = "bank_cash"
    const val NewVoucher = "new_voucher?voucherId={voucherId}&type={type}&fromPicker={fromPicker}"
    const val NewVoucherBase = "new_voucher"
    const val Invoice = "invoice/{voucherId}"
    const val VoucherDetail = "voucher_detail/{voucherId}"
    const val PartyDetail = "party_detail/{partyId}"
}

private val topLevelDestinations = listOf(
    AppNavigationDestination(Routes.Dashboard, "Home", AppIcons.Home),
    AppNavigationDestination(Routes.Vouchers, "Vouchers", AppIcons.Vouchers),
    AppNavigationDestination(Routes.Parties, "Parties", AppIcons.Parties),
    AppNavigationDestination(Routes.Settings, "More", AppIcons.Settings)
)

private fun newVoucherRoute(
    voucherId: String? = null,
    type: String? = null,
    fromPicker: Boolean = false
): String {
    val params = listOfNotNull(
        voucherId?.let { "voucherId=$it" },
        type?.let { "type=$it" },
        if (fromPicker) "fromPicker=true" else null
    )
    return if (params.isEmpty()) Routes.NewVoucherBase
    else "${Routes.NewVoucherBase}?${params.joinToString("&")}"
}

    private fun invoiceRoute(voucherId: String): String = "invoice/$voucherId"

    private fun voucherDetailRoute(voucherId: String): String = "voucher_detail/$voucherId"

private fun partyDetailRoute(partyId: String): String = "party_detail/$partyId"

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()
    private val themeViewModel: ThemeViewModel by viewModels()
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        com.mavo.app.ui.MotionSettings.refreshAnimationScale(this)
        // Battery saver ON: drop any high-refresh preference so the panel falls
        // back to the system saver rate instead of a forced 120/144Hz.
        val powerSave = (getSystemService(POWER_SERVICE)
                as? android.os.PowerManager)?.isPowerSaveMode == true
        if (powerSave && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            runCatching {
                val params = window.attributes
                if (params.preferredDisplayModeId != 0) {
                    params.preferredDisplayModeId = 0
                    window.attributes = params
                }
            }
        }
    }

    override fun onStop() {
        // Leaving the foreground: fold the WAL into the main DB file (passive,
        // off-thread) so the process can be killed without leaving a large
        // un-checkpointed -wal behind. Committed data is safe either way;
        // this only bounds file growth.
        com.mavo.app.data.AppDatabase.checkpointWalIfOpen()
        super.onStop()
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        com.mavo.app.services.CrashLogger.install(this)
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Start DB unlock immediately on IO in parallel with Compose inflation.
        val appVm = viewModel
        val splashStartMs = android.os.SystemClock.elapsedRealtime()
        // Keep the native splash up until DB unlock (or error / 1.5s fallback) so we
        // skip rendering a duplicate Compose splash frame before Home.
        splashScreen.setKeepOnScreenCondition {
            val state = appVm.dbInitState.value
            val ready = state is AppViewModel.DbInitState.Success && appVm.setupStatusResolved.value
            val failed = state is AppViewModel.DbInitState.Error
            return@setKeepOnScreenCondition !ready && !failed &&
                    (android.os.SystemClock.elapsedRealtime() - splashStartMs) < 1_500L
        }
        com.mavo.app.ui.MotionSettings.immersive =
            getSharedPreferences("motion_prefs", MODE_PRIVATE).getBoolean("immersive_animations", true)
        com.mavo.app.ui.MotionSettings.refreshAnimationScale(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
        // Prefer the panel's highest refresh rate at the current resolution
        // (up to 144Hz): Compose animations are vsync-driven, so this lets
        // the Layer 1–3 motion run at full panel rate instead of a capped
        // 60Hz. No-op below API 30 or when no higher mode exists.
        val batterySaverOn = (getSystemService(POWER_SERVICE)
                as? android.os.PowerManager)?.isPowerSaveMode == true
        if (!batterySaverOn && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            try {
                val currentMode = display?.mode
                val bestMode = display?.supportedModes
                    ?.filter {
                        it.physicalWidth == currentMode?.physicalWidth &&
                                it.physicalHeight == currentMode.physicalHeight
                    }
                    ?.maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate > (currentMode?.refreshRate ?: 0f)) {
                    val params = window.attributes
                    params.preferredDisplayModeId = bestMode.modeId
                    window.attributes = params
                }
            } catch (_: Exception) {
                // Display mode hints are best-effort; never block startup.
            }
        }
        setContent {
            val currentTheme by themeViewModel.currentTheme.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this@MainActivity)

            // Dark-mode toggle reveal: theme flips instantly; a disc of the
            // incoming background spreads from (ON) or contracts to (OFF)
            // the switch UNDER the content (see LaunchedEffect below).
            var appliedTheme by remember { mutableStateOf(currentTheme) }
            val revealRadius = remember { Animatable(0f) }
            var revealActive by remember { mutableStateOf(false) }
            var pendingRevealBg by remember { mutableStateOf<Color?>(null) }
            // Outgoing canvas colour held behind the scaffold during the
            // reveal, so the ON disc expansion stays visible behind cards
            // (the scaffold canvas goes transparent while revealing).
            var revealOutgoingBg by remember { mutableStateOf<Color?>(null) }
            val revealConfiguration = LocalConfiguration.current
            val revealDensity = LocalDensity.current
            // First run only primes the applied theme (cold-start flow
            // emission) — never play the reveal on launch.
            var revealPrimed by remember { mutableStateOf(false) }
            LaunchedEffect(currentTheme) {
                if (!revealPrimed) {
                    revealPrimed = true
                    appliedTheme = currentTheme
                    ThemeRuntime.currentTheme.value = currentTheme
                    return@LaunchedEffect
                }
                if (currentTheme != appliedTheme) {
                    // Animations toggle OFF: no reveal animation — snap
                    // straight to the new theme (icons/text/colours change
                    // instantly, exactly like every other motion setting).
                    if (!com.mavo.app.ui.MotionSettings.immersive) {
                        ThemeRuntime.currentTheme.value = currentTheme
                        appliedTheme = currentTheme
                        revealActive = false
                        pendingRevealBg = null
                        revealOutgoingBg = null
                        return@LaunchedEffect
                    }
                    val maxRadius = with(revealDensity) {
                        kotlin.math.hypot(
                            revealConfiguration.screenWidthDp.dp.toPx(),
                            revealConfiguration.screenHeightDp.dp.toPx()
                        )
                    }
                    // Circular reveal from the switch, UNDER the content
                    // (behind cards/text, above the scaffold canvas): the
                    // theme flips instantly and the incoming background
                    // disc spreads from (ON) or contracts to (OFF) the
                    // toggle behind the UI — nothing covers the content.
                    val turningDark = currentTheme.isDark
                    pendingRevealBg =
                        if (turningDark) currentTheme.backgroundPrimary else appliedTheme.backgroundPrimary
                    // Held canvas behind the (transparent) scaffold: outgoing
                    // colour when turning ON (disc spreads over light), incoming
                    // colour when turning OFF (dark disc contracts over light).
                    revealOutgoingBg =
                        if (turningDark) appliedTheme.backgroundPrimary else currentTheme.backgroundPrimary
                    revealActive = true
                    try {
                        if (turningDark) {
                            // ON: disc spreads behind the still-light cards first
                            // (prominent in the canvas gaps, mirroring OFF), theme
                            // flips at ~55% coverage onto the already-dark canvas.
                            var flipped = false
                            val steps = 34
                            for (i in 1..steps) {
                                val eased = FastOutSlowInEasing.transform(i.toFloat() / steps)
                                revealRadius.snapTo(maxRadius * eased)
                                if (!flipped && eased >= 0.55f) {
                                    flipped = true
                                    ThemeRuntime.currentTheme.value = currentTheme
                                    appliedTheme = currentTheme
                                }
                                delay(16)
                            }
                            if (!flipped) {
                                ThemeRuntime.currentTheme.value = currentTheme
                                appliedTheme = currentTheme
                            }
                        } else {
                            ThemeRuntime.currentTheme.value = currentTheme
                            appliedTheme = currentTheme
                            revealRadius.snapTo(maxRadius)
                            revealRadius.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
                        }
                    } finally {
                        ThemeRuntime.currentTheme.value = currentTheme
                        appliedTheme = currentTheme
                        revealActive = false
                        pendingRevealBg = null
                        revealOutgoingBg = null
                    }
                }
            }
            val windowInsetsController = remember(window) {
                WindowInsetsControllerCompat(window, window.decorView)
            }

            val barTheme = if (revealActive) currentTheme else appliedTheme
            @Suppress("DEPRECATION")
            LaunchedEffect(barTheme) {
                // Bars follow the TARGET theme while a reveal runs, so the
                // status/navigation area flips with the animation start
                // instead of lagging behind it (visible "stuck" delay).
                val barBg = barTheme.statusBarColor
                window.statusBarColor = barBg.toArgb()
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(barBg.toArgb()))
                windowInsetsController.isAppearanceLightStatusBars = barTheme.statusBarDarkIcons
                window.navigationBarColor = Color.Transparent.toArgb()
                windowInsetsController.isAppearanceLightNavigationBars = barTheme.statusBarDarkIcons
            }

            // Real window size class, in every orientation: layout follows the
            // *window* width (Android adaptive guidance), so a tablet in portrait
            // gets the tablet panes and Samsung split-screen follows the divider.
            // Never force Compact on a tablet - that was the pinched 640dp phone.
            // Screen *implementation* (phone vs tablet files) follows the device
            // class instead: smallest width >= 600dp. A phone in landscape is
            // Expanded-width, but its smallest width is ~411dp - phone screens,
            // phone spacing, in both orientations.
            val useTabletScreens =
                revealConfiguration.smallestScreenWidthDp >= 600 &&
                    windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            CompositionLocalProvider(
                LocalAppTheme provides appliedTheme,
                LocalAppWindowSizeClass provides windowSizeClass.widthSizeClass,
                LocalUseTabletScreens provides useTabletScreens
            ) {
                MavoTheme(appTheme = appliedTheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (revealActive && revealOutgoingBg != null) {
                                    Modifier.background(revealOutgoingBg!!)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        MainAppEntry(
                            viewModel, themeViewModel, dashboardViewModel,
                            revealActive = revealActive,
                            revealBg = pendingRevealBg,
                            revealRadius = revealRadius
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainAppEntry(
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    revealActive: Boolean = false,
    revealBg: Color? = null,
    revealRadius: Animatable<Float, *> = remember { Animatable(0f) }
) {
    val context = LocalContext.current
    val dbState by viewModel.dbInitState.collectAsStateWithLifecycle()
    val setupStatusResolved by viewModel.setupStatusResolved.collectAsStateWithLifecycle()
    // Open the app as soon as the DB is unlocked and the one-row profile
    // resolves (first-run vs Home). Dashboard aggregates warm in the
    // background and fill Home in; gating on them held the splash until
    // every warm query - incl. full party/ledger lists - had finished.
    val startupReady = dbState is AppViewModel.DbInitState.Success && setupStatusResolved
    var showLoadingMessage by remember { mutableStateOf(false) }
    LaunchedEffect(dbState, startupReady) {
        showLoadingMessage = false
        if (dbState !is AppViewModel.DbInitState.Error && !startupReady) {
            delay(1_000)
            showLoadingMessage = true
        }
    }

    if (dbState !is AppViewModel.DbInitState.Error && !startupReady) {
        if (showLoadingMessage) {
            SplashScreen(
                onTimeout = {},
                loadingMessage = "Loading your data..."
            )
        } else {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(AppColors.screenBg)
            )
        }
    } else when (val state = dbState) {
        is AppViewModel.DbInitState.Loading -> Unit

        is AppViewModel.DbInitState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(AppColors.screenBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    shape = ShapeTokens.card
                ) {
                    Column(
                        modifier = Modifier.padding(LayoutTokens.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.db_connection_failed),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = AppColors.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.message,
                            fontSize = 13.sp,
                            color = AppColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        val retryInteractionSource =
                            remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Button(
                            modifier = Modifier
                                .height(DimensionTokens.buttonHeightMedium)
                                .pressScale(interactionSource = retryInteractionSource),
                            interactionSource = retryInteractionSource,
                            onClick = { viewModel.retryDbInit() },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                            shape = ShapeTokens.button
                        ) {
                            Text(
                                stringResource(R.string.action_retry_connection),
                                color = AppColors.textOnPrimary
                            )
                        }
                    }
                }
            }
        }

        is AppViewModel.DbInitState.Success -> {
            AppContent(
                viewModel = viewModel,
                themeViewModel = themeViewModel,
                dashboardViewModel = dashboardViewModel,
                modifier = modifier,
                revealActive = revealActive,
                revealBg = revealBg,
                revealRadius = revealRadius
            )
        }
    }
}

@Composable
private fun AppContent(
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    revealActive: Boolean = false,
    revealBg: Color? = null,
    revealRadius: Animatable<Float, *> = remember { Animatable(0f) }
) {
    val context = LocalContext.current
    // Navigation follows the device class, not the window width: phones
    // (smallest width < 600dp) keep the phone pill bar in both
    // orientations - portrait at the bottom, landscape as a compact pill
    // rail on the right (Home at top, search at the bottom, no bottom
    // bar). Tablets: portrait windows keep the bottom bar, landscape
    // windows get the floating vertical pill rail on the left
    // (+ separate search circle below it).
    val appConfig = LocalConfiguration.current
    val isTabletWindow = appConfig.smallestScreenWidthDp >= 600
    val isPortraitTabletWindow = isTabletWindow &&
        appConfig.screenWidthDp <= appConfig.screenHeightDp
    val isPhoneLandscape = !isTabletWindow &&
        appConfig.screenWidthDp > appConfig.screenHeightDp
    val showBottomBar = (!isTabletWindow || isPortraitTabletWindow) && !isPhoneLandscape
    val isSetupCompleted by viewModel.isSetupCompleted.collectAsStateWithLifecycle()
    val setupStatusResolved by viewModel.setupStatusResolved.collectAsStateWithLifecycle()
    val pendingFinancialYear by viewModel.pendingFinancialYearAdvance.collectAsStateWithLifecycle()
    val activeProfileForFy by viewModel.profile.collectAsStateWithLifecycle()
    val currentFinancialYear by viewModel.financialYear.collectAsStateWithLifecycle()
    // MainAppEntry already showed the branded splash while the DB opened.
    // Keep no extra root Crossfade container in front of the app tree.
    Box(modifier = modifier) {
            var changelogData by remember { mutableStateOf<ChangelogData?>(null) }
            var showChangelog by remember { mutableStateOf(false) }
            var appLockPinHash by remember { mutableStateOf<String?>(null) }
            var appLockUnlocked by remember { mutableStateOf(false) }
            val uiScope = rememberCoroutineScope()
            // Re-lock whenever the app leaves the foreground.
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                        appLockUnlocked = false
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(isSetupCompleted) {
                if (isSetupCompleted) {
                    delay(500)
                    viewModel.autoAdvanceFinancialYearIfNeeded(context)
                    val loadedChangelog =
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            ChangelogLoader.load(context)
                        }
                    val lastSeenVersion = AppPreferences.getLastSeenChangelogVersion(context)
                    if (loadedChangelog != null && (lastSeenVersion == null || lastSeenVersion != loadedChangelog.version)) {
                        changelogData = loadedChangelog
                        showChangelog = true
                    }
                }
            }

            when {
                !setupStatusResolved -> {
                    // Silent wait: books load in the background (DB init above),
                    // no loading text/progress flash on phone or tablet.
                    // Re-enable AppPreferences.getAppLockPinHash + !appLockChecked gate with App Lock.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppColors.screenBg)
                    )
                }

                !isSetupCompleted -> {
                    FirstRunFlow(viewModel = viewModel)
                }

                // App Lock disabled for now (Settings row also hidden);
                // remove the `false &&` guard to re-enable the gate.
                false && appLockPinHash != null && !appLockUnlocked -> {
                    AppLockGateScreen(
                        onUnlocked = { appLockUnlocked = true }
                    )
                }

                else -> {
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    var activeTabRoute by rememberSaveable { mutableStateOf(Routes.Dashboard) }
                    var mountedTabs by remember { mutableStateOf(setOf(Routes.Dashboard)) }
                    val isTopLevel = currentDestination?.route == Routes.Dashboard
                    val selectTab: (String) -> Unit = { route ->
                        if (route !in mountedTabs) mountedTabs = mountedTabs + route
                        activeTabRoute = route
                        if (currentDestination?.route != Routes.Dashboard) {
                            navController.popBackStack(Routes.Dashboard, inclusive = false)
                        }
                    }
                    LaunchedEffect(activeTabRoute) {
                        viewModel.shellSelectionActive.value = false
                    }
                    // Tabs mount on first visit (selectTab adds them) and stay
                    // mounted after that. Pre-mounting all four hidden tabs at
                    // launch composed every screen + its full-list subscriptions
                    // in RAM before the user opened any of them.

                    val isSearchActive by dashboardViewModel.isSearchActive.collectAsStateWithLifecycle()
                    val searchQuery by dashboardViewModel.searchQuery.collectAsStateWithLifecycle()
                    val searchContext by dashboardViewModel.searchContext.collectAsStateWithLifecycle()

                    BackHandler(
                        enabled = !isSearchActive && isTopLevel && activeTabRoute != Routes.Dashboard
                    ) {
                        activeTabRoute = Routes.Dashboard
                    }

                    val getSearchContext: (String?) -> SearchContext = { route ->
                        when (route) {
                            Routes.Vouchers -> SearchContext.VOUCHERS
                            Routes.Parties -> SearchContext.PARTIES
                            Routes.Settings -> SearchContext.SETTINGS
                            else -> SearchContext.DASHBOARD
                        }
                    }

                    val shellSelectionActive by viewModel.shellSelectionActive.collectAsStateWithLifecycle()

                    // Phone landscape: keep every screen clear of the camera
                    // cutout (punch-hole/notch) on the side edge - the inset
                    // flips sides with the rotation direction, so content
                    // never slides under the camera either way round.
                    val density = LocalDensity.current
                    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    val cutoutInsets = WindowInsets.displayCutout
                    val phoneLandscapeSidePadding =
                        if (isPhoneLandscape) {
                            Modifier.padding(
                                start = with(density) { cutoutInsets.getLeft(density, layoutDirection).toDp() },
                                end = with(density) { cutoutInsets.getRight(density, layoutDirection).toDp() }
                            )
                        } else {
                            Modifier
                        }

                    Box(modifier = Modifier
                        .fillMaxSize()
                        .then(phoneLandscapeSidePadding)) {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                            // Transparent while the reveal disc runs: the
                            // outgoing canvas (outer Box) + disc show through.
                            containerColor = if (revealActive) Color.Transparent else AppColors.screenBg
                        ) { innerPadding ->
                            val tabBottomBar: @Composable () -> Unit = {
                                if (!shellSelectionActive && showBottomBar) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (revealActive) Color.Transparent else AppColors.screenBg)
                                    ) {
                                        val currentRoute = activeTabRoute
                                        if (currentRoute in listOf(
                                                Routes.Dashboard,
                                                Routes.Vouchers,
                                                Routes.Parties,
                                                Routes.Settings
                                            )
                                        ) {
                                            // Dedicated slots, never overlapping: the nav
                                            // pill owns the left side up to
                                            // (width - search - 8dp gap), the search
                                            // circle is pinned in its own spot at the end.
                                            val searchSize = if (isTabletWindow) 72.dp else 60.dp
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp)
                                                    .padding(bottom = 8.dp)
                                                    .navigationBarsPadding()
                                            ) {
                                                val navSlotWidth =
                                                    (maxWidth - searchSize - 8.dp).coerceAtLeast(64.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(navSlotWidth)
                                                ) {
                                                    AdaptiveNavigationBar(
                                                        destinations = topLevelDestinations,
                                                        currentRoute = currentRoute,
                                                        onNavigate = selectTab,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        usePadding = false,
                                                        large = isTabletWindow
                                                    )
                                                }
                                                FloatingSearchButton(
                                                    onClick = {
                                                        dashboardViewModel.setSearchContext(
                                                            getSearchContext(currentRoute)
                                                        )
                                                        dashboardViewModel.setSearchActive(true)
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .size(searchSize),
                                                    iconSize = if (isTabletWindow) 28.dp else 24.dp
                                                )
                                            }
                                        } else {
                                            AdaptiveNavigationBar(
                                                destinations = topLevelDestinations,
                                                currentRoute = currentRoute,
                                                onNavigate = selectTab,
                                                modifier = Modifier.navigationBarsPadding(),
                                                large = isTabletWindow
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    // Bottom bar lives inside MavoNavHost's persistent tab layer so
                                    // pushing/popping screens never resizes the 4 mounted tabs.
                                    .padding(
                                        start = innerPadding.calculateStartPadding(layoutDirection),
                                        top = innerPadding.calculateTopPadding(),
                                        end = innerPadding.calculateEndPadding(layoutDirection),
                                        bottom = 0.dp
                                    )
                            ) {
                                if (isTopLevel && !shellSelectionActive && isTabletWindow && !isPortraitTabletWindow) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(124.dp)
                                            .padding(start = 16.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        AdaptiveNavigationRail(
                                            destinations = topLevelDestinations,
                                            currentRoute = activeTabRoute,
                                            onNavigate = selectTab
                                        )
                                        val railRoute = activeTabRoute
                                        if (railRoute in listOf(Routes.Dashboard, Routes.Vouchers, Routes.Parties, Routes.Settings)) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            FloatingSearchButton(
                                                onClick = {
                                                    dashboardViewModel.setSearchContext(getSearchContext(railRoute))
                                                    dashboardViewModel.setSearchActive(true)
                                                },
                                                modifier = Modifier
                                                    .padding(start = 8.dp)
                                                    .size(72.dp),
                                                iconSize = 28.dp
                                            )
                                        }
                                    }
                                }
                                // Track this Box's window position so the
                                // reveal disc (origin in window coords, set
                                // by the toggle switch) can be re-centred
                                // into this Box's local coordinates.
                                var contentBoxOrigin by remember {
                                    mutableStateOf(androidx.compose.ui.geometry.Offset.Zero)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned {
                                            contentBoxOrigin = it.positionInWindow()
                                        }
                                ) {
                                    // Theme reveal disc UNDER the screen content
                                    // (above the scaffold canvas): incoming
                                    // background spreads from / contracts to the
                                    // toggle behind cards/text; UI flips instantly.
                                    if (revealActive && revealBg != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .drawBehind {
                                                    drawCircle(
                                                        color = revealBg,
                                                        radius = revealRadius.value,
                                                        center = com.mavo.app.ui.ThemeRevealState.origin - contentBoxOrigin
                                                    )
                                                }
                                        )
                                    }
                                    val tabFabOverlay: @Composable () -> Unit = {
                                        // Create FAB on Vouchers/Parties: kept inside the
                                        // persistent tab layer so push/pop never rebuilds it.
                                        if (!shellSelectionActive && (showBottomBar || isPhoneLandscape)) {
                                            val currentRoute = activeTabRoute
                                            if (currentRoute in listOf(
                                                    Routes.Vouchers,
                                                    Routes.Parties
                                                )
                                            ) {
                                                val isParties = currentRoute == Routes.Parties
                                                val fabEndPadding =
                                                    if (isTabletWindow) 24.dp else 16.dp
                                                val fabSize = if (isTabletWindow) 76.dp else 56.dp
                                                val createFab: @Composable (Float, Boolean) -> Unit =
                                                    { fabAlpha, fabEnabled ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(fabSize)
                                                                // Layer 1: New Voucher grows out of this FAB.
                                                                .captureMorphOrigin {
                                                                    MorphOrigins.createFab = it
                                                                }
                                                                .graphicsLayer { alpha = fabAlpha }
                                                                .clip(RoundedCornerShape(24.dp))
                                                                .background(BrandColors.mangoPunch)
                                                                .border(
                                                                    1.dp,
                                                                    BrandColors.aubergineInk.copy(
                                                                        alpha = 0.12f
                                                                    ),
                                                                    RoundedCornerShape(24.dp)
                                                                )
                                                                .clickable(enabled = isTopLevel && fabEnabled) {
                                                                    if (isParties) {
                                                                        viewModel.setOpenCreateParty(
                                                                            true
                                                                        )
                                                                    } else {
                                                                        navController.navigate(
                                                                            newVoucherRoute()
                                                                        )
                                                                    }
                                                                }
                                                                .testTag(if (isParties) "add_party_fab" else "add_voucher_fab"),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = AppIcons.Add,
                                                                contentDescription = if (isParties) "Add Party" else "New Voucher",
                                                                tint = BrandColors.aubergineInk,
                                                                modifier = Modifier.size(if (isTabletWindow) 36.dp else 26.dp)
                                                            )
                                                        }
                                                    }

                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    if (isPhoneLandscape) {
                                                        // FAB fixed on the header line in phone landscape
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(
                                                                    end = fabEndPadding,
                                                                    top = 8.dp
                                                                )
                                                        ) {
                                                            createFab(1f, true)
                                                        }
                                                    } else {
                                                        // Portrait: Create FAB always anchored at bottom right
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(
                                                                    end = fabEndPadding,
                                                                    bottom = 32.dp
                                                                ),
                                                            contentAlignment = Alignment.BottomEnd
                                                        ) {
                                                            createFab(1f, true)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    MavoNavHost(
                                        navController = navController,
                                        viewModel = viewModel,
                                        themeViewModel = themeViewModel,
                                        dashboardViewModel = dashboardViewModel,
                                        isTopLevel = isTopLevel,
                                        activeTabRoute = activeTabRoute,
                                        mountedTabs = mountedTabs,
                                        onSelectTab = selectTab,
                                        tabBottomBar = tabBottomBar,
                                        tabFabOverlay = tabFabOverlay
                                    )
                                }
                                // Phone landscape: compact pill rail on the
                                // right - Home at the top, then Vouchers,
                                // Parties, More, and the search button at the
                                // bottom. No bottom bar in this form factor.
                                // Pill sits lower (not pinned to the top) with
                                // a proper gap above the search button.
                                if (isTopLevel && !shellSelectionActive && isPhoneLandscape) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(80.dp)
                                            .padding(top = 40.dp, bottom = 16.dp, end = 8.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AdaptiveNavigationRail(
                                            destinations = topLevelDestinations,
                                            currentRoute = activeTabRoute,
                                            onNavigate = selectTab,
                                            compact = true
                                        )
                                        FloatingSearchButton(
                                            onClick = {
                                                dashboardViewModel.setSearchContext(
                                                    getSearchContext(
                                                        activeTabRoute
                                                    )
                                                )
                                                dashboardViewModel.setSearchActive(true)
                                            },
                                            modifier = Modifier.size(62.dp),
                                            iconSize = 26.dp,
                                            squircle = true
                                        )
                                    }
                                }
                            }
                        }

                        UniversalSearchOverlay(
                            active = isSearchActive,
                            large = isTabletWindow,
                            onClose = { dashboardViewModel.setSearchActive(false) },
                            query = searchQuery,
                            onQueryChange = { dashboardViewModel.setSearchQuery(it) },
                            placeholder = when (searchContext) {
                                SearchContext.DASHBOARD -> stringResource(R.string.search_placeholder_dashboard)
                                SearchContext.VOUCHERS -> stringResource(R.string.search_placeholder_vouchers)
                                SearchContext.PARTIES -> stringResource(R.string.search_placeholder_parties)
                                SearchContext.SETTINGS -> stringResource(R.string.search_placeholder_settings)
                            },
                            resultsContent = {
                                if (isSearchActive) {
                                    val vouchersReadState by viewModel.vouchersUiState.collectAsStateWithLifecycle()
                                    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsStateWithLifecycle()
                                    val productsReadState by viewModel.productsUiState.collectAsStateWithLifecycle()
                                    val parties by viewModel.parties.collectAsStateWithLifecycle(
                                        initialValue = emptyList()
                                    )
                                    val partyNameMap =
                                        remember(parties) { parties.associate { it.id to it.name } }
                                    val vouchers = when (val state = vouchersReadState) {
                                        is UiLoadState.Content -> state.value
                                        is UiLoadState.Empty -> state.value
                                        is UiLoadState.Error -> state.cachedValue.orEmpty()
                                        UiLoadState.Loading -> emptyList()
                                    }
                                    val ledgerEntries = when (val state = ledgerEntriesReadState) {
                                        is UiLoadState.Content -> state.value
                                        is UiLoadState.Empty -> state.value
                                        is UiLoadState.Error -> state.cachedValue.orEmpty()
                                        UiLoadState.Loading -> emptyList()
                                    }
                                    val products = when (val state = productsReadState) {
                                        is UiLoadState.Content -> state.value
                                        is UiLoadState.Empty -> state.value
                                        is UiLoadState.Error -> state.cachedValue.orEmpty()
                                        UiLoadState.Loading -> emptyList()
                                    }
                                    UniversalSearchResultsContent(
                                        searchContext = searchContext,
                                        query = searchQuery,
                                        vouchers = vouchers,
                                        parties = parties,
                                        products = products,
                                        ledgerEntries = ledgerEntries,
                                        partyNameMap = partyNameMap,
                                        onSelectVoucher = { voucherId ->
                                            dashboardViewModel.setSearchActive(false)
                                            navController.navigate(voucherDetailRoute(voucherId))
                                        },
                                        onSelectParty = { partyId ->
                                            dashboardViewModel.setSearchActive(false)
                                            navController.navigate(partyDetailRoute(partyId))
                                        },
                                        onSelectProduct = { productId ->
                                            dashboardViewModel.setSearchActive(false)
                                            dashboardViewModel.setPendingProductFocusId(productId)
                                            navController.navigate(Routes.Products)
                                        },
                                        onSelectSettings = { actionKey ->
                                            dashboardViewModel.setSearchActive(false)
                                            dashboardViewModel.setPendingSettingsAction(actionKey)
                                            selectTab(Routes.Settings)
                                        }
                                    )
                                }
                            }
                        )
                    }

                    if (pendingFinancialYear != null) {
                        val targetFy = pendingFinancialYear!!
                        val sourceFy = activeProfileForFy?.fyLabel?.takeIf { it.isNotBlank() }
                            ?: currentFinancialYear
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissPendingFinancialYearAdvance() },
                            title = { Text(stringResource(R.string.fy_dialog_title)) },
                            text = {
                                Text(stringResource(R.string.fy_dialog_body, sourceFy, targetFy))
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        viewModel.closeFinancialYear(
                                            sourceFinancialYearCode = sourceFy,
                                            targetFinancialYearCode = targetFy,
                                            lockSourceYear = true,
                                            onSuccess = {
                                                viewModel.switchFinancialYear(targetFy) {
                                                    viewModel.dismissPendingFinancialYearAdvance()
                                                }
                                            },
                                            onError = { error ->
                                                viewModel.dismissPendingFinancialYearAdvance()
                                                Toast.makeText(
                                                    context,
                                                    error.message
                                                        ?: context.getString(R.string.fy_close_error),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        )
                                    },
                                    shape = ShapeTokens.button,
                                    modifier = Modifier.height(DimensionTokens.buttonHeightMedium)
                                ) { Text(stringResource(R.string.action_close_and_switch)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissPendingFinancialYearAdvance() }) {
                                    Text(stringResource(R.string.action_later))
                                }
                            }
                        )
                    }

                    // Changelog only (no welcome screen): shows once when its
                    // version hasn't been seen yet, then the app opens straight
                    // to the dashboard. Bounded scroll; Got it stays pinned.
                    if (showChangelog && changelogData != null) {
                        val configuration = LocalConfiguration.current
                        val dismissChangelog: () -> Unit = {
                            val version = changelogData?.version.orEmpty()
                            if (version.isNotBlank()) {
                                uiScope.launch {
                                    AppPreferences.setLastSeenChangelogVersion(context, version)
                                    showChangelog = false
                                }
                            } else {
                                showChangelog = false
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showChangelog,
                            enter = dialogEnter(),
                            exit = dialogExit()
                        ) {
                            val gotItInteractionSource =
                                remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            AlertDialog(
                                onDismissRequest = dismissChangelog,
                                confirmButton = {
                                    Button(
                                        modifier = Modifier
                                            .height(DimensionTokens.buttonHeightMedium)
                                            .pressScale(interactionSource = gotItInteractionSource),
                                        interactionSource = gotItInteractionSource,
                                        shape = ShapeTokens.button,
                                        onClick = dismissChangelog
                                    ) {
                                        Text(stringResource(R.string.action_got_it))
                                    }
                                },
                                title = {
                                    Text(
                                        stringResource(
                                            R.string.changelog_title,
                                            changelogData?.version.orEmpty()
                                        )
                                    )
                                },
                                text = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = configuration.screenHeightDp.dp * 0.6f)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        changelogData?.changes?.forEach { change ->
                                            Text("• $change", color = AppColors.textPrimary)
                                        }
                                    }
                                },
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                                textContentColor = AppColors.textPrimary,
                                titleContentColor = AppColors.textPrimary
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun MavoNavHost(
    navController: NavHostController,
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    dashboardViewModel: DashboardViewModel,
    isTopLevel: Boolean,
    activeTabRoute: String,
    mountedTabs: Set<String>,
    onSelectTab: (String) -> Unit,
    tabBottomBar: @Composable () -> Unit,
    tabFabOverlay: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    // Two-pane ("desktop") branches are tablet-only: a phone in landscape is
    // Expanded-width but must never enter them.
    val useTwoPaneContent = LocalUseTabletScreens.current &&
        LocalAppWindowSizeClass.current.usesTwoPaneLayout()
    // Transition factories are @Composable, so build the lambdas here and
    // branch on the destination route inside NavHost's (non-composable)
    // transition lambdas below.
    val pushEnter = enterTransition(navigatingBack = false)
    val pushExit = exitTransition(navigatingBack = false)
    val pushPopEnter = enterTransition(navigatingBack = true)
    val pushPopExit = exitTransition(navigatingBack = true)
    val tabEnter = tabEnterTransition()
    val tabExit = tabExitTransition()
    // Layer 1: entering/leaving New Voucher morphs out of / back into the
    // create FAB (container transform); read origin lazily so FAB layout
    // updates never recompose MavoNavHost.
    val morphEnter = morphEnterTransition { MorphOrigins.createFab }
    val morphExit = morphExitTransition { MorphOrigins.createFab }
    fun isCreateRoute(route: String?) = route?.startsWith(Routes.NewVoucherBase) == true &&
            MorphOrigins.createFab != null
    // Hide the persistent tab layer after pushed-screen enter finishes to cut overdraw,
    // while restoring it immediately on frame 0 when popping back to Dashboard.
    var tabLayerHidden by remember { mutableStateOf(false) }
    LaunchedEffect(isTopLevel) {
        if (isTopLevel) {
            tabLayerHidden = false
        } else {
            delay(350)
            tabLayerHidden = true
        }
    }
    Box(modifier = modifier
        .fillMaxSize()
        .clipToBounds()) {
        // Keep top-level tabs, FAB, and bottom bar alive behind NavHost at a constant
        // height so tab switches and pushed-screen back presses never re-layout them.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
                .graphicsLayer {
                    // Keep alpha at 1f so HWUI doesn't evict/re-record display lists on pop.
                    translationX = if (tabLayerHidden) 100_000f else 0f
                }
                .then(if (!isTopLevel) Modifier.clearAndSetSemantics {} else Modifier)
        ) {
            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth()) {
                val tabModifier: (Boolean) -> Modifier = { active ->
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (active) 1f else 0f)
                        .graphicsLayer {
                            alpha = if (active) 1f else 0f
                            // Move hidden tabs off-screen for hit-testing while keeping them measured.
                            translationX = if (active) 0f else 100_000f
                        }
                        .then(
                            if (active) Modifier.background(AppColors.screenBg)
                            else Modifier.clearAndSetSemantics {}
                        )
                }
                if (Routes.Dashboard in mountedTabs) {
                    val active = activeTabRoute == Routes.Dashboard
                    CompositionLocalProvider(LocalTabActive provides (isTopLevel && active)) {
                        Box(modifier = tabModifier(active)) {
                            DashboardScreen(
                                viewModel = viewModel,
                                dashboardViewModel = dashboardViewModel,
                                isDesktop = false,
                                onQuickAction = { action ->
                                    when (action) {
                                        "SALE", "PURCHASE", "NEW_VOUCHER", "CREATE" -> navController.navigate(
                                            newVoucherRoute()
                                        )

                                        "RECEIPT", "PAYMENT" -> navController.navigate(Routes.BankCash)
                                        "REPORTS" -> navController.navigate(Routes.Reports)
                                        "LOW_STOCK" -> navController.navigate(Routes.LowStock)
                                        "QUICK_SALE" -> navController.navigate(Routes.CounterSale)
                                        "EXPENSES" -> navController.navigate(Routes.Expenses)
                                        "PARTY", "PARTIES" -> onSelectTab(Routes.Parties)
                                        "VOUCHERS" -> onSelectTab(Routes.Vouchers)
                                        "PRODUCTS" -> navController.navigate(Routes.Products)
                                        "LEDGER_BOOKS" -> navController.navigate(Routes.LedgerBooks)
                                    }
                                },
                                onVoucherClick = { id ->
                                    navController.navigate(
                                        voucherDetailRoute(
                                            id
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
                if (Routes.Vouchers in mountedTabs) {
                    val active = activeTabRoute == Routes.Vouchers
                    CompositionLocalProvider(LocalTabActive provides (isTopLevel && active)) {
                        Box(modifier = tabModifier(active)) {
                            VouchersScreen(
                                viewModel = viewModel,
                                isDesktop = useTwoPaneContent,
                                navigateToNewVoucher = { id ->
                                    navController.navigate(
                                        newVoucherRoute(id)
                                    )
                                },
                                navigateToNewVoucherType = { code ->
                                    navController.navigate(
                                        newVoucherRoute(type = code, fromPicker = true)
                                    )
                                },
                                navigateToVoucherDetail = { id ->
                                    navController.navigate(
                                        voucherDetailRoute(id)
                                    )
                                },
                                onNavigateBack = { onSelectTab(Routes.Dashboard) }
                            )
                        }
                    }
                }
                if (Routes.Parties in mountedTabs) {
                    val active = activeTabRoute == Routes.Parties
                    CompositionLocalProvider(LocalTabActive provides (isTopLevel && active)) {
                        Box(modifier = tabModifier(active)) {
                            PartiesScreen(
                                viewModel = viewModel,
                                isDesktop = useTwoPaneContent,
                                onPartySelected = { id -> navController.navigate(partyDetailRoute(id)) },
                                onNavigateBack = { onSelectTab(Routes.Dashboard) }
                            )
                        }
                    }
                }
                if (Routes.Settings in mountedTabs) {
                    val active = activeTabRoute == Routes.Settings
                    CompositionLocalProvider(LocalTabActive provides (isTopLevel && active)) {
                        Box(modifier = tabModifier(active)) {
                            val pendingSettingsAction by dashboardViewModel.pendingSettingsAction.collectAsStateWithLifecycle()
                            SettingsScreen(
                                viewModel = viewModel,
                                themeViewModel = themeViewModel,
                                isDesktop = useTwoPaneContent,
                                initialActionKey = pendingSettingsAction,
                                onInitialActionConsumed = {
                                    dashboardViewModel.setPendingSettingsAction(
                                        null
                                    )
                                },
                                onNavigateBack = { onSelectTab(Routes.Dashboard) }
                            )
                        }
                    }
                }
                Box(modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2f)) {
                    tabFabOverlay()
                }
            }
            tabBottomBar()
        }

        // Opaque backdrop for pushed routes so transparent Scaffolds never bleed
        // through to the persistent tab layer or leak stray taps to it.
        val pushedBackdrop = Modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
            .pointerInput(Unit) { detectTapGestures {} }

        NavHost(
            navController = navController,
            startDestination = Routes.Dashboard,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
            // Lateral tab switches flip live layers behind NavHost; pushed
            // sub-screens get the full immersive slide+zoom (reverse on pop).
            enterTransition = {
                when {
                    navigationTransitionKind(targetState.destination.route) == NavTransitionKind.TAB -> tabEnter()
                    isCreateRoute(targetState.destination.route) -> morphEnter()
                    else -> pushEnter()
                }
            },
            exitTransition = {
                if (navigationTransitionKind(targetState.destination.route) == NavTransitionKind.TAB) tabExit() else pushExit()
            },
            popEnterTransition = {
                when {
                    navigationTransitionKind(targetState.destination.route) == NavTransitionKind.TAB -> tabEnter()
                    isCreateRoute(targetState.destination.route) -> morphEnter()
                    else -> pushPopEnter()
                }
            },
            popExitTransition = {
                when {
                    navigationTransitionKind(initialState.destination.route) == NavTransitionKind.TAB -> tabExit()
                    isCreateRoute(initialState.destination.route) -> morphExit()
                    else -> pushPopExit()
                }
            }
        ) {
            composable(Routes.Dashboard) {
                Box(modifier = Modifier.fillMaxSize())
            }

            composable(Routes.Reports) {
                Box(modifier = pushedBackdrop) {
                    ReportsScreen(
                        viewModel = viewModel,
                        isDesktop = useTwoPaneContent,
                        navigateToLedgerBooks = { navController.navigate(Routes.LedgerBooks) },
                        navigateToExpenses = { navController.navigate(Routes.Expenses) },
                        navigateToIncomes = { navController.navigate(Routes.Incomes) },
                        navigateToNewVoucher = { navController.navigate(newVoucherRoute(it)) },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.Products) {
                Box(modifier = pushedBackdrop) {
                    val pendingProductFocusId by dashboardViewModel.pendingProductFocusId.collectAsStateWithLifecycle()
                    ProductsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToLowStock = { navController.navigate(Routes.LowStock) },
                        initialProductId = pendingProductFocusId,
                        onInitialProductConsumed = {
                            dashboardViewModel.setPendingProductFocusId(
                                null
                            )
                        }
                    )
                }
            }

            composable(Routes.LowStock) {
                Box(modifier = pushedBackdrop) {
                    val products by viewModel.products.collectAsStateWithLifecycle()
                    LowStockScreen(
                        products = products,
                        onBack = { navController.popBackStack() },
                        onReorder = {
                            viewModel.setVoucherPrefillRequest(
                                AppViewModel.VoucherPrefillRequest(
                                    voucherType = "PURCHASE",
                                    partyId = null,
                                    invoiceId = null,
                                    amount = null
                                )
                            )
                            navController.navigate(newVoucherRoute())
                        }
                    )
                }
            }

            composable(Routes.BankCash) {
                Box(modifier = pushedBackdrop) {
                    BankCashScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.Expenses) {
                Box(modifier = pushedBackdrop) {
                    ExpensesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.Incomes) {
                Box(modifier = pushedBackdrop) {
                    IncomesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.CounterSale) {
                Box(modifier = pushedBackdrop) {
                    BillingScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.navigate(Routes.Dashboard) { popUpTo(0) } }
                    )
                }
            }

            composable(
                route = Routes.NewVoucher,
                arguments = listOf(
                    navArgument("voucherId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("fromPicker") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                Box(modifier = pushedBackdrop) {
                    NewVoucherScreen(
                        viewModel = viewModel,
                        voucherId = entry.arguments?.getString("voucherId"),
                        initialType = entry.arguments?.getString("type"),
                        openedFromPicker = entry.arguments?.getBoolean("fromPicker") ?: false,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToInvoice = { voucherId ->
                            navController.popBackStack()
                            navController.navigate(invoiceRoute(voucherId))
                        }
                    )
                }
            }

            composable(
                route = Routes.Invoice,
                arguments = listOf(navArgument("voucherId") { type = NavType.StringType })
            ) { entry ->
                Box(modifier = pushedBackdrop) {
                    val voucherId = entry.arguments?.getString("voucherId").orEmpty()
                    val navScope = rememberCoroutineScope()
                    InvoiceScreen(
                        viewModel = viewModel,
                        voucherId = voucherId,
                        onNavigateBack = { navController.popBackStack() },
                        onEditVoucher = { id -> navController.navigate(newVoucherRoute(id)) },
                        onCreateSaleFromVoucher = { sourceVoucherId ->
                            navScope.launch {
                                val sourceVoucher = viewModel.getVoucherByIdSync(sourceVoucherId)
                                val targetType = if (sourceVoucher?.type in setOf(
                                        "PURCHASE_ORDER",
                                        "GOODS_RECEIPT_NOTE"
                                    )
                                ) "PURCHASE" else "SALE"
                                viewModel.setVoucherPrefillRequest(
                                    AppViewModel.VoucherPrefillRequest(
                                        voucherType = targetType,
                                        partyId = sourceVoucher?.partyId,
                                        invoiceId = null,
                                        amount = null,
                                        sourceVoucherId = sourceVoucherId
                                    )
                                )
                                navController.navigate(newVoucherRoute())
                            }
                        }
                    )
                }
            }

            composable(
                route = Routes.VoucherDetail,
                arguments = listOf(navArgument("voucherId") { type = NavType.StringType })
            ) { entry ->
                Box(modifier = pushedBackdrop) {
                    val voucherId = entry.arguments?.getString("voucherId").orEmpty()
                    VoucherDetailScreen(
                        viewModel = viewModel,
                        voucherId = voucherId,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(newVoucherRoute(voucherId)) },
                        onOpenInvoice = { navController.navigate(invoiceRoute(voucherId)) }
                    )
                }
            }

            composable(Routes.LedgerBooks) {
                Box(modifier = pushedBackdrop) {
                    LedgerListScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = Routes.PartyDetail,
                arguments = listOf(navArgument("partyId") { type = NavType.StringType })
            ) { entry ->
                Box(modifier = pushedBackdrop) {
                    PartyDetailScreen(
                        viewModel = viewModel,
                        partyId = entry.arguments?.getString("partyId").orEmpty(),
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AppLockGateScreen(
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableStateOf(0) }
    var lockedUntilMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lockedUntilMs) {
        while (System.currentTimeMillis() < lockedUntilMs) {
            nowMs = System.currentTimeMillis()
            delay(500)
        }
        nowMs = System.currentTimeMillis()
    }
    val lockedRemainingSeconds = ((lockedUntilMs - nowMs + 999) / 1000).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            shape = ShapeTokens.card
        ) {
            Column(
                modifier = Modifier.padding(LayoutTokens.xl),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = AppIcons.Lock,
                    contentDescription = null,
                    tint = AppColors.primaryText,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = stringResource(R.string.app_lock_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Text(
                    text = stringResource(R.string.app_lock_subtitle),
                    fontSize = 13.sp,
                    color = AppColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                androidx.compose.material3.OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.app_lock_pin_label)) },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    isError = errorMessage != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        fontSize = 13.sp,
                        color = AppColors.error
                    )
                }
                val unlockInteractionSource = remember {
                    androidx.compose.foundation.interaction.MutableInteractionSource()
                }
                Button(
                    onClick = {
                        if (pin.length < 4) {
                            errorMessage = context.getString(R.string.app_lock_enter_pin)
                        } else {
                            scope.launch {
                                if (AppPreferences.verifyAppLockPin(context, pin)) {
                                    onUnlocked()
                                } else {
                                    failedAttempts++
                                    pin = ""
                                    if (failedAttempts >= 3) {
                                        val backoffSeconds = minOf(
                                            5L shl (failedAttempts - 3).coerceAtMost(4),
                                            60L
                                        )
                                        lockedUntilMs =
                                            System.currentTimeMillis() + backoffSeconds * 1000
                                        errorMessage = context.getString(
                                            R.string.app_lock_incorrect_backoff,
                                            backoffSeconds
                                        )
                                    } else {
                                        errorMessage =
                                            context.getString(R.string.app_lock_incorrect_pin)
                                    }
                                }
                            }
                        }
                    },
                    enabled = lockedRemainingSeconds == 0L,
                    interactionSource = unlockInteractionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DimensionTokens.buttonHeightLarge)
                        .pressScale(interactionSource = unlockInteractionSource),
                    shape = ShapeTokens.button
                ) {
                    Text(
                        if (lockedRemainingSeconds > 0) stringResource(
                            R.string.app_lock_locked_countdown,
                            lockedRemainingSeconds
                        )
                        else stringResource(R.string.action_unlock)
                    )
                }
            }
        }
    }
}
