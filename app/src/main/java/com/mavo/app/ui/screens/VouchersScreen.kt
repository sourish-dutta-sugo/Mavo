package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.mavo.app.ui.AppViewModel

/**
 * Dispatcher router for VouchersScreen.
 * Delegates cleanly to MobileVouchersScreen or TabletVouchersScreen based on device window size.
 * List UI lives in screens/mobile/MobileVouchersScreen.kt and screens/tablet/TabletVouchersScreen.kt.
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
    val isTablet = com.mavo.app.ui.LocalUseTabletScreens.current || isDesktop

    if (isTablet) {
        com.mavo.app.ui.screens.tablet.TabletVouchersScreen(
            viewModel = viewModel,
            navigateToNewVoucher = navigateToNewVoucher,
            navigateToNewVoucherType = navigateToNewVoucherType,
            navigateToVoucherDetail = navigateToVoucherDetail,
            onNavigateBack = onNavigateBack
        )
    } else {
        com.mavo.app.ui.screens.mobile.MobileVouchersScreen(
            viewModel = viewModel,
            navigateToNewVoucher = navigateToNewVoucher,
            navigateToVoucherDetail = navigateToVoucherDetail,
            onNavigateBack = onNavigateBack
        )
    }

}
