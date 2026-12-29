package com.mavo.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mavo.app.BuildConfig
import com.mavo.app.R
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.AppPreferences
import com.mavo.app.data.ChangelogData
import com.mavo.app.data.ChangelogLoader
import com.mavo.app.data.FinancialYearUtils
import com.mavo.app.services.CrashLogger
import com.mavo.app.services.CsvTransferManager
import com.mavo.app.services.TransferFormat
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.DeleteAllDataCard
import com.mavo.app.ui.DeleteAllDataDialogs
import com.mavo.app.ui.ExportFormatDialog
import com.mavo.app.ui.ImportSummaryDialog
import com.mavo.app.ui.Lime
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.MotionSettings
import com.mavo.app.ui.PaneDialog
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeRevealState
import com.mavo.app.ui.ThemeViewModel
import com.mavo.app.ui.TransferProgressDialog
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.isEncryptedBackupFile
import com.mavo.app.ui.rememberDeleteAllDataState
import com.mavo.app.ui.rememberDividerWidth
import com.mavo.app.ui.rememberPremiumMotionPrefs
import com.mavo.app.ui.saveDividerWidth
import com.mavo.app.ui.screenSwapTransition
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Dispatcher router for SettingsScreen.
 * Delegates to [SettingsScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    isDesktop: Boolean = false,
    initialActionKey: String? = null,
    onInitialActionConsumed: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    SettingsScreenContent(
        viewModel = viewModel,
        themeViewModel = themeViewModel,
        isDesktop = isDesktop,
        isTablet = isTablet,
        initialActionKey = initialActionKey,
        onInitialActionConsumed = onInitialActionConsumed,
        onNavigateBack = onNavigateBack
    )
}

/**
 * Unified Android screen view for Settings (phone and tablet).
 * Supports single-column navigation on phones/portrait and resizable two-pane split when [isDesktop] is true.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreenContent(
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    isDesktop: Boolean = false,
    isTablet: Boolean = false,
    initialActionKey: String? = null,
    onInitialActionConsumed: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var activeSubMode by remember { mutableStateOf(if (isDesktop) "BUSINESS" else "MENU") }
    val origProfile by viewModel.profile.collectAsStateWithLifecycle()
    val currentTheme by themeViewModel.currentTheme.collectAsStateWithLifecycle()
    var vouchersState by remember { mutableStateOf(viewModel.vouchersUiState.value) }
    var partiesState by remember { mutableStateOf(viewModel.partiesUiState.value) }
    var productsState by remember { mutableStateOf(viewModel.productsUiState.value) }
    var ledgerState by remember { mutableStateOf(viewModel.ledgerEntriesUiState.value) }
    var ledgerAccountsState by remember { mutableStateOf(viewModel.ledgerAccountsUiState.value) }

    // Settings menu and profile pages do not need full books. Subscribe to
    // export datasets only while Data Management is open, then cancel on exit.
    LaunchedEffect(activeSubMode) {
        if (activeSubMode != "DATA") return@LaunchedEffect
        launch { viewModel.vouchersUiState.collect { vouchersState = it } }
        launch { viewModel.partiesUiState.collect { partiesState = it } }
        launch { viewModel.productsUiState.collect { productsState = it } }
        launch { viewModel.ledgerEntriesUiState.collect { ledgerState = it } }
        launch { viewModel.ledgerAccountsUiState.collect { ledgerAccountsState = it } }
    }

    val vouchersForExport = vouchersState.valueOrEmpty()
    val partiesForExport = partiesState.valueOrEmpty()
    val productsForExport = productsState.valueOrEmpty()
    val ledgerForExport = ledgerState.valueOrEmpty()
    val ledgerAccountsForExport = ledgerAccountsState.valueOrEmpty()

    val exportSourcesReady = listOf(
        vouchersState,
        partiesState,
        productsState,
        ledgerState,
        ledgerAccountsState
    ).all { it is UiLoadState.Content<*> || it is UiLoadState.Empty<*> }
    val settingsScope = rememberCoroutineScope()
    var transferProgress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var importSummary by remember { mutableStateOf<CsvTransferManager.ImportSummary?>(null) }
    var transferError by remember { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            settingsScope.launch {
                transferProgress = Triple("Reading file", 0, 0)
                try {
                    val summary = CsvTransferManager.importFile(
                        context = context,
                        uri = uri,
                        financialYearCode = viewModel.financialYear.value
                    ) { processed, total, label ->
                        settingsScope.launch(Dispatchers.Main) {
                            if (transferProgress != null) transferProgress =
                                Triple(label, processed, total)
                        }
                    }
                    transferProgress = null
                    importSummary = summary
                } catch (e: Exception) {
                    transferProgress = null
                    transferError = e.message ?: "Import failed"
                }
            }
        }
    }

    val settingsConfig = LocalConfiguration.current
    var menuWidthDp by rememberDividerWidth(
        "settings_menu",
        (settingsConfig.screenWidthDp * 0.46f).coerceIn(340f, 560f)
    )
    val motionPrefs = rememberPremiumMotionPrefs()
    val tabActive = com.mavo.app.ui.LocalTabActive.current
    BackHandler(enabled = tabActive && !isDesktop && activeSubMode != "MENU") {
        activeSubMode = "MENU"
    }
    var changelogData by remember { mutableStateOf<ChangelogData?>(null) }
    var showChangelogDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialActionKey) {
        val action = initialActionKey ?: return@LaunchedEffect
        when (action) {
            "business_profile" -> activeSubMode = "BUSINESS"
            "bank_tax" -> activeSubMode = "BANK_TAX"
            "financial_year" -> activeSubMode = "FY"
            "export_csv", "import_csv" -> activeSubMode = "DATA"
            "changelog" -> {
                activeSubMode = "ABOUT"
                if (!isDesktop) showChangelogDialog = true
            }
        }
        onInitialActionConsumed()
    }

    LaunchedEffect(context) {
        changelogData = ChangelogLoader.load(context)
    }

    val exportWithFormat: (TransferFormat) -> Unit = { format ->
        if (!exportSourcesReady) {
            transferError =
                "Data is still loading or had a read error. Wait or retry before exporting."
        } else {
            settingsScope.launch {
                transferProgress = Triple("Preparing ${format.label} export", 0, 0)
                try {
                    val snapshotVouchers = vouchersForExport
                    val snapshotParties = partiesForExport
                    val snapshotProducts = productsForExport
                    val snapshotLedger = ledgerForExport
                    val snapshotAccounts = ledgerAccountsForExport
                    val results = withContext(Dispatchers.IO) {
                        val db = AppDatabase.getDatabase(context)
                        val fy = viewModel.financialYear.value
                        val snapshotItems = db.voucherItemDao().getAllItemsForYearSync(fy)
                        val snapshotExpenses = db.expenseDao().getExpensesSync(fy)
                        val snapshotIncomes = db.incomeDao().getIncomesSync(fy)
                        val snapshotBankCash = db.bankCashDao().getAllTransactionsForYearSync(fy)
                        val snapshotBills = db.billReceivableDao().getAllBillsSync(fy)
                        CsvTransferManager.exportAll(
                            context = context,
                            vouchers = snapshotVouchers,
                            parties = snapshotParties,
                            products = snapshotProducts,
                            ledgerEntries = snapshotLedger,
                            partyLookup = snapshotParties.associate { it.id to it.name },
                            financialYearLabel = fy,
                            ledgerAccounts = snapshotAccounts,
                            voucherItems = snapshotItems,
                            format = format,
                            expenses = snapshotExpenses,
                            incomes = snapshotIncomes,
                            bankCashTransactions = snapshotBankCash,
                            billsReceivable = snapshotBills
                        ) { processed, total, label ->
                            settingsScope.launch(Dispatchers.Main) {
                                if (transferProgress != null) transferProgress =
                                    Triple(label, processed, total)
                            }
                        }
                    }
                    transferProgress = null
                    Toast.makeText(
                        context,
                        "Exported ${results.size} file(s) to ${results.firstOrNull()?.locationLabel ?: "Downloads/Mavo/"}",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    transferProgress = null
                    transferError = e.message ?: "Export failed"
                }
            }
        }
    }
    val importFile: () -> Unit = {
        importLauncher.launch(CsvTransferManager.importMimeTypes)
    }

    @Composable
    fun DetailContent(mode: String = activeSubMode) {
        when (mode) {
            "BUSINESS" -> {
                BusinessProfileSettingsSection(
                    viewModel = viewModel,
                    profile = origProfile,
                    isDesktop = isDesktop,
                    onBackToMenu = { activeSubMode = "MENU" }
                )
            }

            "BANK_TAX" -> {
                BankAndTaxSettingsSection(
                    viewModel = viewModel,
                    profile = origProfile,
                    isDesktop = isDesktop,
                    onBackToMenu = { activeSubMode = "MENU" }
                )
            }

            "DATA" -> {
                DataManagementContent(
                    viewModel = viewModel,
                    onExportFormat = exportWithFormat,
                    exportEnabled = exportSourcesReady,
                    importCsv = importFile,
                    onDeleteAllData = { viewModel.deleteAllBusinessData() },
                    recordCount = vouchersForExport.size + partiesForExport.size +
                            productsForExport.size + ledgerForExport.size,
                    isDesktop = isDesktop,
                    isTablet = isTablet,
                    onBack = { activeSubMode = "MENU" }
                )
            }

            "ABOUT" -> {
                AboutSettingsSection(
                    changelogData = changelogData,
                    isDesktop = isDesktop,
                    isTablet = isTablet,
                    onOpenChangelogDialog = { showChangelogDialog = true },
                    onBackToMenu = { activeSubMode = "MENU" }
                )
            }

            "FY" -> {
                FinancialYearSettingsSection(
                    viewModel = viewModel,
                    onBackToMenu = { activeSubMode = "MENU" }
                )
            }
        }
    }

    if (isDesktop) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(menuWidthDp.dp)
                    .fillMaxHeight()
            ) {
                Scaffold(containerColor = Color.Transparent) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        SettingsMenuSection(
                            viewModel = viewModel,
                            currentThemeLabel = currentTheme.name.lowercase()
                                .replaceFirstChar { it.uppercase(Locale.ENGLISH) },
                            onSelect = { activeSubMode = it },
                            onNavigateBack = onNavigateBack,
                            isDarkMode = currentTheme.isDark,
                            onDarkModeChange = { themeViewModel.setDarkMode(it) },
                            isTablet = isTablet
                        )
                    }
                }
            }
            // Wider drag handle than Parties/Vouchers because menu touch
            // targets sit right against this edge.
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                saveDividerWidth(context, "settings_menu", menuWidthDp)
                            }
                        ) { change, drag ->
                            change.consume()
                            menuWidthDp = (menuWidthDp + drag).coerceIn(300f, 620f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(AppColors.border)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                AnimatedContent(
                    targetState = activeSubMode,
                    transitionSpec = {
                        screenSwapTransition(
                            motionPrefs,
                            forward = targetState != "MENU"
                        )
                    },
                    label = "settingsDetail"
                ) { mode ->
                    DetailContent(mode)
                }
            }
        }
    } else {
        AnimatedContent(
            targetState = activeSubMode,
            transitionSpec = { screenSwapTransition(motionPrefs, forward = targetState != "MENU") },
            label = "settingsDetail"
        ) { mode ->
            if (mode == "MENU") {
                SettingsMenuSection(
                    viewModel = viewModel,
                    currentThemeLabel = currentTheme.name.lowercase()
                        .replaceFirstChar { it.uppercase(Locale.ENGLISH) },
                    onSelect = { activeSubMode = it },
                    onNavigateBack = onNavigateBack,
                    isDarkMode = currentTheme.isDark,
                    onDarkModeChange = { themeViewModel.setDarkMode(it) },
                    isTablet = isTablet
                )
            } else {
                DetailContent(mode)
            }
        }
    }

    if (showChangelogDialog && changelogData != null && !isDesktop) {
        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            confirmButton = {
                Button(onClick = { showChangelogDialog = false }) {
                    Text("Close")
                }
            },
            title = { Text("Change Log") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    changelogData?.history?.forEach { entry ->
                        Text(
                            text = "Version ${entry.version}",
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        entry.changes.forEach { change ->
                            Text(
                                text = "• $change",
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
            },
            containerColor = AppColors.cardBg,
            textContentColor = AppColors.textPrimary,
            titleContentColor = AppColors.textPrimary
        )
    }

    // Transfer dialogs live at the Settings root so navigating away mid-transfer
    // never hides progress or the summary.
    transferProgress?.let { (label, processed, total) ->
        TransferProgressDialog(label, processed, total, inPane = isDesktop)
    }
    importSummary?.let { summary ->
        ImportSummaryDialog(summary, { importSummary = null }, inPane = isDesktop)
    }
    transferError?.let { message ->
        val errorBody: @Composable () -> Unit = { Text(message) }
        val errorOk: @Composable () -> Unit = {
            Button(onClick = { transferError = null }) { Text("OK") }
        }
        if (isDesktop) {
            PaneDialog(
                title = "Transfer failed",
                onDismiss = { transferError = null },
                content = errorBody,
                confirmButton = errorOk
            )
        } else {
            AlertDialog(
                onDismissRequest = { transferError = null },
                title = { Text("Transfer failed") },
                text = { errorBody() },
                confirmButton = { errorOk() }
            )
        }
    }
}

@Composable
private fun AboutSettingsSection(
    changelogData: ChangelogData?,
    isDesktop: Boolean,
    isTablet: Boolean,
    onOpenChangelogDialog: () -> Unit,
    onBackToMenu: () -> Unit
) {
    var readingDoc by remember { mutableStateOf<String?>(null) }
    var showChangelogInPane by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isDesktop) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onBackToMenu
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Text(
                    text = "About Mavo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = AppColors.textPrimary
                )
            }
        }
    ) { innerPadding ->
        val aboutScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenBg)
                .padding(innerPadding)
                .verticalScroll(aboutScroll)
                .verticalFadeEdges(aboutScroll, topFadeHeight = 48.dp, bottomFadeHeight = 48.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            ZbCard(contentPadding = 0) {
                SettingsRow(
                    icon = AppIcons.ScrollText,
                    title = "Terms & Conditions",
                    isTablet = isTablet,
                    onClick = { readingDoc = "terms" }
                )
                HorizontalDivider(
                    color = AppColors.divider,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SettingsRow(
                    icon = AppIcons.Shield,
                    title = "Privacy Policy",
                    isTablet = isTablet,
                    onClick = { readingDoc = "privacy" }
                )
                HorizontalDivider(
                    color = AppColors.divider,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SettingsRow(
                    icon = AppIcons.History,
                    title = "Change Log",
                    isTablet = isTablet,
                    onClick = {
                        if (isDesktop) showChangelogInPane = true else onOpenChangelogDialog()
                    }
                )
                HorizontalDivider(
                    color = AppColors.divider,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(
                            if (LocalAppTheme.current.isDark) R.drawable.ic_mavo_logo_on_dark
                            else R.drawable.ic_mavo_logo
                        ),
                        contentDescription = "Mavo",
                        modifier = Modifier.size(44.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Mavo",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            "Record. Transact. Grow.",
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    }
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            // Section heading: leading-edge (Start in RTL) like every other
            // heading on this screen, not centered across the full width.
            Text(
                text = "Built for Indian retailers",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AboutSocialButton(
                    icon = AppIcons.Github,
                    label = "GitHub",
                    url = "https://github.com/sourish-dutta-sugo",
                    appPackage = "com.github.android",
                    modifier = Modifier.weight(1f)
                )
                AboutSocialButton(
                    icon = AppIcons.Linkedin,
                    label = "LinkedIn",
                    url = "https://www.linkedin.com/in/sourishduttasugo",
                    appPackage = "com.linkedin.android",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            AboutSocialButton(
                icon = AppIcons.Heart,
                label = "Sponsor on GitHub",
                url = "https://github.com/sponsors/sourish-dutta-sugo",
                modifier = Modifier.fillMaxWidth(),
                tint = AppColors.error
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (readingDoc != null && isDesktop) {
        BackHandler(enabled = com.mavo.app.ui.LocalTabActive.current) { readingDoc = null }
        AboutPanePopup(
            title = if (readingDoc == "terms") "Terms & Conditions" else "Privacy Policy",
            onDismiss = { readingDoc = null }
        ) {
            val docScrollState = rememberScrollState()
            Text(
                text = if (readingDoc == "terms") LegalTexts.TERMS else LegalTexts.PRIVACY,
                fontSize = 16.sp,
                lineHeight = 27.sp,
                color = AppColors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(docScrollState)
            )
        }
    } else if (readingDoc != null) {
        val popupConfig = LocalConfiguration.current
        val isLandscapeWindow = popupConfig.screenWidthDp > popupConfig.screenHeightDp
        val isTabletClass = popupConfig.smallestScreenWidthDp >= 600
        AlertDialog(
            onDismissRequest = { readingDoc = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(
                    horizontal = if (isLandscapeWindow) 64.dp else 24.dp,
                    vertical = 24.dp
                )
                .fillMaxWidth()
                .heightIn(max = ((popupConfig.screenHeightDp - 48) * 0.85).dp),
            containerColor = AppColors.cardBg,
            textContentColor = AppColors.textPrimary,
            titleContentColor = AppColors.textPrimary,
            title = {
                Text(
                    text = if (readingDoc == "terms") "Terms & Conditions" else "Privacy Policy",
                    fontSize = if (isTabletClass) 25.sp else 20.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val docScrollState = rememberScrollState()
                Text(
                    text = if (readingDoc == "terms") LegalTexts.TERMS else LegalTexts.PRIVACY,
                    fontSize = if (isTabletClass) 16.sp else 16.sp,
                    lineHeight = if (isTabletClass) 27.sp else 23.sp,
                    color = AppColors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(docScrollState)
                )
            },
            confirmButton = {
                Button(onClick = { readingDoc = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showChangelogInPane && changelogData != null) {
        AboutPanePopup(title = "Change Log", onDismiss = { showChangelogInPane = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                changelogData.history.forEach { entry ->
                    Text(
                        text = "Version ${entry.version}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.textPrimary
                    )
                    entry.changes.forEach { change ->
                        Text(
                            text = "• $change",
                            fontSize = 16.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialYearSettingsSection(
    viewModel: AppViewModel,
    onBackToMenu: () -> Unit
) {
    val context = LocalContext.current
    val currentFyLabel = viewModel.financialYear.collectAsStateWithLifecycle().value
    val fyRecords by viewModel.financialYearRecords.collectAsStateWithLifecycle()
    var showSwitchPopup by remember { mutableStateOf(false) }
    var selectedFyToSwitch by remember { mutableStateOf(currentFyLabel) }
    var showAllHistory by remember { mutableStateOf(false) }
    val availableFys = remember(currentFyLabel) {
        val currentStart = currentFyLabel.substringBefore("-").toIntOrNull() ?: 2026
        ((currentStart - 10)..(currentStart + 5)).map { yr ->
            String.format(Locale.ENGLISH, "%04d-%02d", yr, (yr + 1) % 100)
        }.sortedDescending()
    }
    val fyRangeText = remember(currentFyLabel) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
                val s = FinancialYearUtils.startDateFor(currentFyLabel)
                val e = FinancialYearUtils.endDateFor(currentFyLabel)
                "${s.format(fmt)} – ${e.format(fmt)}"
            }.getOrDefault("")
        } else ""
    }

    val historyYears = remember(fyRecords, currentFyLabel) {
        fyRecords
            .filter { it.isLocked || it.code != currentFyLabel }
            .sortedByDescending { it.code }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onBackToMenu
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Financial Year",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
        }
        HorizontalDivider(color = ScreenBorder)

        val detailScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(detailScroll)
                .verticalFadeEdges(detailScroll, topFadeHeight = 48.dp, bottomFadeHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                border = BorderStroke(1.dp, AppColors.border),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Current Financial Year",
                                fontSize = 13.sp,
                                color = AppColors.textSecondary
                            )
                            Text(
                                text = currentFyLabel.replace('-', '–'),
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            if (fyRangeText.isNotBlank()) {
                                Text(
                                    text = fyRangeText,
                                    fontSize = 13.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                selectedFyToSwitch = currentFyLabel
                                showSwitchPopup = true
                            },
                            shape = ShapeTokens.card,
                            border = BorderStroke(1.dp, AppColors.border),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.cardBg)
                        ) {
                            Icon(
                                imageVector = AppIcons.Calendar,
                                contentDescription = null,
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Switch Year",
                                fontSize = 13.sp,
                                color = AppColors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                border = BorderStroke(1.dp, AppColors.border),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.History,
                                contentDescription = null,
                                tint = AppColors.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Financial History",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                        }
                        if (historyYears.size > 1) {
                            Text(
                                text = if (showAllHistory) "View Less" else "View All >",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.primaryText,
                                modifier = Modifier.clickable { showAllHistory = !showAllHistory }
                            )
                        }
                    }

                    HorizontalDivider(color = AppColors.divider)

                    if (historyYears.isEmpty()) {
                        Text(
                            text = "No past or closed financial years recorded yet.",
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    } else {
                        val visibleHistory =
                            if (showAllHistory) historyYears else historyYears.take(1)
                        visibleHistory.forEach { fy ->
                            val rangeText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                runCatching {
                                    val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
                                    "${
                                        FinancialYearUtils.startDateFor(fy.code).format(fmt)
                                    } – ${FinancialYearUtils.endDateFor(fy.code).format(fmt)}"
                                }.getOrDefault(fy.code)
                            } else fy.code
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (fy.isLocked) AppColors.primary else AppColors.textTertiary)
                                )
                                Column {
                                    Text(
                                        text = if (fy.isLocked) "Books Closed (${fy.code})" else "Open (${fy.code})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.textPrimary
                                    )
                                    Text(
                                        text = rangeText,
                                        fontSize = 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSwitchPopup) {
        AlertDialog(
            onDismissRequest = { showSwitchPopup = false },
            title = { Text("Select Financial Year", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableFys.forEach { fy ->
                        val isSelected = fy == selectedFyToSwitch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) AppColors.primary.copy(alpha = 0.1f) else Color.Transparent)
                                .clickable { selectedFyToSwitch = fy }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fy.replace('-', '–'),
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) AppColors.primaryText else AppColors.textPrimary
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = AppColors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSwitchPopup = false
                        viewModel.switchFinancialYear(selectedFyToSwitch) {
                            Toast.makeText(
                                context,
                                "Active financial year switched to $selectedFyToSwitch",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchPopup = false }) {
                    Text("Cancel", color = AppColors.textSecondary)
                }
            }
        )
    }
}

// Border-less, shadow-less group surface on the canvas: one flat light
// tone, one tonal step from the canvas (same as the KPI/list content
// surfaces on Home/Vouchers/Parties), so each group reads as its own
// area without a boxed Card outline. Main Settings menu only.
@Composable
private fun SettingsGroupSurface(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ShapeTokens.card)
            .background(AppColors.cardBg),
        content = content
    )
}

@Composable
fun SettingsMenuSection(
    viewModel: AppViewModel,
    currentThemeLabel: String,
    onSelect: (String) -> Unit,
    onNavigateBack: () -> Unit,
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    isTablet: Boolean = false
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val currentFy = viewModel.financialYear.collectAsStateWithLifecycle().value
    val fyDisplayLabel = FinancialYearUtils.toDisplayLabel(currentFy)

    val outerHPad = if (isTablet) 24.dp else 20.dp
    val rowHPad = if (isTablet) 24.dp else 20.dp
    val rowVPad = if (isTablet) 20.dp else 16.dp
    val rowIconGap = if (isTablet) 18.dp else 16.dp
    val rowIconSize = if (isTablet) 30.dp else 24.dp
    val rowTitleSize = if (isTablet) 19.sp else 16.sp
    val rowSubtitleSize = if (isTablet) 15.sp else 13.sp
    val logoSize = if (isTablet) 60.dp else 48.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(scrollState)
            .imePadding()
            .statusBarsPadding()
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = outerHPad, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onNavigateBack,
                size = if (isTablet) 56 else 48
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Settings",
                fontSize = if (isTablet) 25.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingsGroupSurface(
            modifier = Modifier.padding(horizontal = outerHPad)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = profile?.businessName?.ifBlank { "Mavo Store" } ?: "Mavo Store",
                        fontSize = if (isTablet) 25.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Financial Year $fyDisplayLabel",
                        fontSize = if (isTablet) 16.sp else 13.sp,
                        color = AppColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                val logoPath = profile?.logoPath
                if (!logoPath.isNullOrBlank()) {
                    val logoModel = remember(logoPath) {
                        if (com.mavo.app.data.storage.EncryptedFileVault.isVaultToken(logoPath)) {
                            com.mavo.app.data.storage.EncryptedFileVault.readBytes(
                                context,
                                logoPath
                            )
                        } else {
                            logoPath
                        }
                    }
                    AsyncImage(
                        model = logoModel,
                        contentDescription = "Business Logo",
                        modifier = Modifier
                            .size(logoSize)
                            .clip(CircleShape)
                            .border(1.dp, AppColors.border, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(logoSize)
                            .clip(CircleShape)
                            .background(Lime.lime400),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile?.businessName?.filter { it.isLetter() }?.take(2)
                                ?.uppercase(Locale.ENGLISH)?.ifBlank { "MS" } ?: "MS",
                            fontSize = if (isTablet) 20.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textOnPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(horizontal = outerHPad),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingsGroupSurface {
                Column {
                    SettingsRow(
                        icon = AppIcons.User,
                        title = "Business Profile",
                        subtitle = profile?.businessName?.ifBlank { null },
                        isTablet = isTablet,
                        onClick = { onSelect("BUSINESS") }
                    )
                    HorizontalDivider(
                        color = AppColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsRow(
                        icon = AppIcons.Bank,
                        title = "Bank & Tax",
                        subtitle = profile?.bankName?.ifBlank { null },
                        isTablet = isTablet,
                        onClick = { onSelect("BANK_TAX") }
                    )
                }
            }

            SettingsGroupSurface {
                SettingsRow(
                    icon = AppIcons.CalendarMonth,
                    title = "Financial Year",
                    subtitle = "Financial Year $fyDisplayLabel",
                    isTablet = isTablet,
                    onClick = { onSelect("FY") }
                )
            }

            SettingsGroupSurface {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = rowHPad, vertical = rowVPad),
                        horizontalArrangement = Arrangement.spacedBy(rowIconGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = isDarkMode,
                            transitionSpec = {
                                (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith
                                        (scaleOut(targetScale = 0.6f) + fadeOut())
                            },
                            label = "darkModeIcon"
                        ) { dark ->
                            Icon(
                                imageVector = if (dark) AppIcons.Sun else AppIcons.Moon,
                                contentDescription = null,
                                tint = AppColors.textSecondary,
                                modifier = Modifier.size(rowIconSize)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedContent(
                                targetState = isDarkMode,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "darkModeLabel"
                            ) { dark ->
                                Text(
                                    text = if (dark) "Light Mode" else "Dark Mode",
                                    fontSize = rowTitleSize,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.textPrimary
                                )
                            }
                            Text(
                                text = if (isDarkMode) "Dark theme on" else "Light theme on",
                                fontSize = rowSubtitleSize,
                                color = AppColors.textSecondary
                            )
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = onDarkModeChange,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                ThemeRevealState.origin =
                                    coords.positionInWindow() +
                                            Offset(coords.size.width / 2f, coords.size.height / 2f)
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = AppColors.primary,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Surface.sectionHeaderBg,
                                uncheckedThumbColor = AppColors.textPrimary,
                                uncheckedBorderColor = Surface.cardBorder
                            )
                        )
                    }
                    HorizontalDivider(
                        color = AppColors.divider,
                        modifier = Modifier.padding(horizontal = rowHPad)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = rowHPad, vertical = rowVPad),
                        horizontalArrangement = Arrangement.spacedBy(rowIconGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.ChartLine,
                            contentDescription = null,
                            tint = AppColors.textSecondary,
                            modifier = Modifier.size(rowIconSize)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Animations",
                                fontSize = rowTitleSize,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                            Text(
                                text = if (MotionSettings.immersive) "Immersive motion" else "Basic fades only",
                                fontSize = rowSubtitleSize,
                                color = AppColors.textSecondary
                            )
                        }
                        Switch(
                            checked = MotionSettings.immersive,
                            onCheckedChange = { enabled ->
                                MotionSettings.immersive = enabled
                                context.getSharedPreferences("motion_prefs", Context.MODE_PRIVATE)
                                    .edit().putBoolean("immersive_animations", enabled).apply()
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = AppColors.primary,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Surface.sectionHeaderBg,
                                uncheckedThumbColor = AppColors.textPrimary,
                                uncheckedBorderColor = Surface.cardBorder
                            )
                        )
                    }
                    // App Lock disabled for now: row + PIN dialog hidden,
                    // code kept intact below for later re-enabling.
                    val appLockUiEnabled = false
                    if (appLockUiEnabled) {
                        HorizontalDivider(
                            color = AppColors.divider,
                            modifier = Modifier.padding(horizontal = rowHPad)
                        )
                    var appLockEnabled by remember { mutableStateOf(false) }
                    var showSetPinDialog by remember { mutableStateOf(false) }
                    var pinDialogIsDisable by remember { mutableStateOf(false) }
                    var pinInput by remember { mutableStateOf("") }
                    var pinConfirmInput by remember { mutableStateOf("") }
                    var pinError by remember { mutableStateOf<String?>(null) }
                    val appLockScope = rememberCoroutineScope()
                    LaunchedEffect(context) {
                        appLockEnabled = AppPreferences.getAppLockPinHash(context) != null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = rowHPad, vertical = rowVPad),
                        horizontalArrangement = Arrangement.spacedBy(rowIconGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Lock,
                            contentDescription = null,
                            tint = AppColors.textSecondary,
                            modifier = Modifier.size(rowIconSize)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "App Lock PIN",
                                fontSize = rowTitleSize,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                            Text(
                                text = if (appLockEnabled) "PIN required on launch" else "Off — anyone with phone sees books",
                                fontSize = rowSubtitleSize,
                                color = AppColors.textSecondary
                            )
                        }
                        Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { enable ->
                                pinInput = ""
                                pinConfirmInput = ""
                                pinError = null
                                pinDialogIsDisable = !enable
                                showSetPinDialog = true
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = AppColors.primary,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Surface.sectionHeaderBg,
                                uncheckedThumbColor = AppColors.textPrimary,
                                uncheckedBorderColor = Surface.cardBorder
                            )
                        )
                    }
                    if (showSetPinDialog) {
                        AlertDialog(
                            onDismissRequest = { showSetPinDialog = false },
                            title = { Text(if (pinDialogIsDisable) "Disable App Lock" else "Set App Lock PIN") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (pinDialogIsDisable) {
                                            "Enter your current PIN to turn App Lock off."
                                        } else {
                                            "Enter a 4 to 8 digit PIN to lock Mavo on startup."
                                        },
                                        fontSize = 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                    MavoTextField(
                                        value = pinInput,
                                        onValueChange = {
                                            pinInput = it.filter(Char::isDigit).take(8)
                                            pinError = null
                                        },
                                        label = "PIN",
                                        singleLine = true,
                                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                            keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                        ),
                                        isError = pinError != null,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!pinDialogIsDisable) {
                                        MavoTextField(
                                            value = pinConfirmInput,
                                            onValueChange = {
                                                pinConfirmInput = it.filter(Char::isDigit).take(8)
                                                pinError = null
                                            },
                                            label = "Confirm PIN",
                                            singleLine = true,
                                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                            ),
                                            isError = pinError != null,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (pinError != null) {
                                        Text(pinError!!, color = AppColors.error, fontSize = 13.sp)
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    if (pinDialogIsDisable) {
                                        appLockScope.launch {
                                            if (AppPreferences.verifyAppLockPin(
                                                    context,
                                                    pinInput
                                                )
                                            ) {
                                                AppPreferences.setAppLockPinHash(context, null)
                                                appLockEnabled = false
                                                showSetPinDialog = false
                                            } else {
                                                pinError = "Incorrect PIN"
                                            }
                                        }
                                    } else if (pinInput.length < 4) {
                                        pinError = "PIN must be at least 4 digits"
                                    } else if (pinConfirmInput != pinInput) {
                                        pinError = "PINs do not match"
                                    } else {
                                        appLockScope.launch {
                                            AppPreferences.setAppLockPin(context, pinInput)
                                            appLockEnabled = true
                                            showSetPinDialog = false
                                        }
                                    }
                                }) {
                                    Text(if (pinDialogIsDisable) "Disable Lock" else "Enable Lock")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showSetPinDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                    }
                }
            }

            SettingsGroupSurface {
                Column {
                    SettingsRow(
                        icon = AppIcons.Database,
                        title = "Data Management",
                        isTablet = isTablet,
                        onClick = { onSelect("DATA") }
                    )
                    HorizontalDivider(
                        color = AppColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsRow(
                        icon = AppIcons.Info,
                        title = "About Mavo",
                        isTablet = isTablet,
                        onClick = { onSelect("ABOUT") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    subtitle: String? = null,
    isTablet: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (isTablet) 24.dp else 16.dp,
                vertical = if (isTablet) 16.dp else 16.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppColors.textSecondary,
                modifier = Modifier.size(if (isTablet) 30.dp else 24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = if (isTablet) 20.sp else 16.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.textPrimary
            )
            if (isTablet && subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 16.sp,
                    color = AppColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = AppColors.textTertiary,
            modifier = Modifier.size(if (isTablet) 26.dp else 20.dp)
        )
    }
}

@Composable
private fun AboutPanePopup(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight * 0.9f)
                .pointerInput(Unit) { detectTapGestures { } },
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = title,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    content()
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun AboutSocialButton(
    icon: ImageVector,
    label: String,
    url: String,
    appPackage: String? = null,
    modifier: Modifier = Modifier,
    // Non-null tints only the icon (Sponsor: red heart); border/fill stay default.
    tint: Color? = null
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(ShapeTokens.pillShape)
            .background(AppColors.cardBg)
            .border(1.dp, AppColors.border, ShapeTokens.pillShape)
            .clickable {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    appPackage?.let { setPackage(it) }
                }
                try {
                    context.startActivity(appIntent)
                } catch (e: Exception) {
                    try {
                        context.startActivity(webIntent)
                    } catch (e2: Exception) {
                        Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint ?: AppColors.textPrimary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.textPrimary
        )
    }
}

/** Human-readable byte size: B / KB / MB / GB, one decimal. */
private fun formatDbSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024 -> "%.1f KB".format(Locale.US, bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(Locale.US, bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(Locale.US, bytes / (1024.0 * 1024 * 1024))
}

@Composable
private fun DataManagementContent(
    viewModel: AppViewModel,
    onExportFormat: (TransferFormat) -> Unit,
    exportEnabled: Boolean,
    importCsv: () -> Unit,
    onDeleteAllData: suspend () -> Unit,
    recordCount: Int,
    isDesktop: Boolean,
    isTablet: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sp = context.getSharedPreferences("mavo_pref", Context.MODE_PRIVATE)
    var lastBackupAt by remember { mutableStateOf(sp.getLong("last_backup_at", 0L)) }
    val restoreUri = remember { mutableStateOf<Uri?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) restoreUri.value = uri }
    val dbFile = remember {
        context.getDatabasePath("Mavo.db")
            .let { if (it.exists()) it else context.getDatabasePath("ZeroBook.db") }
    }
    // On-disk footprint incl. WAL/SHM side files (live data sits in -wal
    // until a checkpoint, so the .db file alone underreports).
    val dbSizeBytes = listOf(
        dbFile,
        File(dbFile.path + "-wal"),
        File(dbFile.path + "-shm")
    ).sumOf { if (it.exists()) it.length() else 0L }
    var showExportFormat by remember { mutableStateOf(false) }
    var showBackupFormat by remember { mutableStateOf(false) }
    var backupChoice by remember { mutableStateOf("DB") }
    var backupFormatChoice by remember { mutableStateOf(TransferFormat.EXCEL) }
    var backupPassword by remember { mutableStateOf("") }
    var pendingRestorePasswordFile by remember { mutableStateOf<File?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    val deleteState = rememberDeleteAllDataState()

    fun runDbBackup() {
        val password = backupPassword.takeIf { it.isNotBlank() }
        scope.launch(Dispatchers.IO) {
            var errorMessage: String? = null
            val result = try {
                viewModel.backupDatabase(context, password)
            } catch (e: IllegalStateException) {
                errorMessage = e.message
                null
            }
            withContext(Dispatchers.Main) {
                if (result != null) {
                    val now = System.currentTimeMillis()
                    sp.edit().putLong("last_backup_at", now).apply()
                    lastBackupAt = now
                    Toast.makeText(
                        context,
                        "Backup saved to ${result.locationLabel}",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        errorMessage ?: "Backup failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = AppIcons.Back,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Data Management",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            }
            val profileDetailScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(profileDetailScroll)
                    .verticalFadeEdges(
                        profileDetailScroll,
                        topFadeHeight = 48.dp,
                        bottomFadeHeight = 48.dp
                    )
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                ZbCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AppColors.borderLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Database,
                                contentDescription = null,
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Local database",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.textPrimary
                            )
                            Text(
                                text = "$recordCount records · ${formatDbSize(dbSizeBytes)}",
                                fontSize = 13.sp,
                                color = AppColors.textSecondary
                            )
                            Text(
                                text = if (lastBackupAt > 0L) {
                                    "Last backup " + DateUtils.getRelativeTimeSpanString(
                                        lastBackupAt,
                                        System.currentTimeMillis(),
                                        DateUtils.MINUTE_IN_MILLIS
                                    )
                                } else {
                                    "Last backup: Never"
                                },
                                fontSize = 13.sp,
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ZbCard(contentPadding = 0) {
                    SettingsRow(
                        icon = AppIcons.Download,
                        title = "Backup now",
                        subtitle = "Database backup (.zip), Excel or CSV copy",
                        isTablet = isTablet,
                        onClick = { showBackupFormat = true }
                    )
                    HorizontalDivider(
                        color = AppColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsRow(
                        icon = AppIcons.Upload,
                        title = "Restore from backup",
                        subtitle = "Overwrites current data",
                        isTablet = isTablet,
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                ZbCard(contentPadding = 0) {
                    SettingsRow(
                        icon = AppIcons.Description,
                        title = "Export as CSV / Excel",
                        subtitle = if (exportEnabled) {
                            "Vouchers, items, parties, stock, ledgers and reports"
                        } else {
                            "Waiting for database tables to load..."
                        },
                        isTablet = isTablet,
                        onClick = {
                            if (exportEnabled) {
                                showExportFormat = true
                            } else {
                                Toast.makeText(
                                    context,
                                    "Please wait until data finishes loading before exporting.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                    HorizontalDivider(
                        color = AppColors.divider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsRow(
                        icon = AppIcons.Description,
                        title = "Import from CSV / Excel",
                        subtitle = "Adds records, merging duplicates; never deletes existing data",
                        isTablet = isTablet,
                        onClick = importCsv
                    )
                }

                val crashLogCount = remember(context) { CrashLogger.listLogs(context).size }
                if (crashLogCount > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ZbCard(contentPadding = 0) {
                        SettingsRow(
                            icon = AppIcons.Warning,
                            title = "Export crash logs",
                            subtitle = "$crashLogCount local crash log(s) saved",
                            isTablet = isTablet,
                            onClick = {
                                if (!CrashLogger.shareLatestLog(context)) {
                                    Toast.makeText(
                                        context,
                                        "No crash logs available.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                DeleteAllDataCard(
                    state = deleteState,
                    onDelete = onDeleteAllData,
                    hasData = { viewModel.hasBusinessData() }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        fun handleRestoreResult(ok: Boolean) {
            if (ok) {
                Toast.makeText(
                    context,
                    "Backup restored. Restarting Mavo...",
                    Toast.LENGTH_SHORT
                ).show()
                val launchIntent = context.packageManager
                    .getLaunchIntentForPackage(context.packageName)
                val component = launchIntent?.component
                if (component != null) {
                    context.startActivity(Intent.makeRestartActivityTask(component))
                    Runtime.getRuntime().exit(0)
                }
            } else {
                Toast.makeText(context, "Restore failed", Toast.LENGTH_LONG).show()
            }
        }

        pendingRestorePasswordFile?.let { encryptedFile ->
            AlertDialog(
                onDismissRequest = {
                    encryptedFile.delete()
                    pendingRestorePasswordFile = null
                    restorePassword = ""
                },
                containerColor = AppColors.cardBg,
                title = { Text("Encrypted backup", color = AppColors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "This backup is password-protected. Enter its password to restore.",
                            color = AppColors.textSecondary,
                            fontSize = 13.sp
                        )
                        MavoTextField(
                            value = restorePassword,
                            onValueChange = { restorePassword = it },
                            label = "Backup password",
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val fileToRestore = encryptedFile
                        val password = restorePassword
                        pendingRestorePasswordFile = null
                        restorePassword = ""
                        scope.launch(Dispatchers.IO) {
                            val ok = try {
                                viewModel.restoreDatabase(context, fileToRestore, password)
                            } finally {
                                fileToRestore.delete()
                            }
                            withContext(Dispatchers.Main) { handleRestoreResult(ok) }
                        }
                    }) { Text("Restore") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        encryptedFile.delete()
                        pendingRestorePasswordFile = null
                        restorePassword = ""
                    }) { Text("Cancel") }
                }
            )
        }

        val pendingUri = restoreUri.value
        if (pendingUri != null) {
            val restoreBody: @Composable () -> Unit = {
                Text(
                    "This overwrites all current data with the selected backup. " +
                            "Restart Mavo afterwards to load the restored database."
                )
            }
            val restoreConfirm: @Composable () -> Unit = {
                Button(onClick = {
                    restoreUri.value = null
                    scope.launch(Dispatchers.IO) {
                        val tmpFile = File(
                            context.cacheDir,
                            "restore_${System.currentTimeMillis()}.db"
                        )
                        val copiedOk = runCatching {
                            context.contentResolver.openInputStream(pendingUri)?.use { src ->
                                tmpFile.outputStream().use { dst -> src.copyTo(dst) }
                                true
                            } ?: false
                        }.getOrDefault(false)
                        if (!copiedOk) tmpFile.delete()
                        val effectiveFile = tmpFile.takeIf { copiedOk }
                        if (effectiveFile != null && isEncryptedBackupFile(effectiveFile)) {
                            withContext(Dispatchers.Main) {
                                pendingRestorePasswordFile = effectiveFile
                                restorePassword = ""
                            }
                            return@launch
                        }
                        val ok = try {
                            effectiveFile != null && viewModel.restoreDatabase(
                                context,
                                effectiveFile
                            )
                        } finally {
                            effectiveFile?.delete()
                        }
                        withContext(Dispatchers.Main) { handleRestoreResult(ok) }
                    }
                }) {
                    Text("Restore")
                }
            }
            val restoreDismiss: @Composable () -> Unit = {
                TextButton(onClick = { restoreUri.value = null }) {
                    Text("Cancel")
                }
            }
            if (isDesktop) {
                PaneDialog(
                    title = "Restore backup?",
                    onDismiss = { restoreUri.value = null },
                    content = restoreBody,
                    confirmButton = restoreConfirm,
                    dismissButton = restoreDismiss
                )
            } else {
                AlertDialog(
                    onDismissRequest = { restoreUri.value = null },
                    title = { Text("Restore backup?") },
                    text = { restoreBody() },
                    confirmButton = { restoreConfirm() },
                    dismissButton = { restoreDismiss() }
                )
            }
        }

        if (showExportFormat) {
            ExportFormatDialog(
                title = "Export data",
                subtitle = "Vouchers, items, parties, stock, ledgers and reports",
                onDismiss = { showExportFormat = false },
                onChoose = { format -> showExportFormat = false; onExportFormat(format) },
                inPane = isDesktop
            )
        }

        if (showBackupFormat) {
            val backupBody: @Composable () -> Unit = {
                Column {
                    Text("Choose backup format")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Warning: Backups contain unencrypted financial and customer records. Store and share them securely.",
                        fontSize = 13.sp,
                        color = AppColors.warning
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    listOf(
                        "DB" to "Full database backup (.zip) — database + attachments",
                        "EXCEL" to "Excel workbook (.xlsx)",
                        "CSV" to "CSV files (.csv)"
                    ).forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = backupChoice == key,
                                onClick = {
                                    backupChoice = key
                                    if (key == "EXCEL") backupFormatChoice = TransferFormat.EXCEL
                                    if (key == "CSV") backupFormatChoice = TransferFormat.CSV
                                }
                            )
                            Text(label)
                        }
                    }
                    if (backupChoice == "DB") {
                        Spacer(modifier = Modifier.height(16.dp))
                        MavoTextField(
                            value = backupPassword,
                            onValueChange = { backupPassword = it },
                            label = "Backup password (optional)",
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "If set, the backup is encrypted and needs this password to restore.",
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
            }
            val backupConfirm: @Composable () -> Unit = {
                Button(onClick = {
                    showBackupFormat = false
                    if (backupChoice == "DB") runDbBackup() else onExportFormat(backupFormatChoice)
                }) { Text("Backup") }
            }
            val backupDismiss: @Composable () -> Unit = {
                TextButton(onClick = { showBackupFormat = false }) { Text("Cancel") }
            }
            if (isDesktop) {
                PaneDialog(
                    title = "Backup now",
                    onDismiss = { showBackupFormat = false },
                    content = backupBody,
                    confirmButton = backupConfirm,
                    dismissButton = backupDismiss
                )
            } else {
                AlertDialog(
                    onDismissRequest = { showBackupFormat = false },
                    title = { Text("Backup now") },
                    text = { backupBody() },
                    confirmButton = { backupConfirm() },
                    dismissButton = { backupDismiss() }
                )
            }
        }

        DeleteAllDataDialogs(
            state = deleteState,
            onBackup = { showBackupFormat = true },
            inPane = isDesktop
        )
    }
}
