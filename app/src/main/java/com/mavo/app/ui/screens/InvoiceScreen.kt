package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    viewModel: AppViewModel,
    voucherId: String,
    onNavigateBack: () -> Unit,
    onEditVoucher: (String) -> Unit,
    onCreateSaleFromVoucher: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    InvoiceScreenContent(
        viewModel = viewModel,
        voucherId = voucherId,
        onNavigateBack = onNavigateBack,
        onEditVoucher = onEditVoucher,
        onCreateSaleFromVoucher = onCreateSaleFromVoucher,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}
