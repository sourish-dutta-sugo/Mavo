package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mavo.app.data.Party
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.androidscreens.AddPartyFormContent
import com.mavo.app.ui.screens.androidscreens.EditPartyFormContent
import com.mavo.app.ui.screens.androidscreens.PartiesScreenContent
import com.mavo.app.ui.screens.androidscreens.PartyDetailScreenContent

/**
 * Dispatcher router for PartiesScreen.
 * Delegates to [PartiesScreenContent] with `isTablet` based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    modifier: Modifier = Modifier,
    onPartySelected: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val isTablet = LocalUseTabletScreens.current || isDesktop
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscapeWindow = config.screenWidthDp > config.screenHeightDp

    PartiesScreenContent(
        viewModel = viewModel,
        // Portrait: single-column list, tap opens detail. Landscape tablet only:
        // two-pane (list + detail side by side).
        isDesktop = isDesktop && (!isTablet || isLandscapeWindow),
        isTablet = isTablet,
        modifier = modifier,
        onPartySelected = onPartySelected,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun PartyDetailScreen(
    viewModel: AppViewModel,
    partyId: String,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit
) {
    PartyDetailScreenContent(
        viewModel = viewModel,
        partyId = partyId,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun AddPartyForm(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    AddPartyFormContent(
        viewModel = viewModel,
        isTablet = LocalUseTabletScreens.current,
        onDismiss = onDismiss
    )
}

@Composable
fun EditPartyForm(
    viewModel: AppViewModel,
    party: Party,
    onDismiss: () -> Unit
) {
    EditPartyFormContent(
        viewModel = viewModel,
        party = party,
        isTablet = LocalUseTabletScreens.current,
        onDismiss = onDismiss
    )
}
