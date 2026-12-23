package com.mavo.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.services.TransferParsing
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.Badge
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.Lime
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.NumericFontFamily
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.Semantic
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.lazyListScrollbar
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.rememberBoundedListScrollBlocker
import com.mavo.app.ui.rememberPremiumMotionPrefs
import com.mavo.app.ui.rememberTableExporter
import com.mavo.app.ui.screenSwapTransition
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import java.util.Calendar
import java.util.Locale

/**
 * Dispatcher router for ReportsScreen.
 * Delegates to [ReportsScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    modifier: Modifier = Modifier,
    navigateToLedgerBooks: () -> Unit,
    navigateToExpenses: () -> Unit = {},
    navigateToIncomes: () -> Unit = {},
    navigateToNewVoucher: (String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    ReportsScreenContent(
        viewModel = viewModel,
        // Tablet reports are a full-screen hub -> full-screen report flow
        // (insight-card grid), never the two-pane desktop layout.
        isDesktop = isDesktop && !isTablet,
        isTablet = isTablet,
        modifier = modifier,
        navigateToLedgerBooks = navigateToLedgerBooks,
        navigateToExpenses = navigateToExpenses,
        navigateToIncomes = navigateToIncomes,
        navigateToNewVoucher = navigateToNewVoucher,
        onNavigateBack = onNavigateBack
    )
}

private data class DesktopReportMenuItem(
    val type: String,
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * Subheading under a report title. Statement reports show the financial
 * year; list-style reports (receivables, payables, stock) show only the
 * heading. No "Mavo •" prefix.
 */
private fun reportSubtitle(report: String, financialYear: String): String? = when (report) {
    "RECEIVABLES", "PAYABLES", "STOCK" -> null
    else -> "Financial Year $financialYear"
}

internal data class FinancialReportSnapshot(
    val ledgerBalances: Map<String, Double>,
    val debtorsList: List<Pair<Party, Double>>,
    val creditorsList: List<Pair<Party, Double>>,
    val currentStockValue: Double,
    val openingStockValue: Double,
    val salesAccountSigned: Double,
    val salesReturnSigned: Double,
    val salesRevenue: Double,
    val purchaseAccountSigned: Double,
    val purchaseReturnSigned: Double,
    val purchasesCost: Double,
    val cgstPayRaw: Double,
    val sgstPayRaw: Double,
    val igstPayRaw: Double,
    val cgstRec: Double,
    val sgstRec: Double,
    val igstRec: Double,
    val outputTaxTotal: Double,
    val inputTaxCredit: Double,
    val netGstPayable: Double,
    val roundOffValue: Double,
    val expenseEntries: List<Map.Entry<String, Double>>,
    val indirectExpenses: Double,
    val indirectIncomeEntries: List<Map.Entry<String, Double>>,
    val indirectIncomes: Double,
    val otherLedgerEntries: List<Map.Entry<String, Double>>,
    val grossProfit: Double,
    val netProfit: Double,
    val capitalSigned: Double,
    val capitalCr: Double,
    val cashVal: Double,
    val bankVal: Double,
    val totalDebtors: Double,
    val totalCreditors: Double,
    val assetsDuties: Double,
    val liabilitiesDuties: Double,
    val totalAssets: Double,
    val balancingCapitalEquity: Double,
    val otherPositiveAssets: Double = 0.0,
    val otherNegativeLiabilities: Double = 0.0
)

private val STANDARD_REPORT_HEADS = setOf(
    "Cash", "Bank",
    "Sales Account", "Sales Return Account", "Sales Return",
    "Purchase Account", "Purchase Return Account", "Purchase Return",
    "CGST Payable", "SGST Payable", "IGST Payable",
    "CGST Receivable", "SGST Receivable", "IGST Receivable",
    "Round Off Account", "Capital Account"
)

internal fun computeFinancialReportSnapshot(
    parties: List<Party>,
    ledgerEntries: List<LedgerEntry>,
    products: List<Product>,
    ledgerAccounts: List<com.mavo.app.data.LedgerAccount> = emptyList()
): FinancialReportSnapshot {
    val balances = mutableMapOf<String, Double>()
    STANDARD_REPORT_HEADS.forEach { balances[it] = 0.0 }

    val accountsByName = ledgerAccounts.associateBy { it.name }
    ledgerAccounts.forEach { acc ->
        if (acc.isParty == 0) {
            val opening = if (acc.balanceType == "DR") acc.openingBalance else -acc.openingBalance
            balances[acc.name] = (balances[acc.name] ?: 0.0) + opening
        }
    }

    val validPartyIds = parties.map { it.id }.toSet()
    val unambiguousLegacyHeadToId = parties
        .groupBy { "Party: ${it.name}" }
        .filterValues { it.size == 1 }
        .mapValues { (_, list) -> list.first().id }
    val partyBalancesById = mutableMapOf<String, Double>()
    parties.forEach { p ->
        partyBalancesById[p.id] = if (p.balanceType == "DR") p.openingBalance else -p.openingBalance
    }

    ledgerEntries.forEach { entry ->
        val change = entry.debit - entry.credit
        val resolvedPartyId = when {
            entry.partyId != null && entry.partyId in validPartyIds -> entry.partyId
            entry.partyId == null && entry.accountHead.startsWith("Party:") ->
                unambiguousLegacyHeadToId[entry.accountHead]

            else -> null
        }
        if (resolvedPartyId != null) {
            partyBalancesById[resolvedPartyId] =
                (partyBalancesById[resolvedPartyId] ?: 0.0) + change
        } else if (!entry.accountHead.startsWith("Party:")) {
            balances[entry.accountHead] = (balances[entry.accountHead] ?: 0.0) + change
        }
    }

    val debtors = mutableListOf<Pair<Party, Double>>()
    val creditors = mutableListOf<Pair<Party, Double>>()
    parties.forEach { p ->
        val bal = partyBalancesById[p.id] ?: 0.0
        if (bal > 0.0) debtors.add(p to bal)
        else if (bal < 0.0) creditors.add(p to kotlin.math.abs(bal))
    }

    val currentStockValue = products.sumOf { it.currentStock * it.purchaseRate }
    val openingStockValue = products.sumOf { it.openingStock * it.purchaseRate }

    val salesAccountSigned = balances["Sales Account"] ?: 0.0
    // Posting uses "Sales Return"; older/imported heads may use "... Account".
    val salesReturnSigned = (balances["Sales Return"] ?: 0.0) +
            (balances["Sales Return Account"] ?: 0.0)
    val salesRevenue = -(salesAccountSigned + salesReturnSigned)

    val purchaseAccountSigned = balances["Purchase Account"] ?: 0.0
    val purchaseReturnSigned = (balances["Purchase Return"] ?: 0.0) +
            (balances["Purchase Return Account"] ?: 0.0)
    val purchasesCost = purchaseAccountSigned + purchaseReturnSigned

    val cgstPayRaw = balances["CGST Payable"] ?: 0.0
    val sgstPayRaw = balances["SGST Payable"] ?: 0.0
    val igstPayRaw = balances["IGST Payable"] ?: 0.0

    val cgstRec = balances["CGST Receivable"] ?: 0.0
    val sgstRec = balances["SGST Receivable"] ?: 0.0
    val igstRec = balances["IGST Receivable"] ?: 0.0

    val outputTaxTotal = -(cgstPayRaw + sgstPayRaw + igstPayRaw)
    val inputTaxCredit = cgstRec + sgstRec + igstRec
    val netGstPayable = outputTaxTotal - inputTaxCredit

    val roundOffValue = balances["Round Off Account"] ?: 0.0

    val isExpenseHead: (String) -> Boolean = { key ->
        key.endsWith(" Expense Account") ||
                key == "Petty Cash Expenses" ||
                key == "Additional Charges" ||
                accountsByName[key]?.groupName?.contains("Expense", ignoreCase = true) == true
    }
    val isIndirectIncomeHead: (String) -> Boolean = { key ->
        key == "Indirect Income" ||
                key == "Additional Charges Income" ||
                key.endsWith(" Income Account") ||
                accountsByName[key]?.groupName?.contains("Income", ignoreCase = true) == true
    }

    val expenseEntries = balances.entries
        // Round Off is reported separately below; its account is grouped under
        // Indirect Expenses, so including it here would count it twice.
        .filter {
            it.key != "Round Off Account" && isExpenseHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }
    val indirectIncomeEntries = balances.entries
        .filter { !isExpenseHead(it.key) && isIndirectIncomeHead(it.key) && kotlin.math.abs(it.value) > 0.005 }
    val otherLedgerEntries = balances.entries
        .filter {
            it.key !in STANDARD_REPORT_HEADS &&
                    !isExpenseHead(it.key) &&
                    !isIndirectIncomeHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }

    val indirectExpenses = expenseEntries.sumOf { it.value }
    val indirectIncomes = indirectIncomeEntries.sumOf { -it.value }

    val tradingDebit = purchasesCost + openingStockValue
    val tradingCredit = salesRevenue + currentStockValue
    val grossProfit = tradingCredit - tradingDebit
    val netProfit = grossProfit + indirectIncomes - indirectExpenses - roundOffValue

    // Party openings already appear as debtors/creditors below; folding them
    // into capital as well would count the same money twice.
    val capitalSigned = balances["Capital Account"] ?: 0.0
    val capitalCr = -capitalSigned

    val cashVal = balances["Cash"] ?: 0.0
    val bankVal = balances["Bank"] ?: 0.0
    val totalDebtors = debtors.sumOf { it.second }
    val totalCreditors = creditors.sumOf { it.second }
    val otherPositiveAssets = otherLedgerEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val otherNegativeLiabilities =
        otherLedgerEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val assetsDuties = if (netGstPayable < 0.0) -netGstPayable else 0.0
    val liabilitiesDuties = if (netGstPayable > 0.0) netGstPayable else 0.0
    val totalAssets =
        cashVal + bankVal + totalDebtors + currentStockValue + assetsDuties + otherPositiveAssets

    return FinancialReportSnapshot(
        ledgerBalances = balances,
        debtorsList = debtors.sortedByDescending { it.second },
        creditorsList = creditors.sortedByDescending { it.second },
        currentStockValue = currentStockValue,
        openingStockValue = openingStockValue,
        salesAccountSigned = salesAccountSigned,
        salesReturnSigned = salesReturnSigned,
        salesRevenue = salesRevenue,
        purchaseAccountSigned = purchaseAccountSigned,
        purchaseReturnSigned = purchaseReturnSigned,
        purchasesCost = purchasesCost,
        cgstPayRaw = cgstPayRaw,
        sgstPayRaw = sgstPayRaw,
        igstPayRaw = igstPayRaw,
        cgstRec = cgstRec,
        sgstRec = sgstRec,
        igstRec = igstRec,
        outputTaxTotal = outputTaxTotal,
        inputTaxCredit = inputTaxCredit,
        netGstPayable = netGstPayable,
        roundOffValue = roundOffValue,
        expenseEntries = expenseEntries,
        indirectExpenses = indirectExpenses,
        indirectIncomeEntries = indirectIncomeEntries,
        indirectIncomes = indirectIncomes,
        otherLedgerEntries = otherLedgerEntries,
        grossProfit = grossProfit,
        netProfit = netProfit,
        capitalSigned = capitalSigned,
        capitalCr = capitalCr,
        cashVal = cashVal,
        bankVal = bankVal,
        totalDebtors = totalDebtors,
        totalCreditors = totalCreditors,
        assetsDuties = assetsDuties,
        liabilitiesDuties = liabilitiesDuties,
        totalAssets = totalAssets,
        balancingCapitalEquity = capitalCr,
        otherPositiveAssets = otherPositiveAssets,
        otherNegativeLiabilities = otherNegativeLiabilities
    )
}

@Composable
private fun ReportDetailHost(
    report: String,
    snapshot: FinancialReportSnapshot,
    profile: BusinessProfile?,
    context: Context,
    vouchers: List<Voucher>,
    parties: List<Party>,
    products: List<Product>,
    viewModel: AppViewModel,
    navigateToNewVoucher: (String?) -> Unit
) {
    when (report) {
        "TRIAL" -> TrialBalanceView(snapshot = snapshot)
        "PL" -> TradingAndPLView(snapshot = snapshot)
        "BALANCE" -> BalanceSheetView(
            cashVal = snapshot.cashVal,
            bankVal = snapshot.bankVal,
            totalDebtors = snapshot.totalDebtors,
            closingStockVal = snapshot.currentStockValue,
            totalCreditors = snapshot.totalCreditors,
            liabilitiesDuties = snapshot.liabilitiesDuties,
            assetsDuties = snapshot.assetsDuties,
            balancingCapital = snapshot.balancingCapitalEquity,
            netProfit = snapshot.netProfit,
            totalAssets = snapshot.totalAssets,
            otherPositiveAssets = snapshot.otherPositiveAssets,
            otherNegativeLiabilities = snapshot.otherNegativeLiabilities,
            openingStockValue = snapshot.openingStockValue
        )

        "GST" -> GSTSummaryView(
            cgstPay = -snapshot.cgstPayRaw,
            sgstPay = -snapshot.sgstPayRaw,
            igstPay = -snapshot.igstPayRaw,
            cgstRec = snapshot.cgstRec,
            sgstRec = snapshot.sgstRec,
            igstRec = snapshot.igstRec,
            outputTotal = snapshot.outputTaxTotal,
            inputTotal = snapshot.inputTaxCredit,
            netPayable = snapshot.netGstPayable
        )

        "RECEIVABLES" -> {
            var mSelectedTab by remember { mutableStateOf("BILLS") }
            val billsReceivableReadState by viewModel.billsReceivableUiState.collectAsState()
            val billsReceivable = billsReceivableReadState.valueOrEmpty()
            val billsReceivableError = billsReceivableReadState as? UiLoadState.Error<*>

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val receivablesTabsShape = RoundedCornerShape(16.dp)
                val selectedTabIndex = if (mSelectedTab == "PARTIES") 0 else 1
                SecondaryTabRow(
                    selectedTabIndex,
                    Modifier
                        .fillMaxWidth()
                        .clip(receivablesTabsShape)
                        .border(1.dp, AppColors.border, receivablesTabsShape),
                    AppColors.cardBg,
                    // Black labels (not the theme green) on both options.
                    AppColors.textPrimary,
                    @Composable {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(selectedTabIndex)
                        )
                    },
                    {},
                    {
                        Tab(
                            selected = mSelectedTab == "PARTIES",
                            onClick = { mSelectedTab = "PARTIES" },
                            text = {
                                Text(
                                    "By Customers",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AppColors.textPrimary
                                )
                            }
                        )
                        Tab(
                            selected = mSelectedTab == "BILLS",
                            onClick = { mSelectedTab = "BILLS" },
                            text = {
                                Text(
                                    "Bill-wise Outstanding",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AppColors.textPrimary
                                )
                            }
                        )
                    })

                if (billsReceivableError?.hasCachedValue == true) {
                    UiLoadStateNotice(billsReceivableReadState, viewModel::retryFailedReads)
                }
                if (mSelectedTab == "PARTIES") {
                    DebtorsRemindersView(
                        debtors = snapshot.debtorsList,
                        profile = profile,
                        context = context
                    )
                } else if (billsReceivableReadState.blocksContent()) {
                    UiLoadStateNotice(billsReceivableReadState, viewModel::retryFailedReads)
                } else {
                    AgedBillsListView(
                        bills = billsReceivable,
                        parties = parties,
                        viewModel = viewModel,
                        navigateToNewVoucher = navigateToNewVoucher
                    )
                }
            }
        }

        "PAYABLES" -> PayablesReportView(
            vouchers = vouchers,
            parties = parties,
            creditors = snapshot.creditorsList,
            navigateToNewVoucher = navigateToNewVoucher,
            viewModel = viewModel
        )

        "STOCK" -> StockReportScreen(products = products)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreenContent(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier,
    navigateToLedgerBooks: () -> Unit,
    navigateToExpenses: () -> Unit = {},
    navigateToIncomes: () -> Unit = {},
    navigateToNewVoucher: (String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val profile by viewModel.profile.collectAsState()
    // GST surfaces only exist for GST-registered businesses (GSTIN saved).
    val showGstReport = profile?.gstin?.isNotBlank() == true
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsState()
    val partiesReadState by viewModel.partiesUiState.collectAsState()
    val productsReadState by viewModel.productsUiState.collectAsState()
    val vouchersReadState by viewModel.vouchersUiState.collectAsState()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val parties = partiesReadState.valueOrEmpty()
    val products = productsReadState.valueOrEmpty()
    val vouchers = vouchersReadState.valueOrEmpty()
    val financialYear by viewModel.financialYear.collectAsState()

    var activeReport by remember { mutableStateOf(if (isDesktop) "TRIAL" else "MENU") }
    val motionPrefs = rememberPremiumMotionPrefs()

    BackHandler(enabled = !isDesktop && activeReport != "MENU") {
        activeReport = "MENU"
    }

    val context = LocalContext.current

    val snapshot = remember(ledgerEntries, parties, products, ledgerAccounts) {
        computeFinancialReportSnapshot(parties, ledgerEntries, products, ledgerAccounts)
    }
    val ledgerBalances = snapshot.ledgerBalances
    val debtorsList = snapshot.debtorsList
    val creditorsList = snapshot.creditorsList
    val currentStockValue = snapshot.currentStockValue
    val salesRevenue = snapshot.salesRevenue
    val purchasesCost = snapshot.purchasesCost
    val netProfit = snapshot.netProfit
    val totalDebtors = snapshot.totalDebtors
    val totalCreditors = snapshot.totalCreditors
    val assetsDuties = snapshot.assetsDuties
    val liabilitiesDuties = snapshot.liabilitiesDuties
    val totalAssets = snapshot.totalAssets
    val balancingCapitalEquity = snapshot.balancingCapitalEquity
    val cashVal = snapshot.cashVal
    val bankVal = snapshot.bankVal

    val reportReadStates = listOf(
        ledgerEntriesReadState,
        partiesReadState,
        productsReadState,
        vouchersReadState
    )
    // Vouchers only feed the Payables report (and menu sparklines); a voucher
    // read failure must not blank Trial Balance / P&L / Balance Sheet / GST.
    val blockingReadStates = listOf(
        ledgerEntriesReadState,
        partiesReadState,
        productsReadState
    ).filter { it.blocksContent() } + if (activeReport == "PAYABLES" &&
        vouchersReadState.blocksContent()
    ) {
        listOf(vouchersReadState)
    } else {
        emptyList()
    }
    if (blockingReadStates.isNotEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            blockingReadStates.forEach { state ->
                UiLoadStateNotice(state, viewModel::retryFailedReads)
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        reportReadStates.filterIsInstance<UiLoadState.Error<*>>()
            .filter { it.hasCachedValue }
            .forEach { state ->
                UiLoadStateNotice(state, viewModel::retryFailedReads)
            }
        Box(modifier = Modifier.weight(1f)) {
            if (isDesktop) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left menu pane
                    Box(modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight()) {
                        Scaffold(
                            containerColor = AppColors.screenBg,
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            "Regulatory Financial Books",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.cardBg)
                                )
                            }
                        ) { innerPadding ->
                            val menuScroll = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(AppColors.screenBg)
                                    .verticalScroll(menuScroll)
                                    .verticalFadeEdges(menuScroll)
                                    .padding(innerPadding)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (!isTablet) {
                                    Text(
                                        text = "Reports Menu ($financialYear)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.textSecondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                AppColors.sectionHeaderBg,
                                                RoundedCornerShape(16.dp)
                                            )
                                            .padding(horizontal = 16.dp, vertical = 16.dp)
                                    )
                                }

                                val desktopReportsList = listOf(
                                    DesktopReportMenuItem(
                                        "TRIAL",
                                        "Trial Balance",
                                        "Interactive Net Debits & Credits verification",
                                        AppIcons.Bank
                                    ),
                                    DesktopReportMenuItem(
                                        "PL",
                                        "Profit & Loss Account",
                                        "Gross Margin & Net P&L side-by-side",
                                        AppIcons.ClipboardText
                                    ),
                                    DesktopReportMenuItem(
                                        "BALANCE",
                                        "Balance Sheet",
                                        "Real assets, liabilities & equity distribution",
                                        AppIcons.Receipt
                                    ),
                                    DesktopReportMenuItem(
                                        "GST",
                                        "GST Summary Status",
                                        "Tax output liability offset against Input credits",
                                        AppIcons.Percent
                                    ),
                                    DesktopReportMenuItem(
                                        "RECEIVABLES",
                                        "Outstanding Receivables",
                                        "Automated customer aging list & alerts",
                                        AppIcons.Sale
                                    ),
                                    DesktopReportMenuItem(
                                        "PAYABLES",
                                        "Outstanding Payables",
                                        "Supplier credit balances status",
                                        AppIcons.Purchase
                                    ),
                                    DesktopReportMenuItem(
                                        "STOCK",
                                        "Stock Report",
                                        "Current stock, low stock, and out-of-stock items",
                                        AppIcons.Items
                                    )
                                ).filter { showGstReport || it.type != "GST" }

                                desktopReportsList.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { (type, name, desc, icon) ->
                                            ReportMenuCard(
                                                title = name,
                                                description = desc,
                                                icon = icon,
                                                isSelected = activeReport == type,
                                                isTablet = isTablet,
                                                modifier = Modifier.weight(1f),
                                                onClick = { activeReport = type }
                                            )
                                        }
                                        if (rowItems.size < 2) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Detail view pane
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(8.dp)
                    ) {
                        Scaffold(
                            containerColor = AppColors.screenBg,
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Column {
                                            Text(
                                                text = when (activeReport) {
                                                    "TRIAL" -> "Trial Balance"
                                                    "PL" -> "Trading & Profit & Loss Statement"
                                                    "BALANCE" -> "Balance Sheet Statement"
                                                    "GST" -> "GST Register Summary"
                                                    "RECEIVABLES" -> "Outstanding Receivables Ledger"
                                                    "PAYABLES" -> "Outstanding Payables Ledger"
                                                    "STOCK" -> "Stock Report"
                                                    else -> activeReport
                                                },
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.textPrimary,
                                                fontSize = 16.sp
                                            )
                                            reportSubtitle(
                                                activeReport,
                                                financialYear
                                            )?.let { subtitle ->
                                                Text(
                                                    text = subtitle,
                                                    fontSize = 10.sp,
                                                    color = AppColors.textTertiary
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.cardBg)
                                )
                            }
                        ) { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(AppColors.screenBg)
                                    .padding(innerPadding)
                                    .padding(16.dp)
                            ) {
                                AnimatedContent(
                                    targetState = activeReport,
                                    transitionSpec = {
                                        screenSwapTransition(
                                            motionPrefs,
                                            forward = targetState != "MENU"
                                        )
                                    },
                                    label = "reportSwap"
                                ) { report ->
                                    ReportDetailHost(
                                        report = report,
                                        snapshot = snapshot,
                                        profile = profile,
                                        context = context,
                                        vouchers = vouchers,
                                        parties = parties,
                                        products = products,
                                        viewModel = viewModel,
                                        navigateToNewVoucher = navigateToNewVoucher
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (activeReport == "MENU") {
                    Scaffold(
                        containerColor = AppColors.screenBg
                    ) { innerPadding ->
                        MinimalReportsMenuContent(
                            isTablet = isTablet,
                            showGstReport = showGstReport,
                            onSelectReport = { activeReport = it },
                            navigateToLedgerBooks = navigateToLedgerBooks,
                            navigateToExpenses = navigateToExpenses,
                            navigateToIncomes = navigateToIncomes,
                            onNavigateBack = onNavigateBack,
                            figures = if (isTablet) mapOf(
                                "TRIAL" to Utils.formatIndianCurrency(ledgerBalances.values.filter { it > 0 }
                                    .sum()),
                                "PL" to Utils.formatIndianCurrency(netProfit),
                                "BALANCE" to Utils.formatIndianCurrency(totalAssets),
                                "GST" to Utils.formatIndianCurrency(snapshot.netGstPayable),
                                "RECEIVABLES" to Utils.formatIndianCurrency(totalDebtors),
                                "PAYABLES" to Utils.formatIndianCurrency(totalCreditors),
                                "STOCK" to Utils.formatIndianCurrency(currentStockValue),
                                "LEDGER" to "${ledgerBalances.size} accounts",
                                "EXPENSES" to Utils.formatIndianCurrency(snapshot.indirectExpenses),
                                "INCOME" to Utils.formatIndianCurrency(snapshot.indirectIncomes)
                            ) else emptyMap(),
                            vouchers = vouchers,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                } else {
                    Scaffold(
                        containerColor = AppColors.screenBg,
                        topBar = {
                            val reportTitle = when (activeReport) {
                                "TRIAL" -> "Trial Balance"
                                "PL" -> "Trading & Profit & Loss Statement"
                                "BALANCE" -> "Balance Sheet Statement"
                                "GST" -> "GST Register Summary"
                                "RECEIVABLES" -> "Outstanding Receivables Ledger"
                                "PAYABLES" -> "Outstanding Payables Ledger"
                                "STOCK" -> "Stock Report"
                                else -> activeReport
                            }
                            if (isTablet) {
                                TopAppBar(
                                    title = {
                                        Column {
                                            Text(
                                                text = reportTitle,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.textPrimary,
                                                fontSize = 16.sp
                                            )
                                            reportSubtitle(
                                                activeReport,
                                                financialYear
                                            )?.let { subtitle ->
                                                Text(
                                                    text = subtitle,
                                                    fontSize = 10.sp,
                                                    color = AppColors.textTertiary
                                                )
                                            }
                                        }
                                    },
                                    navigationIcon = {
                                        IconButton(onClick = { activeReport = "MENU" }) {
                                            Icon(
                                                imageVector = AppIcons.Back,
                                                contentDescription = "Back",
                                                tint = AppColors.textPrimary
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.cardBg)
                                )
                            } else {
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
                                        onClick = { activeReport = "MENU" }
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = reportTitle,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.textPrimary,
                                            fontSize = 20.sp
                                        )
                                        reportSubtitle(
                                            activeReport,
                                            financialYear
                                        )?.let { subtitle ->
                                            Text(
                                                text = subtitle,
                                                fontSize = 13.sp,
                                                color = AppColors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AppColors.screenBg)
                                .padding(innerPadding)
                                .padding(16.dp)
                        ) {
                            AnimatedContent(
                                targetState = activeReport,
                                transitionSpec = {
                                    screenSwapTransition(
                                        motionPrefs,
                                        forward = targetState != "MENU"
                                    )
                                },
                                label = "reportSwap"
                            ) { report ->
                                ReportDetailHost(
                                    report = report,
                                    snapshot = snapshot,
                                    profile = profile,
                                    context = context,
                                    vouchers = vouchers,
                                    parties = parties,
                                    products = products,
                                    viewModel = viewModel,
                                    navigateToNewVoucher = navigateToNewVoucher
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Outstanding Payables with the same two options as Receivables:
 * supplier-wise balances and bill-wise outstanding.
 */
@Composable
private fun PayablesReportView(
    vouchers: List<Voucher>,
    parties: List<Party>,
    creditors: List<Pair<Party, Double>>,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navigateToNewVoucher: (String?) -> Unit
) {
    var selectedTab by remember { mutableStateOf("BILLS") }
    val payablesTabsShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val selectedTabIndex = if (selectedTab == "SUPPLIERS") 0 else 1
        SecondaryTabRow(
            selectedTabIndex,
            Modifier
                .fillMaxWidth()
                .clip(payablesTabsShape)
                .border(1.dp, AppColors.border, payablesTabsShape),
            AppColors.cardBg,
            AppColors.textPrimary,
            @Composable {
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(selectedTabIndex)
                )
            },
            {},
            {
                Tab(
                    selected = selectedTab == "SUPPLIERS",
                    onClick = { selectedTab = "SUPPLIERS" },
                    text = {
                        Text(
                            "By Suppliers",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = AppColors.textPrimary
                        )
                    }
                )
                Tab(
                    selected = selectedTab == "BILLS",
                    onClick = { selectedTab = "BILLS" },
                    text = {
                        Text(
                            "Bill-wise Outstanding",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = AppColors.textPrimary
                        )
                    }
                )
            })

        if (selectedTab == "SUPPLIERS") {
            if (creditors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No supplier balances yet.",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
            } else {
                val creditorsListState = rememberLazyListState()
                LazyColumn(
                    state = creditorsListState,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp)
                        .verticalFadeEdges(creditorsListState)
                ) {
                    items(creditors) { (supplier, balance) ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            border = BorderStroke(1.dp, AppColors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        supplier.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AppColors.textPrimary
                                    )
                                    supplier.phone.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            it,
                                            fontSize = 10.sp,
                                            color = AppColors.textTertiary
                                        )
                                    }
                                }
                                Text(
                                    Utils.formatIndianCurrency(balance),
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.error
                                )
                            }
                        }
                    }
                }
            }
        } else {
            PayablesBillsListView(
                vouchers = vouchers,
                parties = parties,
                creditors = creditors,
                viewModel = viewModel,
                navigateToNewVoucher = navigateToNewVoucher,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PayablesBillsListView(
    vouchers: List<Voucher>,
    parties: List<Party>,
    creditors: List<Pair<Party, Double>> = emptyList(),
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navigateToNewVoucher: (String?) -> Unit
) {
    val purchaseBills = remember(vouchers) {
        vouchers
            .filter { voucher ->
                voucher.type in setOf("PURCHASE", "GOODS_RECEIPT_NOTE") &&
                        voucher.status == "POSTED" &&
                        voucher.partyId != null &&
                        voucher.outstandingAmount > 0.0
            }
            .sortedByDescending { it.date }
    }
    val partyById = remember(parties) { parties.associateBy { it.id } }
    // Supplier balances with no open bill (e.g. opening balances).
    val extraCreditors = remember(creditors, purchaseBills) {
        val billedPartyIds = purchaseBills.mapNotNull { it.partyId }.toSet()
        creditors.filter { it.first.id !in billedPartyIds }
    }

    if (purchaseBills.isEmpty() && extraCreditors.isEmpty()) {
        Box(modifier = modifier
            .fillMaxSize()
            .padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "No active supplier bills are awaiting payment.",
                fontSize = 13.sp,
                color = AppColors.textSecondary
            )
        }
    } else {
        val purchaseBillsListState = rememberLazyListState()
        LazyColumn(
            state = purchaseBillsListState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
                .verticalFadeEdges(purchaseBillsListState)
        ) {
            items(purchaseBills) { bill ->
                val party = partyById[bill.partyId]
                val outstanding = bill.outstandingAmount.coerceAtLeast(0.0)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Purchase #${bill.voucherNo}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.textPrimary
                            )
                            val isPartial = outstanding < bill.netAmount
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isPartial) AppColors.badgePartialBg else AppColors.badgePaymentBg
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isPartial) "PARTIAL" else "UNPAID",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPartial) AppColors.badgePartialText else AppColors.badgePaymentText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Text(
                            text = "Supplier: ${party?.name ?: "Unknown Supplier"}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "Bill Date: ${Utils.formatDate(bill.date)}",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                                party?.phone?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        "Phone: $it",
                                        fontSize = 10.sp,
                                        color = AppColors.textTertiary
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Original: ${Utils.formatIndianCurrency(bill.netAmount)}",
                                    fontSize = 10.sp,
                                    color = AppColors.textSecondary
                                )
                                Text(
                                    "Paid so far: ${
                                        Utils.formatIndianCurrency(
                                            (bill.netAmount - outstanding).coerceAtLeast(
                                                0.0
                                            )
                                        )
                                    }",
                                    fontSize = 10.sp,
                                    color = AppColors.textSecondary
                                )
                                Text(
                                    "Remaining: ${Utils.formatIndianCurrency(outstanding)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.error
                                )
                            }
                        }

                        HorizontalDivider(color = AppColors.border.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    viewModel.setVoucherPrefillRequest(
                                        AppViewModel.VoucherPrefillRequest(
                                            voucherType = "PAYMENT",
                                            partyId = bill.partyId,
                                            invoiceId = bill.id,
                                            amount = outstanding
                                        )
                                    )
                                    navigateToNewVoucher(null)
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pay", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (extraCreditors.isNotEmpty()) {
                item(key = "supplier_balances_header") {
                    Text(
                        "Supplier balances (incl. opening balances):",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
                items(extraCreditors) { (creditorParty, balance) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        border = BorderStroke(1.dp, AppColors.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                creditorParty.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.textPrimary
                            )
                            Text(
                                Utils.formatIndianCurrency(balance),
                                fontWeight = FontWeight.Bold,
                                color = AppColors.error
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════
// TRIAL BALANCE VIEW (Grouped, Expandable, with Subheads)
// ═══════════════════════════════════════════════════════
@Composable
internal fun TrialBalanceView(
    snapshot: FinancialReportSnapshot,
    modifier: Modifier = Modifier
) {
    val ledgerBalances = snapshot.ledgerBalances
    val debtorsList = snapshot.debtorsList
    val creditorsList = snapshot.creditorsList
    val currentStockValue = snapshot.currentStockValue
    val roundOffValue = snapshot.roundOffValue
    val salesAccountSigned = snapshot.salesAccountSigned
    val salesReturnSigned = snapshot.salesReturnSigned
    val purchaseAccountSigned = snapshot.purchaseAccountSigned
    val purchaseReturnSigned = snapshot.purchaseReturnSigned
    val cgstPayable = snapshot.cgstPayRaw
    val sgstPayable = snapshot.sgstPayRaw
    val igstPayable = snapshot.igstPayRaw
    val cgstRec = snapshot.cgstRec
    val sgstRec = snapshot.sgstRec
    val igstRec = snapshot.igstRec
    val capitalSigned = snapshot.capitalSigned
    val expenseEntries = snapshot.expenseEntries
    val indirectIncomeEntries = snapshot.indirectIncomeEntries
    val otherLedgerEntries = snapshot.otherLedgerEntries

    var expandedGroups by remember { mutableStateOf(setOf<String>()) }
    val listState = rememberScrollState()

    val toggleGroup: (String) -> Unit = { groupName ->
        expandedGroups = if (expandedGroups.contains(groupName)) {
            expandedGroups - groupName
        } else {
            expandedGroups + groupName
        }
    }

    val gstPayBalance = -(cgstPayable + sgstPayable + igstPayable)
    val cashBalance = ledgerBalances["Cash"] ?: 0.0
    val bankBalance = ledgerBalances["Bank"] ?: 0.0

    val debtorsTotal = debtorsList.sumOf { it.second }
    val creditorsTotal = creditorsList.sumOf { it.second }

    val indirectExpenseDr = expenseEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val indirectExpenseCr = expenseEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val indirectIncomeDr = indirectIncomeEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val indirectIncomeCr = indirectIncomeEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val otherDr = otherLedgerEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val otherCr = otherLedgerEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val salesDr = maxOf(salesAccountSigned, 0.0) + maxOf(salesReturnSigned, 0.0)
    val salesCr = maxOf(-salesAccountSigned, 0.0) + maxOf(-salesReturnSigned, 0.0)
    val purchaseDr = maxOf(purchaseAccountSigned, 0.0) + maxOf(purchaseReturnSigned, 0.0)
    val purchaseCr = maxOf(-purchaseAccountSigned, 0.0) + maxOf(-purchaseReturnSigned, 0.0)
    val cashBankDr = maxOf(cashBalance, 0.0) + maxOf(bankBalance, 0.0)
    val cashBankCr = maxOf(-cashBalance, 0.0) + maxOf(-bankBalance, 0.0)
    val gstRecDr = maxOf(cgstRec, 0.0) + maxOf(sgstRec, 0.0) + maxOf(igstRec, 0.0)
    val gstRecCr = maxOf(-cgstRec, 0.0) + maxOf(-sgstRec, 0.0) + maxOf(-igstRec, 0.0)
    val gstPayDr = maxOf(cgstPayable, 0.0) + maxOf(sgstPayable, 0.0) + maxOf(igstPayable, 0.0)
    val gstPayCr = maxOf(-cgstPayable, 0.0) + maxOf(-sgstPayable, 0.0) + maxOf(-igstPayable, 0.0)
    val grandDr = purchaseDr + salesDr + cashBankDr + debtorsTotal + gstRecDr +
            indirectExpenseDr + indirectIncomeDr + otherDr +
            gstPayDr +
            (if (roundOffValue > 0.0) roundOffValue else 0.0) +
            (if (capitalSigned > 0.0) capitalSigned else 0.0)
    val grandCr = salesCr + purchaseCr + cashBankCr + gstRecCr +
            indirectExpenseCr + indirectIncomeCr + otherCr +
            (if (capitalSigned < 0.0) -capitalSigned else 0.0) + creditorsTotal +
            gstPayCr +
            (if (roundOffValue < 0.0) -roundOffValue else 0.0)

    val difference = Math.abs(grandDr - grandCr)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(listState)
            .verticalFadeEdges(listState)
            .border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
            .background(AppColors.cardBg)
    ) {
        // Table Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.sectionHeaderBg)
                .padding(vertical = 16.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "PARTICULARS",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = AppColors.textPrimary,
                modifier = Modifier.weight(1.5f)
            )
            Text(
                "DEBIT DR (₹)",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = AppColors.textPrimary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
            Text(
                "CREDIT CR (₹)",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = AppColors.textPrimary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
        }

        // Expanded Group helper
        @Composable
        fun TrialGroupHeader(
            name: String,
            dr: Double,
            cr: Double,
            isExpanded: Boolean,
            modifier: Modifier = Modifier,
            onClick: () -> Unit
        ) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clickable { onClick() }
                    .padding(vertical = 16.dp, horizontal = 16.dp)
                    .background(AppColors.sectionHeaderBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isExpanded) AppIcons.ChevronDown else AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = AppColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AppColors.textPrimary,
                    modifier = Modifier.weight(1.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (dr > 0) Utils.formatIndianNumber(dr) else "-",
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (dr > 0) AppColors.debit else AppColors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
                Text(
                    text = if (cr > 0) Utils.formatIndianNumber(cr) else "-",
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (cr > 0) AppColors.credit else AppColors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
            HorizontalDivider(color = AppColors.divider)
        }

        @Composable
        fun TrialLedgerRow(
            name: String,
            balance: Double,
            isDr: Boolean,
            paddingLeft: Int = 24,
            rowIndex: Int = 0,
            modifier: Modifier = Modifier
        ) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .background(if (rowIndex % 2 == 0) AppColors.tableRowEven else AppColors.tableRowOdd)
                    .padding(vertical = 8.dp, horizontal = 16.dp)
                    .padding(start = paddingLeft.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 10.sp,
                    color = AppColors.textPrimary,
                    modifier = Modifier.weight(1.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isDr) Utils.formatIndianNumber(balance) else "-",
                    fontFamily = NumericFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.debit,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
                Text(
                    text = if (!isDr) Utils.formatIndianNumber(balance) else "-",
                    fontFamily = NumericFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.credit,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
            HorizontalDivider(color = AppColors.divider)
        }

        // 1. CAPITAL ACCOUNT GROUP
        val isCapExpanded = expandedGroups.contains("CAPITAL")
        TrialGroupHeader(
            "Capital Account",
            dr = if (capitalSigned > 0.0) capitalSigned else 0.0,
            cr = if (capitalSigned < 0.0) -capitalSigned else 0.0,
            isExpanded = isCapExpanded,
            onClick = { toggleGroup("CAPITAL") }
        )
        if (isCapExpanded) {
            TrialLedgerRow(
                "Proprietor Capital (incl. opening balances)",
                kotlin.math.abs(capitalSigned),
                isDr = capitalSigned > 0.0
            )
        }

        // 2. SUNDRY CREDITORS GROUP
        val isCredsExpanded = expandedGroups.contains("CREDITORS")
        TrialGroupHeader(
            "Sundry Creditors (Current Liabilities)",
            dr = 0.0,
            cr = creditorsTotal,
            isExpanded = isCredsExpanded,
            onClick = { toggleGroup("CREDITORS") })
        if (isCredsExpanded) {
            if (creditorsList.isEmpty()) {
                TrialLedgerRow("[No Supplier Dues]", 0.0, isDr = false)
            } else {
                creditorsList.forEach { (p, b) ->
                    TrialLedgerRow(p.name, b, isDr = false)
                }
            }
        }

        // 3. DUTIES & TAXES PAYABLE
        val isDutiesPayExpanded = expandedGroups.contains("DUTIESPAY")
        TrialGroupHeader(
            "Duties & Taxes (GST Payable)",
            dr = gstPayDr,
            cr = gstPayCr,
            isExpanded = isDutiesPayExpanded,
            onClick = { toggleGroup("DUTIESPAY") })
        if (isDutiesPayExpanded) {
            if (cgstPayable < 0) TrialLedgerRow("CGST Output Tax", -cgstPayable, isDr = false)
            if (cgstPayable > 0) TrialLedgerRow("CGST Output Tax", cgstPayable, isDr = true)
            if (sgstPayable < 0) TrialLedgerRow("SGST Output Tax", -sgstPayable, isDr = false)
            if (sgstPayable > 0) TrialLedgerRow("SGST Output Tax", sgstPayable, isDr = true)
            if (igstPayable < 0) TrialLedgerRow("IGST Output Tax", -igstPayable, isDr = false)
            if (igstPayable > 0) TrialLedgerRow("IGST Output Tax", igstPayable, isDr = true)
        }

        // 4. FIXED ASSETS
        val isFixedExpanded = expandedGroups.contains("FIXED")
        TrialGroupHeader(
            "Fixed Assets",
            dr = 0.0,
            cr = 0.0,
            isExpanded = isFixedExpanded,
            onClick = { toggleGroup("FIXED") })
        if (isFixedExpanded) {
            TrialLedgerRow("[No Fixed Asset Ledger Setup]", 0.0, isDr = true)
        }

        // 5. CURRENT ASSETS (CASH & BANK)
        val isCashBankExpanded = expandedGroups.contains("CASHBANK")
        TrialGroupHeader(
            "Cash-in-hand & Bank Accounts",
            dr = cashBankDr,
            cr = cashBankCr,
            isExpanded = isCashBankExpanded,
            onClick = { toggleGroup("CASHBANK") })
        if (isCashBankExpanded) {
            TrialLedgerRow("Cash in Hand", kotlin.math.abs(cashBalance), isDr = cashBalance >= 0.0)
            TrialLedgerRow(
                "Bank Account Balance",
                kotlin.math.abs(bankBalance),
                isDr = bankBalance >= 0.0
            )
        }

        // 6. SUNDRY DEBTORS GROUP
        val isDebtorsExpanded = expandedGroups.contains("DEBTORS")
        TrialGroupHeader(
            "Sundry Debtors (Current Assets)",
            dr = debtorsTotal,
            cr = 0.0,
            isExpanded = isDebtorsExpanded,
            onClick = { toggleGroup("DEBTORS") })
        if (isDebtorsExpanded) {
            if (debtorsList.isEmpty()) {
                TrialLedgerRow("[No Active Debtor Dues]", 0.0, isDr = true)
            } else {
                debtorsList.forEach { (p, b) ->
                    TrialLedgerRow(p.name, b, isDr = true)
                }
            }
        }

        // 7. STOCK IN HAND
        val isStockExpanded = expandedGroups.contains("STOCK")
        TrialGroupHeader(
            "Stock-in-hand (memo, not in totals)",
            dr = 0.0,
            cr = 0.0,
            isExpanded = isStockExpanded,
            onClick = { toggleGroup("STOCK") })
        if (isStockExpanded) {
            TrialLedgerRow("Closing Stock Value", currentStockValue, isDr = true)
        }

        // 8. DUTIES & TAXES RECEIVABLE
        val isDutiesRecExpanded = expandedGroups.contains("DUTIESREC")
        TrialGroupHeader(
            "Duties & Taxes (ITC Credit)",
            dr = gstRecDr,
            cr = gstRecCr,
            isExpanded = isDutiesRecExpanded,
            onClick = { toggleGroup("DUTIESREC") })
        if (isDutiesRecExpanded) {
            if (cgstRec > 0) TrialLedgerRow("CGST Input Credit", cgstRec, isDr = true)
            if (cgstRec < 0) TrialLedgerRow("CGST Input Credit", -cgstRec, isDr = false)
            if (sgstRec > 0) TrialLedgerRow("SGST Input Credit", sgstRec, isDr = true)
            if (sgstRec < 0) TrialLedgerRow("SGST Input Credit", -sgstRec, isDr = false)
            if (igstRec > 0) TrialLedgerRow("IGST Input Credit", igstRec, isDr = true)
            if (igstRec < 0) TrialLedgerRow("IGST Input Credit", -igstRec, isDr = false)
        }

        // 9. SALES ACCOUNT GROUP
        val isSalesExpanded = expandedGroups.contains("SALES")
        TrialGroupHeader(
            "Sales Accounts",
            dr = salesDr,
            cr = salesCr,
            isExpanded = isSalesExpanded,
            onClick = { toggleGroup("SALES") })
        if (isSalesExpanded) {
            TrialLedgerRow(
                "Sales Account",
                kotlin.math.abs(salesAccountSigned),
                isDr = salesAccountSigned > 0.0
            )
            if (kotlin.math.abs(salesReturnSigned) > 0.005) {
                TrialLedgerRow(
                    "Sales Return Account",
                    kotlin.math.abs(salesReturnSigned),
                    isDr = salesReturnSigned >= 0.0
                )
            }
        }

        // 10. PURCHASE ACCOUNT GROUP
        val isPurchExpanded = expandedGroups.contains("PURCHASE_GP")
        TrialGroupHeader(
            "Purchase Accounts",
            dr = purchaseDr,
            cr = purchaseCr,
            isExpanded = isPurchExpanded,
            onClick = { toggleGroup("PURCHASE_GP") })
        if (isPurchExpanded) {
            TrialLedgerRow(
                "Purchase Account",
                kotlin.math.abs(purchaseAccountSigned),
                isDr = purchaseAccountSigned >= 0.0
            )
            if (kotlin.math.abs(purchaseReturnSigned) > 0.005) {
                TrialLedgerRow(
                    "Purchase Return Account",
                    kotlin.math.abs(purchaseReturnSigned),
                    isDr = purchaseReturnSigned > 0.0
                )
            }
        }

        // 11. INDIRECT EXPENSES (expense ledger heads must be in the TB or
        // cash paid out for expenses leaves the trial balance unbalanced)
        if (expenseEntries.isNotEmpty()) {
            val isExpExpanded = expandedGroups.contains("EXPENSES")
            TrialGroupHeader(
                "Indirect Expenses",
                dr = indirectExpenseDr,
                cr = indirectExpenseCr,
                isExpanded = isExpExpanded,
                onClick = { toggleGroup("EXPENSES") })
            if (isExpExpanded) {
                expenseEntries.forEach { (head, value) ->
                    TrialLedgerRow(head, kotlin.math.abs(value), isDr = value >= 0.0)
                }
            }
        }

        if (indirectIncomeEntries.isNotEmpty()) {
            val isIncExpanded = expandedGroups.contains("INCOMES")
            TrialGroupHeader(
                "Indirect Incomes",
                dr = indirectIncomeDr,
                cr = indirectIncomeCr,
                isExpanded = isIncExpanded,
                onClick = { toggleGroup("INCOMES") })
            if (isIncExpanded) {
                indirectIncomeEntries.forEach { (head, value) ->
                    TrialLedgerRow(head, kotlin.math.abs(value), isDr = value > 0.0)
                }
            }
        }

        if (otherLedgerEntries.isNotEmpty()) {
            val isOtherExpanded = expandedGroups.contains("OTHER_LEDGERS")
            TrialGroupHeader(
                "Other Ledger Accounts",
                dr = otherDr,
                cr = otherCr,
                isExpanded = isOtherExpanded,
                onClick = { toggleGroup("OTHER_LEDGERS") })
            if (isOtherExpanded) {
                otherLedgerEntries.forEach { (head, value) ->
                    TrialLedgerRow(head, kotlin.math.abs(value), isDr = value >= 0.0)
                }
            }
        }

        // 12. ROUND OFF ADJUSTS
        if (roundOffValue != 0.0) {
            val isIndExpanded = expandedGroups.contains("INDIRECT")
            val drVal = if (roundOffValue > 0.0) roundOffValue else 0.0
            val crVal = if (roundOffValue < 0.0) -roundOffValue else 0.0
            TrialGroupHeader(
                "Indirect Adjustments (Round Off)",
                dr = drVal,
                cr = crVal,
                isExpanded = isIndExpanded,
                onClick = { toggleGroup("INDIRECT") })
            if (isIndExpanded) {
                TrialLedgerRow(
                    "Invoice Round Off Ledger",
                    Math.abs(roundOffValue),
                    isDr = roundOffValue > 0.0
                )
            }
        }

        // Difference entry (balancing parameters)
        if (difference >= 0.01) {
            val reconcileWithCapital = grandDr - grandCr
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.warning.copy(alpha = 0.12f))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Unreconciled Difference (review required):",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.weight(1.5f),
                    maxLines = 2
                )
                Text(
                    text = if (reconcileWithCapital < 0) "DR: " + Utils.formatIndianNumber(-reconcileWithCapital) else "-",
                    fontFamily = NumericFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.error,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
                Text(
                    text = if (reconcileWithCapital > 0) "CR: " + Utils.formatIndianNumber(
                        reconcileWithCapital
                    ) else "-",
                    fontFamily = NumericFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.success,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
            HorizontalDivider()
        }

        // Grand Totals — show the REAL debit and credit totals, do not force them equal
        val finalDrSum = grandDr
        val finalCrSum = grandCr
        val isBalanced = difference < 0.01

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(if (isBalanced) Lime.lime100 else Semantic.errorBg)
                .padding(vertical = 16.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val totalsFg = if (isBalanced) Lime.lime900 else Badge.overdueText
            Text(
                if (isBalanced) "GRAND TOTALS (BALANCED)" else "GRAND TOTALS (NOT BALANCED — REVIEW)",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = totalsFg,
                modifier = Modifier.weight(1.5f)
            )
            Text(
                Utils.formatIndianCurrency(finalDrSum),
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = totalsFg,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
            Text(
                Utils.formatIndianCurrency(finalCrSum),
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = totalsFg,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
        }
    }
}

// ═══════════════════════════════════════════════════════
// TRADING AND P&L VIEW (Two Columns: Debit vs Credit)
// ═══════════════════════════════════════════════════════
@Composable
internal fun TradingAndPLView(
    snapshot: FinancialReportSnapshot,
    modifier: Modifier = Modifier
) {
    val salesRevenue = snapshot.salesRevenue
    val purchasesCost = snapshot.purchasesCost
    val currentStockValue = snapshot.currentStockValue
    val grossProfit = snapshot.grossProfit
    val netProfit = snapshot.netProfit
    val roundOffValue = snapshot.roundOffValue
    val openingStockValue = snapshot.openingStockValue
    val indirectExpenses = snapshot.indirectExpenses
    val indirectIncomes = snapshot.indirectIncomes
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .verticalFadeEdges(scroll),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "PART I: TRADING ACCOUNT (Gross Margin Analysis)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = AppColors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Dual column split representation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppColors.border)
                ) {
                    // Left: DEBIT SIDE (Costs)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(1.dp, AppColors.border))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.screenBg)
                                .padding(8.dp)
                        ) {
                            Text(
                                "DEBIT (DR) / COST",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider()

                        PLColumnItem("Opening Stock", openingStockValue)
                        PLColumnItem("Purchase Cost ledger", purchasesCost)

                        if (grossProfit >= 0) {
                            PLColumnItem(
                                "Gross Profit c/o",
                                grossProfit,
                                highlight = true,
                                isProfit = true
                            )
                        } else {
                            PLColumnItem("", 0.0)
                        }

                        HorizontalDivider()

                        val lhsSum =
                            openingStockValue + purchasesCost + (if (grossProfit >= 0) grossProfit else 0.0)
                        PLTotalItem(lhsSum)
                    }

                    // Right: CREDIT SIDE (Sales & Stock)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(1.dp, AppColors.border))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.screenBg)
                                .padding(8.dp)
                        ) {
                            Text(
                                "CREDIT (CR) / REVENUE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider()

                        PLColumnItem("Sales Value ledger", salesRevenue)
                        PLColumnItem("Stock Valuation", currentStockValue)

                        if (grossProfit < 0) {
                            PLColumnItem(
                                "Gross Loss c/o",
                                -grossProfit,
                                highlight = true,
                                isProfit = false
                            )
                        } else {
                            PLColumnItem("", 0.0)
                        }

                        HorizontalDivider()

                        val rhsSum =
                            salesRevenue + currentStockValue + (if (grossProfit < 0) -grossProfit else 0.0)
                        PLTotalItem(rhsSum)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "PART II: PROFIT & LOSS ACCOUNT (Business Net Margin)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = AppColors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppColors.border)
                ) {
                    // Left Column (Loss & Indirect Expenses)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(1.dp, AppColors.border))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.screenBg)
                                .padding(8.dp)
                        ) {
                            Text(
                                "DEBIT (DR) / CHARGES",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider()

                        if (grossProfit < 0) {
                            PLColumnItem("Gross Loss b/f", -grossProfit)
                        } else {
                            PLColumnItem("", 0.0)
                        }

                        if (roundOffValue > 0) {
                            PLColumnItem("Round Off Expense", roundOffValue)
                        }

                        if (indirectExpenses != 0.0) {
                            PLColumnItem("Indirect Expenses", indirectExpenses)
                        }

                        if (netProfit >= 0) {
                            PLColumnItem(
                                "NET REAL PROFIT",
                                netProfit,
                                highlight = true,
                                isProfit = true
                            )
                        }

                        HorizontalDivider()

                        val lhsSum =
                            (if (grossProfit < 0) -grossProfit else 0.0) + (if (roundOffValue > 0) roundOffValue else 0.0) + indirectExpenses + (if (netProfit >= 0) netProfit else 0.0)
                        PLTotalItem(lhsSum)
                    }

                    // Right Column (Gross Profit B/F and Indirect Income)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(1.dp, AppColors.border))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.screenBg)
                                .padding(8.dp)
                        ) {
                            Text(
                                "CREDIT (CR) / GAINS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = AppColors.textPrimary
                            )
                        }
                        HorizontalDivider()

                        if (grossProfit >= 0) {
                            PLColumnItem("Gross Profit b/f", grossProfit)
                        } else {
                            PLColumnItem("", 0.0)
                        }

                        if (roundOffValue < 0) {
                            PLColumnItem("Round Off Income", -roundOffValue)
                        }
                        if (indirectIncomes != 0.0) {
                            PLColumnItem("Indirect Incomes", indirectIncomes)
                        }

                        if (netProfit < 0) {
                            PLColumnItem(
                                "NET REAL LOSS",
                                -netProfit,
                                highlight = true,
                                isProfit = false
                            )
                        }

                        HorizontalDivider()

                        val rhsSum =
                            (if (grossProfit >= 0) grossProfit else 0.0) +
                                    (if (roundOffValue < 0) -roundOffValue else 0.0) +
                                    indirectIncomes +
                                    (if (netProfit < 0) -netProfit else 0.0)
                        PLTotalItem(rhsSum)
                    }
                }
            }
        }
    }
}

@Composable
fun PLColumnItem(
    name: String,
    amount: Double,
    highlight: Boolean = false,
    isProfit: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (name.isNotEmpty()) {
            Text(
                text = name,
                fontSize = 10.sp,
                color = if (highlight) (if (isProfit) AppColors.credit else AppColors.debit) else AppColors.textSecondary,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = Utils.formatIndianNumber(amount),
                fontSize = 10.sp,
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (highlight) (if (isProfit) AppColors.credit else AppColors.debit) else AppColors.textSecondary,
                textAlign = TextAlign.End
            )
        } else {
            Text("-", fontSize = 10.sp, color = Color.LightGray)
        }
    }
    HorizontalDivider(color = AppColors.divider)
}

@Composable
fun PLTotalItem(total: Double, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.primary.copy(alpha = 0.08f))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Total", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = AppColors.primaryText)
        Text(
            text = Utils.formatIndianCurrency(total),
            fontFamily = NumericFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = AppColors.primaryText,
            textAlign = TextAlign.End
        )
    }
}

// ═══════════════════════════════════════════════════════
// BALANCE SHEET VIEW (Two Columns: Liabilities vs Assets)
// ═══════════════════════════════════════════════════════
@Composable
fun BalanceSheetView(
    cashVal: Double,
    bankVal: Double,
    totalDebtors: Double,
    closingStockVal: Double,
    totalCreditors: Double,
    liabilitiesDuties: Double,
    assetsDuties: Double,
    balancingCapital: Double,
    netProfit: Double,
    totalAssets: Double,
    otherPositiveAssets: Double = 0.0,
    otherNegativeLiabilities: Double = 0.0,
    openingStockValue: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    val totalLiabilities =
        balancingCapital + netProfit + totalCreditors +
                (if (liabilitiesDuties > 0) liabilitiesDuties else 0.0) +
                otherNegativeLiabilities + openingStockValue

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .verticalFadeEdges(scroll)
    ) {
        Text(
            "Double Entry Statement of Assets, Liabilities, and Owner's Capital",
            fontSize = 13.sp,
            color = AppColors.textSecondary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AppColors.border)
        ) {
            // Left Column: Liabilities
            Column(
                modifier = Modifier
                    .weight(1f)
                    .border(BorderStroke(1.dp, AppColors.border))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.screenBg)
                        .padding(8.dp)
                ) {
                    Text(
                        "LIABILITIES & EQUITY",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AppColors.textPrimary
                    )
                }
                HorizontalDivider()

                PLColumnItem("Capital Account", balancingCapital)
                PLColumnItem("Net Profit this term", netProfit, highlight = true, isProfit = true)
                PLColumnItem("Sundry Creditors (Dues)", totalCreditors)

                if (liabilitiesDuties > 0) {
                    PLColumnItem("GST Duties Liability", liabilitiesDuties)
                } else {
                    PLColumnItem("", 0.0)
                }

                if (otherNegativeLiabilities > 0) {
                    PLColumnItem("Other Ledgers", otherNegativeLiabilities)
                }
                if (openingStockValue > 0) {
                    PLColumnItem("Opening Stock", openingStockValue)
                }

                HorizontalDivider()
                PLTotalItem(totalLiabilities)
            }

            // Right Column: Assets
            Column(
                modifier = Modifier
                    .weight(1f)
                    .border(BorderStroke(1.dp, AppColors.border))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.screenBg)
                        .padding(8.dp)
                ) {
                    Text(
                        "ASSETS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AppColors.textPrimary
                    )
                }
                HorizontalDivider()

                PLColumnItem("Stock-in-hand Inventory", closingStockVal)
                PLColumnItem("Sundry Debtors", totalDebtors)
                PLColumnItem("Cash-in-hand Account", cashVal)
                PLColumnItem("Bank Account Reserves", bankVal)

                if (assetsDuties > 0) {
                    PLColumnItem("GST Input Tax Assets", assetsDuties)
                } else {
                    PLColumnItem("", 0.0)
                }

                if (otherPositiveAssets > 0) {
                    PLColumnItem("Other Ledgers", otherPositiveAssets)
                }

                HorizontalDivider()
                PLTotalItem(totalAssets)
            }
        }

        val bsDifference = kotlin.math.abs(totalLiabilities - totalAssets)
        if (bsDifference >= 1.0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.warning.copy(alpha = 0.12f))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Balance Sheet does not tie out — review required:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.weight(1.5f),
                    maxLines = 2
                )
                Text(
                    text = Utils.formatIndianCurrency(bsDifference),
                    fontFamily = NumericFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.error,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════
// GST SUMMARY STATEMENT VIEW
// ═══════════════════════════════════════════════════════
@Composable
fun GSTSummaryView(
    cgstPay: Double,
    sgstPay: Double,
    igstPay: Double,
    cgstRec: Double,
    sgstRec: Double,
    igstRec: Double,
    outputTotal: Double,
    inputTotal: Double,
    netPayable: Double,
    modifier: Modifier = Modifier
) {
    val gstReportScroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(gstReportScroll)
            .verticalFadeEdges(gstReportScroll),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "OUTWARD SUPPLY LIABILITIES (OUTPUT TAX)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AppColors.textPrimary
                )
                HorizontalDivider()

                ReportRow("CGST Output Collector", cgstPay)
                ReportRow("SGST Output Collector", sgstPay)
                ReportRow("IGST Output Collector", igstPay)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Total Outward Tax Liability:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppColors.textPrimary
                    )
                    Text(
                        Utils.formatIndianCurrency(outputTotal),
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppColors.textPrimary
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "INWARD SUPPLY CREDIT offsets (INPUT TAX CREDIT)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AppColors.textPrimary
                )
                HorizontalDivider()

                ReportRow("CGST Input credits", cgstRec)
                ReportRow("SGST Input credits", sgstRec)
                ReportRow("IGST Input credits", igstRec)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Total Input Tax credits (ITC):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppColors.textPrimary
                    )
                    Text(
                        Utils.formatIndianCurrency(inputTotal),
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppColors.textPrimary
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "GST PAYABLE POSITION (NET TO FILE)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AppColors.textPrimary
                )
                HorizontalDivider()

                val label =
                    if (netPayable >= 0) "Net Payable GST to Government:" else "Carryover ITC balance (Asset Credit):"
                val color = if (netPayable >= 0) AppColors.error else AppColors.success

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Utils.formatIndianCurrency(Math.abs(netPayable)),
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = color
                    )
                }
                Text(
                    text = if (netPayable >= 0) "Payable on GSTR-3B filings before the 20th of the following month." else "Automated ITC offset will reduce the next tax period liabilities.",
                    fontSize = 10.sp,
                    color = AppColors.textSecondary
                )
            }
        }
    }
}

@Composable
fun ReportRow(label: String, amount: Double, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 10.sp, color = AppColors.textTertiary)
        Text(
            Utils.formatIndianNumber(amount),
            fontFamily = NumericFontFamily,
            fontSize = 10.sp,
            color = AppColors.textSecondary
        )
    }
    HorizontalDivider(color = AppColors.divider)
}

// ═══════════════════════════════════════════════════════
// OUTSTANDING DEBTORS REMINDERS (Email Automation)
// ═══════════════════════════════════════════════════════
@Composable
fun DebtorsRemindersView(
    debtors: List<Pair<Party, Double>>,
    profile: BusinessProfile?,
    context: Context,
    modifier: Modifier = Modifier
) {
    if (debtors.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No active outstanding debtor balances.",
                fontSize = 13.sp,
                color = AppColors.textSecondary
            )
        }
    } else {
        val debtorsListState = rememberLazyListState()
        LazyColumn(
            state = debtorsListState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
                .fillMaxSize()
                .verticalFadeEdges(debtorsListState)
        ) {
            items(debtors) { (party, balance) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                party.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Email: ${party.email.ifBlank { "N/A" }}",
                                fontSize = 10.sp,
                                color = AppColors.textSecondary
                            )
                            Text(
                                "Phone: ${party.phone}",
                                fontSize = 10.sp,
                                color = AppColors.textSecondary
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = Utils.formatIndianCurrency(balance),
                                fontWeight = FontWeight.Bold,
                                color = AppColors.error,
                                fontSize = 13.sp,
                                fontFamily = NumericFontFamily
                            )

                            if (party.email.isNotBlank()) {
                                Button(
                                    onClick = {
                                        sendDebtorReminderEmail(context, party, balance, profile)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                                    contentPadding = PaddingValues(
                                        horizontal = 8.dp,
                                        vertical = 8.dp
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Send Email",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    "[No Email Configured]",
                                    fontSize = 10.sp,
                                    color = AppColors.textHint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Helper to launch email intent
fun sendDebtorReminderEmail(
    context: Context,
    party: Party,
    balance: Double,
    profile: BusinessProfile?
) {
    val bName = profile?.businessName ?: "Our Store"
    val bankDesc = if (profile != null && profile.accountNo.isNotBlank()) {
        "\nBank details for payments:\nBank: ${profile.bankName}\nA/C No: ${profile.accountNo}\nIFSC Name: ${profile.ifsc}\n"
    } else ""

    val subject = "Balance Statement Reminder - $bName"
    val emailText = """Dear ${party.name},

This is a professional notification from $bName. 

Your ledger account shows an active outstanding due amount of ₹ ${Utils.formatIndianNumber(balance)}.

Please clear your pending bills at your earliest convenience.$bankDesc
If you have already processed the transfer, please share the transaction reference.

Sincerely,
$bName
Phone: ${profile?.phone ?: ""}
""".trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "message/rfc822"
        putExtra(
            Intent.EXTRA_EMAIL,
            party.email.takeIf { it.isNotBlank() }?.let { arrayOf(it) } ?: emptyArray<String>())
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, emailText)
    }
    try {
        context.startActivity(
            Intent.createChooser(intent, "Send Reminder Email")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No email application found on this device.", Toast.LENGTH_LONG)
            .show()
    }
}

// System Constant for simple retail accounts structure balancing
// Capital in TB/Balance Sheet comes from ledger balances (see ReportsScreen
// capitalSigned) — there is no hardcoded capital amount.

@Composable
fun ReportMenuCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isTablet: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 110.dp)
            .then(
                if (isTablet) {
                    Modifier.border(
                        1.dp,
                        if (isSelected) AppColors.primary else AppColors.border,
                        RoundedCornerShape(16.dp)
                    )
                } else if (isSelected) {
                    Modifier.border(1.5.dp, AppColors.primary, RoundedCornerShape(16.dp))
                } else {
                    Modifier
                }
            )
            .premiumClickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) AppColors.primary.copy(alpha = 0.08f) else AppColors.cardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isTablet) 1.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) AppColors.primaryText else AppColors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    // Two lines allowed: menu cards sit in a ~40% pane, so a
                    // one-line title ellipsised "Outstanding Receivables".
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isSelected) AppColors.primaryText else AppColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                ) {
                    val strokeWidth = 1.dp.toPx()
                    val dashLength = 4.dp.toPx()
                    val gapLength = 3.dp.toPx()
                    val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(
                            dashLength,
                            gapLength
                        ), 0f
                    )
                    drawLine(
                        color = if (isSelected) AppColors.primaryText else AppColors.border,
                        start = Offset(0f, size.height / 2),
                        end = Offset(size.width, size.height / 2),
                        strokeWidth = strokeWidth,
                        pathEffect = pathEffect
                    )
                }
            }
            Text(
                text = description,
                fontSize = 10.sp,
                color = AppColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AgedBillsListView(
    bills: List<com.mavo.app.data.BillReceivable>,
    parties: List<Party>,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navigateToNewVoucher: (String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeBills = remember(bills) { bills.filter { it.outstandingAmount > 0.0 } }

    // Bill-wise outstanding can be zero while parties still owe opening
    // balances; surface those here instead of claiming everything is paid.
    val ledgerEntriesForDues by viewModel.ledgerEntries.collectAsState()
    val partyDues = remember(parties, ledgerEntriesForDues) {
        val entriesByPartyId =
            ledgerEntriesForDues.filter { it.partyId != null }.groupBy { it.partyId!! }
        val entriesByLegacyHead =
            ledgerEntriesForDues.filter { it.partyId == null }.groupBy { it.accountHead }
        parties.mapNotNull { party ->
            val opening =
                if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
            val movement =
                (entriesByPartyId[party.id].orEmpty() + entriesByLegacyHead["Party: ${party.name}"].orEmpty())
                .sumOf { it.debit - it.credit }
            val balance = opening + movement
            if (balance > 0.005) party to balance else null
        }.sortedByDescending { it.second }
    }

    if (activeBills.isEmpty() && partyDues.isEmpty()) {
        Box(modifier = modifier
            .fillMaxSize()
            .padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "All credit invoices have been fully paid off",
                fontSize = 13.sp,
                color = AppColors.textSecondary
            )
        }
    } else if (activeBills.isEmpty()) {
        val unpaidBillsListState = rememberLazyListState()
        LazyColumn(
            state = unpaidBillsListState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
                .verticalFadeEdges(unpaidBillsListState)
        ) {
            item {
                Text(
                    "No credit invoices outstanding. Party balances (incl. opening balances):",
                    fontSize = 13.sp,
                    color = AppColors.textSecondary
                )
            }
            items(partyDues) { (party, balance) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            party.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = AppColors.textPrimary
                        )
                        Text(
                            Utils.formatIndianCurrency(balance),
                            fontWeight = FontWeight.Bold,
                            color = AppColors.debit
                        )
                    }
                }
            }
        }
    } else {
        val billsListState = rememberLazyListState()
        LazyColumn(
            state = billsListState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
                .verticalFadeEdges(billsListState)
        ) {
            items(activeBills) { bill ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Invoice #${bill.voucherNo}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.textPrimary
                            )

                            val badgeBgColor: Color
                            val badgeTxtColor: Color
                            when (bill.status) {
                                "PAID" -> {
                                    badgeBgColor = AppColors.badgePaidBg
                                    badgeTxtColor = AppColors.badgePaidText
                                }

                                "OVERDUE" -> {
                                    badgeBgColor = AppColors.badgeOverdueBg
                                    badgeTxtColor = AppColors.badgeOverdueText
                                }

                                "PARTIAL" -> {
                                    badgeBgColor = AppColors.badgePartialBg
                                    badgeTxtColor = AppColors.badgePartialText
                                }

                                else -> { // UNPAID
                                    badgeBgColor = AppColors.badgePaymentBg
                                    badgeTxtColor = AppColors.badgePaymentText
                                }
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = badgeBgColor),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = bill.status,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeTxtColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Text(
                            text = "Customer: ${bill.partyName}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val dateStr = Utils.formatDate(bill.billDate)
                            val dueDateStr =
                                if (bill.dueDate != null) Utils.formatDate(bill.dueDate) else "N/A"

                            Column {
                                Text(
                                    "Bill Date: $dateStr",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                                Text(
                                    "Due Date: $dueDateStr (${bill.daysOverdue} days overdue)",
                                    fontSize = 10.sp,
                                    color = AppColors.textTertiary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Net bill: ₹${Utils.formatIndianNumber(bill.originalAmount)}",
                                    fontSize = 10.sp,
                                    color = AppColors.textSecondary
                                )
                                Text(
                                    "Pending: ₹${Utils.formatIndianNumber(bill.outstandingAmount)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.error
                                )
                            }
                        }

                        HorizontalDivider(color = AppColors.border.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            val receiveBtnInteractionSource =
                                remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            Button(
                                onClick = {
                                    viewModel.setVoucherPrefillRequest(
                                        AppViewModel.VoucherPrefillRequest(
                                            voucherType = "RECEIPT",
                                            partyId = bill.partyId,
                                            invoiceId = bill.voucherId,
                                            amount = bill.outstandingAmount
                                        )
                                    )
                                    navigateToNewVoucher(null)
                                },
                                interactionSource = receiveBtnInteractionSource,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .pressScale(interactionSource = receiveBtnInteractionSource)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Receive Payment",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            val billedPartyIds = activeBills.map { it.partyId }.toSet()
            val unbilledDues = partyDues.filter { it.first.id !in billedPartyIds }
            if (unbilledDues.isNotEmpty()) {
                item(key = "unbilled_party_dues_header") {
                    Text(
                        "Party balances with no open bill (incl. opening balances):",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
                items(unbilledDues) { (party, balance) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                party.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.textPrimary
                            )
                            Text(
                                Utils.formatIndianCurrency(balance),
                                fontWeight = FontWeight.Bold,
                                color = AppColors.debit
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalReportsMenuContent(
    isTablet: Boolean,
    showGstReport: Boolean = true,
    onSelectReport: (String) -> Unit,
    navigateToLedgerBooks: () -> Unit,
    navigateToExpenses: () -> Unit,
    navigateToIncomes: () -> Unit = {},
    onNavigateBack: () -> Unit,
    figures: Map<String, String> = emptyMap(),
    vouchers: List<Voucher> = emptyList(),
    modifier: Modifier = Modifier
) {
    // Last-six-months totals per report, drawn as the mini chart on each
    // hub card. Real voucher sums, bucketed by calendar month.
    val seriesByReport = remember(vouchers) {
        val starts = (5 downTo 0).map { offset ->
            Calendar.getInstance().apply {
                add(Calendar.MONTH, -offset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // One pass over posted vouchers, bucketed by month and type.
        val sumsByType = mutableMapOf<String, DoubleArray>()
        val allSums = DoubleArray(starts.size)
        vouchers.filter { it.status == "POSTED" }.forEach { voucher ->
            val found = starts.binarySearch(voucher.date)
            val index = if (found >= 0) found else -found - 2
            if (index !in starts.indices) return@forEach
            val end = starts.getOrNull(index + 1) ?: Long.MAX_VALUE
            if (voucher.date !in starts[index] until end) return@forEach
            allSums[index] += voucher.netAmount
            val sums = sumsByType.getOrPut(voucher.type) { DoubleArray(starts.size) }
            sums[index] += voucher.netAmount
        }
        fun monthly(type: String?): List<Double> =
            (type?.let { sumsByType[it] } ?: allSums).toList()
        mapOf(
            "TRIAL" to monthly(null),
            "PL" to monthly("SALE"),
            "BALANCE" to monthly(null),
            "GST" to monthly("SALE"),
            "RECEIVABLES" to monthly("SALE"),
            "PAYABLES" to monthly("PURCHASE"),
            "STOCK" to monthly("PURCHASE"),
            "LEDGER" to monthly(null),
            "EXPENSES" to monthly("EXPENSE"),
            "INCOME" to monthly("INCOME")
        )
    }
    val reports =
        remember(onSelectReport, navigateToLedgerBooks, navigateToExpenses, navigateToIncomes) {
        listOf(
        MinimalReportItem(
            "TRIAL",
            "Trial Balance",
            "Statement of accounts with balances",
            "Financials"
        ) { onSelectReport("TRIAL") },
        MinimalReportItem(
            "PL",
            "Profit & Loss Account",
            "Your business performance summary",
            "Financials"
        ) { onSelectReport("PL") },
        MinimalReportItem(
            "BALANCE",
            "Balance Sheet",
            "Assets, liabilities and equity",
            "Financials"
        ) { onSelectReport("BALANCE") },
        MinimalReportItem(
            "GST",
            "GST Summary Status",
            "Input & output tax summary",
            "Others"
        ) { onSelectReport("GST") },
        MinimalReportItem(
            "RECEIVABLES",
            "Outstanding Receivables",
            "Client dues and pending invoices",
            "Others"
        ) { onSelectReport("RECEIVABLES") },
        MinimalReportItem(
            "PAYABLES",
            "Outstanding Payables",
            "Supplier dues and pending bills",
            "Others"
        ) { onSelectReport("PAYABLES") },
        MinimalReportItem(
            "STOCK",
            "Stock Report",
            "Current stock, full details and low stock",
            "Operations"
        ) { onSelectReport("STOCK") },
        MinimalReportItem(
            "LEDGER",
            "Ledger Books",
            "Chart of accounts and ledger balances",
            "Financials",
            navigateToLedgerBooks
        ),
        MinimalReportItem(
            "EXPENSES",
            "Expenses",
            "Track operating expenses and export the register",
            "Operations",
            navigateToExpenses
        ),
            MinimalReportItem(
                "INCOME",
                "Income",
                "Track operating income and export the register",
                "Operations",
                navigateToIncomes
        )
        ).filter { showGstReport || it.id != "GST" }
    }

    val categories = listOf("All Reports", "Financials", "Operations", "Others")
    var selectedCategory by remember { mutableStateOf("All Reports") }

    val filteredReports = remember(selectedCategory, reports) {
        if (selectedCategory == "All Reports") reports else reports.filter { it.category == selectedCategory }
    }

    val columns = if (isTablet) 3 else 2

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTablet) 76.dp else 64.dp)
                .padding(horizontal = if (isTablet) 24.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onNavigateBack,
                size = if (isTablet) 56 else 40
            )
            Spacer(modifier = Modifier.width(if (isTablet) 16.dp else 16.dp))
            Text(
                text = "Reports",
                fontSize = if (isTablet) 25.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
        }

        // Segmented Category Container matching reference image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 16.dp)
                .height(if (isTablet) 56.dp else 46.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(AppColors.sectionHeaderBg)
                .border(1.dp, AppColors.border, RoundedCornerShape(999.dp))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) ThemeColors.chipSelectedBg else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) AppColors.border else Color.Transparent,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .premiumClickable { selectedCategory = category },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category,
                            fontSize = if (isTablet) 16.sp else 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) ThemeColors.chipSelectedContent else AppColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isTablet) {
            // Pinterest-style masonry: cards pack by their own height (title wrap
            // + per-card chart height), so columns stagger instead of aligning.
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalItemSpacing = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                itemsIndexed(filteredReports, key = { _, report -> report.id }) { index, report ->
                    MinimalReportCard(
                        report = report,
                        isTablet = true,
                        figure = figures[report.id],
                        series = seriesByReport[report.id].orEmpty(),
                        chartHeightDp = listOf(88, 112, 96)[index % 3]
                    )
                }
            }
        } else {
            val reportsGridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = reportsGridState,
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .verticalFadeEdges(reportsGridState)
            ) {
                items(filteredReports, key = { it.id }) { report ->
                    MinimalReportCard(report = report, isTablet = false)
                }
            }
        }
    }
}

private data class MinimalReportItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val onClick: () -> Unit
)

@Composable
private fun MinimalReportCard(
    report: MinimalReportItem,
    isTablet: Boolean = false,
    figure: String? = null,
    series: List<Double> = emptyList(),
    chartHeightDp: Int = 96
) {
    if (!isTablet) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .premiumClickable { report.onClick() },
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            border = BorderStroke(1.dp, Surface.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = report.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start
                    )
                    Text(
                        text = report.description,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppColors.textTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 17.sp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = AppColors.border.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View Report",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.textPrimary
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = AppColors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        return
    }
    // Insight card, taller than wide (reference: violet stat card): category
    // eyebrow, headline figure, description, a vertical bar-waveform chart
    // (thin violet bars whose heights trace the series, gold pin at the peak
    // - the "+20,32%" card's chart, distinct from the KPI area chart), and a
    // full-width dark VIEW REPORT pill. Tapping card or pill opens the report
    // full-screen.
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .premiumClickable { report.onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        border = BorderStroke(1.dp, Surface.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = report.category.uppercase(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = AppColors.textTertiary
            )
            Text(
                text = report.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (figure != null) {
                Text(
                    text = figure,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = report.description,
                fontSize = 13.5.sp,
                color = AppColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.sp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (series.size >= 2) {
                        val violet = Color(0xFF7A68B8)
                        val rawMin = series.minOrNull() ?: 0.0
                        val rawMax = series.maxOrNull() ?: 0.0
                        val rawRange = (rawMax - rawMin).coerceAtLeast(1.0)
                        val minValue = rawMin - rawRange * 0.30
                        val maxValue = rawMax + rawRange * 0.30
                        val valueRange = maxValue - minValue
                        // Interpolate the series into a dense bar waveform.
                        val barCount = 30
                        fun valueAt(t: Float): Double {
                            val pos = t * (series.size - 1)
                            val lo = pos.toInt().coerceAtMost(series.size - 2)
                            val frac = (pos - lo).toDouble()
                            return series[lo] * (1 - frac) + series[lo + 1] * frac
                        }

                        val barValues =
                            (0 until barCount).map { valueAt(it / (barCount - 1).toFloat()) }
                        val peakIndex = barValues.indices.maxByOrNull { barValues[it] } ?: 0
                        val slotWidth = size.width / barCount
                        val barWidth = slotWidth * 0.55f
                        barValues.forEachIndexed { index, value ->
                            val frac =
                                ((value - minValue) / valueRange).toFloat().coerceIn(0.05f, 1f)
                            val barHeight = frac * size.height
                            val x = slotWidth * index + (slotWidth - barWidth) / 2f
                            drawRect(
                                color = violet.copy(alpha = 0.55f + 0.45f * frac),
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth, barHeight)
                            )
                        }
                        // Gold pin on the peak bar, like the reference.
                        val peakX = slotWidth * peakIndex + slotWidth / 2f
                        val peakFrac = ((barValues[peakIndex] - minValue) / valueRange).toFloat()
                            .coerceIn(0.05f, 1f)
                        val peakY = size.height - peakFrac * size.height
                        drawLine(
                            color = AppColors.gold,
                            start = Offset(peakX, peakY),
                            end = Offset(peakX, size.height),
                            strokeWidth = 3f
                        )
                        drawCircle(AppColors.gold, radius = 6f, center = Offset(peakX, peakY))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(ThemeColors.chipSelectedBg)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "VIEW REPORT",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = ThemeColors.chipSelectedContent
                )
            }
        }
    }
}

// ponytail: lakh shorthand only above 1 L — upgrade path: full currency formatter in Utils.
private fun stockValueLabel(value: Double): String =
    if (value >= 100_000) String.format(Locale.ENGLISH, "₹%.2f L", value / 100_000.0)
    else Utils.formatIndianCurrency(value)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockReportScreen(products: List<Product>) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    // Search stays visible, but must not stay "live" (focused) once the keyboard hides.
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (!imeVisible) focusManager.clearFocus()
    }
    val exportStock = rememberTableExporter(context, com.mavo.app.services.ExportTarget.Reports)
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("ALL") }

    val filteredProducts = remember(products, searchQuery, activeFilter) {
        products.filter { product ->
            val matchesSearch =
                product.name.contains(searchQuery, true) || product.hsnCode.contains(
                    searchQuery,
                    true
                )
            val matchesFilter = when (activeFilter) {
                "LOW" -> product.isLowStockAlertTriggered() && product.currentStock > 0.0
                "OUT" -> product.currentStock <= 0.0
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val stockValue = remember(products) { products.sumOf { it.currentStock * it.purchaseRate } }
    val outCount = remember(products) { products.count { it.currentStock <= 0.0 } }
    val lowCount = remember(products) {
        products.count { it.currentStock > 0.0 && it.isLowStockAlertTriggered() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
    ) {
        // ponytail: no horizontal padding here — callers (Reports scaffold, voucher
        // sheet) already inset 16dp; adding it again made the list look narrow.
        SearchField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "Search product or HSN"
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Stock Summary",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.textPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                label = "Total Items",
                value = products.size.toString(),
                subtitle = "SKUs tracked",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Stock Value",
                value = stockValueLabel(stockValue),
                subtitle = "stock on hand",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Low / Out",
                value = (lowCount + outCount).toString(),
                subtitle = "$lowCount low · $outCount out",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Local pills (not shared ChoiceChipRow) so labels stay centered in this screen.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "LOW" to "Low Stock", "OUT" to "Out of Stock")
                .forEach { (filter, label) ->
                    val selected = activeFilter == filter
                    val pillShape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .background(if (selected) ThemeColors.chipSelectedBg else Surface.card)
                            .border(
                                1.dp,
                                if (selected) ThemeColors.chipSelectedBg else Surface.cardBorder,
                                pillShape
                            )
                            .clickable { activeFilter = filter }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) {
                                ThemeColors.chipSelectedContent
                            } else {
                                AppColors.textSecondary
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Stock List",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${filteredProducts.size} of ${products.size} items",
                    fontSize = 13.sp,
                    color = AppColors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(
                onClick = {
                    val rows = filteredProducts.map { product ->
                        val status = when {
                            product.currentStock <= 0.0 -> "Out of Stock"
                            product.enableStockAlert && product.currentStock <= product.lowStockThreshold -> "Low Stock"
                            else -> "In Stock"
                        }
                        listOf(
                            product.name,
                            product.hsnCode,
                            TransferParsing.qty(product.currentStock),
                            product.stockUnit.ifBlank { product.unit },
                            TransferParsing.qty(product.lowStockThreshold),
                            status
                        )
                    }
                    exportStock(
                        "Mavo_Stock_Report",
                        "Stock",
                        listOf(
                            "name",
                            "hsn",
                            "current_stock",
                            "unit",
                            "low_stock_threshold",
                            "status"
                        ),
                        rows
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ThemeColors.chipSelectedBg,
                    contentColor = ThemeColors.chipSelectedContent
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bounded card: sticky column header stays put; only rows below scroll.
        ZbCard(
            modifier = Modifier.weight(1f),
            contentPadding = 0
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.sectionHeaderBg)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Item Name",
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textSecondary
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Stock",
                    modifier = Modifier.width(104.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textSecondary
                )
                Text(
                    text = "Status",
                    modifier = Modifier.width(88.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textSecondary,
                    textAlign = TextAlign.End
                )
            }
            // ScreenBorder is transparent by design elsewhere; this table needs a visible rule.
            HorizontalDivider(color = AppColors.border)

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No products match.",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
            } else {
                val productPickerListState = rememberLazyListState()
                val stockListBlocker = rememberBoundedListScrollBlocker(productPickerListState)
                val stockScrollable by remember {
                    derivedStateOf {
                        productPickerListState.canScrollForward ||
                                productPickerListState.canScrollBackward
                    }
                }
                LazyColumn(
                    state = productPickerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(stockListBlocker)
                        .padding(end = if (stockScrollable) 12.dp else 0.dp)
                        .verticalFadeEdges(productPickerListState, fadeColor = AppColors.cardBg)
                        .lazyListScrollbar(productPickerListState),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(filteredProducts) { index, product ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (product.hsnCode.isNotBlank()) {
                                        "HSN ${product.hsnCode}"
                                    } else {
                                        product.stockUnit.ifBlank { product.unit }
                                    },
                                    fontSize = 13.sp,
                                    color = AppColors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.width(104.dp)) {
                                Text(
                                    text = "${Utils.formatQtyCompact(product.currentStock)} ${product.stockUnit.ifBlank { product.unit }}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = Utils.formatIndianCurrency(product.currentStock * product.purchaseRate),
                                    fontSize = 13.sp,
                                    color = AppColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier.width(88.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                StockStatusPill(product)
                            }
                        }
                        if (index < filteredProducts.lastIndex) {
                            HorizontalDivider(color = AppColors.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    ZbCard(modifier = modifier, contentPadding = 14) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = AppColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StockStatusPill(product: Product) {
    val out = product.currentStock <= 0.0
    val low = !out && product.enableStockAlert && product.currentStock <= product.lowStockThreshold
    val label = when {
        out -> "Out"
        low -> "Low"
        else -> "In stock"
    }
    val backgroundColor = when {
        out -> AppColors.errorBg
        low -> AppColors.warningBg
        else -> AppColors.successBg
    }
    val statusColor = when {
        out -> AppColors.error
        low -> AppColors.warning
        else -> AppColors.success
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(
                1.dp,
                statusColor,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (out || low) FontWeight.SemiBold else FontWeight.Medium,
            color = statusColor
        )
    }
}
