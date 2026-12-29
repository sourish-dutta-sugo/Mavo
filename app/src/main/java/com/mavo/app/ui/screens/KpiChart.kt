package com.mavo.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.LedgerEntry
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.ui.AppColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One real bucket on the analytics chart: its date/time label, tooltip text and money value. */
data class AnalyticsPoint(
    val label: String,
    val tooltip: String,
    val timestamp: Long,
    val value: Double
)

/**
 * Real dated buckets for a KPI title + period filter (one shared series for the
 * phone and tablet analytics popups):
 * - Today: every hour of today (labelled by hour)
 * - This Week: the last 7 days, one point per day
 * - This Month: every day of the current month up to today
 * - This Quarter: 7-day buckets from the quarter start up to today
 * - This Year: every month of the current year up to now
 *
 * Values use the same per-title sums as the dashboard cards, so Profit & Loss
 * (and Cash/Bank balances) can be negative; [AnalyticsChart] plots those
 * below the zero line. Flow cards (Sales, Purchase, Profit & Loss, GST) are
 * per-bucket sums; balance cards (Receivables, Payables, Cash Account,
 * Bank & UPI, Inventory) are cumulative balances at each bucket end —
 * opening balance + every flow before the period + flows up to that bucket —
 * so the last point matches the card amount. Inventory is reconstructed
 * from opening stock plus voucher-item stock movements at product purchase
 * rate (purchases in, sales/returns out) when items are supplied; without
 * items it falls back to purchase/return taxable values (sales depletion
 * not deducted).
 */
fun computeAnalyticsPoints(
    title: String,
    filter: AnalyticsFilter,
    vouchers: List<Voucher>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>,
    nowMillis: Long = System.currentTimeMillis(),
    cashOpening: Double = 0.0,
    bankOpening: Double = 0.0,
    partyOpenings: Map<String, Double> = emptyMap(),
    partyHeadToId: Map<String, String> = emptyMap(),
    voucherItems: List<com.mavo.app.data.VoucherItem> = emptyList()
): List<AnalyticsPoint> {
    val locale = Locale.ENGLISH
    fun calendarAt(block: Calendar.() -> Unit): Calendar =
        Calendar.getInstance().apply { timeInMillis = nowMillis; block() }

    fun midnight(block: Calendar.() -> Unit): Calendar = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        block()
    }

    val starts = mutableListOf<Long>()
    when (filter) {
        AnalyticsFilter.TODAY -> {
            val hour = calendarAt { }.get(Calendar.HOUR_OF_DAY)
            repeat(hour + 1) { h ->
                starts += midnight {
                    set(
                        Calendar.HOUR_OF_DAY,
                        h
                    )
                }.timeInMillis
            }
        }

        AnalyticsFilter.THIS_WEEK -> repeat(7) { i ->
            starts += midnight { add(Calendar.DAY_OF_YEAR, -(6 - i)) }.timeInMillis
        }

        AnalyticsFilter.THIS_MONTH -> {
            val day = calendarAt { }.get(Calendar.DAY_OF_MONTH)
            repeat(day) { d ->
                starts += midnight {
                    set(
                        Calendar.DAY_OF_MONTH,
                        d + 1
                    )
                }.timeInMillis
            }
        }

        AnalyticsFilter.THIS_QUARTER -> {
            val cal = midnight {
                set(Calendar.MONTH, (get(Calendar.MONTH) / 3) * 3)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val todayStart = midnight { }.timeInMillis
            while (cal.timeInMillis <= todayStart) {
                starts += cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 7)
            }
        }

        AnalyticsFilter.THIS_YEAR -> {
            val month = calendarAt { }.get(Calendar.MONTH)
            repeat(month + 1) { m ->
                starts += midnight {
                    set(Calendar.MONTH, m); set(
                    Calendar.DAY_OF_MONTH,
                    1
                )
                }.timeInMillis
            }
        }
    }
    if (starts.isEmpty()) return emptyList()

    fun endOf(index: Int): Long {
        starts.getOrNull(index + 1)?.let { return it }
        val cal = Calendar.getInstance().apply { timeInMillis = starts[index] }
        when (filter) {
            AnalyticsFilter.TODAY -> cal.add(Calendar.HOUR_OF_DAY, 1)
            AnalyticsFilter.THIS_YEAR -> cal.add(Calendar.MONTH, 1)
            AnalyticsFilter.THIS_QUARTER -> cal.add(Calendar.DAY_OF_YEAR, 7)
            else -> cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    // One pass: assign each record to its bucket once instead of
    // rescanning every list for every bucket.
    fun bucketIndexOf(date: Long): Int? {
        val found = starts.binarySearch(date)
        val index = if (found >= 0) found else -found - 2
        if (index !in starts.indices) return null
        return if (date in starts[index] until endOf(index)) index else null
    }

    val bucketCount = starts.size
    val salesNet = DoubleArray(bucketCount)
    val purchaseNet = DoubleArray(bucketCount)
    val salesTaxable = DoubleArray(bucketCount)
    val purchaseTaxable = DoubleArray(bucketCount)
    val purchaseReturnTaxable = DoubleArray(bucketCount)
    val cashFlow = DoubleArray(bucketCount)
    val bankFlow = DoubleArray(bucketCount)
    val gstSigned = DoubleArray(bucketCount)
    // Pre-period flows seed the cumulative balances below.
    var purchaseTaxablePre = 0.0
    var purchaseReturnTaxablePre = 0.0
    vouchers.forEach { voucher ->
        if (voucher.status != "POSTED") return@forEach
        if (voucher.date < starts.first()) {
            when (voucher.type) {
                "PURCHASE" -> purchaseTaxablePre += voucher.taxableAmount
                "PURCHASE_RETURN" -> purchaseReturnTaxablePre += voucher.taxableAmount
            }
            return@forEach
        }
        val index = bucketIndexOf(voucher.date) ?: return@forEach
        when (voucher.type) {
            "SALE" -> {
                salesNet[index] += voucher.netAmount
                salesTaxable[index] += voucher.taxableAmount
            }

            "SALE_RETURN" -> {
                salesNet[index] -= voucher.netAmount
                salesTaxable[index] -= voucher.taxableAmount
            }

            "PURCHASE" -> {
                purchaseNet[index] += voucher.netAmount
                purchaseTaxable[index] += voucher.taxableAmount
            }

            "PURCHASE_RETURN" -> {
                purchaseNet[index] -= voucher.netAmount
                purchaseTaxable[index] -= voucher.taxableAmount
                purchaseReturnTaxable[index] += voucher.taxableAmount
            }
        }
        val tax = voucher.cgst + voucher.sgst + voucher.igst
        gstSigned[index] += when (voucher.type) {
            "SALE", "PURCHASE_RETURN" -> tax
            "PURCHASE", "SALE_RETURN" -> -tax
            else -> 0.0
        }
    }
    var cashPre = 0.0
    var bankPre = 0.0
    val partyPre = mutableMapOf<String, Double>()
    val partyFlowByBucket = List(bucketCount) { mutableMapOf<String, Double>() }
    ledgerEntries.forEach { entry ->
        val change = entry.debit - entry.credit
        val prePeriod = entry.date < starts.first()
        val index = if (prePeriod) -1 else bucketIndexOf(entry.date) ?: return@forEach
        when {
            entry.accountHead == "Cash" ->
                if (prePeriod) cashPre += change else cashFlow[index] += change

            entry.accountHead == "Bank" ->
                if (prePeriod) bankPre += change else bankFlow[index] += change

            entry.partyId != null || entry.accountHead.startsWith("Party:") -> {
                // Legacy heads resolve to their party id; openings are keyed
                // by id only, so a party is never counted twice.
                val key = entry.partyId ?: partyHeadToId[entry.accountHead] ?: entry.accountHead
                // Mirror the dashboard balance snapshot: when the caller
                // supplies the party universe, entries for unknown/ambiguous
                // parties are excluded instead of inflating the totals.
                if (partyOpenings.isEmpty() || key in partyOpenings) {
                    if (prePeriod) {
                        partyPre[key] = (partyPre[key] ?: 0.0) + change
                    } else {
                        val bucket = partyFlowByBucket[index]
                        bucket[key] = (bucket[key] ?: 0.0) + change
                    }
                }
            }
        }
    }
    val openingStockByBucket = DoubleArray(bucketCount)
    var openingStockPre = 0.0
    products.forEach { product ->
        val value = product.openingStock * product.purchaseRate
        if (product.createdAt < starts.first()) {
            openingStockPre += value
            return@forEach
        }
        val index = bucketIndexOf(product.createdAt) ?: return@forEach
        openingStockByBucket[index] += value
    }

    // Cumulative balances at each bucket end.
    val cashBalance = DoubleArray(bucketCount)
    val bankBalance = DoubleArray(bucketCount)
    val receivableBalance = DoubleArray(bucketCount)
    val payableBalance = DoubleArray(bucketCount)
    val inventoryBalance = DoubleArray(bucketCount)
    var cashRun = cashOpening + cashPre
    var bankRun = bankOpening + bankPre
    val partyBalances = partyOpenings.toMutableMap()
    partyPre.forEach { (key, change) -> partyBalances[key] = (partyBalances[key] ?: 0.0) + change }
    // Stock movements from voucher items at product purchase rate, so sales
    // deplete the balance (falls back to taxable purchases when no items).
    val inventoryItemFlow = DoubleArray(bucketCount)
    var inventoryItemPre = 0.0
    if (voucherItems.isNotEmpty()) {
        val voucherById = vouchers.filter { it.status == "POSTED" }.associateBy { it.id }
        val purchaseRateByProduct = products.associateBy({ it.id }) { it.purchaseRate }
        voucherItems.forEach { item ->
            val voucher = voucherById[item.voucherId] ?: return@forEach
            val sign = when (voucher.type) {
                "PURCHASE", "SALE_RETURN" -> 1.0
                "SALE", "PURCHASE_RETURN" -> -1.0
                else -> return@forEach
            }
            val rate = purchaseRateByProduct[item.productId] ?: item.rate
            val value = sign * item.qty * rate
            if (voucher.date < starts.first()) {
                inventoryItemPre += value
                return@forEach
            }
            val index = bucketIndexOf(voucher.date) ?: return@forEach
            inventoryItemFlow[index] += value
        }
    }
    var inventoryRun = openingStockPre + inventoryItemPre +
            if (voucherItems.isEmpty()) purchaseTaxablePre - purchaseReturnTaxablePre else 0.0
    for (i in 0 until bucketCount) {
        cashRun += cashFlow[i]
        bankRun += bankFlow[i]
        cashBalance[i] = cashRun
        bankBalance[i] = bankRun
        partyFlowByBucket[i].forEach { (key, change) ->
            partyBalances[key] = (partyBalances[key] ?: 0.0) + change
        }
        var rec = 0.0
        var pay = 0.0
        partyBalances.values.forEach { balance ->
            if (balance > 0.0) rec += balance else if (balance < 0.0) pay += abs(balance)
        }
        receivableBalance[i] = rec
        payableBalance[i] = pay
        inventoryRun += openingStockByBucket[i] +
                if (voucherItems.isEmpty()) purchaseTaxable[i] - purchaseReturnTaxable[i]
                else inventoryItemFlow[i]
        inventoryBalance[i] = inventoryRun
    }

    fun valueFor(index: Int): Double = when (title) {
        "Sales" -> salesNet[index]
        "Purchase" -> purchaseNet[index]
        "Profit", "Gross margin", "Profit & Loss" -> salesTaxable[index] - purchaseTaxable[index]
        "Receivables" -> receivableBalance[index]
        "Payables" -> payableBalance[index]
        "Cash Account" -> cashBalance[index]
        "Bank & UPI" -> bankBalance[index]
        "Inventory" -> inventoryBalance[index]
        "GST" -> gstSigned[index]
        else -> 0.0
    }

    // Tooltip labels carry no year (the axis/filter already gives the
    // period): "16 Dec", "16 Dec, 7 PM", "Dec".
    val dayFmt = SimpleDateFormat("dd MMM", locale)
    val hourFmt = SimpleDateFormat("h a", locale)
    val hourFullFmt = SimpleDateFormat("dd MMM, h a", locale)
    val monthFmt = SimpleDateFormat("MMM ''yy", locale)
    val monthFullFmt = SimpleDateFormat("MMM", locale)

    return starts.mapIndexed { index, start ->
        val date = java.util.Date(start)
        val (label, tooltip) = when (filter) {
            AnalyticsFilter.TODAY -> hourFmt.format(date) to hourFullFmt.format(date)
            AnalyticsFilter.THIS_YEAR -> monthFmt.format(date) to monthFullFmt.format(date)
            AnalyticsFilter.THIS_QUARTER -> dayFmt.format(date) to "Week of ${dayFmt.format(date)}"
            else -> dayFmt.format(date) to dayFmt.format(date)
        }
        AnalyticsPoint(label, tooltip, start, valueFor(index))
    }
}

/** Compact axis money: ₹999, ₹3.4k, ₹1.2L — negatives keep the minus sign. */
internal fun formatShortMoney(value: Double): String {
    val roundedAbs = kotlin.math.round(abs(value))
    val sign = if (value < 0 && roundedAbs > 0.0) "-" else ""
    fun compact(scaled: Double, suffix: String): String =
        String.format(Locale.ENGLISH, "%.1f", scaled).removeSuffix(".0") + suffix
    return when {
        roundedAbs >= 100000.0 -> sign + "₹" + compact(roundedAbs / 100000.0, "L")
        roundedAbs >= 1000.0 -> sign + "₹" + compact(roundedAbs / 1000.0, "k")
        else -> sign + "₹" + roundedAbs.toLong().toString()
    }
}

/**
 * Interactive stock/Power-BI style chart shared by the phone and tablet KPI
 * analytics popups (same behaviour in portrait and landscape on both):
 * - X axis is time only: real date/hour labels under the plot.
 * - Y axis is money and always spans negatives through zero to positives when
 *   the visible values cross zero; the zero line is drawn stronger than the
 *   gridlines. A handful of compact ₹ labels sit on the left.
 * - Pinch (2 fingers) zooms the time window around the fingers, a 2-finger
 *   drag pans it, a 1-finger drag/tap scrubs a crosshair to the nearest point
 *   (date + exact ₹ in the tooltip pill), double-tap or the Reset chip
 *   restores the full range. Selected point defaults to the latest bucket.
 * - Line draws one solid path (dots only as points when few are visible,
 *   with a marker at every zero crossing); Bar grows from the zero line
 *   up/down with a pill-shaped far end. No hint line under the chart.
 * - Plot padding hugs the card on phones: the left pad is sized from the
 *   widest ₹ label so the axis text sits ~8dp from the card border (tablet
 *   keeps a fixed 58dp/10dp). X labels are vertical so adjacent dates fit
 *   side by side when zoomed; a one-finger drag pans the window whenever
 *   zoomed in (at full fit it scrubs the crosshair instead).
 */
@Composable
fun AnalyticsChart(
    points: List<AnalyticsPoint>,
    chartType: ChartType,
    highlight: Color,
    modifier: Modifier = Modifier
) {
    val isTabletClass = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val plotRightDp = if (isTabletClass) 10.dp else 6.dp
    val axisFontSize = if (isTabletClass) 13.sp else 10.sp
    val axisTextColor = AppColors.textSecondary
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val axisLabelStyle = TextStyle(fontSize = axisFontSize, color = axisTextColor)
    // Phone plot hugs the card border: left pad is sized from the widest ₹
    // label of the full range so the text sits ~8dp from the card border
    // (6dp card padding + 2dp canvas margin) with a 4dp gap to the axis.
    // Tablet keeps its fixed 58dp pad (already proportionally right there).
    val phonePlotLeftPx = remember(points, isTabletClass) {
        if (isTabletClass || points.isEmpty()) 0f else {
            val fMin = points.minOf { it.value }
            val fMax = points.maxOf { it.value }
            val (lo, hi) = when {
                fMin == 0.0 && fMax == 0.0 -> -1.0 to 1.0
                fMin >= 0.0 -> 0.0 to fMax * 1.12
                fMax <= 0.0 -> fMin * 1.12 to 0.0
                else -> (fMin - (fMax - fMin) * 0.12) to (fMax + (fMax - fMin) * 0.12)
            }
            val widest = listOf(formatShortMoney(lo), formatShortMoney(hi), formatShortMoney(0.0))
                .maxOf { textMeasurer.measure(it, axisLabelStyle).size.width }
            widest + with(density) { 6.dp.toPx() }
        }
    }

    fun plotLeftPxValue(): Float =
        if (isTabletClass) with(density) { 58.dp.toPx() }
        else phonePlotLeftPx.coerceAtLeast(with(density) { 28.dp.toPx() })

    val fullSpan = remember(points) { (points.size - 1).coerceAtLeast(1).toFloat() }
    // Points sit this far (in bucket units) inside both plot edges, so the
    // first/last points and the crosshair never stick to or clip at the sides.
    val insetPoints = (fullSpan * 0.04f).coerceIn(0.3f, 0.6f)
    var windowStart by remember(points, chartType) { mutableFloatStateOf(0f) }
    var windowSpan by remember(points, chartType) { mutableFloatStateOf(fullSpan) }
    var selectedIndex by remember(
        points,
        chartType
    ) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampWindow(start: Float, span: Float): Pair<Float, Float> {
        val clampedSpan = span.coerceIn(min(2f, fullSpan), fullSpan)
        val clampedStart = start.coerceIn(0f, (fullSpan - clampedSpan).coerceAtLeast(0f))
        return clampedStart to clampedSpan
    }

    Column(modifier = modifier) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .onSizeChanged { canvasSize = it }
                    .then(
                        if (points.isEmpty()) Modifier
                        else Modifier.pointerInput(points, isTabletClass, phonePlotLeftPx) {
                            // Plot geometry must match the draw below.
                            fun plotLeftPx() = plotLeftPxValue()
                            fun plotWidthPx() =
                                (canvasSize.width - plotLeftPx() - with(density) { plotRightDp.toPx() }).coerceAtLeast(
                                    1f
                                )

                            fun indexAtX(x: Float): Int {
                                val frac = ((x - plotLeftPx()) / plotWidthPx()).coerceIn(0f, 1f)
                                val idx =
                                    (windowStart - insetPoints) + frac * (windowSpan + 2 * insetPoints)
                                val lo = ceil(windowStart).toInt().coerceIn(0, points.lastIndex)
                                val hi = floor(windowStart + windowSpan).toInt()
                                    .coerceIn(0, points.lastIndex)
                                return idx.roundToInt().coerceIn(min(lo, hi), max(lo, hi))
                            }
                            awaitPointerEventScope {
                                var lastTapAt = 0L
                                var downAt = 0L
                                var downX = 0f
                                var wasPinch = false
                                var panMode = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val changes = event.changes
                                    changes.forEach { it.consume() }
                                    val pressed = changes.filter { it.pressed }
                                    when {
                                        event.type == PointerEventType.Press && pressed.size == 1 -> {
                                            wasPinch = false
                                            panMode = false
                                            downAt = pressed.first().uptimeMillis
                                            downX = pressed.first().position.x
                                            selectedIndex = indexAtX(pressed.first().position.x)
                                        }

                                        event.type == PointerEventType.Move && pressed.size == 1 && !wasPinch -> {
                                            val cur = pressed.first()
                                            // Zoomed in: a deliberate one-finger drag pans
                                            // the window (chart follows the finger);
                                            // at full fit the drag scrubs instead.
                                            if (!panMode && windowSpan < fullSpan - 0.01f &&
                                                abs(cur.position.x - downX) > with(density) { 8.dp.toPx() }
                                            ) panMode = true
                                            if (panMode) {
                                                val panPts =
                                                    (cur.position.x - cur.previousPosition.x) / plotWidthPx() * (windowSpan + 2 * insetPoints)
                                                windowStart = (windowStart - panPts)
                                                    .coerceIn(
                                                        0f,
                                                        (fullSpan - windowSpan).coerceAtLeast(0f)
                                                    )
                                            }
                                            selectedIndex = indexAtX(cur.position.x)
                                        }

                                        event.type == PointerEventType.Move && pressed.size >= 2 -> {
                                            wasPinch = true
                                            val a = pressed[0]
                                            val b = pressed[1]
                                            val oldCentroid =
                                                (a.previousPosition + b.previousPosition) / 2f
                                            val newCentroid = (a.position + b.position) / 2f
                                            val oldDist =
                                                (a.previousPosition - b.previousPosition).getDistance()
                                            val newDist = (a.position - b.position).getDistance()
                                            if (oldDist > 0f && newDist > 0f) {
                                                val anchorFrac =
                                                    ((oldCentroid.x - plotLeftPx()) / plotWidthPx()).coerceIn(
                                                        0f,
                                                        1f
                                                    )
                                                val anchorIndex =
                                                    (windowStart - insetPoints) + anchorFrac * (windowSpan + 2 * insetPoints)
                                                val (newStart, newSpan) = clampWindow(
                                                    windowStart,
                                                    windowSpan / (newDist / oldDist)
                                                )
                                                windowSpan = newSpan
                                                windowStart =
                                                    (anchorIndex - anchorFrac * (newSpan + 2 * insetPoints) + insetPoints)
                                                        .coerceIn(
                                                            0f,
                                                            (fullSpan - newSpan).coerceAtLeast(0f)
                                                        )
                                            }
                                            val panPoints =
                                                (newCentroid.x - oldCentroid.x) / plotWidthPx() * (windowSpan + 2 * insetPoints)
                                            windowStart = (windowStart - panPoints)
                                                .coerceIn(
                                                    0f,
                                                    (fullSpan - windowSpan).coerceAtLeast(0f)
                                                )
                                            selectedIndex = indexAtX(newCentroid.x)
                                        }

                                        event.type == PointerEventType.Release && pressed.isEmpty() && !wasPinch && !panMode -> {
                                            val upAt = changes.firstOrNull()?.uptimeMillis ?: 0L
                                            if (upAt - downAt < 300L) {
                                                if (upAt - lastTapAt < 350L) {
                                                    windowStart = 0f; windowSpan = fullSpan
                                                    selectedIndex =
                                                        points.lastIndex.coerceAtLeast(0)
                                                    lastTapAt = 0L
                                                } else {
                                                    lastTapAt = upAt
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    )
            ) {
                val left = plotLeftPxValue()
                val right = plotRightDp.toPx()
                val top = 34.dp.toPx()
                val plotW = (size.width - left - right).coerceAtLeast(1f)
                val axisStyle = axisLabelStyle

                if (points.isEmpty()) {
                    val layout = textMeasurer.measure("No data for this period", axisStyle)
                    drawText(
                        layout,
                        color = axisTextColor,
                        topLeft = Offset((size.width - layout.size.width) / 2f, size.height / 2f)
                    )
                    return@Canvas
                }

                val firstVisible = ceil(windowStart).toInt().coerceIn(0, points.lastIndex)
                val lastVisible =
                    floor(windowStart + windowSpan).toInt().coerceIn(0, points.lastIndex)
                val visible = points.subList(firstVisible, lastVisible + 1)
                // Zero stays pinned to the plot edge for one-sided data (all
                // values >= 0 -> zero at the bottom, all <= 0 -> zero at the
                // top); mixed data pads both ends so the zero line sits
                // between the positive (above) and negative (below) values.
                val visibleMin = visible.minOf { it.value }
                val visibleMax = visible.maxOf { it.value }
                var minValue: Double
                var maxValue: Double
                when {
                    visibleMin == 0.0 && visibleMax == 0.0 -> {
                        minValue = -1.0; maxValue = 1.0
                    }

                    visibleMin >= 0.0 -> {
                        minValue = 0.0; maxValue = visibleMax * 1.12
                    }

                    visibleMax <= 0.0 -> {
                        maxValue = 0.0; minValue = visibleMin * 1.12
                    }

                    else -> {
                        val r = visibleMax - visibleMin
                        minValue = visibleMin - r * 0.12; maxValue = visibleMax + r * 0.12
                    }
                }
                val range = maxValue - minValue

                // X ticks: vertical date labels, as dense as the spacing
                // between points allows, so adjacent dates sit together
                // when zoomed in. Bottom pad fits the longest vertical label.
                val visibleCount = (lastVisible - firstVisible + 1).coerceAtLeast(1)
                val tickSpacingDp = (plotW / (windowSpan + 2 * insetPoints)).toDp().value
                val labelThicknessDp = axisFontSize.value * 1.35f + 4f
                val step = max(
                    1,
                    ceil((labelThicknessDp / tickSpacingDp.coerceAtLeast(0.1f)).toDouble()).toInt()
                )
                val ticks = (firstVisible..lastVisible step step).toMutableList()
                if (ticks.lastOrNull() != lastVisible) {
                    // Replace the last tick when it's close to the edge point,
                    // so the final two labels never overlap at the right side.
                    if (lastVisible - ticks.last() < step) ticks[ticks.lastIndex] =
                        lastVisible else ticks += lastVisible
                }
                val bottom = ticks.maxOf {
                    textMeasurer.measure(
                        points[it].label,
                        axisStyle
                    ).size.width
                } + 10.dp.toPx()
                val plotH = (size.height - top - bottom).coerceAtLeast(1f)

                fun xFor(index: Float) =
                    left + ((index - (windowStart - insetPoints)) / (windowSpan + 2 * insetPoints).coerceAtLeast(
                        0.001f
                    )) * plotW

                fun yFor(value: Double) =
                    (top + plotH - ((value - minValue) / range * plotH)).toFloat()

                val zeroY = yFor(0.0).coerceIn(top, top + plotH)

                // Horizontal gridlines + compact ₹ labels (max .. min, incl. negative side).
                val gridSteps = 4
                for (i in 0..gridSteps) {
                    val value = minValue + range * i / gridSteps
                    val y = yFor(value)
                    drawLine(
                        axisTextColor.copy(alpha = 0.38f),
                        Offset(left, y),
                        Offset(left + plotW, y),
                        1.dp.toPx()
                    )
                    // Top/bottom steps only; an explicit ₹0 label marks the
                    // zero line below when the range crosses zero.
                    val text = if (i == 0 || i == gridSteps) formatShortMoney(value) else null
                    if (text != null) {
                        val layout = textMeasurer.measure(text, axisStyle)
                        drawText(
                            layout,
                            color = axisTextColor,
                            topLeft = Offset(
                                left - 4.dp.toPx() - layout.size.width,
                                y - layout.size.height / 2f
                            )
                        )
                    }
                }
                // Zero line: the strongest line in the chart, so a crossing
                // from positive to negative (or back) reads clearly.
                drawLine(
                    AppColors.textPrimary.copy(alpha = 0.6f),
                    Offset(left, zeroY),
                    Offset(left + plotW, zeroY),
                    1.75.dp.toPx()
                )
                if (minValue < 0.0 && maxValue > 0.0) {
                    val layout = textMeasurer.measure(formatShortMoney(0.0), axisStyle)
                    drawText(
                        layout,
                        color = axisTextColor,
                        topLeft = Offset(
                            left - 4.dp.toPx() - layout.size.width,
                            zeroY - layout.size.height / 2f
                        )
                    )
                }

                // Axes frame.
                drawLine(
                    axisTextColor.copy(alpha = 0.55f),
                    Offset(left, top),
                    Offset(left, top + plotH),
                    1.25.dp.toPx()
                )
                drawLine(
                    axisTextColor.copy(alpha = 0.55f),
                    Offset(left, top + plotH),
                    Offset(left + plotW, top + plotH),
                    1.25.dp.toPx()
                )

                // X tick labels drawn vertically (reading top-to-bottom),
                // centred under their tick.
                ticks.forEach { idx ->
                    val x = xFor(idx.toFloat())
                    if (idx != firstVisible && idx != lastVisible) {
                        drawLine(
                            axisTextColor.copy(alpha = 0.3f),
                            Offset(x, top),
                            Offset(x, top + plotH),
                            1.dp.toPx()
                        )
                    }
                    val layout = textMeasurer.measure(points[idx].label, axisStyle)
                    val labelY = top + plotH + 4.dp.toPx()
                    // Rotate +90° around the tick point: the text hangs
                    // below the axis reading top-to-bottom (date first at
                    // the top, e.g. "01" then "Dec"), centred on the tick.
                    withTransform({
                        rotate(90f, pivot = Offset(x, labelY))
                    }) {
                        drawText(
                            layout,
                            color = axisTextColor,
                            topLeft = Offset(x, labelY - layout.size.height / 2f)
                        )
                    }
                }

                fun drawSelectedCrosshair(sx: Float, sy: Float) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    drawLine(
                        highlight.copy(alpha = 0.65f),
                        Offset(sx, top),
                        Offset(sx, top + plotH),
                        1.5.dp.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        highlight.copy(alpha = 0.65f),
                        Offset(left, sy),
                        Offset(sx, sy),
                        1.5.dp.toPx(),
                        pathEffect = dash
                    )
                    drawCircle(highlight, 6.dp.toPx(), Offset(sx, sy))
                    drawCircle(AppColors.cardBg, 3.dp.toPx(), Offset(sx, sy))
                }

                // Data is clipped to the plot rect; one neighbour point on
                // each side is included so segments/bars at a zoomed or
                // panned edge run right up to the border instead of stopping
                // short with a missing half.
                val extFirst = max(0, firstVisible - 1)
                val extLast = min(points.lastIndex, lastVisible + 1)
                clipRect(left, top, left + plotW, top + plotH) {
                    when (chartType) {
                        ChartType.LINE -> {
                            val pts = (extFirst..extLast).map { idx ->
                                Offset(
                                    xFor(idx.toFloat()),
                                    yFor(points[idx].value)
                                )
                            }
                            val visiblePts = visible.mapIndexed { offset, p ->
                                Offset(
                                    xFor((firstVisible + offset).toFloat()),
                                    yFor(p.value)
                                )
                            }
                            if (pts.size >= 2) {
                                val area = Path().apply {
                                    moveTo(pts.first().x, zeroY)
                                    pts.forEach { lineTo(it.x, it.y) }
                                    lineTo(pts.last().x, zeroY)
                                    close()
                                }
                                drawPath(
                                    area,
                                    Brush.verticalGradient(
                                        listOf(
                                            highlight.copy(alpha = 0.28f),
                                            highlight.copy(alpha = 0.04f)
                                        ), startY = top, endY = top + plotH
                                    )
                                )
                                val line = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    line,
                                    highlight,
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            } else if (pts.size == 1) {
                                drawCircle(highlight, 4.dp.toPx(), pts.first())
                            }
                            if (visibleCount in 2..14) {
                                visiblePts.forEach { pt ->
                                    drawCircle(highlight, 3.dp.toPx(), pt)
                                    drawCircle(AppColors.cardBg, 1.5.dp.toPx(), pt)
                                }
                            }
                            // Mark every zero crossing so + to − (or back) is unmistakable.
                            pts.zipWithNext().forEachIndexed { i, (a, b) ->
                                val v1 = points[extFirst + i].value
                                val v2 = points[extFirst + i + 1].value
                                if ((v1 > 0.0 && v2 < 0.0) || (v1 < 0.0 && v2 > 0.0)) {
                                    val frac = (abs(v1) / (abs(v1) + abs(v2))).toFloat()
                                    val cx = a.x + (b.x - a.x) * frac
                                    drawCircle(highlight, 4.dp.toPx(), Offset(cx, zeroY))
                                    drawCircle(AppColors.cardBg, 2.dp.toPx(), Offset(cx, zeroY))
                                }
                            }
                        }

                        ChartType.BAR -> {
                            val slot = plotW / (windowSpan + 2 * insetPoints).coerceAtLeast(1f)
                            val barW = (slot * 0.58f).coerceIn(6.dp.toPx(), 34.dp.toPx())
                            (extFirst..extLast).forEach { idx ->
                                val p = points[idx]
                                if (p.value == 0.0) return@forEach
                                val cx = xFor(idx.toFloat())
                                val yv = yFor(p.value)
                                val barTop = min(yv, zeroY)
                                val barH = abs(yv - zeroY).coerceAtLeast(2.dp.toPx())
                                // Pill-shaped far end (top for positives, bottom
                                // for negatives), square at the zero line.
                                val r = min(barW / 2f, min(6.dp.toPx(), barH / 2f))
                                val x0 = cx - barW / 2f
                                val x1 = cx + barW / 2f
                                val yTop = barTop
                                val yBot = barTop + barH
                                val barPath = Path().apply {
                                    if (p.value > 0) {
                                        moveTo(x0, yBot); lineTo(x0, yTop + r)
                                        quadraticTo(x0, yTop, x0 + r, yTop)
                                        lineTo(x1 - r, yTop)
                                        quadraticTo(x1, yTop, x1, yTop + r)
                                        lineTo(x1, yBot)
                                    } else {
                                        moveTo(x0, yTop); lineTo(x0, yBot - r)
                                        quadraticTo(x0, yBot, x0 + r, yBot)
                                        lineTo(x1 - r, yBot)
                                        quadraticTo(x1, yBot, x1, yBot - r)
                                        lineTo(x1, yTop)
                                    }
                                    close()
                                }
                                drawPath(barPath, highlight)
                            }
                        }
                    }
                }

                // Selected point tooltip pill (date/time + exact ₹), defaults to latest bucket.
                val sel = selectedIndex.coerceIn(firstVisible, lastVisible)
                if (points.isNotEmpty()) {
                    val sx = xFor(sel.toFloat())
                    val sy = yFor(points[sel].value)
                    drawSelectedCrosshair(sx, sy)
                    val tipText =
                        "${points[sel].tooltip} · ${Utils.formatIndianCurrency(points[sel].value)}"
                    val tipStyle = TextStyle(
                        fontSize = if (isTabletClass) 13.sp else 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary
                    )
                    val layout = textMeasurer.measure(tipText, tipStyle)
                    val pillW = layout.size.width + 16.dp.toPx()
                    val pillH = layout.size.height + 8.dp.toPx()
                    // Top-right corner; drops below the Reset chip when zoomed.
                    val pillX = (left + plotW - pillW).coerceAtLeast(left)
                    val pillY = if (windowSpan < fullSpan - 0.01f) 38.dp.toPx() else 2.dp.toPx()
                    drawRoundRect(
                        AppColors.cardBg,
                        Offset(pillX, pillY),
                        Size(pillW, pillH),
                        CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        AppColors.divider,
                        Offset(pillX, pillY),
                        Size(pillW, pillH),
                        CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(1.dp.toPx())
                    )
                    drawText(
                        layout,
                        color = AppColors.textPrimary,
                        topLeft = Offset(pillX + 8.dp.toPx(), pillY + 4.dp.toPx())
                    )
                }
            }

            if (windowSpan < fullSpan - 0.01f) {
                TextButton(
                    onClick = {
                        windowStart = 0f; windowSpan = fullSpan
                        selectedIndex = points.lastIndex.coerceAtLeast(0)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp)
                ) {
                    Text(
                        "Reset",
                        fontSize = if (isTabletClass) 13.sp else 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary
                    )
                }
            }
        }
    }
}
