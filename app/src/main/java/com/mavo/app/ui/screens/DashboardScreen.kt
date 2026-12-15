package com.mavo.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.DashboardViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.screens.mobile.MobileDashboardScreen
import com.mavo.app.ui.screens.tablet.TabletDashboardScreen
import com.mavo.app.ui.theme.AppColors

@Immutable
data class DashboardBalanceSnapshot(
    val cashBalance: Double = 0.0,
    val bankBalance: Double = 0.0,
    val outstandingReceivable: Double = 0.0,
    val outstandingPayable: Double = 0.0
)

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

enum class ChartType { LINE, BAR, PIE }
enum class AnalyticsFilter(val label: String) {
    TODAY("Today"), THIS_WEEK("This Week"), THIS_MONTH("This Month"),
    THIS_QUARTER("This Quarter"), THIS_YEAR("This Year"),
}

/**
 * Dispatcher router for DashboardScreen.
 * Delegates cleanly to MobileDashboardScreen or TabletDashboardScreen based on device window size.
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

    if (isTablet) {
        TabletDashboardScreen(
            viewModel = viewModel,
            dashboardViewModel = dashboardViewModel,
            modifier = modifier,
            onQuickAction = onQuickAction,
            onVoucherClick = onVoucherClick
        )
    } else {
        MobileDashboardScreen(
            viewModel = viewModel,
            dashboardViewModel = dashboardViewModel,
            modifier = modifier,
            onQuickAction = onQuickAction,
            onVoucherClick = onVoucherClick
        )
    }
}
