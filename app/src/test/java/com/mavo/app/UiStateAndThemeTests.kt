package com.mavo.app

import com.mavo.app.ui.*

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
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
        val cache = UiDataCache<List<String>>()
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
