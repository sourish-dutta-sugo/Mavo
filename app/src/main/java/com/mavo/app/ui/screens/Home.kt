package com.mavo.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.R
import com.mavo.app.data.DashboardLedgerAmount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.PartySummary
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.DashboardHeaderState
import com.mavo.app.ui.DashboardViewModel
import com.mavo.app.ui.InterFontFamily
import com.mavo.app.ui.Lime
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MorphOrigins
import com.mavo.app.ui.OptionChipFlow
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.captureMorphOrigin
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.horizontalFadeEdges
import com.mavo.app.ui.lazyListScrollbar
import com.mavo.app.ui.m3SpringPress
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Immutable
data class DashboardBalanceSnapshot(
    val cashBalance: Double = 0.0,
    val bankBalance: Double = 0.0,
    val outstandingReceivable: Double = 0.0,
    val outstandingPayable: Double = 0.0
)

internal fun computeDashboardVoucherSummary(
    vouchers: List<Voucher>,
    firstDayOfMonth: Long,
    firstDayOfNextMonth: Long = Long.MAX_VALUE
): DashboardVoucherSummary {
    var thisMonthSales = 0.0
    var thisMonthPurchases = 0.0
    var monthlyTaxableSales = 0.0
    var monthlyTaxablePurchases = 0.0
    var netMonthlyGst = 0.0

    vouchers.forEach { voucher ->
        if (voucher.status != "POSTED" || voucher.date < firstDayOfMonth ||
            voucher.date >= firstDayOfNextMonth
        ) return@forEach
        val taxTotal = voucher.cgst + voucher.sgst + voucher.igst
        when (voucher.type) {
            "SALE" -> {
                thisMonthSales += voucher.netAmount
                monthlyTaxableSales += voucher.taxableAmount
                netMonthlyGst += taxTotal
            }

            "SALE_RETURN" -> {
                thisMonthSales -= voucher.netAmount
                monthlyTaxableSales -= voucher.taxableAmount
                netMonthlyGst -= taxTotal
            }

            "PURCHASE" -> {
                thisMonthPurchases += voucher.netAmount
                monthlyTaxablePurchases += voucher.taxableAmount
                netMonthlyGst -= taxTotal
            }

            "PURCHASE_RETURN" -> {
                thisMonthPurchases -= voucher.netAmount
                monthlyTaxablePurchases -= voucher.taxableAmount
                netMonthlyGst += taxTotal
            }
        }
    }
    return DashboardVoucherSummary(
        thisMonthSales = thisMonthSales,
        thisMonthPurchases = thisMonthPurchases,
        netProfit = monthlyTaxableSales - monthlyTaxablePurchases,
        gstValue = netMonthlyGst
    )
}

internal fun computeDashboardBalanceSnapshot(
    ledgerEntries: List<LedgerEntry>,
    parties: List<Party>,
    ledgerAccounts: List<com.mavo.app.data.LedgerAccount> = emptyList()
): DashboardBalanceSnapshot {
    var cash = 0.0
    var bank = 0.0
    ledgerAccounts.forEach { account ->
        val signedOpening =
            if (account.balanceType == "DR") account.openingBalance else -account.openingBalance
        when (account.name) {
            "Cash" -> cash += signedOpening
            "Bank" -> bank += signedOpening
        }
    }
    val validPartyIds = parties.map { it.id }.toSet()
    val unambiguousLegacyHeadToId = parties
        .groupBy { "Party: ${it.name}" }
        .filterValues { it.size == 1 }
        .mapValues { (_, list) -> list.first().id }
    val partyBalances = mutableMapOf<String, Double>()
    parties.forEach { party ->
        val opening =
            if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
        partyBalances[party.id] = opening
    }
    ledgerEntries.forEach { entry ->
        val change = entry.debit - entry.credit
        when {
            entry.accountHead == "Cash" -> cash += change
            entry.accountHead == "Bank" -> bank += change
            entry.partyId != null -> {
                if (entry.partyId in validPartyIds) {
                    partyBalances[entry.partyId] = (partyBalances[entry.partyId] ?: 0.0) + change
                }
            }

            entry.accountHead.startsWith("Party:") -> {
                val resolvedId = unambiguousLegacyHeadToId[entry.accountHead]
                if (resolvedId != null && resolvedId in validPartyIds) {
                    partyBalances[resolvedId] = (partyBalances[resolvedId] ?: 0.0) + change
                }
            }
        }
    }
    var rec = 0.0
    var pay = 0.0
    partyBalances.values.forEach { netBalance ->
        if (netBalance > 0.0) rec += netBalance
        else if (netBalance < 0.0) pay += abs(netBalance)
    }
    return DashboardBalanceSnapshot(cash, bank, rec, pay)
}

/** Same balance calculation over grouped SQL totals and compact party/account rows. */
internal fun computeDashboardBalanceSnapshotFromTotals(
    balances: List<DashboardLedgerAmount>,
    parties: List<PartySummary>,
    cashBankOpenings: List<DashboardLedgerAmount> = emptyList()
): DashboardBalanceSnapshot {
    var cash = 0.0
    var bank = 0.0
    cashBankOpenings.forEach { opening ->
        when (opening.accountHead) {
            "Cash" -> cash += opening.amount
            "Bank" -> bank += opening.amount
        }
    }
    val validPartyIds = parties.mapTo(HashSet()) { it.id }
    val legacyPartyIds = parties.groupBy { "Party: ${it.name}" }
        .filterValues { it.size == 1 }
        .mapValues { (_, matches) -> matches.first().id }
    val partyBalances = parties.associate { party ->
        party.id to if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
    }.toMutableMap()

    balances.forEach { balance ->
        when {
            balance.accountHead == "Cash" -> cash += balance.amount
            balance.accountHead == "Bank" -> bank += balance.amount
            balance.partyId != null && balance.partyId in validPartyIds ->
                partyBalances[balance.partyId] =
                    (partyBalances[balance.partyId] ?: 0.0) + balance.amount

            balance.accountHead.startsWith("Party:") -> {
                val partyId = legacyPartyIds[balance.accountHead]
                if (partyId != null) partyBalances[partyId] =
                    (partyBalances[partyId] ?: 0.0) + balance.amount
            }
        }
    }
    var receivable = 0.0
    var payable = 0.0
    partyBalances.values.forEach { balance ->
        if (balance > 0.0) receivable += balance else if (balance < 0.0) payable += abs(balance)
    }
    return DashboardBalanceSnapshot(cash, bank, receivable, payable)
}

@Immutable
data class KpiDetails(
    val title: String,
    val amount: String,
    val highlight: Color
)

/**
 * KPI amount text: one uniform ink colour for every card (black-ish in
 * light, soft white in dark). Negatives show only a red "(−)" marker before
 * the absolute amount; positives show no sign. (Highlight colour is kept
 * for the analytics popup chart only.)
 */
@Composable
fun KpiAmountText(
    amount: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val negative = amount.startsWith("-")
    val annotated = buildAnnotatedString {
        if (negative) {
            withStyle(SpanStyle(color = AppColors.kpiNegative)) { append("(−) ") }
            append(amount.removePrefix("-"))
        } else {
            append(amount)
        }
    }
    Text(
        text = annotated,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        color = AppColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** KPI cards whose value is a running balance, not a period flow. */
internal val kpiBalanceTitles = setOf(
    "Receivables", "Payables", "Cash Account", "Bank & UPI", "Inventory"
)

/**
 * The one chart-colour rule shared by the tablet outer cards and the
 * analytics popup (inner chart), so both always agree:
 * Purchase/Payables are always red; a series sitting on zero is black ink;
 * a negative series (balance below zero, or a flow period in loss) is red;
 * everything else is green.
 */
internal fun kpiChartColor(title: String, series: List<Double>): Color = when {
    title == "Purchase" || title == "Payables" -> AppColors.error
    series.isEmpty() || series.all { it == 0.0 } -> AppColors.textPrimary
    title in kpiBalanceTitles -> if ((series.lastOrNull()
            ?: 0.0) < 0.0
    ) AppColors.error else AppColors.success

    else -> if (series.sum() < 0.0) AppColors.error else AppColors.success
}

/** Signed party openings keyed by party id only (never aliased, or a party counts twice). */
internal fun analyticsPartyOpenings(
    parties: List<PartySummary>
): Map<String, Double> = parties.associate { party ->
    party.id to if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
}

/** Legacy "Party: name" ledger heads -> party id, for unambiguous names only. */
internal fun analyticsPartyHeadToId(
    parties: List<PartySummary>
): Map<String, String> = parties.groupBy { it.name }.values
    .filter { it.size == 1 }
    .associate { matches -> "Party: ${matches.single().name}" to matches.single().id }

enum class ChartType { LINE, BAR }
enum class AnalyticsFilter(val label: String) {
    TODAY("Today"), THIS_WEEK("This Week"), THIS_MONTH("This Month"),
    THIS_QUARTER("This Quarter"), THIS_YEAR("This Year"),
}

/**
 * Dispatcher router for DashboardScreen.
 * Delegates to [DashboardScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AppViewModel,
    dashboardViewModel: DashboardViewModel,
    isDesktop: Boolean = false,
    modifier: Modifier = Modifier,
    onQuickAction: (String) -> Unit,
    onVoucherClick: (String) -> Unit = {}
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    DashboardScreenContent(
        viewModel = viewModel,
        dashboardViewModel = dashboardViewModel,
        modifier = modifier,
        isTablet = isTablet,
        onQuickAction = onQuickAction,
        onVoucherClick = onVoucherClick
    )
}

/**
 * Unified Android screen view for Dashboard (phone and tablet).
 * Adapts header, KPI cards, recent/notifications split, and analytics popup based on [isTablet].
 */
@Composable
fun DashboardScreenContent(
    viewModel: AppViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onQuickAction: (String) -> Unit,
    onVoucherClick: (String) -> Unit = {}
) {
    val windowWidthSizeClass = LocalAppWindowSizeClass.current
    val config = LocalConfiguration.current
    val isPortraitWindow = config.screenWidthDp <= config.screenHeightDp
    val pagePadding = if (isTablet) (if (isPortraitWindow) 32.dp else 24.dp) else 16.dp
    val pagePaddingEnd = if (isTablet) (if (isPortraitWindow) 32.dp else 40.dp) else 16.dp

    val vouchersReadState by viewModel.dashboardRecentVouchersUiState.collectAsStateWithLifecycle()
    val voucherMetricsState by viewModel.dashboardVoucherMetricsUiState.collectAsStateWithLifecycle()
    val ledgerBalancesState by viewModel.dashboardBalancesUiState.collectAsStateWithLifecycle()
    val inventoryValueState by viewModel.dashboardInventoryValueUiState.collectAsStateWithLifecycle()
    val profileReadState by viewModel.profileUiState.collectAsStateWithLifecycle()
    val partySummariesReadState by viewModel.dashboardPartySummariesUiState.collectAsStateWithLifecycle()
    val cashBankOpeningsReadState by viewModel.dashboardCashBankOpeningsUiState.collectAsStateWithLifecycle()
    val recentTransactions = vouchersReadState.valueOrEmpty()
    // Notifications are disconnected for now; skip collecting lowStock rows on Home startup.
    val lowStockProducts = emptyList<com.mavo.app.data.DashboardLowStockProduct>()
    val partySummaries = partySummariesReadState.valueOrEmpty()
    val cashBankOpenings = cashBankOpeningsReadState.valueOrEmpty()
    val profile = when (val state = profileReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue
        UiLoadState.Loading -> null
    }
    val voucherMetrics = when (val state = voucherMetricsState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue
        UiLoadState.Loading -> null
    }
    val ledgerBalances = ledgerBalancesState.valueOrEmpty()
    val inventoryValue = when (val state = inventoryValueState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue ?: 0.0
        UiLoadState.Loading -> 0.0
    }
    var vouchers by remember { mutableStateOf(emptyList<Voucher>()) }
    var ledgerEntries by remember { mutableStateOf(emptyList<LedgerEntry>()) }
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var voucherItems by remember { mutableStateOf(emptyList<com.mavo.app.data.VoucherItem>()) }
    val partyNameMap by viewModel.partyNameMap.collectAsStateWithLifecycle()
    val readStates = listOf(
        vouchersReadState,
        voucherMetricsState,
        ledgerBalancesState,
        inventoryValueState,
        profileReadState,
        partySummariesReadState,
        cashBankOpeningsReadState
    )
    val voucherMetricsReady = voucherMetricsState != UiLoadState.Loading
    val partyBalancesReady =
        ledgerBalancesState != UiLoadState.Loading && partySummariesReadState != UiLoadState.Loading
    val cashBankReady =
        ledgerBalancesState != UiLoadState.Loading && cashBankOpeningsReadState != UiLoadState.Loading
    val inventoryReady = inventoryValueState != UiLoadState.Loading
    val hasUncachedError = readStates.any { it is UiLoadState.Error && !it.hasCachedValue }
    val hasCachedError = readStates.any { it is UiLoadState.Error && it.hasCachedValue }
    val isVoucherDataUnavailable = when (val state = vouchersReadState) {
        UiLoadState.Loading -> true
        is UiLoadState.Error -> !state.hasCachedValue
        else -> false
    }
    val currentFinancialYear by viewModel.financialYear.collectAsStateWithLifecycle()
    val headerState = remember(profile, currentFinancialYear) {
        DashboardHeaderState(
            fyLabel = profile?.fyLabel?.takeIf { it.isNotBlank() } ?: currentFinancialYear,
            businessName = profile?.businessName.orEmpty(),
            gstin = profile?.gstin.orEmpty()
        )
    }

    var currentDateText by remember {
        mutableStateOf(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            currentDateText = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())
        }
    }

    var selectedAnalyticsCard by remember { mutableStateOf<KpiDetails?>(null) }
    var analyticsFilterByCard by remember { mutableStateOf(mapOf<String, AnalyticsFilter>()) }
    var analyticsChartTypeByCard by remember { mutableStateOf(mapOf<String, ChartType>()) }
    // Lists are collected from the start on phone and tablet alike, so a KPI
    // tap opens the analytics popup immediately (no loading dialog between
    // the tap and the popup swipe-up); the series recomputes as flows emit.
    LaunchedEffect(Unit) {
        combine(
            combine(
                viewModel.vouchersUiState,
                viewModel.productsUiState,
                viewModel.ledgerEntriesUiState
            ) { voucherState, productState, ledgerState ->
                Triple(voucherState, productState, ledgerState)
            },
            viewModel.voucherItemsUiState
        ) { coreStates, itemsState ->
            coreStates to itemsState
        }.collect { (coreStates, itemsState) ->
            val (voucherState, productState, ledgerState) = coreStates
            vouchers = voucherState.valueOrEmpty()
            products = productState.valueOrEmpty()
            ledgerEntries = ledgerState.valueOrEmpty()
            voucherItems = itemsState.valueOrEmpty()
        }
    }

    val scrollState = rememberScrollState()

    val voucherSummary = DashboardVoucherSummary(
        thisMonthSales = voucherMetrics?.sales ?: 0.0,
        thisMonthPurchases = voucherMetrics?.purchases ?: 0.0,
        netProfit = (voucherMetrics?.taxableSales ?: 0.0) - (voucherMetrics?.taxablePurchases
            ?: 0.0),
        gstValue = voucherMetrics?.gst ?: 0.0
    )
    val balanceSnapshot = remember(ledgerBalances, partySummaries, cashBankOpenings) {
        computeDashboardBalanceSnapshotFromTotals(ledgerBalances, partySummaries, cashBankOpenings)
    }
    // Openings feeding the balance-card analytics series, so the last point
    // of Receivables/Payables/Cash/Bank matches the card amount.
    val analyticsCashOpening = remember(cashBankOpenings) {
        cashBankOpenings.filter { it.accountHead == "Cash" }.sumOf { it.amount }
    }
    val analyticsBankOpening = remember(cashBankOpenings) {
        cashBankOpenings.filter { it.accountHead == "Bank" }.sumOf { it.amount }
    }
    val analyticsPartyOpenings = remember(partySummaries) {
        analyticsPartyOpenings(partySummaries)
    }
    val analyticsPartyHeadToId = remember(partySummaries) {
        analyticsPartyHeadToId(partySummaries)
    }

    var showNotifications by remember { mutableStateOf(false) }

    val notifications = emptyList<DashboardNotification>()
    var readNotificationKeys by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<String>()) }
    val unreadNotificationCount = notifications.count { it.key !in readNotificationKeys }

    val showGstCard by remember(profile) { derivedStateOf { profile?.gstin?.isNotBlank() == true } }

    val tabActive = com.mavo.app.ui.LocalTabActive.current
    BackHandler(enabled = tabActive && selectedAnalyticsCard != null) {
        selectedAnalyticsCard = null
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .then(
                    if (isTablet) {
                        Modifier
                            .widthIn(
                                max = if (isPortraitWindow) {
                                    windowWidthSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified
                                } else {
                                    Dp.Unspecified
                                }
                            )
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .align(if (isPortraitWindow) Alignment.TopCenter else Alignment.TopStart)
                    } else {
                        Modifier.fillMaxSize()
                    }
                )
                .verticalScroll(scrollState)
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = pagePadding, end = pagePaddingEnd)
                    .padding(top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(
                            if (LocalAppTheme.current.isDark) R.drawable.ic_mavo_logo_on_dark
                            else R.drawable.ic_mavo_logo
                        ),
                        contentDescription = "Mavo Logo",
                        modifier = Modifier.size(if (isTablet) 60.dp else 52.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isTablet) 16.dp else 16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "FY ${headerState.fyLabel}",
                            fontSize = if (isTablet) 20.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = currentDateText,
                            fontSize = if (isTablet) 20.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (isTablet) {
                        Text(
                            text = headerState.businessName.ifBlank { "Mavo" },
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        // Notifications are disabled for now: the bell icon
                        // stays, but its popup/badge/logic are disconnected
                        // (the DropdownMenu below is kept for later use).
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Surface.sectionHeaderBg)
                                    .border(1.dp, Surface.borderLight, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Notification,
                                    contentDescription = "Notifications",
                                    tint = AppColors.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showNotifications,
                                onDismissRequest = { showNotifications = false },
                                modifier = Modifier.background(
                                    AppColors.cardBg,
                                    RoundedCornerShape(16.dp)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Notifications",
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.textPrimary
                                        )
                                    },
                                    onClick = {}
                                )
                                if (lowStockProducts.isEmpty() && balanceSnapshot.outstandingReceivable <= 0.0 && balanceSnapshot.outstandingPayable <= 0.0) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "All caught up. No stock alerts or outstanding dues.",
                                                color = AppColors.textSecondary
                                            )
                                        },
                                        onClick = { showNotifications = false }
                                    )
                                }
                                lowStockProducts.forEach { product ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = if (product.currentStock <= 0.0) "Out of stock: ${product.name}" else "Low stock: ${product.name}",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.textPrimary
                                                )
                                                Text(
                                                    "Stock ${product.currentStock} ${product.unit} · reorder at ${product.lowStockThreshold}",
                                                    fontSize = 13.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            showNotifications = false
                                            onQuickAction("LOW_STOCK")
                                        }
                                    )
                                }
                                if (balanceSnapshot.outstandingReceivable > 0.0) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    "Receivables outstanding",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.textPrimary
                                                )
                                                Text(
                                                    "${Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable)} to collect",
                                                    fontSize = 13.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            showNotifications = false
                                            onQuickAction("PARTIES")
                                        }
                                    )
                                }
                                if (balanceSnapshot.outstandingPayable > 0.0) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    "Payables outstanding",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.textPrimary
                                                )
                                                Text(
                                                    "${Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable)} to pay",
                                                    fontSize = 13.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            showNotifications = false
                                            onQuickAction("PARTIES")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isTablet) {
                    Text(
                        text = headerState.businessName.ifBlank { "Mavo" },
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                }
            }

            // Main Content Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = pagePadding, end = pagePaddingEnd)
                    .padding(top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (hasCachedError || hasUncachedError) {
                    DashboardReadStateCard(
                        isLoading = false,
                        hasCachedValue = hasCachedError,
                        isTablet = isTablet,
                        onRetry = viewModel::retryFailedReads
                    )
                }

                // Remembered: render each KPI card as soon as its own query finishes
                // instead of blanking the whole grid until the slowest query lands.
                val cardList = remember(
                    voucherSummary,
                    balanceSnapshot,
                    inventoryValue,
                    showGstCard,
                    voucherMetricsReady,
                    partyBalancesReady,
                    cashBankReady,
                    inventoryReady
                ) {
                    fun formatIfReady(ready: Boolean, value: Double) =
                        if (ready) Utils.formatIndianCurrency(value) else "\u2014"
                    buildList {
                    add(
                        KpiDetails(
                            "Sales",
                            formatIfReady(voucherMetricsReady, voucherSummary.thisMonthSales),
                            AppColors.kpiPositive
                        )
                    )
                    add(
                        KpiDetails(
                            "Purchase",
                            formatIfReady(voucherMetricsReady, voucherSummary.thisMonthPurchases),
                            AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Profit & Loss",
                            formatIfReady(voucherMetricsReady, voucherSummary.netProfit),
                            if (voucherSummary.netProfit >= 0) AppColors.kpiPositive else AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Receivables",
                            formatIfReady(
                                partyBalancesReady,
                                balanceSnapshot.outstandingReceivable
                            ),
                            AppColors.kpiWarning
                        )
                    )
                    add(
                        KpiDetails(
                            "Payables",
                            formatIfReady(partyBalancesReady, balanceSnapshot.outstandingPayable),
                            AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Cash Account",
                            formatIfReady(cashBankReady, balanceSnapshot.cashBalance),
                            AppColors.kpiCash
                        )
                    )
                    add(
                        KpiDetails(
                            "Bank & UPI",
                            formatIfReady(cashBankReady, balanceSnapshot.bankBalance),
                            AppColors.kpiBank
                        )
                    )
                    add(
                        KpiDetails(
                            "Inventory",
                            formatIfReady(inventoryReady, inventoryValue),
                            AppColors.primaryText
                        )
                    )
                    if (showGstCard) {
                        add(
                            KpiDetails(
                                "GST",
                                formatIfReady(voucherMetricsReady, voucherSummary.gstValue),
                                AppColors.kpiPositive
                            )
                        )
                    }
                    }
                }

                if (hasUncachedError && cardList.all { it.amount == "\u2014" }) {
                    DashboardReadStateCard(
                        isLoading = false,
                        hasCachedValue = false,
                        isTablet = isTablet,
                        onRetry = viewModel::retryFailedReads
                    )
                } else {
                    DashboardKpiHorizontalGrid(
                        cards = cardList,
                        vouchers = vouchers,
                        products = products,
                        ledgerEntries = ledgerEntries,
                        voucherItems = voucherItems,
                        isTablet = isTablet,
                        analyticsFilterByCard = analyticsFilterByCard,
                        cashOpening = analyticsCashOpening,
                        bankOpening = analyticsBankOpening,
                        partyOpenings = analyticsPartyOpenings,
                        partyHeadToId = analyticsPartyHeadToId,
                        onCardClick = { selectedAnalyticsCard = it }
                    )
                }

                // No explicit Spacer here: the parent column's spacedBy(16)
                // already separates KPI grid and quick actions; stacking a
                // Spacer on top made the gap read too airy.
                DashboardQuickActionsRow(
                    isTablet = isTablet,
                    onQuickAction = onQuickAction
                )

                val recentSection: @Composable () -> Unit = {
                    DashboardRecentTransactionsSection(
                        recentTransactions = recentTransactions,
                        partyNameMap = partyNameMap,
                        isVoucherDataUnavailable = isVoucherDataUnavailable,
                        vouchersReadState = vouchersReadState,
                        isTablet = isTablet,
                        onRetry = viewModel::retryFailedReads,
                        onSeeAll = { onQuickAction("VOUCHERS") },
                        onVoucherClick = onVoucherClick
                    )
                }

                if (isTablet) {
                    val notificationsSection: @Composable () -> Unit = {
                        DashboardNotificationsSection(
                            notifications = notifications,
                            readKeys = readNotificationKeys,
                            unreadCount = unreadNotificationCount,
                            onItemClick = { notification ->
                                readNotificationKeys = readNotificationKeys + notification.key
                                onQuickAction(notification.action)
                            },
                            onMarkAllRead = {
                                readNotificationKeys = notifications.map { it.key }.toSet()
                            }
                        )
                    }
                    // Notifications section disconnected for now (see bell
                    // icon note above); the section composable is kept.
                    if (isPortraitWindow) {
                        recentSection()
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(32.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1.15f)) { recentSection() }
                        }
                    }
                } else {
                    // Parent spacedBy(16) separates quick actions and Recent
                    // (same as tablet portrait) — no extra Spacer.
                    recentSection()
                }
            }
        }

        if (selectedAnalyticsCard != null) {
            KpiAnalyticsPopup(
                card = selectedAnalyticsCard!!,
                vouchers = vouchers,
                products = products,
                ledgerEntries = ledgerEntries,
                voucherItems = voucherItems,
                cashOpening = analyticsCashOpening,
                bankOpening = analyticsBankOpening,
                partyOpenings = analyticsPartyOpenings,
                partyHeadToId = analyticsPartyHeadToId,
                analyticsFilter = analyticsFilterByCard[selectedAnalyticsCard?.title]
                    ?: AnalyticsFilter.THIS_MONTH,
                chartType = analyticsChartTypeByCard[selectedAnalyticsCard?.title]
                    ?: ChartType.LINE,
                isTablet = isTablet,
                onFilterChange = {
                    analyticsFilterByCard =
                        analyticsFilterByCard + (selectedAnalyticsCard?.title.orEmpty() to it)
                },
                onChartTypeChange = {
                    analyticsChartTypeByCard =
                        analyticsChartTypeByCard + (selectedAnalyticsCard?.title.orEmpty() to it)
                },
                onDismiss = { selectedAnalyticsCard = null }
            )
        }
    }
}

@Immutable
internal data class DashboardVoucherSummary(
    val thisMonthSales: Double = 0.0,
    val thisMonthPurchases: Double = 0.0,
    val netProfit: Double = 0.0,
    val gstValue: Double = 0.0
)

@Immutable
private data class DashboardNotification(
    val key: String,
    val title: String,
    val subtitle: String,
    val action: String
)

@Composable
private fun DashboardNotificationsSection(
    notifications: List<DashboardNotification>,
    readKeys: Set<String>,
    unreadCount: Int,
    onItemClick: (DashboardNotification) -> Unit,
    onMarkAllRead: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notifications",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            if (unreadCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AppColors.error)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = unreadCount.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (unreadCount > 0) {
                Text(
                    text = "Mark all read",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onMarkAllRead)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }

        // Flat section (no card): heading + divider-separated rows already
        // group this; the card added no interaction of its own.
        Column(modifier = Modifier.fillMaxWidth()) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All caught up. No stock alerts or outstanding dues.",
                        fontSize = 16.sp,
                        color = AppColors.textTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(scrollState)
                        .verticalFadeEdges(scrollState, fadeColor = AppColors.screenBg)
                ) {
                    notifications.forEachIndexed { index, notification ->
                        if (index > 0) {
                            HorizontalDivider(color = AppColors.divider)
                        }
                        val isUnread = notification.key !in readKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .premiumClickable { onItemClick(notification) }
                                .padding(vertical = 16.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (isUnread) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.error)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notification.title,
                                    fontSize = 16.sp,
                                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = notification.subtitle,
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

@Composable
private fun DashboardRecentTransactionsSection(
    recentTransactions: List<Voucher>,
    partyNameMap: Map<String, String>,
    isVoucherDataUnavailable: Boolean,
    vouchersReadState: UiLoadState<List<Voucher>>,
    isTablet: Boolean,
    onRetry: () -> Unit,
    onSeeAll: () -> Unit,
    onVoucherClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent",
                fontSize = if (isTablet) 20.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "View all",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.textSecondary,
                modifier = Modifier
                    .height(48.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = 8.dp)
                    .clickable(onClick = onSeeAll)
            )
        }

        if (isVoucherDataUnavailable) {
            DashboardReadStateCard(
                isLoading = vouchersReadState == UiLoadState.Loading,
                hasCachedValue = false,
                isTablet = isTablet,
                onRetry = onRetry
            )
        } else if (recentTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeTokens.card)
                    .background(AppColors.cardBg)
                    .padding(vertical = if (isTablet) 32.dp else 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recent items yet.",
                    fontSize = if (isTablet) 16.sp else 13.sp,
                    color = AppColors.textTertiary
                )
            }
        } else {
            // Same scroll wheel as the Parties list: LazyColumn +
            // lazyListScrollbar + default fades, overscroll chaining to the
            // dashboard page behind (no nested-scroll blocker).
            val recentListState = rememberLazyListState()
            val recentScrollable by remember {
                derivedStateOf {
                    recentListState.canScrollForward || recentListState.canScrollBackward
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                elevation = CardDefaults.cardElevation(0.dp),
                shape = if (isTablet) RoundedCornerShape(24.dp) else ShapeTokens.card,
                border = BorderStroke(1.dp, if (isTablet) AppColors.border else Surface.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Fixed column header (grey), like the Parties list: the
                    // rows scroll underneath it, never past it.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface.sectionHeaderBg)
                            .padding(
                                start = if (isTablet) 32.dp else 16.dp,
                                end = if (isTablet) 32.dp else 16.dp,
                                top = 8.dp,
                                bottom = 8.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Name",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textSecondary
                        )
                        Text(
                            text = "Amount",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textSecondary
                        )
                    }
                    HorizontalDivider(color = AppColors.divider)
                    LazyColumn(
                        state = recentListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (isTablet) 480.dp else 380.dp)
                            .verticalFadeEdges(recentListState, fadeColor = AppColors.cardBg)
                            .lazyListScrollbar(recentListState),
                        // Shift clear of the scrollbar thumb while it shows.
                        contentPadding = PaddingValues(
                            end = if (recentScrollable) 16.dp else 0.dp
                        )
                    ) {
                        itemsIndexed(
                            items = recentTransactions,
                            key = { _, voucher -> voucher.id }
                        ) { index, voucher ->
                            Column {
                            if (index > 0) {
                                HorizontalDivider(
                                    color = AppColors.divider,
                                    modifier = Modifier.padding(horizontal = if (isTablet) 16.dp else 16.dp)
                                )
                            }
                                val displayName = remember(
                                    voucher.id,
                                    voucher.partyId,
                                    voucher.narration,
                                    voucher.type,
                                    partyNameMap
                                ) {
                                    getVoucherDisplayName(voucher, partyNameMap)
                                }
                                val subtitleText = remember(voucher.type, voucher.voucherNo) {
                                    "${dashboardTypeLabel(voucher.type)} - ${voucher.voucherNo.ifBlank { "\u2014" }}"
                                }
                                val amountText = remember(voucher.type, voucher.netAmount) {
                                    "${dashboardAmountSign(voucher.type)}${
                                        Utils.formatIndianCurrency(
                                            voucher.netAmount
                                        )
                                    }"
                                }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .premiumClickable(animatePress = false) { onVoucherClick(voucher.id) }
                                    .padding(
                                        start = if (isTablet) 32.dp else 16.dp,
                                        end = if (isTablet) 32.dp else 16.dp,
                                        top = if (isTablet) 16.dp else 8.dp,
                                        bottom = if (isTablet) 16.dp else 8.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        fontSize = if (isTablet) 20.sp else 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = subtitleText,
                                        fontSize = if (isTablet) 13.sp else 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(if (isTablet) 16.dp else 16.dp))
                                Text(
                                    text = amountText,
                                    fontSize = if (isTablet) 20.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                            }
                            }
                        }
                    }

                }
            }
        }
    }
}

@Composable
private fun DashboardReadStateCard(
    isLoading: Boolean,
    hasCachedValue: Boolean,
    isTablet: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Silent background load: no "Loading your books…" card while data arrives.
    if (isLoading) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isLoading -> MaterialTheme.colorScheme.surfaceContainerLow
                hasCachedValue -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.errorContainer
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTablet) 16.dp else 16.dp,
                    vertical = if (isTablet) 16.dp else 16.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = when {
                    hasCachedValue -> "Showing saved data. Some records could not refresh."
                    else -> "Some records are unavailable. Retry to load them."
                },
                color = if (hasCachedValue) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                style = if (isTablet) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium
            )
            if (!isLoading) {
                TextButton(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}

private fun dashboardTypeLabel(type: String): String = when (type) {
    "SALE" -> "Sale"
    "PURCHASE" -> "Purchase"
    "SALE_RETURN" -> "Sale return"
    "PURCHASE_RETURN" -> "Purchase return"
    "CREDIT_NOTE" -> "Credit note"
    "DEBIT_NOTE" -> "Debit note"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    else -> type.lowercase(Locale.ROOT).replace('_', ' ')
        .replaceFirstChar { it.uppercase(Locale.ROOT) }
}

private fun dashboardAmountSign(type: String): String = when (type) {
    "SALE", "RECEIPT", "INCOME", "PURCHASE_RETURN", "DEBIT_NOTE" -> "+ "
    "PURCHASE", "PAYMENT", "EXPENSE", "SALE_RETURN", "CREDIT_NOTE" -> "\u2212 "
    else -> ""
}

@Composable
private fun DashboardQuickActionsRow(
    isTablet: Boolean,
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        DashboardQuickActionItem(
            label = "Products",
            icon = AppIcons.Items,
            isTablet = isTablet,
            onClick = { onQuickAction("PRODUCTS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Chart of Accounts",
            icon = AppIcons.BookOpen,
            maxLines = 2,
            isTablet = isTablet,
            onClick = { onQuickAction("LEDGER_BOOKS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Reports",
            icon = AppIcons.ClipboardText,
            isTablet = isTablet,
            onClick = { onQuickAction("REPORTS") },
            modifier = Modifier.weight(1f)
        )
        DashboardQuickActionItem(
            label = "Create",
            icon = AppIcons.Add,
            hero = true,
            isTablet = isTablet,
            onClick = { onQuickAction("NEW_VOUCHER") },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DashboardQuickActionItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    hero: Boolean = false,
    isTablet: Boolean = false
) {
    val heroInteractionSource = remember { MutableInteractionSource() }
    val heroPressed by heroInteractionSource.collectIsPressedAsState()
    val heroRotation by animateFloatAsState(
        targetValue = if (hero && !isTablet && heroPressed) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heroPlusRotation"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            // Layer 1: the tapped quick action (e.g. Home's mid-screen
            // "Create" tile) is the morph origin — not the Vouchers FAB.
            .captureMorphOrigin { MorphOrigins.createFab = it }
            .then(
                if (isTablet) {
                    Modifier.premiumClickable(onClick = onClick, shape = ShapeTokens.card)
                } else if (hero) {
                    // Navigate on release like every other quick action — the
                    // old 130ms delay so the plus rotation could play read
                    // as a dead/laggy tap.
                    Modifier
                        .clip(ShapeTokens.card)
                        .m3SpringPress(interactionSource = heroInteractionSource)
                        .clickable(
                            interactionSource = heroInteractionSource,
                            indication = ripple(),
                            onClick = onClick
                        )
                } else {
                    Modifier.premiumClickable(onClick = onClick, shape = ShapeTokens.card)
                }
            )
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isTablet) 88.dp else 60.dp)
                .clip(ShapeTokens.card)
                .background(if (hero) Lime.lime400 else AppColors.sectionHeaderBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (hero && !isTablet) com.mavo.app.ui.OverlayTokens.onAccentDark else AppColors.textPrimary,
                modifier = Modifier
                    .size(if (isTablet) 38.dp else 26.dp)
                    .graphicsLayer { rotationZ = heroRotation }
            )
        }
        Spacer(modifier = Modifier.height(if (isTablet) 16.dp else 8.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = if (isTablet) 16.sp else 13.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DashboardKpiHorizontalGrid(
    cards: List<KpiDetails>,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    voucherItems: List<com.mavo.app.data.VoucherItem> = emptyList(),
    isTablet: Boolean,
    onCardClick: (KpiDetails) -> Unit,
    modifier: Modifier = Modifier,
    analyticsFilterByCard: Map<String, AnalyticsFilter> = emptyMap(),
    cashOpening: Double = 0.0,
    bankOpening: Double = 0.0,
    partyOpenings: Map<String, Double> = emptyMap(),
    partyHeadToId: Map<String, String> = emptyMap()
) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .horizontalFadeEdges(listState),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        items(cards) { card ->
            CompactKpiCard(
                details = card,
                vouchers = vouchers,
                products = products,
                ledgerEntries = ledgerEntries,
                isTablet = isTablet,
                // Outer line follows the chip chosen in that card's analytics popup
                // (Month until the user picks otherwise).
                analyticsFilter = analyticsFilterByCard[card.title] ?: AnalyticsFilter.THIS_MONTH,
                cashOpening = cashOpening,
                bankOpening = bankOpening,
                partyOpenings = partyOpenings,
                partyHeadToId = partyHeadToId,
                voucherItems = voucherItems,
                onClick = { onCardClick(card) }
            )
        }
    }
}

@Composable
private fun CompactKpiCard(
    modifier: Modifier = Modifier,
    details: KpiDetails,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    isTablet: Boolean,
    onClick: () -> Unit,
    analyticsFilter: AnalyticsFilter = AnalyticsFilter.THIS_MONTH,
    cashOpening: Double = 0.0,
    bankOpening: Double = 0.0,
    partyOpenings: Map<String, Double> = emptyMap(),
    partyHeadToId: Map<String, String> = emptyMap(),
    voucherItems: List<com.mavo.app.data.VoucherItem> = emptyList()
) {
    if (isTablet) {
        val series = remember(
            details.title, analyticsFilter, vouchers, products, ledgerEntries,
            cashOpening, bankOpening, partyOpenings, partyHeadToId, voucherItems
        ) {
            computeAnalyticsPoints(
                details.title, analyticsFilter, vouchers, products, ledgerEntries,
                cashOpening = cashOpening,
                bankOpening = bankOpening,
                partyOpenings = partyOpenings,
                partyHeadToId = partyHeadToId,
                voucherItems = voucherItems
            ).map { it.value }
        }
        Card(
            modifier = modifier
                .width(340.dp)
                .height(204.dp)
                .premiumClickable(onClick = onClick, shape = ShapeTokens.card),
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = details.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                KpiAmountText(
                    amount = details.amount,
                    fontSize = 39.sp
                )
                // Same rule as the popup chart: red/green by sign, black on zero.
                val chartColor = kpiChartColor(details.title, series)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = AppColors.divider.copy(alpha = 0.7f),
                            start = Offset(size.width * 0.62f, 0f),
                            end = Offset(size.width * 0.62f, size.height),
                            strokeWidth = 1f
                        )
                        if (series.size >= 2) {
                            val rawMin = series.minOrNull() ?: 0.0
                            val rawMax = series.maxOrNull() ?: 0.0
                            val rawRange = (rawMax - rawMin).coerceAtLeast(1.0)
                            val minValue = rawMin - rawRange * 0.35
                            val maxValue = rawMax + rawRange * 0.35
                            val valueRange = maxValue - minValue
                            val chartWidth = size.width
                            val chartHeight = size.height
                            fun yFor(value: Double): Float =
                                (chartHeight - ((value - minValue) / valueRange * chartHeight)).toFloat()

                            val points = series.mapIndexed { index, value ->
                                Offset(
                                    chartWidth * index / (series.size - 1),
                                    yFor(value)
                                )
                            }
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.size - 1) {
                                    val p0 = points[(i - 1).coerceAtLeast(0)]
                                    val p1 = points[i]
                                    val p2 = points[i + 1]
                                    val p3 = points[(i + 2).coerceAtMost(points.size - 1)]
                                    cubicTo(
                                        p1.x + (p2.x - p0.x) / 6f,
                                        p1.y + (p2.y - p0.y) / 6f,
                                        p2.x - (p3.x - p1.x) / 6f,
                                        p2.y - (p3.y - p1.y) / 6f,
                                        p2.x, p2.y
                                    )
                                }
                            }
                            // Line only, no gradient area fill under it (tablet cards):
                            // a flat series sits on zero, a moving series traces its line.
                            drawPath(linePath, chartColor, style = Stroke(width = 3f))
                        }
                    }
                }
            }
        }
    } else {
        Card(
            modifier = modifier
                .width(165.dp)
                .height(88.dp)
                .premiumClickable(onClick = onClick, shape = ShapeTokens.card),
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = details.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider(color = AppColors.divider)
                }
                KpiAmountText(
                    amount = details.amount,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KpiAnalyticsPopup(
    card: KpiDetails,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    analyticsFilter: AnalyticsFilter,
    chartType: ChartType,
    isTablet: Boolean,
    onFilterChange: (AnalyticsFilter) -> Unit,
    onChartTypeChange: (ChartType) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    cashOpening: Double = 0.0,
    bankOpening: Double = 0.0,
    partyOpenings: Map<String, Double> = emptyMap(),
    partyHeadToId: Map<String, String> = emptyMap(),
    voucherItems: List<com.mavo.app.data.VoucherItem> = emptyList()
) {
    val analyticsPoints = remember(
        card.title, analyticsFilter, vouchers, products, ledgerEntries,
        cashOpening, bankOpening, partyOpenings, partyHeadToId, voucherItems
    ) {
        computeAnalyticsPoints(
            card.title, analyticsFilter, vouchers, products, ledgerEntries,
            cashOpening = cashOpening,
            bankOpening = bankOpening,
            partyOpenings = partyOpenings,
            partyHeadToId = partyHeadToId,
            voucherItems = voucherItems
        )
    }
    val analyticsSeries = analyticsPoints.map { it.value }

    // Headline follows the selected chip: period total for flow cards,
    // closing balance for balance cards (Month matches the outer amount).
    val summaryDisplayValue = when {
        analyticsSeries.isEmpty() -> card.amount
        card.title in kpiBalanceTitles ->
            Utils.formatIndianCurrency(analyticsSeries.last())

        else -> Utils.formatIndianCurrency(analyticsSeries.sum())
    }
    // Same sign rule as the outer card, so inner and outer always agree.
    val chartHighlight = kpiChartColor(card.title, analyticsSeries)
    val highestValue = analyticsSeries.maxOrNull() ?: 0.0
    val lowestValue = analyticsSeries.minOrNull() ?: 0.0
    val averageValue = if (analyticsSeries.isNotEmpty()) analyticsSeries.average() else 0.0

    val periods = listOf(
        AnalyticsFilter.TODAY to "Today",
        AnalyticsFilter.THIS_WEEK to "Week",
        AnalyticsFilter.THIS_MONTH to "Month",
        AnalyticsFilter.THIS_QUARTER to "Quarter",
        AnalyticsFilter.THIS_YEAR to "Year"
    )

    var showFilterDialog by remember { mutableStateOf(false) }
    var tempFilter by remember { mutableStateOf(analyticsFilter) }
    var showChartDialog by remember { mutableStateOf(false) }
    var tempChartType by remember { mutableStateOf(chartType) }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Select Period Filter", fontSize = if (isTablet) 20.sp else 20.sp) },
            text = {
                OptionChipFlow(
                    options = periods.map { it.first.name to it.second },
                    selectedValue = tempFilter.name,
                    onSelect = { tempFilter = AnalyticsFilter.valueOf(it) }
                )
            },
            confirmButton = {
                TextButton(onClick = { onFilterChange(tempFilter); showFilterDialog = false }) {
                    Text(
                        "Save",
                        color = AppColors.primaryText,
                        fontSize = if (isTablet) 16.sp else 13.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text(
                        "Cancel",
                        color = AppColors.textSecondary,
                        fontSize = if (isTablet) 16.sp else 13.sp
                    )
                }
            }
        )
    }

    if (showChartDialog) {
        AlertDialog(
            onDismissRequest = { showChartDialog = false },
            title = { Text("Select Chart Type", fontSize = if (isTablet) 20.sp else 20.sp) },
            text = {
                OptionChipFlow(
                    options = ChartType.entries.map { it.name to it.name },
                    selectedValue = tempChartType.name,
                    onSelect = { tempChartType = ChartType.valueOf(it) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChartTypeChange(tempChartType); showChartDialog = false
                }) {
                    Text(
                        "Save",
                        color = AppColors.primaryText,
                        fontSize = if (isTablet) 16.sp else 13.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showChartDialog = false }) {
                    Text(
                        "Cancel",
                        color = AppColors.textSecondary,
                        fontSize = if (isTablet) 16.sp else 13.sp
                    )
                }
            }
        )
    }

    val popupConfig = LocalConfiguration.current
    val isLandscapeWindow = popupConfig.screenWidthDp > popupConfig.screenHeightDp

    if (isTablet) {
        val popupSideMargin = if (isLandscapeWindow) 96.dp else 24.dp
        val popupVerticalMargin = if (isLandscapeWindow) 32.dp else 24.dp
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                    .padding(horizontal = popupSideMargin, vertical = popupVerticalMargin)
                    .zIndex(100f),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isLandscapeWindow) Modifier.fillMaxHeight() else Modifier)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .zIndex(101f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.screenBg)
                ) {
                    val popupScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .then(
                                if (isLandscapeWindow) Modifier.fillMaxSize()
                                else Modifier.verticalScroll(popupScrollState)
                            )
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isLandscapeWindow) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = card.title,
                                    fontSize = 31.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary,
                                    modifier = Modifier.align(Alignment.CenterStart)
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(x = 48.dp),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    ZbCard(modifier = Modifier.width(300.dp), contentPadding = 12) {
                                        AnalyticsStat(
                                            "Highest",
                                            Utils.formatIndianCurrency(highestValue),
                                            isTablet = true
                                        )
                                    }
                                    ZbCard(modifier = Modifier.width(300.dp), contentPadding = 12) {
                                        AnalyticsStat(
                                            "Lowest",
                                            Utils.formatIndianCurrency(lowestValue),
                                            isTablet = true
                                        )
                                    }
                                    ZbCard(modifier = Modifier.width(300.dp), contentPadding = 12) {
                                        AnalyticsStat(
                                            "Average",
                                            Utils.formatIndianCurrency(averageValue),
                                            isTablet = true
                                        )
                                    }
                                }
                                CircleIconButton(
                                    icon = AppIcons.Close,
                                    contentDescription = "Close",
                                    onClick = onDismiss,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    card.title,
                                    fontSize = 31.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CircleIconButton(
                                    icon = AppIcons.Close,
                                    contentDescription = "Close",
                                    onClick = onDismiss
                                )
                            }
                        }

                        Text(
                            text = summaryDisplayValue,
                            fontSize = 39.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { tempFilter = analyticsFilter; showFilterDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Surface.sectionHeaderBg,
                                    contentColor = AppColors.textPrimary
                                ),
                                shape = ShapeTokens.pillShape,
                                border = BorderStroke(1.dp, Surface.cardBorder),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "Filter: ${analyticsFilter.label}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { tempChartType = chartType; showChartDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Surface.sectionHeaderBg,
                                    contentColor = AppColors.textPrimary
                                ),
                                shape = ShapeTokens.pillShape,
                                border = BorderStroke(1.dp, Surface.cardBorder),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "Chart: ${chartType.name}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        ZbCard(
                            modifier = Modifier.then(if (isLandscapeWindow) Modifier.weight(1f) else Modifier),
                            contentPadding = 16
                        ) {
                            AnalyticsChart(
                                points = analyticsPoints,
                                chartType = chartType,
                                highlight = chartHighlight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isLandscapeWindow) Modifier.fillMaxSize() else Modifier.height(
                                            480.dp
                                        )
                                    )
                            )
                        }

                        if (!isLandscapeWindow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                                    AnalyticsStat(
                                        "Highest",
                                        Utils.formatIndianCurrency(highestValue),
                                        isTablet = true
                                    )
                                }
                                ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                                    AnalyticsStat(
                                        "Lowest",
                                        Utils.formatIndianCurrency(lowestValue),
                                        isTablet = true
                                    )
                                }
                                ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                                    AnalyticsStat(
                                        "Average",
                                        Utils.formatIndianCurrency(averageValue),
                                        isTablet = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Phone: sliding bottom sheet (like Add Party/Customer) instead of a popup dialog.
        // skipPartiallyExpanded keeps it at one stable height; only dragging moves/dismisses it.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = AppColors.screenBg,
            modifier = modifier
        ) {
                val popupScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(popupScrollState)
                        .verticalFadeEdges(popupScrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Phone sheet: no × button — drag/scrim/back dismisses it (tablet keeps ×).
                        Text(
                            card.title,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        summaryDisplayValue,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { tempFilter = analyticsFilter; showFilterDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface.sectionHeaderBg,
                                contentColor = AppColors.textPrimary
                            ),
                            shape = ShapeTokens.pillShape,
                            border = BorderStroke(1.dp, Surface.cardBorder),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "Filter: ${analyticsFilter.label}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { tempChartType = chartType; showChartDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface.sectionHeaderBg,
                                contentColor = AppColors.textPrimary
                            ),
                            shape = ShapeTokens.pillShape,
                            border = BorderStroke(1.dp, Surface.cardBorder),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "Chart: ${chartType.name}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ZbCard(contentPadding = 6) {
                        val chartHeight = if (isLandscapeWindow) 150.dp else 220.dp
                        AnalyticsChart(
                            points = analyticsPoints,
                            chartType = chartType,
                            highlight = card.highlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight)
                        )
                    }

                    // Highest + Lowest on one line, Average on the next: 3-across overlapped.
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                                AnalyticsStat(
                                    "Highest",
                                    Utils.formatIndianCurrency(highestValue),
                                    isTablet = false
                                )
                            }
                            ZbCard(modifier = Modifier.weight(1f), contentPadding = 12) {
                                AnalyticsStat(
                                    "Lowest",
                                    Utils.formatIndianCurrency(lowestValue),
                                    isTablet = false
                                )
                            }
                        }
                        ZbCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                            AnalyticsStat(
                                "Average",
                                Utils.formatIndianCurrency(averageValue),
                                isTablet = false
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun AnalyticsStat(
    label: String,
    value: String,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 8.dp)
    ) {
        Text(label, fontSize = if (isTablet) 16.sp else 13.sp, color = AppColors.textSecondary)
        Text(
            value,
            fontSize = if (isTablet) 20.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.textPrimary
        )
    }
}

fun getVoucherDisplayName(voucher: Voucher, partyNameMap: Map<String, String>): String {
    val partyName = voucher.partyId?.let { partyNameMap[it] }?.ifBlank { null }
    if (partyName != null) return partyName
    if (voucher.narration.isNotBlank()) return voucher.narration.trim()
    return when (voucher.type.uppercase(Locale.getDefault())) {
        "SALE" -> "Cash Sale"
        "PURCHASE" -> "Cash Purchase"
        "PAYMENT" -> "Cash Payment"
        "RECEIPT" -> "Cash Receipt"
        "JOURNAL" -> "Journal Entry"
        else -> "Cash Transaction"
    }
}
