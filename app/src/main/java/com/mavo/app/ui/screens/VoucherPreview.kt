@file:Suppress("DEPRECATION")

package com.mavo.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.data.filterHsnInput
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.InterFontFamily
import com.mavo.app.ui.LoadingCard
import com.mavo.app.ui.LoadingRoundedPlaceholder
import com.mavo.app.ui.LoadingText
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.PrimaryButton
import com.mavo.app.ui.RetailTextField
import com.mavo.app.ui.SecondaryButton
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.TextDark
import com.mavo.app.ui.TextGray
import com.mavo.app.ui.TextHint
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.darkDropdownItemColors
import com.mavo.app.ui.mavoInputColors
import com.mavo.app.ui.rememberBoundedListScrollBlocker
import com.mavo.app.ui.verticalFadeEdges
import com.mavo.app.ui.verticalListScrollbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

internal data class JournalUiRow(
    val id: String = UUID.randomUUID().toString(),
    val accountHead: String = "",
    val debitText: String = "",
    val creditText: String = ""
)

@Composable
internal fun JournalLinesEditor(
    rows: MutableList<JournalUiRow>,
    accounts: List<com.mavo.app.data.LedgerAccount>
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        rows.forEachIndexed { index, row ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                border = BorderStroke(1.dp, AppColors.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var accountExpanded by remember(row.id) { mutableStateOf(false) }
                    OutlinedTextField(
                        value = row.accountHead,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Account name") },
                        trailingIcon = {
                            Icon(
                                AppIcons.ChevronDown,
                                contentDescription = "Choose account",
                                modifier = Modifier.clickable { accountExpanded = true }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = accountExpanded,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        accounts.forEach { account ->
                            DropdownMenuItem(
                                text = { Text(account.name) },
                                onClick = {
                                    rows[index] = row.copy(accountHead = account.name)
                                    accountExpanded = false
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RetailTextField(
                            value = row.debitText,
                            onValueChange = {
                                rows[index] = row.copy(
                                    debitText = filterDecimalInput(it),
                                    creditText = if (it.isNotBlank()) "" else row.creditText
                                )
                            },
                            label = "DR amount",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        RetailTextField(
                            value = row.creditText,
                            onValueChange = {
                                rows[index] = row.copy(
                                    creditText = filterDecimalInput(it),
                                    debitText = if (it.isNotBlank()) "" else row.debitText
                                )
                            },
                            label = "CR amount",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { rows.add(JournalUiRow()) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add row")
        }
        Text(
            "Total DR: ${Utils.formatIndianCurrency(rows.sumOf { it.debitText.toDoubleOrNull() ?: 0.0 })}",
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Total CR: ${Utils.formatIndianCurrency(rows.sumOf { it.creditText.toDoubleOrNull() ?: 0.0 })}",
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransportDetailField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    imeAction: ImeAction,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Text,
        imeAction = imeAction
    )
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = AppColors.textSecondary) },
        placeholder = { Text(placeholder) },
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    coroutineScope.launch {
                        delay(300)
                        bringIntoViewRequester.bringIntoView()
                    }
                }
            },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        colors = mavoInputColors()
    )
}

@Composable
internal fun TransportDetailsSection(
    isTablet: Boolean,
    amount: Double,
    transportName: String,
    onTransportNameChange: (String) -> Unit,
    transportVehicle: String,
    onTransportVehicleChange: (String) -> Unit,
    transportLrNo: String,
    onTransportLrNoChange: (String) -> Unit,
    transportGstin: String,
    onTransportGstinChange: (String) -> Unit,
    transportDestination: String,
    onTransportDestinationChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isTablet) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TransportDetailField(
                        value = transportName,
                        onValueChange = onTransportNameChange,
                        label = "Transporter Name",
                        placeholder = "Name of transport agency",
                        imeAction = ImeAction.Next
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TransportDetailField(
                        value = transportVehicle,
                        onValueChange = onTransportVehicleChange,
                        label = "Vehicle No.",
                        placeholder = "e.g. WB-01-AB-1234",
                        imeAction = ImeAction.Next,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TransportDetailField(
                        value = transportLrNo,
                        onValueChange = onTransportLrNoChange,
                        label = "LR/GR No.",
                        placeholder = "Lorry receipt number",
                        imeAction = ImeAction.Next
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TransportDetailField(
                        value = transportGstin,
                        onValueChange = onTransportGstinChange,
                        label = "Transporter GSTIN",
                        placeholder = "Optional - 15 digit GSTIN",
                        imeAction = ImeAction.Next,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next
                        )
                    )
                }
            }

            TransportDetailField(
                value = transportDestination,
                onValueChange = onTransportDestinationChange,
                label = "Destination",
                placeholder = "Delivery location",
                imeAction = ImeAction.Done,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                )
            )
        } else {
            TransportDetailField(
                value = transportName,
                onValueChange = onTransportNameChange,
                label = "Transporter Name",
                placeholder = "Name of transport agency",
                imeAction = ImeAction.Next
            )
            if (amount > 0.0 && transportName.isBlank()) {
                Text(
                    "Transporter name recommended for records",
                    color = AppColors.textHint,
                    fontSize = 10.sp
                )
            }
            TransportDetailField(
                value = transportVehicle,
                onValueChange = onTransportVehicleChange,
                label = "Vehicle No.",
                placeholder = "e.g. WB-01-AB-1234",
                imeAction = ImeAction.Next,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next
                )
            )
            TransportDetailField(
                value = transportLrNo,
                onValueChange = onTransportLrNoChange,
                label = "LR/GR No.",
                placeholder = "Lorry receipt number",
                imeAction = ImeAction.Next
            )
            TransportDetailField(
                value = transportGstin,
                onValueChange = onTransportGstinChange,
                label = "Transporter GSTIN",
                placeholder = "Optional - 15 digit GSTIN",
                imeAction = ImeAction.Next,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next
                )
            )
            TransportDetailField(
                value = transportDestination,
                onValueChange = onTransportDestinationChange,
                label = "Destination",
                placeholder = "Delivery location",
                imeAction = ImeAction.Done,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

@Composable
private fun TableRowLayout(
    col1: @Composable () -> Unit,
    col2: @Composable () -> Unit,
    col3: @Composable () -> Unit,
    col4: @Composable () -> Unit,
    col5: @Composable () -> Unit,
    backgroundColor: Color = Color.Transparent
) {
    val ticketDivider =
        if (LocalAppTheme.current.isDark) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f) else Color.Black.copy(
            alpha = 0.3f
        )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) { col1() }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ticketDivider)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) { col2() }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ticketDivider)
        )
        Box(
            modifier = Modifier
                .width(40.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) { col3() }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ticketDivider)
        )
        Box(
            modifier = Modifier
                .width(78.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) { col4() }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ticketDivider)
        )
        Box(
            modifier = Modifier
                .width(86.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) { col5() }
    }
}

class TicketShape(
    private val sideCutoutY: Float = 0f,
    private val sideCutoutRadiusPx: Float = 13f,
    private val cornerRadiusPx: Float = 16f,
    private val toothWidthPx: Float = 14f,
    private val toothDepthPx: Float = 10f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val width = size.width
        val height = size.height

        if (width <= 0f || height <= 0f) {
            return Outline.Rectangle(
                Rect(
                    0f,
                    0f,
                    width.coerceAtLeast(1f),
                    height.coerceAtLeast(1f)
                )
            )
        }

        val sideR = sideCutoutRadiusPx
        val cornerR = cornerRadiusPx.coerceIn(0f, minOf(width, height) / 2f)
        val targetCutoutY =
            if (sideCutoutY > 0f) sideCutoutY.coerceIn(
                50f,
                (height - 50f).coerceAtLeast(50f)
            ) else height * 0.75f

        // Perforation teeth along an edge: short concave dips (bullet
        // notches) separated by flat peaks, like the ticket in the
        // reference image. Quadratic dip depth = control offset / 2.
        fun Path.teethTo(endX: Float, fromX: Float, y: Float, dipSign: Float) {
            var x = fromX
            val step = toothWidthPx * 1.6f
            while (x + toothWidthPx <= endX) {
                quadraticBezierTo(
                    x1 = x + toothWidthPx / 2f,
                    y1 = y + dipSign * toothDepthPx * 2f,
                    x2 = x + toothWidthPx,
                    y2 = y
                )
                x += step
                if (x < endX) lineTo(minOf(x, endX), y)
            }
            lineTo(endX, y)
        }

        val path = Path().apply {
            // 1. Top-left corner, then top edge with perforation teeth
            moveTo(0f, cornerR)
            quadraticBezierTo(0f, 0f, cornerR, 0f)
            teethTo(width - cornerR, cornerR, 0f, dipSign = 1f)

            // 2. Top-right corner + right edge & right side cutout
            quadraticBezierTo(width, 0f, width, cornerR)
            val rightCutoutTop = (targetCutoutY - sideR).coerceAtLeast(cornerR)
            val rightCutoutBottom = (targetCutoutY + sideR).coerceAtMost(height - cornerR)
            lineTo(width, rightCutoutTop)
            arcTo(
                rect = Rect(
                    left = width - sideR,
                    top = rightCutoutTop,
                    right = width + sideR,
                    bottom = rightCutoutBottom
                ),
                startAngleDegrees = -90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            lineTo(width, height - cornerR)

            // 3. Bottom-right corner + bottom edge teeth (right to left)
            quadraticBezierTo(width, height, width - cornerR, height)
            var bx = width - cornerR
            val toothStep = toothWidthPx * 1.6f
            while (bx - toothWidthPx >= cornerR) {
                quadraticBezierTo(
                    x1 = bx - toothWidthPx / 2f,
                    y1 = height - toothDepthPx * 2f,
                    x2 = bx - toothWidthPx,
                    y2 = height
                )
                bx -= toothStep
                if (bx > cornerR) lineTo(maxOf(bx, cornerR), height)
            }
            lineTo(cornerR, height)

            // 4. Bottom-left corner + left edge & left side cutout
            quadraticBezierTo(0f, height, 0f, height - cornerR)
            val leftCutoutBottom = (targetCutoutY + sideR).coerceAtMost(height - cornerR)
            val leftCutoutTop = (targetCutoutY - sideR).coerceAtLeast(cornerR)
            lineTo(0f, leftCutoutBottom)
            arcTo(
                rect = Rect(
                    left = -sideR,
                    top = leftCutoutTop,
                    right = sideR,
                    bottom = leftCutoutBottom
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            lineTo(0f, cornerR)

            close()
        }

        return Outline.Generic(path)
    }
}


@Composable
fun VoucherTicketPreview(
    profile: com.mavo.app.data.BusinessProfile?,
    party: com.mavo.app.data.Party?,
    voucherNo: String,
    voucherDate: Long,
    lineItems: List<VoucherItem>,
    additionalCharges: List<com.mavo.app.data.AdditionalCharge>,
    taxableAmount: Double,
    cgst: Double,
    sgst: Double,
    igst: Double,
    netAmount: Double,
    selectedType: String,
    narration: String,
    // Detail-screen only: extra label/value rows (status, GSTINs,
    // address, payment mode, transport) rendered in their own box
    // inside the ticket, below the tear line. Empty in create Review.
    extraDetails: List<Pair<String, String>> = emptyList()
) {
    val voucherTitle = when {
        selectedType.equals(
            "PROFORMA",
            ignoreCase = true
        ) || selectedType.equals("PRO_FORMA_INVOICE", ignoreCase = true) -> "PROFORMA INVOICE"

        selectedType.equals("QUOTATION", ignoreCase = true) -> "QUOTATION"
        selectedType.equals("DELIVERY_CHALLAN", ignoreCase = true) -> "DELIVERY CHALLAN"
        selectedType.equals("SALES_ORDER", ignoreCase = true) -> "SALES ORDER"
        selectedType.equals("PURCHASE_ORDER", ignoreCase = true) -> "PURCHASE ORDER"
        selectedType.equals("CREDIT_NOTE", ignoreCase = true) -> "CREDIT NOTE"
        selectedType.equals("DEBIT_NOTE", ignoreCase = true) -> "DEBIT NOTE"
        selectedType.equals("RECEIPT", ignoreCase = true) -> "SALES RECEIPT"
        selectedType.equals("PURCHASE", ignoreCase = true) -> "PURCHASE INVOICE"
        else -> if (profile?.gstin?.isNotBlank() == true) "TAX INVOICE" else "INVOICE"
    }

    val dateFormat = java.text.SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    val dateStr = dateFormat.format(java.util.Date(voucherDate))
    // Ticket inverts in dark mode: inverseSurface flips the black header strip
    // to light, surface/onSurface turn the white paper + black ink dark.
    val ticketScheme = MaterialTheme.colorScheme
    val ticketIsDark = LocalAppTheme.current.isDark
    val ticketBg = ticketScheme.surface
    val ticketText = if (ticketIsDark) ticketScheme.onSurface else Color.Black
    val ticketMuted =
        if (ticketIsDark) ticketScheme.onSurfaceVariant else com.mavo.app.ui.OverlayTokens.ticketMutedLight
    val ticketBorder = if (ticketIsDark) ticketScheme.onSurfaceVariant else Color.Black
    val ticketDivider = ticketText.copy(alpha = 0.3f)

    val totalDiscount = lineItems.sumOf { item ->
        (item.rate * item.qty - item.taxableAmount).coerceAtLeast(0.0)
    }

    val subtotal = taxableAmount + totalDiscount
    var sideCutoutY by remember { mutableStateOf(0f) }
    var ticketCoordinates by remember {
        mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(
            null
        )
    }
    var spacerCoordinates by remember {
        mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(
            null
        )
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val sideCutoutRadiusPx = with(density) { 13.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }
    val toothWidthPx = with(density) { 14.dp.toPx() }
    val toothDepthPx = with(density) { 10.dp.toPx() }

    val updateCutoutY = {
        val ticket = ticketCoordinates
        val spacer = spacerCoordinates
        if (ticket != null && spacer != null && ticket.isAttached && spacer.isAttached) {
            try {
                val localOffset =
                    ticket.localPositionOf(spacer, Offset(0f, spacer.size.height / 2f))
                val offsetPx = with(density) { 2.dp.toPx() }
                sideCutoutY = localOffset.y + offsetPx
            } catch (e: Exception) {
                // ignore if unattached
            }
        }
    }

    val ticketShape =
        remember(sideCutoutY, sideCutoutRadiusPx, cornerRadiusPx, toothWidthPx, toothDepthPx) {
            TicketShape(
                sideCutoutY = sideCutoutY,
                sideCutoutRadiusPx = sideCutoutRadiusPx,
                cornerRadiusPx = cornerRadiusPx,
                toothWidthPx = toothWidthPx,
                toothDepthPx = toothDepthPx
            )
        }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .onGloballyPositioned { coords ->
                ticketCoordinates = coords
                updateCutoutY()
            }
            .border(1.dp, ticketBorder, ticketShape)
            .graphicsLayer {
                shape = ticketShape
                clip = true
            }
            .background(ticketBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Black Ticket Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ticketScheme.inverseSurface, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(24.dp)
                            .background(AppColors.success, RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = voucherTitle.uppercase(Locale.ENGLISH),
                        color = ticketScheme.inverseOnSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(ticketScheme.inverseOnSurface.copy(alpha = 0.5f))
                    )
                    Text(
                        text = if (voucherNo.isNotBlank()) "#$voucherNo" else "#DRAFT",
                        color = ticketScheme.inverseOnSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            // 2. Customer and Date Grid (Strict alignment)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ticketBg),
                border = BorderStroke(1.dp, ticketBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Customer",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ticketMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = party?.name ?: "Cash / Walk-in Customer",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ticketDivider)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Date",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ticketMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dateStr,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 3. Single Dynamic Product Table
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ticketBorder, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(ticketBg)
            ) {
                TableRowLayout(
                    col1 = {
                        Text(
                            "#",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    },
                    col2 = {
                        Text(
                            "Item",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    },
                    col3 = {
                        Text(
                            "Qty",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    },
                    col4 = {
                        Text(
                            "Unit Price",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    },
                    col5 = {
                        Text(
                            "Total",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    },
                    backgroundColor = ticketScheme.surfaceVariant
                )
                HorizontalDivider(color = ticketDivider, thickness = 1.dp)

                if (lineItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No items added yet", fontSize = 13.sp, color = ticketMuted)
                    }
                } else {
                    lineItems.forEachIndexed { index, item ->
                        val lineTotal =
                            item.taxableAmount + item.cgstAmount + item.sgstAmount + item.igstAmount
                        TableRowLayout(
                            col1 = { Text("${index + 1}", fontSize = 13.sp, color = ticketText) },
                            col2 = {
                                Text(
                                    item.productName.ifBlank { "Product" },
                                    fontSize = 13.sp,
                                    color = ticketText
                                )
                            },
                            col3 = {
                                Text(
                                    Utils.formatQtyCompact(item.qty),
                                    fontSize = 13.sp,
                                    color = ticketText
                                )
                            },
                            col4 = {
                                Text(
                                    Utils.formatIndianCurrency(item.rate),
                                    fontSize = 13.sp,
                                    color = ticketText
                                )
                            },
                            col5 = {
                                Text(
                                    Utils.formatIndianCurrency(lineTotal),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ticketText
                                )
                            }
                        )
                        if (index < lineItems.size - 1) {
                            HorizontalDivider(
                                color = ticketDivider,
                                thickness = 1.dp
                            )
                        }
                    }
                }
            }

            // 4. Financial Breakdown & Net Total
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ticketBorder, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(ticketBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            "Sub Total",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ticketText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ticketDivider)
                    )
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            Utils.formatIndianCurrency(subtotal),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ticketText
                        )
                    }
                }

                if (totalDiscount > 0.0) {
                    HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "Discount",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ticketText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(ticketDivider)
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "−" + Utils.formatIndianCurrency(totalDiscount),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketText
                            )
                        }
                    }
                }

                if (cgst > 0.0) {
                    HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "CGST",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ticketText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(ticketDivider)
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                Utils.formatIndianCurrency(cgst),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketText
                            )
                        }
                    }
                }

                if (sgst > 0.0) {
                    HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "SGST",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ticketText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(ticketDivider)
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                Utils.formatIndianCurrency(sgst),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketText
                            )
                        }
                    }
                }

                if (igst > 0.0) {
                    HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "IGST",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ticketText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(ticketDivider)
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                Utils.formatIndianCurrency(igst),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketText
                            )
                        }
                    }
                }

                additionalCharges.forEach { charge ->
                    if (charge.amount > 0.0) {
                        HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    charge.label.ifBlank { "Other Charge" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ticketText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(ticketDivider)
                            )
                            Box(
                                modifier = Modifier
                                    .width(110.dp)
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    Utils.formatIndianCurrency(charge.amount),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ticketText
                                )
                            }
                        }
                    }
                }

                val rawSum =
                    taxableAmount + cgst + sgst + igst + additionalCharges.sumOf { it.amount }
                val roundOff = netAmount - rawSum
                if (kotlin.math.abs(roundOff) >= 0.005) {
                    HorizontalDivider(color = ticketDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                "Round Off",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ticketText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(ticketDivider)
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                (if (roundOff > 0) "+" else "") + Utils.formatIndianCurrency(
                                    roundOff
                                ),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketText
                            )
                        }
                    }
                }

                HorizontalDivider(color = ticketBorder, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.goldLight)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Net Total",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                    Text(
                        text = Utils.formatIndianCurrency(netAmount),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                }
            }

            // Cutout Gap & Dotted Tear Line Spacer (positioned between Net Total and Description)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .onGloballyPositioned { coords ->
                        spacerCoordinates = coords
                        updateCutoutY()
                    },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                ) {
                    drawLine(
                        color = ticketText.copy(alpha = 0.5f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }
            }

            // 6. Extra details box (detail screen only, still inside the
            // ticket just below the tear line). Values stay on one line.
            if (extraDetails.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ticketBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(ticketBg)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    extraDetails.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            HorizontalDivider(color = ticketText.copy(alpha = 0.15f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ticketMuted
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = value,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ticketText,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 7. Description Section (always last, below the tear line;
            // falls back to the thank-you line when no narration given)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ticketBg),
                border = BorderStroke(1.dp, ticketBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Description",
                        fontSize = 13.sp,
                        color = ticketMuted,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = narration.ifBlank { "Thank you for your business!" },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ticketText
                    )
                }
            }
        }
    }
}

private suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String =
    suspendCancellableCoroutine { continuation ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result.text)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume("")
                }
                .addOnCompleteListener {
                    recognizer.close()
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
        } catch (e: Exception) {
            recognizer.close()
            if (!bitmap.isRecycled) bitmap.recycle()
            if (continuation.isActive) continuation.resume("")
        }
    }

internal suspend fun extractBillText(file: File): String {
    if (!file.exists()) return ""
    val lowerName = file.name.lowercase(Locale.ENGLISH)
    return if (lowerName.endsWith(".pdf")) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(pfd)
            try {
                buildString {
                    val totalPages = minOf(renderer.pageCount, 3)
                    repeat(totalPages) { index ->
                        renderer.openPage(index).use { page ->
                            val scale = 2
                            val bitmap = Bitmap.createBitmap(
                                page.width * scale,
                                page.height * scale,
                                Bitmap.Config.ARGB_8888
                            )
                            var handedOff = false
                            try {
                                page.render(
                                    bitmap, null, null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                )
                                handedOff = true
                                append(recognizeTextFromBitmap(bitmap))
                                append('\n')
                            } finally {
                                if (!handedOff && !bitmap.isRecycled) bitmap.recycle()
                            }
                        }
                    }
                }
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = 1600
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return ""
        recognizeTextFromBitmap(bitmap)
    }
}

internal fun parseBillItemsFromText(text: String): List<ParsedBillItemDraft> {
    val ignored = listOf("total", "invoice", "tax", "gst", "amount", "balance")
    val units = listOf("PCS", "KG", "LTR", "MTR", "BOX", "BAG", "NOS")
    return text.lineSequence()
        .map { it.trim() }
        .filter { it.length > 4 && it.any(Char::isDigit) }
        .mapNotNull { line ->
            val normalized = line.replace(",", " ")
            val numberRegex = Regex("""\d+(?:\.\d+)?""")
            val numberMatches = numberRegex.findAll(normalized).map { it.value }.toList()
            if (numberMatches.size < 2) return@mapNotNull null
            val lowercase = normalized.lowercase(Locale.ENGLISH)
            if (ignored.any { lowercase.contains(it) }) return@mapNotNull null

            // Find a qty x rate = total triple among consecutive numbers
            // (pack sizes etc. before it are not quantity).
            val numbers = numberMatches.mapNotNull { it.toDoubleOrNull() }
            var qty: String? = null
            var rate: String? = null
            var totalToken: String? = null
            for (i in 0 until numberMatches.size - 2) {
                val a = numbers.getOrNull(i)
                val b = numbers.getOrNull(i + 1)
                val c = numbers.getOrNull(i + 2)
                if (a != null && b != null && c != null &&
                    kotlin.math.abs(a * b - c) <= maxOf(0.5, kotlin.math.abs(c) * 0.02)
                ) {
                    qty = numberMatches[i]
                    rate = numberMatches[i + 1]
                    totalToken = numberMatches[i + 2]
                    break
                }
            }
            if (qty == null || rate == null) {
                qty = numberMatches.firstOrNull()?.takeIf { it.toDoubleOrNull() != null }
                    ?: return@mapNotNull null
                rate = numberMatches.lastOrNull()?.takeIf { it.toDoubleOrNull() != null }
                    ?: return@mapNotNull null
                if (rate == qty && numberMatches.size > 1) return@mapNotNull null
            }
            val hsn = Regex("""\b\d{4,8}\b""").findAll(normalized)
                .map { it.value }
                .firstOrNull { candidate -> candidate != qty && candidate != rate && candidate != totalToken }
                .orEmpty()
            val unit =
                units.firstOrNull { normalized.uppercase(Locale.ENGLISH).contains(it) } ?: "PCS"
            val removedTokens = setOfNotNull(qty, rate, totalToken, hsn.ifBlank { null })
            val cleanedName = normalized
                .split(Regex("""\s+"""))
                .filter { token ->
                    token !in removedTokens && !token.equals(unit, ignoreCase = true)
                }
                .joinToString(" ")
                .trim('-', ':', ' ')
            if (cleanedName.length < 3) return@mapNotNull null
            ParsedBillItemDraft(
                name = cleanedName,
                hsn = hsn,
                qty = qty,
                unit = unit,
                rate = rate
            )
        }
        .distinctBy { "${it.name}-${it.qty}-${it.rate}" }
        .take(12)
        .toList()
}

@Composable
internal fun ParsedBillItemsDialog(
    items: List<ParsedBillItemDraft>,
    onDismiss: () -> Unit,
    onItemsChange: (List<ParsedBillItemDraft>) -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Items found in bill") },
        text = {
            val parsedItemsScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(parsedItemsScroll)
                    .verticalFadeEdges(parsedItemsScroll),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Review and confirm. Edit if needed.",
                    fontSize = 13.sp,
                    color = AppColors.textSecondary
                )
                items.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        border = BorderStroke(1.dp, AppColors.border)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.included,
                                    onCheckedChange = { checked ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(included = checked) else it
                                        })
                                    }
                                )
                                Text("Include", fontSize = 13.sp, color = AppColors.textSecondary)
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { onItemsChange(items.filterNot { it.id == item.id }) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = AppColors.error)
                                ) { Text("Delete") }
                            }
                            RetailTextField(
                                value = item.name,
                                onValueChange = { value ->
                                    onItemsChange(items.map { if (it.id == item.id) it.copy(name = value) else it })
                                },
                                label = "Name"
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RetailTextField(
                                    value = item.qty,
                                    onValueChange = { value ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(
                                                qty = filterDecimalInput(
                                                    value
                                                )
                                            ) else it
                                        })
                                    },
                                    label = "Qty",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                RetailTextField(
                                    value = item.rate,
                                    onValueChange = { value ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(
                                                rate = filterDecimalInput(
                                                    value
                                                )
                                            ) else it
                                        })
                                    },
                                    label = "Rate",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RetailTextField(
                                    value = item.hsn,
                                    onValueChange = { value ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(
                                                hsn = value.filter(
                                                    Char::isDigit
                                                )
                                            ) else it
                                        })
                                    },
                                    label = "HSN",
                                    modifier = Modifier.weight(1f)
                                )
                                RetailTextField(
                                    value = item.unit,
                                    onValueChange = { value ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(
                                                unit = value.uppercase(
                                                    Locale.ENGLISH
                                                )
                                            ) else it
                                        })
                                    },
                                    label = "Unit",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Add ${items.count { it.included }} items to voucher")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Skip — add manually") }
        }
    )
}

@Composable
fun StickyBottomBar(
    selectedType: String,
    saveButtonLabel: String,
    onSaveClick: (shouldPrint: Boolean) -> Unit,
    onSaveDraft: (() -> Unit)? = null,
    isSaving: Boolean = false
) {
    // screenBg + no divider: voucher scroll bottom fade melts into the bar.
    Surface(
        color = AppColors.screenBg,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            // As a Scaffold bottomBar this lifts Save/Print above the
            // keyboard; as an overlay it lifts them by the same inset the
            // overlay box already reserves — never applied twice because
            // imePadding is inset-based, not additive padding here.
            .imePadding()
    ) {
        Column {
            if (onSaveDraft != null) {
                TextButton(
                    onClick = onSaveDraft,
                    enabled = !isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Save Draft", color = AppColors.primaryText)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val isSaleOrReturn = selectedType == "SALE" || selectedType == "SALE_RETURN"
                if (isSaleOrReturn) {
                    PrimaryButton(
                        label = if (isSaving) "Saving..." else saveButtonLabel,
                        onClick = { onSaveClick(false) },
                        enabled = !isSaving,
                        isLoading = isSaving,
                        modifier = Modifier
                            .weight(2f)
                            .testTag("save_and_exit_button")
                    )
                    SecondaryButton(
                        label = "Print",
                        onClick = { onSaveClick(true) },
                        enabled = !isSaving,
                        isLoading = isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_and_print_button")
                    )
                } else {
                    PrimaryButton(
                        label = if (isSaving) "Saving..." else saveButtonLabel,
                        onClick = { onSaveClick(false) },
                        enabled = !isSaving,
                        isLoading = isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_voucher_button")
                    )
                }
            }
        }
    }
}


@Composable
internal fun VoucherPrintPreviewSkeleton() {
    LoadingCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .padding(16.dp)
    ) {
        LoadingRoundedPlaceholder(
            modifier = Modifier.fillMaxWidth(),
            height = 28.dp,
            cornerRadius = 8.dp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LoadingText(
                modifier = Modifier.weight(1f),
                height = 16.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            LoadingRoundedPlaceholder(
                width = 96.dp,
                height = 48.dp,
                cornerRadius = 8.dp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        repeat(3) {
            LoadingText(
                modifier = Modifier.fillMaxWidth(),
                height = 12.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        LoadingRoundedPlaceholder(
            modifier = Modifier.fillMaxWidth(),
            height = 160.dp,
            cornerRadius = 8.dp
        )
        Spacer(modifier = Modifier.height(16.dp))
        repeat(4) {
            LoadingText(
                modifier = Modifier.fillMaxWidth(),
                height = 12.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private val GST_OPTIONS = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoucherItemEntrySheet(
    products: List<Product>,
    existingItem: VoucherItem?,
    isPurchase: Boolean,
    hasGst: Boolean,
    globalGstEnabled: Boolean,
    globalGstRate: Double,
    isInterstate: Boolean,
    preselectedProduct: Product? = null,
    onDismiss: () -> Unit,
    onSave: (VoucherItem) -> Unit,
    onCreateProduct: (String) -> Unit,
    onProductConsumed: () -> Unit = {}
) {
    val fieldColors = mavoInputColors()
    val isEditing = existingItem != null

    var productNameValue by remember {
        mutableStateOf(TextFieldValue(existingItem?.productName ?: ""))
    }
    val productName = productNameValue.text
    var productId by remember { mutableStateOf(existingItem?.productId ?: "") }
    var hsnCode by remember { mutableStateOf(existingItem?.hsnCode ?: "") }
    var qtyText by remember {
        mutableStateOf(existingItem?.let { if (it.qty == 0.0) "" else it.qty.toString() } ?: "")
    }
    var unit by remember { mutableStateOf(existingItem?.unit ?: "") }
    var rateText by remember {
        mutableStateOf(existingItem?.let { if (it.rate == 0.0) "" else it.rate.toString() } ?: "")
    }
    var discountText by remember {
        mutableStateOf(existingItem?.let { if (it.discount == 0.0) "" else it.discount.toString() }
            ?: "")
    }
    var discountType by remember { mutableStateOf(existingItem?.discountType ?: "PERCENT") }
    var gstRate by remember {
        mutableStateOf(
            when {
                !hasGst -> 0.0
                globalGstEnabled -> globalGstRate
                existingItem != null -> existingItem.gstRate
                else -> 18.0
            }
        )
    }

    var showProductDropdown by remember { mutableStateOf(false) }
    val productDropdownScrollState = rememberScrollState()
    // Claim scroll the dropdown list itself cannot use, so dragging there
    // never drags the sheet or the outer sheet column behind it.
    val dropdownScrollBlocker = rememberBoundedListScrollBlocker(productDropdownScrollState)
    val dropdownScrollable by remember {
        derivedStateOf { productDropdownScrollState.maxValue > 0 }
    }
    val qtyFocusRequester = remember { FocusRequester() }
    var focusQty by remember { mutableStateOf(false) }
    val nameFocusRequester = remember { FocusRequester() }
    var nameError by remember { mutableStateOf(false) }
    var qtyError by remember { mutableStateOf(false) }
    var rateError by remember { mutableStateOf(false) }

    val filteredProducts = remember(productName, products) {
        if (productName.isBlank()) products.take(8)
        else products.filter {
            it.name.contains(productName, ignoreCase = true) ||
                    it.barcodeValue.contains(productName, ignoreCase = true)
        }.take(8)
    }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val subtotal = qty * rate
    val discAmount = if (discountType == "AMOUNT") discount else subtotal * discount / 100.0
    val taxable = (subtotal - discAmount).coerceAtLeast(0.0)
    val gstAmount = if (hasGst) taxable * gstRate / 100.0 else 0.0
    val itemTotal = taxable + gstAmount

    fun applyProductSelection(prod: Product) {
        Snapshot.withMutableSnapshot {
            productId = prod.id
            // Cursor lands after the selected name, not wherever it was.
            productNameValue = TextFieldValue(
                text = prod.name,
                selection = TextRange(prod.name.length)
            )
            focusQty = true
            hsnCode = prod.hsnCode
            unit = prod.unit
            rateText = (if (isPurchase) prod.purchaseRate else prod.saleRate).let {
                if (it == 0.0) "" else it.toString()
            }
            if (hasGst && !globalGstEnabled) {
                gstRate = prod.gstRate
            }
            showProductDropdown = false
            nameError = false
        }
    }

    LaunchedEffect(preselectedProduct?.id) {
        preselectedProduct?.let {
            applyProductSelection(it)
            onProductConsumed()
        }
    }

    LaunchedEffect(focusQty) {
        if (focusQty) {
            qtyFocusRequester.requestFocus()
            focusQty = false
        }
    }

    // One tap on Add Item: sheet opens with the name field focused and
    // the keyboard (and product dropdown) already up.
    LaunchedEffect(Unit) {
        if (!isEditing) nameFocusRequester.requestFocus()
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val isTablet = com.mavo.app.ui.LocalUseTabletScreens.current
    ModalBottomSheet(
        sheetState = sheetState,
        // Default 640dp cap leaves large side gaps on portrait tablets.
        sheetMaxWidth = if (isTablet) 800.dp else BottomSheetDefaults.SheetMaxWidth,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        // The Add button sits outside the scrolling fields: while the
        // keyboard is up the sheet takes most of the window and the button
        // sticks above the keyboard; with it down the sheet wraps content
        // and the button stays where it always was.
        val imeVisible = WindowInsets.isImeVisible
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (imeVisible) Modifier.fillMaxHeight() else Modifier)
                // No own imePadding(): ModalBottomSheet already lifts the
                // sheet above the keyboard; adding it again here left a
                // keyboard-sized gap under the pinned button.
                .padding(start = 16.dp, end = 16.dp),
            // Wider spacing on tablets also lifts the sheet top a little.
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (imeVisible) Modifier.weight(1f) else Modifier)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
            ) {
            Text(
                if (isEditing) "Edit Item" else "Add Item",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            // FIELD 1 — Product name header with "Create new" button on the right side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Item / Product Name",
                    color = TextDark,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { onCreateProduct(productName) },
                    shape = ShapeTokens.pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.utilityBg,
                        contentColor = ThemeColors.utilityContent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "+ Create new",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

                // Dropdown list below the name field when expanded (the chevron
                // points down), with a permanent Item Name / Rate header.
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = productNameValue,
                    onValueChange = {
                        productNameValue = it
                        productId = ""
                        showProductDropdown = true
                        nameError = false
                    },
                    placeholder = { Text("Search or type product name", color = TextHint) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester)
                        .onFocusChanged { if (it.isFocused) showProductDropdown = true },
                    colors = fieldColors,
                    shape = ShapeTokens.input,
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            AppIcons.ChevronDown,
                            null,
                            tint = TextGray,
                            modifier = Modifier.clickable {
                                showProductDropdown = !showProductDropdown
                            }
                        )
                    }
                )

                if (showProductDropdown && filteredProducts.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Surface.sectionHeaderBg
                        ),
                        elevation = CardDefaults.cardElevation(0.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AppColors.border)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AppColors.border)
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp + if (dropdownScrollable) 16.dp else 0.dp,
                                        top = 8.dp,
                                        bottom = 8.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Item Name",
                                    color = TextDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Rate",
                                    color = TextDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            HorizontalDivider(color = AppColors.divider)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Bounded to three rows; scrolls inside
                                    // the card (under the permanent header)
                                    // when there are more products.
                                    .heightIn(max = 188.dp)
                                    .nestedScroll(dropdownScrollBlocker)
                                    .verticalScroll(productDropdownScrollState)
                                    .verticalFadeEdges(
                                        productDropdownScrollState,
                                        fadeColor = AppColors.cardBg
                                    )
                                    .verticalListScrollbar(productDropdownScrollState)
                                    .padding(vertical = 8.dp)
                            ) {
                                filteredProducts.forEachIndexed { index, prod ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = AppColors.divider,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                applyProductSelection(prod)
                                                showProductDropdown = false
                                            }
                                            .padding(
                                                start = 16.dp,
                                                // Shift clear of the scrollbar thumb while it shows.
                                                end = 16.dp + if (dropdownScrollable) 16.dp else 0.dp,
                                                top = 8.dp,
                                                bottom = 8.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                prod.name,
                                                color = TextDark,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                "HSN: ${prod.hsnCode}",
                                                color = TextGray,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = Utils.formatIndianCurrency(
                                                if (isPurchase) prod.purchaseRate else prod.saleRate
                                            ),
                                            color = TextDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (nameError) Text(
                "Product name is required",
                color = AppColors.error,
                fontSize = 10.sp
            )

                // While the product list is open every other field is disabled
                // (only the name field stays editable) until a product is picked.
                val fieldsDimmed = if (showProductDropdown) 0.45f else 1f

            // FIELD 2 — HSN
                Text(
                    "HSN/SAC Code",
                    color = TextDark,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(fieldsDimmed)
                )
            OutlinedTextField(
                value = hsnCode,
                enabled = !showProductDropdown,
                onValueChange = { hsnCode = filterHsnInput(it) },
                placeholder = { Text("Numbers only", color = TextHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(fieldsDimmed),
                colors = fieldColors,
                shape = ShapeTokens.input,
                singleLine = true
            )

            // 2x2 Format for Quantity, Unit, Rate, Discount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quantity
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Quantity",
                        color = TextDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alpha(fieldsDimmed)
                    )
                    DecimalInputField(
                        value = qtyText,
                        enabled = !showProductDropdown,
                        onValueChange = { qtyText = it; qtyError = false },
                        label = "",
                        isError = qtyError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(fieldsDimmed)
                            .focusRequester(qtyFocusRequester)
                    )
                    if (qtyError) Text(
                        "Qty > 0 required",
                        color = AppColors.error,
                        fontSize = 10.sp
                    )
                }

                // Unit (blank initially, updates automatically when product selected, no dropdown)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Unit",
                        color = TextDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alpha(fieldsDimmed)
                    )
                    OutlinedTextField(
                        value = unit,
                        enabled = !showProductDropdown,
                        onValueChange = { unit = it },
                        placeholder = { Text("e.g. PCS", color = TextHint) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(fieldsDimmed),
                        colors = fieldColors,
                        shape = ShapeTokens.input,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = AppColors.textPrimary,
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Rate
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Rate (₹)",
                        color = TextDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alpha(fieldsDimmed)
                    )
                    DecimalInputField(
                        value = rateText,
                        enabled = !showProductDropdown,
                        onValueChange = { rateText = it; rateError = false },
                        label = "",
                        isError = rateError,
                        prefix = { Text("₹", color = TextDark) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(fieldsDimmed)
                    )
                    if (rateError) Text(
                        "Rate > 0 required",
                        color = AppColors.error,
                        fontSize = 10.sp
                    )
                }

                // Discount (% or ₹)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(fieldsDimmed),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (discountType == "AMOUNT") "Discount (₹)" else "Discount (%)",
                            color = TextDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (discountType == "AMOUNT") "Switch to %" else "Switch to ₹",
                            color = AppColors.primaryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 16.dp)
                                .clickable(enabled = !showProductDropdown) {
                                    discountType =
                                        if (discountType == "AMOUNT") "PERCENT" else "AMOUNT"
                                }
                        )
                    }
                    DecimalInputField(
                        value = discountText,
                        enabled = !showProductDropdown,
                        onValueChange = { discountText = it },
                        label = "",
                        placeholder = {
                            Text(
                                if (discountType == "AMOUNT") "₹" else "%",
                                color = TextHint
                            )
                        },
                        suffix = {
                            Text(
                                if (discountType == "AMOUNT") "₹" else "%",
                                color = TextDark
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(fieldsDimmed)
                    )
                }
            }

            // GST Rate
            if (hasGst) {
                Text(
                    "GST Rate",
                    color = TextDark,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(fieldsDimmed)
                )
                if (globalGstEnabled) {
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text("${globalGstRate.toInt()}%", color = TextDark) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = AppColors.primaryLight,
                            disabledContainerColor = AppColors.primaryLight
                        )
                    )
                } else {
                    var gstExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = gstExpanded,
                        onExpandedChange = { gstExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = "${gstRate.toInt()}%",
                            enabled = !showProductDropdown,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gstExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .alpha(fieldsDimmed),
                            colors = fieldColors,
                            shape = ShapeTokens.input
                        )
                        ExposedDropdownMenu(
                            expanded = gstExpanded,
                            onDismissRequest = { gstExpanded = false },
                            modifier = Modifier.background(AppColors.cardBg)
                        ) {
                            GST_OPTIONS.forEach { rate ->
                                DropdownMenuItem(
                                    text = { Text("${rate.toInt()}%", color = TextDark) },
                                    onClick = { gstRate = rate; gstExpanded = false },
                                    colors = darkDropdownItemColors()
                                )
                            }
                        }
                    }
                }
            }

            // Live calculation card (Net Item total in bold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                elevation = CardDefaults.cardElevation(0.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Surface.cardBorder)
            ) {
                Column(Modifier.padding(16.dp)) {
                    CalcLine("Net Item total", Utils.formatIndianCurrency(itemTotal), bold = true)
                }
            }

            }

            // Bottom Add button only — pinned, never under the keyboard.
            Button(
                onClick = {
                    nameError = productName.isBlank()
                    qtyError = qty <= 0.0
                    rateError = rate <= 0.0
                    if (nameError || qtyError || rateError) return@Button

                    val halfGst = if (isInterstate || !hasGst) 0.0 else gstAmount / 2.0
                    val item = VoucherItem(
                        id = existingItem?.id ?: UUID.randomUUID().toString(),
                        voucherId = existingItem?.voucherId ?: "",
                        productId = productId.ifBlank { "CUSTOM" },
                        productName = productName,
                        hsnCode = hsnCode.ifBlank { "9900" },
                        qty = qty,
                        unit = unit,
                        rate = rate,
                        discount = discount,
                        discountType = discountType,
                        taxableAmount = taxable,
                        gstRate = if (hasGst) gstRate else 0.0,
                        cgstAmount = halfGst,
                        sgstAmount = halfGst,
                        igstAmount = if (isInterstate && hasGst) gstAmount else 0.0,
                        totalAmount = itemTotal
                    )
                    onSave(item)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    // Stick close to the keyboard while it is up; the old
                    // 32dp bottom padding only applies with it down.
                    .padding(bottom = if (imeVisible) 16.dp else 32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
            ) {
                Text(
                    if (isEditing) "Update Item" else "Add to Invoice",
                    color = AppColors.textOnPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CalcLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            color = if (bold) TextDark else TextGray,
            fontSize = if (bold) 13.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            value,
            color = TextDark,
            fontSize = if (bold) 13.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun DecimalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null
) {
    var displayValue by remember { mutableStateOf(value) }
    var hadFocus by remember { mutableStateOf(false) }
    var lastEmitted by remember { mutableStateOf(value) }

    LaunchedEffect(value) {
        // External changes (e.g. picking a product) update the field even
        // while focused; our own edits echo back unchanged and are ignored.
        if (value != lastEmitted) {
            lastEmitted = value
            displayValue = value
        }
    }

    OutlinedTextField(
        value = displayValue,
        enabled = enabled,
        onValueChange = { newVal ->
            val filtered = filterDecimalInput(newVal)
            displayValue = filtered
            lastEmitted = filtered
            onValueChange(filtered)
        },
        label = if (label.isNotBlank()) ({
            Text(
                label,
                color = TextGray,
                fontSize = 13.sp
            )
        }) else null,
        placeholder = placeholder,
        modifier = modifier.onFocusChanged { focus ->
            if (focus.isFocused) {
                hadFocus = true
                if (displayValue == "0" || displayValue == "0.0" || displayValue == "0.00") {
                    displayValue = ""
                    lastEmitted = ""
                    onValueChange("")
                }
            } else {
                hadFocus = false
                if (displayValue.isBlank()) {
                    displayValue = "0"
                    lastEmitted = "0"
                    onValueChange("0")
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        isError = isError,
        prefix = prefix,
        suffix = suffix,
        shape = ShapeTokens.input,
        colors = mavoInputColors(),
        textStyle = TextStyle(
            color = AppColors.textPrimary,
            fontFamily = InterFontFamily,
            fontSize = 16.sp,
            fontFeatureSettings = "tnum"
        )
    )
}
