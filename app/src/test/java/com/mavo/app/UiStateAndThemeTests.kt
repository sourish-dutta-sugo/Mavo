package com.mavo.app

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.mavo.app.ui.AppTheme
import com.mavo.app.ui.NavTransitionKind
import com.mavo.app.ui.UiDataCache
import com.mavo.app.ui.UiDataKey
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.navigationTransitionKind
import com.mavo.app.ui.screens.nextVoucherChromeCollapsed
import com.mavo.app.ui.segmentNeighborIndex
import com.mavo.app.ui.usesNavigationRail
import com.mavo.app.ui.usesTwoPaneLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiDataCacheTest {
    private val isEmpty: (List<String>) -> Boolean = List<String>::isEmpty

    @Test
    fun returnsLoadingBeforeFirstSnapshotThenReplaysContent() {
        val cache = UiDataCache<List<String>>()
        val key = UiDataKey(dataset = "parties", financialYearCode = "2025-26")

        assertEquals(UiLoadState.Loading, cache.currentState(key, isEmpty))
        assertEquals(
            UiLoadState.Content(listOf("Retailer")),
            cache.update(key, listOf("Retailer"), isEmpty)
        )
        assertEquals(
            UiLoadState.Content(listOf("Retailer")),
            cache.currentState(key, isEmpty)
        )
    }

    @Test
    fun replacesCachedSnapshotOnEveryRoomValue() {
        val cache = UiDataCache<List<String>>()
        val key = UiDataKey(dataset = "products", financialYearCode = "2025-26")

        cache.update(key, listOf("Old"), isEmpty)
        cache.update(key, listOf("New"), isEmpty)

        assertEquals(
            UiLoadState.Content(listOf("New")),
            cache.currentState(key, isEmpty)
        )
    }

    @Test
    fun keepsFinancialYearSnapshotsIsolated() {
        // Explicit capacity: the production default is 1 (RAM bound — see
        // UiDataCache), this test pins per-year isolation semantics only.
        val cache = UiDataCache<List<String>>(maxEntries = 3)
        val currentYear = UiDataKey("vouchers", "2025-26")
        val priorYear = UiDataKey("vouchers", "2024-25")

        cache.update(currentYear, listOf("Current"), isEmpty)

        assertEquals(UiLoadState.Loading, cache.currentState(priorYear, isEmpty))
        cache.update(priorYear, listOf("Prior"), isEmpty)
        assertEquals(
            UiLoadState.Content(listOf("Current")),
            cache.currentState(currentYear, isEmpty)
        )
        assertEquals(
            UiLoadState.Content(listOf("Prior")),
            cache.currentState(priorYear, isEmpty)
        )
    }

    @Test
    fun distinguishesConfirmedEmptyFromLoading() {
        val cache = UiDataCache<List<String>>()
        val key = UiDataKey("expenses", "2025-26")

        assertEquals(UiLoadState.Loading, cache.currentState(key, isEmpty))
        assertEquals(
            UiLoadState.Empty(emptyList<String>()),
            cache.update(key, emptyList(), isEmpty)
        )
    }

    @Test
    fun cachesNullProfileAsConfirmedEmpty() {
        val cache = UiDataCache<String?>()
        val key = UiDataKey(dataset = "profile", financialYearCode = null)
        val isEmpty: (String?) -> Boolean = { it == null }

        assertEquals(UiLoadState.Loading, cache.currentState(key, isEmpty))
        assertEquals(UiLoadState.Empty<String?>(null), cache.update(key, null, isEmpty))
        val error = cache.error(key, IllegalStateException("Read failed"))
        assertTrue(error.hasCachedValue)
        assertEquals(null, error.cachedValue)
    }

    @Test
    fun preservesCachedContentWhenRoomObservationFails() {
        val cache = UiDataCache<List<String>>()
        val key = UiDataKey("ledger", "2025-26")
        val cached = listOf("Opening balance")
        val failure = IllegalStateException("Read failed")

        cache.update(key, cached, isEmpty)
        val error = cache.error(key, failure)

        assertEquals(failure, error.cause)
        assertEquals(cached, error.cachedValue)
        assertTrue(error.hasCachedValue)
    }

    @Test
    fun exposesColdReadFailureAndAcceptsRetryValue() {
        val cache = UiDataCache<List<String>>()
        val key = UiDataKey("incomes", "2025-26")
        val failure = IllegalStateException("Read failed")

        val error = cache.error(key, failure)
        assertEquals(failure, error.cause)
        assertFalse(error.hasCachedValue)

        cache.update(key, listOf("Retry succeeded"), isEmpty)
        assertEquals(
            UiLoadState.Content(listOf("Retry succeeded")),
            cache.currentState(key, isEmpty)
        )
    }
}

class AdaptiveLayoutTest {
    @Test
    fun compactUsesBottomNavigation() {
        assertFalse(WindowWidthSizeClass.Compact.usesNavigationRail())
    }

    @Test
    fun mediumAndExpandedUseNavigationRail() {
        assertTrue(WindowWidthSizeClass.Medium.usesNavigationRail())
        assertTrue(WindowWidthSizeClass.Expanded.usesNavigationRail())
    }

    @Test
    fun onlyExpandedWindowsUseTwoPaneContent() {
        assertFalse(WindowWidthSizeClass.Compact.usesTwoPaneLayout())
        assertFalse(WindowWidthSizeClass.Medium.usesTwoPaneLayout())
        assertTrue(WindowWidthSizeClass.Expanded.usesTwoPaneLayout())
    }

    @Test
    fun dashboardContentGetsAdaptiveMaximumWidth() {
        assertTrue(WindowWidthSizeClass.Compact.dashboardMaxWidthDp() == null)
        assertTrue(WindowWidthSizeClass.Medium.dashboardMaxWidthDp() == 960)
        assertTrue(WindowWidthSizeClass.Expanded.dashboardMaxWidthDp() == 1280)
    }
}

class UiLoadStateNoticeTest {
    @Test
    fun onlyColdLoadingAndColdErrorsBlockContent() {
        assertTrue(UiLoadState.Loading.blocksContent())
        assertTrue(
            UiLoadState.Error(
                cause = IllegalStateException("read failed"),
                cachedValue = null,
                hasCachedValue = false
            ).blocksContent()
        )
        assertFalse(UiLoadState.Content(listOf("cached")).blocksContent())
        assertFalse(
            UiLoadState.Error(
                cause = IllegalStateException("refresh failed"),
                cachedValue = listOf("cached"),
                hasCachedValue = true
            ).blocksContent()
        )
    }
}

class UniversalSelectionControllerTest {
    @Test
    fun togglesSelectionAndSelectAll() {
        val controller = UniversalSelectionController()

        assertFalse(controller.isSelectionActive)

        controller.enterSelection("a")
        assertTrue(controller.isSelectionActive)
        assertTrue(controller.isSelected("a"))

        controller.toggleSelection("b")
        assertTrue(controller.isSelected("b"))
        assertEquals(2, controller.selectedCount)

        controller.toggleSelection("a")
        assertFalse(controller.isSelected("a"))
        assertTrue(controller.isSelectionActive)
        assertEquals(1, controller.selectedCount)

        controller.selectAll(listOf("a", "b", "c"))
        assertTrue(controller.isSelectionActive)
        assertEquals(3, controller.selectedCount)
        assertTrue(controller.isAllSelected(listOf("a", "b")))
        assertFalse(controller.isAllSelected(listOf("a", "b", "d")))

        controller.toggleSelectAll(listOf("a", "b", "c"))
        assertFalse(controller.isSelectionActive)
        assertEquals(0, controller.selectedCount)
    }
}

class SegmentedTabsIndexTest {
    @Test
    fun arrowMovesWrapAtBothEnds() {
        assertEquals(1, segmentNeighborIndex(0, 1, 4))
        assertEquals(0, segmentNeighborIndex(3, 1, 4))
        assertEquals(3, segmentNeighborIndex(0, -1, 4))
        assertEquals(2, segmentNeighborIndex(3, -1, 4))
    }

    @Test
    fun outOfRangeAndEmptyInputsAreSafe() {
        assertEquals(0, segmentNeighborIndex(9, 1, 4))
        assertEquals(-1, segmentNeighborIndex(0, 1, 0))
    }
}

class NavigationTransitionKindTest {
    @Test
    fun topLevelTabsUseTabTransition() {
        assertEquals(NavTransitionKind.TAB, navigationTransitionKind("dashboard"))
        assertEquals(NavTransitionKind.TAB, navigationTransitionKind("vouchers"))
        assertEquals(NavTransitionKind.TAB, navigationTransitionKind("parties"))
        assertEquals(NavTransitionKind.TAB, navigationTransitionKind("settings"))
    }

    @Test
    fun pushedSubScreensUsePushTransition() {
        assertEquals(NavTransitionKind.PUSH, navigationTransitionKind("new_voucher"))
        assertEquals(NavTransitionKind.PUSH, navigationTransitionKind("party_detail/{partyId}"))
        assertEquals(NavTransitionKind.PUSH, navigationTransitionKind("reports"))
        assertEquals(NavTransitionKind.PUSH, navigationTransitionKind(null))
    }
}

class VoucherChromeScrollTest {
    @Test
    fun scrollChromeCollapsingIsDisabled() {
        assertFalse(nextVoucherChromeCollapsed(0, 200, 0, 200, false))
        assertFalse(nextVoucherChromeCollapsed(200, 100, 0, 100, true))
        assertFalse(nextVoucherChromeCollapsed(500_000, 10, 0, 10, true))
    }
}

class AppThemeTest {
    @Test
    fun forModeReturnsMavoLightAndDarkThemes() {
        val light = AppTheme.forMode(false)
        val dark = AppTheme.forMode(true)

        assertEquals(AppTheme.MAVO, light)
        assertFalse(light.isDark)
        assertEquals(AppTheme.DARK, dark)
        assertTrue(dark.isDark)
    }
}
