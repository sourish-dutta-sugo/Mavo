package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.androidscreens.SettingsScreenContent
import com.mavo.app.ui.theme.ThemeViewModel

/**
 * Dispatcher router for SettingsScreen.
 * Delegates to [SettingsScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    themeViewModel: ThemeViewModel,
    isDesktop: Boolean = false,
    onNavigateBack: () -> Unit
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop

    SettingsScreenContent(
        viewModel = viewModel,
        themeViewModel = themeViewModel,
        isDesktop = isDesktop,
        isTablet = isTablet,
        onNavigateBack = onNavigateBack
    )
}
