package com.mavo.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens

@Composable
fun ExpensesScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpensesScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}
