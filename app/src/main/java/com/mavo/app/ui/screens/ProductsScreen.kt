package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mavo.app.data.Product
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.androidscreens.ProductEditorScreenContent
import com.mavo.app.ui.screens.androidscreens.ProductsScreenContent
import com.mavo.app.ui.screens.common.ProductSheetMode

typealias ProductSheetMode = com.mavo.app.ui.screens.common.ProductSheetMode

fun Product.isLowStockAlertTriggered(): Boolean =
    enableStockAlert && currentStock <= lowStockThreshold

/**
 * Dispatcher router for ProductsScreen.
 * Delegates to [ProductsScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLowStock: () -> Unit
) {
    ProductsScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        onNavigateToLowStock = onNavigateToLowStock,
        isTablet = LocalUseTabletScreens.current
    )
}

@Composable
fun ProductEditorScreen(
    viewModel: AppViewModel,
    mode: ProductSheetMode,
    existingProduct: Product?,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    ProductEditorScreenContent(
        viewModel = viewModel,
        mode = mode,
        existingProduct = existingProduct,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current,
        onDismiss = onDismiss
    )
}
