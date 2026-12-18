package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.androidscreens.VouchersScreenContent

/**
 * Dispatcher router for VouchersScreen.
 * Delegates to [VouchersScreenContent] in `screens/androidscreens/VouchersScreen.kt`.
 * Voucher creation lives in VoucherCreationScreen.kt; preview/print helpers in VoucherPreviewHelpers.kt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    navigateToNewVoucher: (String?) -> Unit,
    navigateToNewVoucherType: (String) -> Unit = {},
    navigateToVoucherDetail: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    VouchersScreenContent(
        viewModel = viewModel,
        navigateToNewVoucher = navigateToNewVoucher,
        navigateToNewVoucherType = navigateToNewVoucherType,
        navigateToVoucherDetail = navigateToVoucherDetail,
        onNavigateBack = onNavigateBack,
        isTablet = isTablet
    )
}
