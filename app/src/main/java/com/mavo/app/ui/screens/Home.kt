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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.mavo.app.R
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.DashboardViewModel
import com.mavo.app.ui.InterFontFamily
import com.mavo.app.ui.Lime
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.OptionChipFlow
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.horizontalFadeEdges
import com.mavo.app.ui.m3SpringPress
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import com.mavo.app.ui.verticalListScrollbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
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

    val vouchersReadState by viewModel.vouchersUiState.collectAsState()
    val ledgerEntriesReadState by viewModel.ledgerEntriesUiState.collectAsState()
    val productsReadState by viewModel.productsUiState.collectAsState()
    val profileReadState by viewModel.profileUiState.collectAsState()
    val vouchers = vouchersReadState.valueOrEmpty()
    val ledgerEntries = ledgerEntriesReadState.valueOrEmpty()
    val products = productsReadState.valueOrEmpty()
    val profile = when (val state = profileReadState) {
        is UiLoadState.Content -> state.value
        is UiLoadState.Empty -> state.value
        is UiLoadState.Error -> state.cachedValue
        UiLoadState.Loading -> null
    }
    val parties by viewModel.parties.collectAsState(initial = emptyList())
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsState(initial = emptyList())
    val partyNameMap = remember(parties) { parties.associate { it.id to it.name } }
    val readStates = listOf(
        vouchersReadState,
        ledgerEntriesReadState,
        productsReadState,
        profileReadState
    )
    val isInitialLoading = readStates.any { it == UiLoadState.Loading }
    val hasUncachedError = readStates.any { it is UiLoadState.Error && !it.hasCachedValue }
    val hasCachedError = readStates.any { it is UiLoadState.Error && it.hasCachedValue }
    val isVoucherDataUnavailable = when (val state = vouchersReadState) {
        UiLoadState.Loading -> true
        is UiLoadState.Error -> !state.hasCachedValue
        else -> false
    }
    val headerState by dashboardViewModel.headerState.collectAsState()

    var currentDateText by remember {
        mutableStateOf(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            currentDateText = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())
            delay(60_000L)
        }
    }

    var selectedAnalyticsCard by remember { mutableStateOf<KpiDetails?>(null) }
    var analyticsFilterByCard by remember { mutableStateOf(mapOf<String, AnalyticsFilter>()) }
    var analyticsChartTypeByCard by remember { mutableStateOf(mapOf<String, ChartType>()) }

    val scrollState = rememberScrollState()

    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val firstDayOfMonth = calendar.timeInMillis
    val firstDayOfNextMonth = Calendar.getInstance().apply {
        timeInMillis = firstDayOfMonth
        add(Calendar.MONTH, 1)
    }.timeInMillis

    val voucherSummary by remember(vouchers, firstDayOfMonth, firstDayOfNextMonth) {
        derivedStateOf {
            computeDashboardVoucherSummary(vouchers, firstDayOfMonth, firstDayOfNextMonth)
        }
    }

    val balanceSnapshot by remember(ledgerEntries, parties, ledgerAccounts) {
        derivedStateOf {
            computeDashboardBalanceSnapshot(ledgerEntries, parties, ledgerAccounts)
        }
    }

    val lowStockProducts = remember(products) {
        products.filter { it.currentStock <= 0.0 || it.isLowStockAlertTriggered() }
    }
    var showNotifications by remember { mutableStateOf(false) }

    val notifications = remember(lowStockProducts, balanceSnapshot) {
        buildList {
            lowStockProducts.forEach { product ->
                add(
                    DashboardNotification(
                        key = "stock:${product.id}",
                        title = if (product.currentStock <= 0.0) "Out of stock: ${product.name}" else "Low stock: ${product.name}",
                        subtitle = "Stock ${product.currentStock} ${product.unit} · reorder at ${product.lowStockThreshold}",
                        action = "LOW_STOCK"
                    )
                )
            }
            if (balanceSnapshot.outstandingReceivable > 0.0) {
                add(
                    DashboardNotification(
                        key = "receivables",
                        title = "Receivables outstanding",
                        subtitle = "${Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable)} to collect",
                        action = "PARTIES"
                    )
                )
            }
            if (balanceSnapshot.outstandingPayable > 0.0) {
                add(
                    DashboardNotification(
                        key = "payables",
                        title = "Payables outstanding",
                        subtitle = "${Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable)} to pay",
                        action = "PARTIES"
                    )
                )
            }
        }
    }
    var readNotificationKeys by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<String>()) }
    val unreadNotificationCount = notifications.count { it.key !in readNotificationKeys }

    val recentTransactions by remember(vouchers) {
        derivedStateOf { vouchers.sortedByDescending { it.date }.take(25) }
    }

    val showGstCard by remember(profile) { derivedStateOf { profile?.gstin?.isNotBlank() == true } }
    val inventoryValue by remember(products) {
        derivedStateOf { products.sumOf { it.currentStock * it.purchaseRate } }
    }

    BackHandler(enabled = selectedAnalyticsCard != null) { selectedAnalyticsCard = null }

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
                .verticalFadeEdges(scrollState, bottomFadeHeight = 120.dp)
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
                        painter = painterResource(R.drawable.ic_mavo_logo),
                        contentDescription = "Mavo Logo",
                        modifier = Modifier.size(if (isTablet) 60.dp else 52.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isTablet) 18.dp else 12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "FY ${headerState.fyLabel}",
                            fontSize = if (isTablet) 22.sp else 18.sp,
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
                            fontSize = 26.sp,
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
                                                    fontSize = 12.sp,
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
                                                    fontSize = 12.sp,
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
                                                    fontSize = 12.sp,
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
                        fontSize = 28.sp,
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

                val cardList = buildList {
                    add(
                        KpiDetails(
                            "Sales",
                            Utils.formatIndianCurrency(voucherSummary.thisMonthSales),
                            AppColors.kpiPositive
                        )
                    )
                    add(
                        KpiDetails(
                            "Purchase",
                            Utils.formatIndianCurrency(voucherSummary.thisMonthPurchases),
                            AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Gross margin",
                            Utils.formatIndianCurrency(voucherSummary.netProfit),
                            if (voucherSummary.netProfit >= 0) AppColors.kpiPositive else AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Receivables",
                            Utils.formatIndianCurrency(balanceSnapshot.outstandingReceivable),
                            AppColors.kpiWarning
                        )
                    )
                    add(
                        KpiDetails(
                            "Payables",
                            Utils.formatIndianCurrency(balanceSnapshot.outstandingPayable),
                            AppColors.kpiNegative
                        )
                    )
                    add(
                        KpiDetails(
                            "Cash Account",
                            Utils.formatIndianCurrency(balanceSnapshot.cashBalance),
                            AppColors.kpiCash
                        )
                    )
                    add(
                        KpiDetails(
                            "Bank & UPI",
                            Utils.formatIndianCurrency(balanceSnapshot.bankBalance),
                            AppColors.kpiBank
                        )
                    )
                    add(
                        KpiDetails(
                            "Inventory",
                            Utils.formatIndianCurrency(inventoryValue),
                            AppColors.primaryText
                        )
                    )
                    if (showGstCard) {
                        add(
                            KpiDetails(
                                "GST",
                                Utils.formatIndianCurrency(voucherSummary.gstValue),
                                AppColors.kpiPositive
                            )
                        )
                    }
                }

                if (isInitialLoading) {
                    // Silent placeholder holding the KPI row's height until books arrive.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isTablet) 204.dp else 88.dp)
                    )
                } else if (hasUncachedError) {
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
                        isTablet = isTablet,
                        onCardClick = { selectedAnalyticsCard = it }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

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
                            horizontalArrangement = Arrangement.spacedBy(28.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1.15f)) { recentSection() }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = unreadCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (unreadCount > 0) {
                Text(
                    text = "Mark all read",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.textSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onMarkAllRead)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(0.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AppColors.border)
        ) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All caught up. No stock alerts or outstanding dues.",
                        fontSize = 15.sp,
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
                        .verticalFadeEdges(scrollState, fadeColor = AppColors.cardBg)
                ) {
                    notifications.forEachIndexed { index, notification ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = AppColors.divider,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        val isUnread = notification.key !in readKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .premiumClickable { onItemClick(notification) }
                                .padding(horizontal = 28.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isUnread) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.error)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notification.title,
                                    fontSize = 17.sp,
                                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notification.subtitle,
                                    fontSize = 14.sp,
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
    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent",
                fontSize = if (isTablet) 20.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "View all",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.textSecondary,
                modifier = Modifier.clickable(onClick = onSeeAll)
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
            ZbCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isTablet) 32.dp else 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recent items yet.",
                        fontSize = if (isTablet) 15.sp else 14.sp,
                        color = AppColors.textTertiary
                    )
                }
            }
        } else {
            val recentScrollState = rememberScrollState()
            val recentScrollable by remember {
                derivedStateOf { recentScrollState.maxValue > 0 }
            }
            // Same blocker as the Product unit picker: claim scroll the Recent
            // list itself cannot use (incl. overscroll at either end) so the
            // dashboard page behind never moves while scrolling inside Recent;
            // touches outside this card still scroll the page.
            val recentScrollBlocker = remember(recentScrollState) {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        val canConsume = if (available.y > 0f) {
                            recentScrollState.canScrollBackward
                        } else {
                            recentScrollState.canScrollForward
                        }
                        return if (canConsume) Offset.Zero else available
                    }

                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset = available

                    // Claim leftover fling too, or a fast swipe at either end
                    // flings the page instead of stopping at this card.
                    override suspend fun onPreFling(
                        available: androidx.compose.ui.unit.Velocity
                    ): androidx.compose.ui.unit.Velocity {
                        val canConsume = if (available.y > 0f) {
                            recentScrollState.canScrollBackward
                        } else {
                            recentScrollState.canScrollForward
                        }
                        return if (canConsume) androidx.compose.ui.unit.Velocity.Zero else available
                    }

                    override suspend fun onPostFling(
                        consumed: androidx.compose.ui.unit.Velocity,
                        available: androidx.compose.ui.unit.Velocity
                    ): androidx.compose.ui.unit.Velocity = available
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
                                start = if (isTablet) 28.dp else 16.dp,
                                end = (if (isTablet) 28.dp else 16.dp) +
                                        if (recentScrollable) 12.dp else 0.dp,
                                top = 10.dp,
                                bottom = 10.dp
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (isTablet) 480.dp else 380.dp)
                            .nestedScroll(recentScrollBlocker)
                            .verticalScroll(recentScrollState)
                            .verticalFadeEdges(
                                recentScrollState,
                                fadeColor = AppColors.cardBg,
                                bottomFadeHeight = 48.dp
                            )
                            .verticalListScrollbar(recentScrollState)
                    ) {
                        recentTransactions.forEachIndexed { index, voucher ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = AppColors.divider,
                                    modifier = Modifier.padding(horizontal = if (isTablet) 20.dp else 16.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .premiumClickable { onVoucherClick(voucher.id) }
                                    .padding(
                                        start = if (isTablet) 28.dp else 16.dp,
                                        // Shift clear of the scrollbar thumb while it shows.
                                        end = (if (isTablet) 28.dp else 16.dp) +
                                                if (recentScrollable) 12.dp else 0.dp,
                                        top = if (isTablet) 18.dp else 10.dp,
                                        bottom = if (isTablet) 18.dp else 10.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = getVoucherDisplayName(voucher, partyNameMap),
                                        fontSize = if (isTablet) 19.sp else 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${dashboardTypeLabel(voucher.type)} - ${voucher.voucherNo.ifBlank { "\u2014" }}",
                                        fontSize = if (isTablet) 14.sp else 12.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(if (isTablet) 16.dp else 12.dp))
                                Text(
                                    text = "${dashboardAmountSign(voucher.type)}${
                                        Utils.formatIndianCurrency(
                                            voucher.netAmount
                                        )
                                    }",
                                    fontSize = if (isTablet) 20.sp else 15.sp,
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
                    horizontal = if (isTablet) 20.dp else 16.dp,
                    vertical = if (isTablet) 20.dp else 16.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 12.dp)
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
    val heroScope = rememberCoroutineScope()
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
            .then(
                if (isTablet) {
                    Modifier.clickable(onClick = onClick)
                } else if (hero) {
                    Modifier
                        .m3SpringPress(interactionSource = heroInteractionSource)
                        .clickable(
                            interactionSource = heroInteractionSource,
                            indication = ripple()
                        ) {
                            heroScope.launch {
                                delay(130)
                                onClick()
                            }
                        }
                } else {
                    Modifier.premiumClickable(onClick = onClick)
                }
            )
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isTablet) 88.dp else 60.dp)
                .clip(ShapeTokens.card)
                .background(if (hero) Lime.lime400 else Surface.card)
                .then(
                    if (hero) Modifier
                    else Modifier.border(1.dp, Surface.cardBorder, ShapeTokens.card)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (hero && !isTablet) Color(0xFF121212) else AppColors.textPrimary,
                modifier = Modifier
                    .size(if (isTablet) 38.dp else 26.dp)
                    .graphicsLayer { rotationZ = heroRotation }
            )
        }
        Spacer(modifier = Modifier.height(if (isTablet) 12.dp else 8.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = if (isTablet) 16.sp else 12.sp,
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
    isTablet: Boolean,
    onCardClick: (KpiDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .horizontalFadeEdges(listState),
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        items(cards) { card ->
            CompactKpiCard(
                details = card,
                vouchers = vouchers,
                products = products,
                ledgerEntries = ledgerEntries,
                isTablet = isTablet,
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
    onClick: () -> Unit
) {
    if (isTablet) {
        val series = remember(details.title, vouchers, products, ledgerEntries) {
            computeAnalyticsPoints(
                details.title, AnalyticsFilter.THIS_MONTH, vouchers, products, ledgerEntries
            ).map { it.value }
        }
        Card(
            modifier = modifier
                .width(340.dp)
                .height(204.dp)
                .premiumClickable(onClick = onClick),
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, Surface.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = details.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                KpiAmountText(
                    amount = details.amount,
                    fontSize = 40.sp
                )
                val chartColor = when (details.title) {
                    "Profit", "Gross margin" -> if (details.amount.startsWith("-")) AppColors.error else AppColors.success
                    "Sales" -> Color(0xFF8CC084)
                    "Receivables" -> Color(0xFF5FA85F)
                    "Purchase" -> Color(0xFFE57373)
                    "Payables" -> AppColors.error
                    "Cash Account" -> Color(0xFF2F9E6E)
                    "Bank & UPI" -> Color(0xFF689F38)
                    "Inventory" -> Color(0xFFA3B18A)
                    "GST" -> Color(0xFF9CCC65)
                    else -> AppColors.textSecondary
                }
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
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(
                                areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        chartColor.copy(alpha = 0.28f),
                                        chartColor.copy(alpha = 0.04f)
                                    )
                                )
                            )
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
                .premiumClickable(onClick = onClick),
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, Surface.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = details.title,
                        fontSize = 12.sp,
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
    onDismiss: () -> Unit
) {
    val analyticsPoints = remember(card.title, analyticsFilter, vouchers, products, ledgerEntries) {
        computeAnalyticsPoints(card.title, analyticsFilter, vouchers, products, ledgerEntries)
    }
    val analyticsSeries = analyticsPoints.map { it.value }

    val summaryDisplayValue = card.amount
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
            title = { Text("Select Period Filter", fontSize = if (isTablet) 19.sp else 20.sp) },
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
                        fontSize = if (isTablet) 16.sp else 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text(
                        "Cancel",
                        color = AppColors.textSecondary,
                        fontSize = if (isTablet) 16.sp else 14.sp
                    )
                }
            }
        )
    }

    if (showChartDialog) {
        AlertDialog(
            onDismissRequest = { showChartDialog = false },
            title = { Text("Select Chart Type", fontSize = if (isTablet) 19.sp else 20.sp) },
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
                        fontSize = if (isTablet) 16.sp else 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showChartDialog = false }) {
                    Text(
                        "Cancel",
                        color = AppColors.textSecondary,
                        fontSize = if (isTablet) 16.sp else 14.sp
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
                                    fontSize = 30.sp,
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
                                    fontSize = 30.sp,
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
                            fontSize = 42.sp,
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
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    "Filter: ${analyticsFilter.label}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = { tempChartType = chartType; showChartDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Surface.sectionHeaderBg,
                                    contentColor = AppColors.textPrimary
                                ),
                                shape = ShapeTokens.pillShape,
                                border = BorderStroke(1.dp, Surface.cardBorder),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    "Chart: ${chartType.name}",
                                    fontSize = 14.sp,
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
                                highlight = card.highlight,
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
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                        .padding(horizontal = 16.dp, vertical = 4.dp)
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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        summaryDisplayValue,
                        fontSize = 32.sp,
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "Filter: ${analyticsFilter.label}",
                                fontSize = 12.sp,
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "Chart: ${chartType.name}",
                                fontSize = 12.sp,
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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
        verticalArrangement = Arrangement.spacedBy(if (isTablet) 5.dp else 4.dp)
    ) {
        Text(label, fontSize = if (isTablet) 15.sp else 12.sp, color = AppColors.textSecondary)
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
