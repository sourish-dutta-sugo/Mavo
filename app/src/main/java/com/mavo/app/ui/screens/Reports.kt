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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DashboardLedgerAmount
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.services.TransferParsing
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.Badge
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.ElevationTokens
import com.mavo.app.ui.Lime
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.NumericFontFamily
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.SegmentedTabs
import com.mavo.app.ui.Semantic
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.rememberBoundedListScrollBlocker
import com.mavo.app.ui.rememberPremiumMotionPrefs
import com.mavo.app.ui.rememberTableExporter
import com.mavo.app.ui.screenSwapTransition
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val category: String = "Financials"
)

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
    val cashLedgerEntries: List<Pair<String, Double>> = emptyList(),
    val bankLedgerEntries: List<Pair<String, Double>> = emptyList(),
    val totalDebtors: Double,
    val totalCreditors: Double,
    val assetsDuties: Double,
    val liabilitiesDuties: Double,
    val totalAssets: Double,
    val balancingCapitalEquity: Double,
    val otherPositiveAssets: Double = 0.0,
    val otherNegativeLiabilities: Double = 0.0,
    val directExpenses: Double = 0.0,
    val directExpenseEntries: List<Map.Entry<String, Double>> = emptyList(),
    val fixedAssets: Double = 0.0,
    val fixedAssetEntries: List<Map.Entry<String, Double>> = emptyList(),
    val loanAssets: Double = 0.0,
    val loanLiabilities: Double = 0.0,
    val loanEntries: List<Map.Entry<String, Double>> = emptyList()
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
): FinancialReportSnapshot =
    computeFinancialReportSnapshotFromTotals(
        parties,
        ledgerEntries
            .groupBy { it.accountHead to it.partyId }
            .map { (headAndParty, entries) ->
                DashboardLedgerAmount(
                    headAndParty.first,
                    headAndParty.second,
                    entries.sumOf { it.debit - it.credit }
                )
            },
        products,
        ledgerAccounts
    )

internal fun computeFinancialReportSnapshotFromTotals(
    parties: List<Party>,
    totals: List<DashboardLedgerAmount>,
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

    totals.forEach { total ->
        val change = total.amount
        val resolvedPartyId = when {
            total.partyId != null && total.partyId in validPartyIds -> total.partyId
            total.partyId == null && total.accountHead.startsWith("Party:") ->
                unambiguousLegacyHeadToId[total.accountHead]

            else -> null
        }
        if (resolvedPartyId != null) {
            partyBalancesById[resolvedPartyId] =
                (partyBalancesById[resolvedPartyId] ?: 0.0) + change
        } else if (!total.accountHead.startsWith("Party:")) {
            balances[total.accountHead] = (balances[total.accountHead] ?: 0.0) + change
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

    val isDirectExpenseHead: (String) -> Boolean = { key ->
        val group = accountsByName[key]?.groupName.orEmpty()
        group.startsWith("Direct", ignoreCase = true) ||
                key.contains("Wages", ignoreCase = true) ||
                key.contains("Freight Inward", ignoreCase = true) ||
                key.contains("Carriage Inward", ignoreCase = true) ||
                key.contains("Manufacturing", ignoreCase = true)
    }
    val directExpenseEntries = balances.entries
        .filter {
            it.key != "Round Off Account" && isExpenseHead(it.key) && isDirectExpenseHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }
    val expenseEntries = balances.entries
        .filter {
            it.key != "Round Off Account" && isExpenseHead(it.key) && !isDirectExpenseHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }
    val indirectIncomeEntries = balances.entries
        .filter { !isExpenseHead(it.key) && isIndirectIncomeHead(it.key) && kotlin.math.abs(it.value) > 0.005 }
    val cashLedgerNames = setOf("Cash") + ledgerAccounts
        .filter { it.isParty == 0 && it.groupName.contains("cash-in-hand", ignoreCase = true) }
        .map { it.name }
    val bankLedgerNames = setOf("Bank") + ledgerAccounts
        .filter { it.isParty == 0 && it.groupName.contains("bank", ignoreCase = true) }
        .map { it.name }
    val cashLedgerEntries = balances.filter { it.key in cashLedgerNames }.map { it.key to it.value }
    val bankLedgerEntries = balances.filter { it.key in bankLedgerNames }.map { it.key to it.value }
    val cashBankNames = cashLedgerNames + bankLedgerNames
    val isFixedAssetHead: (String) -> Boolean = { key ->
        val group = accountsByName[key]?.groupName.orEmpty()
        group.contains("Fixed", ignoreCase = true) || key.contains("Fixed Asset", ignoreCase = true)
    }
    val isLoanHead: (String) -> Boolean = { key ->
        val group = accountsByName[key]?.groupName.orEmpty()
        group.contains("Loan", ignoreCase = true) || key.contains("Loan", ignoreCase = true)
    }
    val fixedAssetEntries = balances.entries
        .filter {
            it.key !in STANDARD_REPORT_HEADS && it.key !in cashBankNames && !isExpenseHead(it.key) &&
                    !isIndirectIncomeHead(it.key) && isFixedAssetHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }
    val loanEntries = balances.entries
        .filter {
            it.key !in STANDARD_REPORT_HEADS && it.key !in cashBankNames && !isExpenseHead(it.key) &&
                    !isIndirectIncomeHead(it.key) && !isFixedAssetHead(it.key) && isLoanHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }
    val otherLedgerEntries = balances.entries
        .filter {
            it.key !in STANDARD_REPORT_HEADS &&
                    it.key !in cashBankNames &&
                    !isExpenseHead(it.key) &&
                    !isIndirectIncomeHead(it.key) &&
                    !isFixedAssetHead(it.key) &&
                    !isLoanHead(it.key) &&
                    kotlin.math.abs(it.value) > 0.005
        }

    val indirectExpenses = expenseEntries.sumOf { it.value }
    val directExpenses = directExpenseEntries.sumOf { it.value }
    val indirectIncomes = indirectIncomeEntries.sumOf { -it.value }

    val tradingDebit = purchasesCost + openingStockValue + directExpenses
    val tradingCredit = salesRevenue + currentStockValue
    val grossProfit = tradingCredit - tradingDebit
    val netProfit = grossProfit + indirectIncomes - indirectExpenses - roundOffValue

    val capitalSigned = balances["Capital Account"] ?: 0.0
    val capitalCr = -capitalSigned

    val cashVal = cashLedgerEntries.sumOf { it.second }
    val bankVal = bankLedgerEntries.sumOf { it.second }
    val totalDebtors = debtors.sumOf { it.second }
    val totalCreditors = creditors.sumOf { it.second }
    val otherPositiveAssets = otherLedgerEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val otherNegativeLiabilities =
        otherLedgerEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val assetsDuties = if (netGstPayable < 0.0) -netGstPayable else 0.0
    val liabilitiesDuties = if (netGstPayable > 0.0) netGstPayable else 0.0
    val fixedAssets = fixedAssetEntries.sumOf { it.value }
    val loanAssets = loanEntries.sumOf { it.value.coerceAtLeast(0.0) }
    val loanLiabilities = loanEntries.sumOf { (-it.value).coerceAtLeast(0.0) }
    val totalAssets =
        cashVal + bankVal + totalDebtors + currentStockValue + assetsDuties + otherPositiveAssets + fixedAssets + loanAssets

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
        cashLedgerEntries = cashLedgerEntries,
        bankLedgerEntries = bankLedgerEntries,
        totalDebtors = totalDebtors,
        totalCreditors = totalCreditors,
        assetsDuties = assetsDuties,
        liabilitiesDuties = liabilitiesDuties,
        totalAssets = totalAssets,
        balancingCapitalEquity = capitalCr,
        otherPositiveAssets = otherPositiveAssets,
        otherNegativeLiabilities = otherNegativeLiabilities,
        directExpenses = directExpenses,
        directExpenseEntries = directExpenseEntries.sortedByDescending { it.value },
        fixedAssets = fixedAssets,
        fixedAssetEntries = fixedAssetEntries.sortedByDescending { it.value },
        loanAssets = loanAssets,
        loanLiabilities = loanLiabilities,
        loanEntries = loanEntries.sortedBy { it.value }
    )
}

internal data class ReportExportTable(
    val headers: List<String>,
    val rows: List<List<String>>
)

internal fun buildGstr1Export(
    vouchers: List<Voucher>,
    parties: List<Party>
): ReportExportTable {
    val partyById = parties.associateBy { it.id }
    val outward = vouchers.filter {
        // This app's DEBIT_NOTE is purchase-side (supplier debit), not outward supply.
        it.status == "POSTED" && it.type in setOf("SALE", "CREDIT_NOTE", "SALE_RETURN")
    }.sortedBy { it.date }
    val rows = outward.map { v ->
        val party = v.partyId?.let(partyById::get)
        val note = v.type != "SALE"
        listOf(
            party?.gstin.orEmpty(),
            party?.name.orEmpty(),
            v.voucherNo,
            Utils.formatDate(v.date),
            Utils.formatIndianNumber(v.netAmount),
            party?.stateCode.orEmpty(),
            "N",
            when (v.type) {
                "CREDIT_NOTE" -> "CREDIT NOTE"
                "SALE_RETURN" -> "SALES RETURN"
                else -> if (party?.gstin.isNullOrBlank()) "B2C" else "REGULAR"
            },
            "",
            Utils.formatIndianNumber(v.taxableAmount),
            "0.00",
            Utils.formatIndianNumber(v.igst),
            Utils.formatIndianNumber(v.cgst),
            Utils.formatIndianNumber(v.sgst),
            if (note) "REDUCTION" else "OUTWARD"
        )
    }
    return ReportExportTable(
        headers = listOf(
            "Recipient GSTIN",
            "Recipient Name",
            "Invoice Number",
            "Invoice Date",
            "Invoice Value",
            "Place Of Supply State Code",
            "Reverse Charge",
            "Document Type",
            "Rate (see HSN/SAC export)",
            "Taxable Value",
            "Cess",
            "Integrated Tax",
            "Central Tax",
            "State/UT Tax",
            "Treatment"
        ),
        rows = rows
    )
}

internal fun buildGstr3bSummaryExport(vouchers: List<Voucher>): ReportExportTable {
    val posted = vouchers.filter { it.status == "POSTED" }
    val sales = posted.filter { it.type == "SALE" }
    val salesReductions = posted.filter { it.type in setOf("CREDIT_NOTE", "SALE_RETURN") }
    val salesAdditions = posted.filter { it.type == "DEBIT_NOTE" }
    val purchases = posted.filter { it.type == "PURCHASE" }
    val purchaseReductions = posted.filter { it.type == "PURCHASE_RETURN" }
    fun row(label: String, taxable: Double, igst: Double, cgst: Double, sgst: Double) = listOf(
        label,
        Utils.formatIndianNumber(taxable),
        Utils.formatIndianNumber(igst),
        Utils.formatIndianNumber(cgst),
        Utils.formatIndianNumber(sgst)
    )

    val rows = listOf(
        row(
            "3.1(a) Taxable outward supplies, net of recorded sales returns/credit notes",
            sales.sumOf { it.taxableAmount } - salesReductions.sumOf { it.taxableAmount } + salesAdditions.sumOf { it.taxableAmount },
            sales.sumOf { it.igst } - salesReductions.sumOf { it.igst } + salesAdditions.sumOf { it.igst },
            sales.sumOf { it.cgst } - salesReductions.sumOf { it.cgst } + salesAdditions.sumOf { it.cgst },
            sales.sumOf { it.sgst } - salesReductions.sumOf { it.sgst } + salesAdditions.sumOf { it.sgst }
        ),
        row("3.1(b) Zero-rated outward supplies — not separately tracked", 0.0, 0.0, 0.0, 0.0),
        row(
            "3.1(c) Nil-rated/exempt outward supplies — not separately tracked",
            0.0,
            0.0,
            0.0,
            0.0
        ),
        row(
            "3.1(d) Inward supplies liable to reverse charge — not separately tracked",
            0.0,
            0.0,
            0.0,
            0.0
        ),
        row("3.1(e) Non-GST outward supplies — not separately tracked", 0.0, 0.0, 0.0, 0.0),
        row(
            "4(A) Input tax on purchase invoices, net of purchase returns — before eligibility adjustments",
            purchases.sumOf { it.taxableAmount } - purchaseReductions.sumOf { it.taxableAmount },
            purchases.sumOf { it.igst } - purchaseReductions.sumOf { it.igst },
            purchases.sumOf { it.cgst } - purchaseReductions.sumOf { it.cgst },
            purchases.sumOf { it.sgst } - purchaseReductions.sumOf { it.sgst }
        )
    )
    return ReportExportTable(
        headers = listOf("GSTR-3B Table", "Taxable Value", "IGST", "CGST", "SGST"),
        rows = rows
    )
}

internal fun buildHsnSummaryExport(
    items: List<VoucherItem>,
    vouchers: List<Voucher>
): ReportExportTable {
    val voucherById = vouchers.filter { it.status == "POSTED" }.associateBy { it.id }
    val rows = items.mapNotNull { item ->
        val voucher = voucherById[item.voucherId] ?: return@mapNotNull null
        val direction = when (voucher.type) {
            "SALE" -> "OUTWARD"
            "CREDIT_NOTE", "SALE_RETURN" -> "OUTWARD ADJUSTMENT"
            "PURCHASE" -> "INWARD"
            "PURCHASE_RETURN", "DEBIT_NOTE" -> "INWARD ADJUSTMENT"
            else -> return@mapNotNull null
        }
        Triple(direction, item.hsnCode to item.gstRate, item)
    }.groupBy { it.first to it.second }
        .map { (key, entries) ->
            val group = entries.map { it.third }
            val sign = if (key.first.endsWith("ADJUSTMENT")) -1.0 else 1.0
            listOf(
                key.first,
                key.second.first,
                Utils.formatIndianNumber(key.second.second),
                Utils.formatIndianNumber(group.sumOf { it.qty } * sign),
                group.first().unit,
                Utils.formatIndianNumber(group.sumOf { it.taxableAmount } * sign),
                Utils.formatIndianNumber(group.sumOf { it.igstAmount } * sign),
                Utils.formatIndianNumber(group.sumOf { it.cgstAmount } * sign),
                Utils.formatIndianNumber(group.sumOf { it.sgstAmount } * sign),
                Utils.formatIndianNumber(group.sumOf { it.igstAmount + it.cgstAmount + it.sgstAmount } * sign)
            )
        }
    return ReportExportTable(
        headers = listOf(
            "Supply",
            "HSN/SAC",
            "Rate %",
            "Quantity",
            "UQC",
            "Taxable Value",
            "IGST",
            "CGST",
            "SGST",
            "Total Tax"
        ),
        rows = rows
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
    voucherItems: List<VoucherItem>,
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
            fixedAssets = snapshot.fixedAssets,
            loanAssets = snapshot.loanAssets,
            loanLiabilities = snapshot.loanLiabilities
        )

        "HSN" -> HsnSacSummaryView(items = voucherItems, vouchers = vouchers)

        "GST" -> {
            GSTSummaryView(
                cgstPay = -snapshot.cgstPayRaw,
            sgstPay = -snapshot.sgstPayRaw,
            igstPay = -snapshot.igstPayRaw,
            cgstRec = snapshot.cgstRec,
            sgstRec = snapshot.sgstRec,
            igstRec = snapshot.igstRec,
            outputTotal = snapshot.outputTaxTotal,
            inputTotal = snapshot.inputTaxCredit,
                netPayable = snapshot.netGstPayable,
                gstr1Table = buildGstr1Export(vouchers, parties),
                gstr3bTable = buildGstr3bSummaryExport(vouchers)
            )
        }

        "RECEIVABLES" -> {
            var mSelectedTab by remember { mutableStateOf("BILLS") }
            val billsReceivableReadState by viewModel.billsReceivableUiState.collectAsStateWithLifecycle()
            val billsReceivable = billsReceivableReadState.valueOrEmpty()
            val billsReceivableError = billsReceivableReadState as? UiLoadState.Error<*>

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SegmentedTabs(
                    options = listOf("By Customers", "Bill-wise Outstanding"),
                    selectedIndex = if (mSelectedTab == "PARTIES") 0 else 1,
                    onSelect = { mSelectedTab = if (it == 0) "PARTIES" else "BILLS" },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 13.sp
                )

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

        "STOCK" -> {
            val godowns by viewModel.godowns.collectAsStateWithLifecycle()
            StockReportScreen(
                products = products,
                godowns = godowns,
                isServices = profile?.sellingType.equals("Services", ignoreCase = true)
            )
        }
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
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val showGstReport = profile?.gstin?.isNotBlank() == true
    val ledgerTotalsReadState by viewModel.dashboardBalancesUiState.collectAsStateWithLifecycle()
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsStateWithLifecycle()
    val partiesReadState by viewModel.partiesUiState.collectAsStateWithLifecycle()
    val productsReadState by viewModel.productsUiState.collectAsStateWithLifecycle()
    val vouchersReadState by viewModel.vouchersUiState.collectAsStateWithLifecycle()
    val voucherItemsReadState by viewModel.voucherItemsUiState.collectAsStateWithLifecycle()
    val ledgerTotals = ledgerTotalsReadState.valueOrEmpty()
    val parties = partiesReadState.valueOrEmpty()
    val products = productsReadState.valueOrEmpty()
    val vouchers = vouchersReadState.valueOrEmpty()
    val voucherItems = voucherItemsReadState.valueOrEmpty()
    val financialYear by viewModel.financialYear.collectAsStateWithLifecycle()

    var activeReport by remember { mutableStateOf(if (isDesktop) "TRIAL" else "MENU") }
    var desktopCategory by remember { mutableStateOf("All") }
    val motionPrefs = rememberPremiumMotionPrefs()

    BackHandler(enabled = !isDesktop && activeReport != "MENU") {
        activeReport = "MENU"
    }

    val context = LocalContext.current

    val snapshot = remember(ledgerTotals, parties, products, ledgerAccounts) {
        computeFinancialReportSnapshotFromTotals(parties, ledgerTotals, products, ledgerAccounts)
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
        ledgerTotalsReadState,
        partiesReadState,
        productsReadState,
        vouchersReadState,
        voucherItemsReadState
    )
    val blockingReadStates = listOf(
        ledgerTotalsReadState,
        partiesReadState,
        productsReadState
    ).filter { it.blocksContent() } + if (
        (activeReport == "PAYABLES" || activeReport == "GST") &&
        (vouchersReadState.blocksContent() || activeReport == "GST" && voucherItemsReadState.blocksContent())
    ) {
        listOfNotNull(
            vouchersReadState.takeIf { it.blocksContent() },
            voucherItemsReadState.takeIf { activeReport == "GST" && it.blocksContent() }
        )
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
                                        AppIcons.Percent,
                                        "Others"
                                    ),
                                    DesktopReportMenuItem(
                                        "HSN",
                                        "HSN/SAC Summary",
                                        "Turnover by tariff/service code",
                                        AppIcons.Items,
                                        "Others"
                                    ),
                                    DesktopReportMenuItem(
                                        "RECEIVABLES",
                                        "Outstanding Receivables",
                                        "Automated customer aging list & alerts",
                                        AppIcons.Sale,
                                        "Others"
                                    ),
                                    DesktopReportMenuItem(
                                        "PAYABLES",
                                        "Outstanding Payables",
                                        "Supplier credit balances status",
                                        AppIcons.Purchase,
                                        "Others"
                                    ),
                                    DesktopReportMenuItem(
                                        "STOCK",
                                        "Stock Report",
                                        "Current stock, low stock, and out-of-stock items",
                                        AppIcons.Items,
                                        "Operations"
                                    )
                                ).filter { showGstReport || it.type != "GST" }
                                    .filter { desktopCategory == "All" || it.category == desktopCategory }

                                SegmentedTabs(
                                    options = listOf("All", "Financials", "Operations", "Others"),
                                    selectedIndex = listOf(
                                        "All",
                                        "Financials",
                                        "Operations",
                                        "Others"
                                    )
                                        .indexOf(desktopCategory).coerceAtLeast(0),
                                    onSelect = {
                                        desktopCategory =
                                            listOf("All", "Financials", "Operations", "Others")[it]
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = 11.sp
                                )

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
                                                    "HSN" -> "HSN/SAC Summary"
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
                                        voucherItems = voucherItems,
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
                                "HSN" to Utils.formatIndianCurrency(salesRevenue),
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
                                "HSN" -> "HSN/SAC Summary"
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
                                    voucherItems = voucherItems,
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

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SegmentedTabs(
            options = listOf("By Suppliers", "Bill-wise Outstanding"),
            selectedIndex = if (selectedTab == "SUPPLIERS") 0 else 1,
            onSelect = { selectedTab = if (it == 0) "SUPPLIERS" else "BILLS" },
            modifier = Modifier.fillMaxWidth(),
            fontSize = 13.sp
        )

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
    val cashBalance = snapshot.cashVal
    val bankBalance = snapshot.bankVal

    val debtorsTotal = debtorsList.sumOf { it.second }
    val creditorsTotal = creditorsList.sumOf { it.second }

    val indirectExpenseDr = expenseEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val indirectExpenseCr = expenseEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val indirectIncomeDr = indirectIncomeEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val indirectIncomeCr = indirectIncomeEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val otherDr = otherLedgerEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val otherCr = otherLedgerEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val directDr = snapshot.directExpenseEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val directCr = snapshot.directExpenseEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val fixedDr = snapshot.fixedAssetEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val fixedCr = snapshot.fixedAssetEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
    val loanDr = snapshot.loanEntries.sumOf { if (it.value > 0.0) it.value else 0.0 }
    val loanCr = snapshot.loanEntries.sumOf { if (it.value < 0.0) -it.value else 0.0 }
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
            directDr + indirectExpenseDr + indirectIncomeDr + fixedDr + loanDr + otherDr +
            gstPayDr + (if (roundOffValue > 0.0) roundOffValue else 0.0) +
            (if (capitalSigned > 0.0) capitalSigned else 0.0)
    val grandCr = salesCr + purchaseCr + cashBankCr + gstRecCr +
            directCr + indirectExpenseCr + indirectIncomeCr + fixedCr + loanCr + otherCr +
            (if (capitalSigned < 0.0) -capitalSigned else 0.0) + creditorsTotal + gstPayCr +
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

        val isFixedExpanded = expandedGroups.contains("FIXED")
        TrialGroupHeader(
            "Fixed Assets",
            dr = fixedDr,
            cr = fixedCr,
            isExpanded = isFixedExpanded,
            onClick = { toggleGroup("FIXED") })
        if (isFixedExpanded) {
            if (snapshot.fixedAssetEntries.isEmpty()) TrialLedgerRow(
                "[No fixed asset balances]",
                0.0,
                isDr = true
            )
            else snapshot.fixedAssetEntries.forEach { (head, value) ->
                TrialLedgerRow(head, kotlin.math.abs(value), isDr = value >= 0.0)
            }
        }

        val loansExpanded = expandedGroups.contains("LOANS")
        TrialGroupHeader(
            "Loans & Borrowings",
            dr = loanDr,
            cr = loanCr,
            isExpanded = loansExpanded,
            onClick = { toggleGroup("LOANS") })
        if (loansExpanded) snapshot.loanEntries.forEach { (head, value) ->
            TrialLedgerRow(head, kotlin.math.abs(value), isDr = value >= 0.0)
        }

        val isCashBankExpanded = expandedGroups.contains("CASHBANK")
        TrialGroupHeader(
            "Cash-in-hand & Bank Accounts",
            dr = cashBankDr,
            cr = cashBankCr,
            isExpanded = isCashBankExpanded,
            onClick = { toggleGroup("CASHBANK") })
        if (isCashBankExpanded) {
            snapshot.cashLedgerEntries.forEach { (name, value) ->
                TrialLedgerRow(name, kotlin.math.abs(value), isDr = value >= 0.0)
            }
            snapshot.bankLedgerEntries.forEach { (name, value) ->
                TrialLedgerRow(name, kotlin.math.abs(value), isDr = value >= 0.0)
            }
        }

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

        if (snapshot.directExpenseEntries.isNotEmpty()) {
            val directExpanded = expandedGroups.contains("DIRECT_EXPENSES")
            TrialGroupHeader(
                "Direct Expenses",
                dr = directDr,
                cr = directCr,
                isExpanded = directExpanded,
                onClick = { toggleGroup("DIRECT_EXPENSES") })
            if (directExpanded) snapshot.directExpenseEntries.forEach { (head, value) ->
                TrialLedgerRow(head, kotlin.math.abs(value), isDr = value >= 0.0)
            }
        }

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

        if (difference >= 0.01) {
            val reconcileWithCapital = grandDr - grandCr
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.warningBg)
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
            elevation = CardDefaults.cardElevation(defaultElevation = ElevationTokens.card)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "PART I: TRADING ACCOUNT (Gross Margin Analysis)",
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
                        PLColumnItem("Purchases", purchasesCost)
                        snapshot.directExpenseEntries.forEach { (head, value) ->
                            PLColumnItem(head, value)
                        }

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
                            openingStockValue + purchasesCost + snapshot.directExpenses + (if (grossProfit >= 0) grossProfit else 0.0)
                        PLTotalItem(lhsSum)
                    }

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

                        PLColumnItem("Sales (net of returns)", salesRevenue)
                        PLColumnItem("Closing Stock", currentStockValue)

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
            elevation = CardDefaults.cardElevation(defaultElevation = ElevationTokens.card)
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
    fixedAssets: Double = 0.0,
    loanAssets: Double = 0.0,
    loanLiabilities: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    // Opening stock belongs to the Trading Account, never the Balance Sheet.
    val totalLiabilities =
        balancingCapital + netProfit + totalCreditors +
                (if (liabilitiesDuties > 0) liabilitiesDuties else 0.0) +
                otherNegativeLiabilities + loanLiabilities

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

                if (loanAssets > 0) {
                    PLColumnItem("Loans & Advances (Asset)", loanAssets)
                }
                if (loanLiabilities > 0) {
                    PLColumnItem("Loans & Borrowings", loanLiabilities)
                }
                if (otherNegativeLiabilities > 0) {
                    PLColumnItem("Other Ledgers", otherNegativeLiabilities)
                }

                HorizontalDivider()
                PLTotalItem(totalLiabilities)
            }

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

                if (fixedAssets > 0) {
                    PLColumnItem("Fixed Assets", fixedAssets)
                }
                PLColumnItem("Stock-in-hand (Closing Stock)", closingStockVal)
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
                    .background(AppColors.warningBg)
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

@Composable
private fun HsnSacSummaryView(
    items: List<VoucherItem>,
    vouchers: List<Voucher>
) {
    val table = remember(items, vouchers) { buildHsnSummaryExport(items, vouchers) }
    val context = LocalContext.current
    val export = rememberTableExporter(context, com.mavo.app.services.ExportTarget.Reports)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = {
                export(
                    "HSN_SAC_Summary_${java.time.LocalDate.now()}",
                    "HSN-SAC Summary",
                    table.headers,
                    table.rows
                )
            }) { Text("Export") }
        }
        if (table.rows.isEmpty()) {
            Text("No posted item vouchers in this financial year.", color = AppColors.textSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(table.rows) { row ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${row[1]} · ${row[2]}%",
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            Text(
                                "Qty ${row[3]} ${row[4]} · Taxable ${row[5]}",
                                fontSize = 12.sp,
                                color = AppColors.textSecondary
                            )
                            Text(
                                "IGST ${row[6]} · CGST ${row[7]} · SGST ${row[8]} · Total ${row[9]}",
                                fontSize = 12.sp,
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GSTSummaryView(
    cgstPay: Double,
    sgstPay: Double,
    igstPay: Double,
    cgstRec: Double,
    sgstRec: Double,
    igstRec: Double,
    outputTotal: Double,
    inputTotal: Double,
    netPayable: Double,
    gstr1Table: ReportExportTable,
    gstr3bTable: ReportExportTable,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exportTable = rememberTableExporter(context, com.mavo.app.services.ExportTarget.Reports)
    val gstReportScroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(gstReportScroll)
            .verticalFadeEdges(gstReportScroll),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "GST Return Statement - Exports for filing",
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        exportTable(
                            "GSTR1_${java.time.LocalDate.now()}",
                            "GSTR-1",
                            gstr1Table.headers,
                            gstr1Table.rows
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White
                    )
                ) { Text("GSTR-1", color = Color.White) }
                Button(
                    onClick = {
                        exportTable(
                            "GSTR3B_${java.time.LocalDate.now()}",
                            "GSTR-3B",
                            gstr3bTable.headers,
                            gstr3bTable.rows
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White
                    )
                ) {
                    Text("GSTR-3B", color = Color.White)
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = ElevationTokens.card)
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
            elevation = CardDefaults.cardElevation(defaultElevation = ElevationTokens.card)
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
            elevation = CardDefaults.cardElevation(defaultElevation = ElevationTokens.card)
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

    val ledgerTotalsForDuesState by viewModel.dashboardBalancesUiState.collectAsStateWithLifecycle()
    val ledgerTotalsForDues = ledgerTotalsForDuesState.valueOrEmpty()
    val partyDues = remember(parties, ledgerTotalsForDues) {
        val totalsByPartyId = ledgerTotalsForDues
            .filter { it.partyId != null }
            .groupBy { it.partyId!! }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        val totalsByLegacyHead = ledgerTotalsForDues
            .filter { it.partyId == null }
            .groupBy { it.accountHead }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        parties.mapNotNull { party ->
            val opening =
                if (party.balanceType == "DR") party.openingBalance else -party.openingBalance
            val movement =
                (totalsByPartyId[party.id] ?: 0.0) +
                        (totalsByLegacyHead["Party: ${party.name}"] ?: 0.0)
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

                                else -> {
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
    val (seriesByReport, monthLabels) = remember(vouchers) {
        // All 12 months of the current financial year (Apr–Mar), zero-filled,
        // so every report card's monthly analytics chart is fully populated.
        val fyStartYear = Calendar.getInstance().run {
            val year = get(Calendar.YEAR)
            if (get(Calendar.MONTH) >= Calendar.APRIL) year else year - 1
        }
        val starts = (0..11).map { offset ->
            Calendar.getInstance().apply {
                clear()
                set(fyStartYear, Calendar.APRIL, 1, 0, 0)
                add(Calendar.MONTH, offset)
            }.timeInMillis
        }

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
        fun typeAt(type: String, index: Int): Double =
            sumsByType[type]?.getOrElse(index) { 0.0 } ?: 0.0

        val monthlyProfit = List(starts.size) { i ->
            typeAt("SALE", i) + typeAt("INCOME", i) - typeAt("PURCHASE", i) - typeAt("EXPENSE", i)
        }
        val monthFormat = SimpleDateFormat("MMM", Locale.ENGLISH)
        mapOf(
            "TRIAL" to monthly(null),
            "PL" to monthlyProfit,
            "BALANCE" to monthly(null),
            "GST" to monthly("SALE"),
            "HSN" to monthly("SALE"),
            "RECEIVABLES" to monthly("SALE"),
            "PAYABLES" to monthly("PURCHASE"),
            "STOCK" to monthly("PURCHASE"),
            "LEDGER" to monthly(null),
            "EXPENSES" to monthly("EXPENSE"),
            "INCOME" to monthly("INCOME")
        ) to starts.map { monthFormat.format(Date(it)) }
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
            "HSN",
            "HSN/SAC Summary",
            "Turnover by tariff/service code",
            "Others"
        ) { onSelectReport("HSN") },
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            SegmentedTabs(
                options = categories,
                selectedIndex = categories.indexOf(selectedCategory).coerceAtLeast(0),
                onSelect = { selectedCategory = categories[it] },
                modifier = if (isTablet) Modifier.widthIn(max = 720.dp) else Modifier.fillMaxWidth(),
                fontSize = if (isTablet) 16.sp else 13.sp
            )
        }

        if (isTablet) {
            val reportsTabletGridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = reportsTabletGridState,
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                items(filteredReports, key = { it.id }) { report ->
                    MinimalReportCard(
                        report = report,
                        isTablet = true,
                        figure = figures[report.id],
                        series = seriesByReport[report.id].orEmpty(),
                        monthLabels = monthLabels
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
    monthLabels: List<String> = emptyList()
) {
    if (!isTablet) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .premiumClickable { report.onClick() },
            shape = ShapeTokens.card,
            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
            border = BorderStroke(1.dp, Surface.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                        textAlign = TextAlign.Start,
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    Text(
                        text = report.description,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppColors.textTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 17.sp,
                        modifier = Modifier.heightIn(min = 34.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .premiumClickable { report.onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        border = BorderStroke(1.dp, Surface.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 54.dp)
            )
            Text(
                text = figure.orEmpty(),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 34.dp)
            )
            Text(
                text = report.description,
                fontSize = 13.5.sp,
                color = AppColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.sp,
                modifier = Modifier.heightIn(min = 38.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (series.isNotEmpty()) {
                        // One bar per month, scaled from zero — height is the real monthly total.
                        val accent = AppColors.primary
                        val maxPos = (series.maxOrNull() ?: 0.0).coerceAtLeast(0.0)
                        val maxNeg = (-(series.minOrNull() ?: 0.0)).coerceAtLeast(0.0)
                        val range = maxPos + maxNeg
                        val slotWidth = size.width / series.size
                        val barWidth = slotWidth * 0.55f
                        if (range <= 0.0) {
                            series.indices.forEach { index ->
                                val x = slotWidth * index + (slotWidth - barWidth) / 2f
                                drawRect(
                                    color = accent.copy(alpha = 0.35f),
                                    topLeft = Offset(x, size.height - 4f),
                                    size = Size(barWidth, 4f)
                                )
                            }
                        } else {
                            val baselineY = size.height * (maxPos / range).toFloat()
                            series.forEachIndexed { index, value ->
                                val frac = (kotlin.math.abs(value) / range).toFloat()
                                val barHeight = maxOf(frac * size.height, 3f)
                                val x = slotWidth * index + (slotWidth - barWidth) / 2f
                                val topY = if (value >= 0) baselineY - barHeight else baselineY
                                drawRect(
                                    color = accent.copy(alpha = 0.45f + 0.55f * frac),
                                    topLeft = Offset(x, topY.coerceAtLeast(0f)),
                                    size = Size(barWidth, barHeight)
                                )
                            }
                            drawLine(
                                color = AppColors.border,
                                start = Offset(0f, baselineY),
                                end = Offset(size.width, baselineY),
                                strokeWidth = 1.5f
                            )
                        }
                    }
                }
            }
            if (monthLabels.size == series.size && monthLabels.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    monthLabels.forEach { label ->
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            color = AppColors.textTertiary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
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

private fun stockValueLabel(value: Double): String =
    if (value >= 100_000) String.format(Locale.ENGLISH, "₹%.2f L", value / 100_000.0)
    else Utils.formatIndianCurrency(value)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockReportScreen(
    products: List<Product>,
    godowns: List<com.mavo.app.data.Godown> = emptyList(),
    isServices: Boolean = false
) {
    val godownNameById = remember(godowns) { godowns.associate { it.id to it.name } }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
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
                            godownNameById[product.godownId].orEmpty(),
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
                            "hsn_or_sac",
                            "godown",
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
                        .verticalFadeEdges(productPickerListState, fadeColor = AppColors.cardBg),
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
                                        "${if (isServices) "SAC" else "HSN"} ${product.hsnCode}"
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
