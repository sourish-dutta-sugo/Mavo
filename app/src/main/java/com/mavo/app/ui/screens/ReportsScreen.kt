package com.mavo.app.ui.screens

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.androidscreens.AgedBillsListView as AndroidAgedBillsListView
import com.mavo.app.ui.screens.androidscreens.PayablesBillsListView as AndroidPayablesBillsListView
import com.mavo.app.ui.screens.androidscreens.ReportsScreenContent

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
        navigateToNewVoucher = navigateToNewVoucher,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun PayablesBillsListView(
    vouchers: List<Voucher>,
    parties: List<Party>,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navigateToNewVoucher: (String?) -> Unit
) {
    AndroidPayablesBillsListView(
        vouchers = vouchers,
        parties = parties,
        viewModel = viewModel,
        modifier = modifier,
        navigateToNewVoucher = navigateToNewVoucher
    )
}

@Composable
fun AgedBillsListView(
    bills: List<com.mavo.app.data.BillReceivable>,
    parties: List<Party>,
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navigateToNewVoucher: (String?) -> Unit
) {
    AndroidAgedBillsListView(
        bills = bills,
        parties = parties,
        viewModel = viewModel,
        modifier = modifier,
        navigateToNewVoucher = navigateToNewVoucher
    )
}
