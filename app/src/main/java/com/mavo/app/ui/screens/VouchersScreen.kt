package com.mavo.app.ui.screens

import com.mavo.app.ui.screens.common.*
import com.mavo.app.ui.usesNavigationRail

import com.mavo.app.ui.theme.AppIcons
import android.app.DatePickerDialog
import android.view.ContextThemeWrapper
import com.mavo.app.R
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import com.mavo.app.data.*
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.ExportTarget
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.configureInvoiceWebView
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.components.UiLoadStateNotice
import com.mavo.app.ui.components.blocksContent
import com.mavo.app.ui.components.valueOrEmpty
import com.mavo.app.ui.animation.premiumCombinedClickable
import com.mavo.app.ui.components.ChipRow
import com.mavo.app.ui.components.EmptyState
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.components.SegmentedTabs
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.LabeledStepProgress
import com.mavo.app.ui.components.PrimaryButton
import com.mavo.app.ui.components.SecondaryButton
import com.mavo.app.ui.components.StepProgress
import com.mavo.app.ui.components.WizardHeader
import com.mavo.app.ui.components.WizardTitle
import com.mavo.app.ui.animation.premiumClickable
import com.mavo.app.ui.animation.premiumFabEntrance
import com.mavo.app.ui.animation.pressScale
import com.mavo.app.ui.selection.UniversalSelectionController
import com.mavo.app.ui.selection.UniversalSelectionIndicator
import com.mavo.app.ui.selection.UniversalSelectionTopAppBar
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import com.mavo.app.ui.components.LoadingCard
import com.mavo.app.ui.components.LoadingRoundedPlaceholder
import com.mavo.app.ui.components.LoadingText
import com.mavo.app.ui.theme.mavoInputColors
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mavo.app.utils.copyUriToInternalStorage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import java.io.File
import kotlin.coroutines.resume
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.*

private data class ParsedBillItemDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val hsn: String,
    val qty: String,
    val unit: String,
    val rate: String,
    val included: Boolean = true
)

private data class VoucherTypeCardData(
    val key: String,
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color
)

private data class VoucherTabGroup(
    val name: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val types: List<VoucherTypeCardData>
)

private fun orderedVoucherTypeTiles(): List<VoucherTypeCardData> = listOf(
    // Row 1
    VoucherTypeCardData("QUOTATION", "Quotation", "Create estimate or quote", AppIcons.RequestQuote, voucherBadgeColor("QUOTATION")),
    VoucherTypeCardData("SALES_ORDER", "Sales Order", "Confirm customer order", AppIcons.ArrowsLeftRight, voucherBadgeColor("SALES_ORDER")),
    VoucherTypeCardData("PROFORMA", "Proforma Invoice", "Draft invoice for approval", AppIcons.ClipboardText, voucherBadgeColor("PROFORMA")),

    // Row 2
    VoucherTypeCardData("DELIVERY_CHALLAN", "Delivery Challan", "Record goods dispatch", AppIcons.Truck, voucherBadgeColor("DELIVERY_CHALLAN")),
    VoucherTypeCardData("SALE", "Tax Invoice", "Record sales to customers", AppIcons.ReceiptLong, voucherBadgeColor("SALE")),
    VoucherTypeCardData("RECEIPT", "Receipt", "Receive customer payments", AppIcons.Money, voucherBadgeColor("RECEIPT")),

    // Row 3
    VoucherTypeCardData("CREDIT_NOTE", "Credit Note", "Issue credit to party", AppIcons.Description, voucherBadgeColor("CREDIT_NOTE")),
    VoucherTypeCardData("DEBIT_NOTE", "Debit Note", "Raise debit against party", AppIcons.Description, voucherBadgeColor("DEBIT_NOTE")),
    VoucherTypeCardData("INCOME", "Income", "Track incoming funds", AppIcons.Money, voucherBadgeColor("INCOME")),

    // Row 4
    VoucherTypeCardData("EXPENSE", "Expense", "Record a business expense", AppIcons.Items, voucherBadgeColor("EXPENSE")),
    VoucherTypeCardData("PAYMENT", "Payment", "Record outgoing payments", AppIcons.Card, voucherBadgeColor("PAYMENT")),
    VoucherTypeCardData("PETTY_CASH", "Petty Cash", "Record small cash expenses", AppIcons.Money, voucherBadgeColor("PETTY_CASH")),

    // Row 5
    VoucherTypeCardData("PURCHASE_ORDER", "Purchase Order", "Place order with supplier", AppIcons.Store, voucherBadgeColor("PURCHASE_ORDER")),
    VoucherTypeCardData("GOODS_RECEIPT_NOTE", "Goods Receipt Note", "Record goods received", AppIcons.Items, voucherBadgeColor("GOODS_RECEIPT_NOTE")),
    VoucherTypeCardData("PURCHASE", "Purchase Invoice", "Record purchases from suppliers", AppIcons.Store, voucherBadgeColor("PURCHASE")),

    // Row 6
    VoucherTypeCardData("MATERIAL_NOTE", "Material In/Out", "Transfer stock between godowns", AppIcons.Items, voucherBadgeColor("MATERIAL_NOTE")),
    VoucherTypeCardData("REJECTION_NOTE", "Rejection In/Out", "Record rejected items", AppIcons.ArrowsLeftRight, voucherBadgeColor("REJECTION_NOTE")),
    VoucherTypeCardData("INQUIRY", "Inquiry / RFQ", "Request price from supplier", AppIcons.RequestQuote, voucherBadgeColor("INQUIRY")),

    // Row 7
    VoucherTypeCardData("JOURNAL", "Journal", "Manual ledger adjustment", AppIcons.Edit, voucherBadgeColor("JOURNAL"))
)

private fun voucherTypeTabs(): List<VoucherTabGroup> = listOf(
    VoucherTabGroup("Sales & Orders", AppIcons.ReceiptLong, listOf(
        VoucherTypeCardData("QUOTATION", "Quotation", "Create estimate or quote", AppIcons.RequestQuote, voucherBadgeColor("QUOTATION")),
        VoucherTypeCardData("SALES_ORDER", "Sales Order", "Confirm customer order", AppIcons.ArrowsLeftRight, voucherBadgeColor("SALES_ORDER")),
        VoucherTypeCardData("DELIVERY_CHALLAN", "Delivery Challan", "Record goods dispatch", AppIcons.Truck, voucherBadgeColor("DELIVERY_CHALLAN")),
        VoucherTypeCardData("SALE", "Tax Invoice", "Record sales to customers", AppIcons.ReceiptLong, voucherBadgeColor("SALE")),
        VoucherTypeCardData("CREDIT_NOTE", "Credit Note", "Issue credit to party", AppIcons.Description, voucherBadgeColor("CREDIT_NOTE"))
    )),
    VoucherTabGroup("Purchases", AppIcons.Store, listOf(
        VoucherTypeCardData("PURCHASE_ORDER", "Purchase Order", "Place order with supplier", AppIcons.Store, voucherBadgeColor("PURCHASE_ORDER")),
        VoucherTypeCardData("GOODS_RECEIPT_NOTE", "Goods Receipt Note", "Record goods received", AppIcons.Items, voucherBadgeColor("GOODS_RECEIPT_NOTE")),
        VoucherTypeCardData("PURCHASE", "Purchase Invoice", "Record purchases from suppliers", AppIcons.Store, voucherBadgeColor("PURCHASE")),
        VoucherTypeCardData("DEBIT_NOTE", "Debit Note", "Raise debit against party", AppIcons.Description, voucherBadgeColor("DEBIT_NOTE"))
    )),
    VoucherTabGroup("Banking & Accounts", AppIcons.Money, listOf(
        VoucherTypeCardData("RECEIPT", "Receipt", "Receive customer payments", AppIcons.Money, voucherBadgeColor("RECEIPT")),
        VoucherTypeCardData("PAYMENT", "Payment", "Record outgoing payments", AppIcons.Card, voucherBadgeColor("PAYMENT")),
        VoucherTypeCardData("EXPENSE", "Expense", "Record a business expense", AppIcons.Items, voucherBadgeColor("EXPENSE")),
        VoucherTypeCardData("INCOME", "Income", "Track incoming funds", AppIcons.Money, voucherBadgeColor("INCOME")),
        VoucherTypeCardData("JOURNAL", "Journal", "Manual ledger adjustment", AppIcons.Edit, voucherBadgeColor("JOURNAL"))
    )),
    VoucherTabGroup("More", AppIcons.Add, listOf(
        VoucherTypeCardData("INQUIRY", "Inquiry / RFQ", "Request price from supplier", AppIcons.RequestQuote, voucherBadgeColor("INQUIRY")),
        VoucherTypeCardData("PROFORMA", "Proforma Invoice", "Draft invoice for approval", AppIcons.ClipboardText, voucherBadgeColor("PROFORMA")),
        VoucherTypeCardData("MATERIAL_NOTE", "Material In/Out", "Transfer stock between godowns", AppIcons.Items, voucherBadgeColor("MATERIAL_NOTE")),
        VoucherTypeCardData("REJECTION_NOTE", "Rejection In/Out", "Record rejected items", AppIcons.ArrowsLeftRight, voucherBadgeColor("REJECTION_NOTE")),
        VoucherTypeCardData("PETTY_CASH", "Petty Cash", "Record small cash expenses", AppIcons.Money, voucherBadgeColor("PETTY_CASH"))
    ))
)

fun voucherTypeLabel(type: String): String = when (type) {
    "SALE" -> "Tax Invoice"
    "PURCHASE" -> "Purchase Invoice"
    "RECEIPT" -> "Receipt"
    "PAYMENT" -> "Payment"
    "JOURNAL" -> "Journal"
    "SALE_RETURN" -> "Sales Return"
    "PURCHASE_RETURN" -> "Purchase Return"
    "BILLS_RECEIVABLE" -> "Bills Receivable"
    "BILLS_PAYABLE" -> "Bills Payable"
    "DEBIT_NOTE" -> "Debit Note"
    "CREDIT_NOTE" -> "Credit Note"
    "QUOTATION" -> "Quotation"
    "DELIVERY_CHALLAN" -> "Delivery Challan"
    "INCOME" -> "Income"
    "EXPENSE" -> "Expense"
    "INQUIRY" -> "Inquiry / RFQ"
    "SALES_ORDER" -> "Sales Order"
    "PURCHASE_ORDER" -> "Purchase Order"
    "GOODS_RECEIPT_NOTE" -> "Goods Receipt Note"
    "MATERIAL_NOTE" -> "Material In/Out"
    "REJECTION_NOTE" -> "Rejection In/Out"
    "PETTY_CASH" -> "Petty Cash"
    "PROFORMA" -> "Proforma Invoice"
    else -> type.replace('_', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

// These types use financial rows or one amount instead of inventory product rows.
private val itemlessVoucherTypes = setOf("RECEIPT", "PAYMENT", "INCOME", "EXPENSE", "JOURNAL", "PETTY_CASH", "INQUIRY")

private const val SORT_DEFAULT = "DEFAULT"
private const val SORT_NEWEST_FIRST = "NEWEST_FIRST"
private const val SORT_OLDEST_FIRST = "OLDEST_FIRST"
private const val SORT_HIGHEST_AMOUNT = "HIGHEST_AMOUNT"
private const val SORT_LOWEST_AMOUNT = "LOWEST_AMOUNT"
private const val SORT_VOUCHER_NUMBER = "VOUCHER_NUMBER"
private const val SORT_PARTY_NAME_AZ = "PARTY_NAME_AZ"
private const val SORT_PARTY_NAME_ZA = "PARTY_NAME_ZA"

private data class VoucherSortOption(val value: String, val label: String)

private val voucherSortOptions = listOf(
    VoucherSortOption(SORT_DEFAULT, "Default order"),
    VoucherSortOption(SORT_NEWEST_FIRST, "Newest First"),
    VoucherSortOption(SORT_OLDEST_FIRST, "Oldest First"),
    VoucherSortOption(SORT_HIGHEST_AMOUNT, "Highest Amount"),
    VoucherSortOption(SORT_LOWEST_AMOUNT, "Lowest Amount"),
    VoucherSortOption(SORT_VOUCHER_NUMBER, "Voucher Number"),
    VoucherSortOption(SORT_PARTY_NAME_AZ, "Party Name (Aâ€“Z)"),
    VoucherSortOption(SORT_PARTY_NAME_ZA, "Party Name (Zâ€“A)")
)

// One hue per voucher group: money in, money out, pre-sale docs, returns and
// adjustments, stock movement, cash in hand. Card accents and badges both read
// this so the two lists can never drift apart.
private fun voucherBadgeColor(type: String): Color = when (type) {
    "SALE", "RECEIPT", "INCOME", "BILLS_RECEIVABLE" -> AppColors.success
    "PURCHASE", "PAYMENT", "EXPENSE", "BILLS_PAYABLE" -> AppColors.error
    "QUOTATION", "SALES_ORDER", "PURCHASE_ORDER", "PROFORMA", "INQUIRY" -> AppColors.warning
    "SALE_RETURN", "PURCHASE_RETURN", "CREDIT_NOTE", "DEBIT_NOTE", "REJECTION_NOTE", "JOURNAL" -> Color(0xFF0F766E)
    "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE", "MATERIAL_NOTE" -> AppColors.badgePaymentText
    "PETTY_CASH" -> AppColors.primaryText
    else -> AppColors.primaryText
}

private fun voucherSortLabel(sortOption: String): String =
    voucherSortOptions.firstOrNull { it.value == sortOption }?.label ?: "Default order"

private fun applyVoucherSorting(
    vouchers: List<Voucher>,
    sortOption: String,
    partyNameById: Map<String, String>
): List<Voucher> = when (sortOption) {
    SORT_NEWEST_FIRST -> vouchers.sortedByDescending { it.date }
    SORT_OLDEST_FIRST -> vouchers.sortedBy { it.date }
    SORT_HIGHEST_AMOUNT -> vouchers.sortedByDescending { it.netAmount }
    SORT_LOWEST_AMOUNT -> vouchers.sortedBy { it.netAmount }
    SORT_VOUCHER_NUMBER -> vouchers.sortedBy { it.voucherNo.lowercase(Locale.getDefault()) }
    SORT_PARTY_NAME_AZ -> vouchers.sortedBy { (it.partyId?.let { partyId -> partyNameById[partyId] } ?: "Cash / Bank").lowercase(Locale.getDefault()) }
    SORT_PARTY_NAME_ZA -> vouchers.sortedByDescending { (it.partyId?.let { partyId -> partyNameById[partyId] } ?: "Cash / Bank").lowercase(Locale.getDefault()) }
    else -> vouchers
}

private data class JournalUiRow(
    val id: String = UUID.randomUUID().toString(),
    val accountHead: String = "",
    val debitText: String = "",
    val creditText: String = ""
)

@Composable
private fun JournalLinesEditor(
    rows: MutableList<JournalUiRow>,
    accounts: List<com.mavo.app.data.LedgerAccount>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEachIndexed { index, row ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                border = BorderStroke(1.dp, AppColors.border)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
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

@Composable
private fun transportFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppColors.textPrimary,
    unfocusedTextColor = AppColors.textPrimary,
    focusedContainerColor = Color(0xFFFFFFFF),
    unfocusedContainerColor = Color(0xFFFFFFFF),
    focusedBorderColor = AppColors.primary,
    unfocusedBorderColor = AppColors.inputBorder
)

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
        colors = transportFieldColors()
    )
}

@Composable
private fun TransportDetailsSection(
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
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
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
                    fontSize = 11.sp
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

private val voucherChipTypes = listOf<String?>(null, "SALE", "PURCHASE", "RECEIPT", "PAYMENT", "JOURNAL")

private fun voucherChipIndex(type: String?): Int =
    voucherChipTypes.indexOf(type)

private fun voucherShortDate(timestamp: Long): String =
    java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH)
        .format(java.util.Date(timestamp))

@Composable
private fun DashedBadge(text: String) {
    Box {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = AppColors.textTertiary,
                cornerRadius = CornerRadius(size.height / 2f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = AppColors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// ponytail: mockup tiles Archive + Share skipped â€” no archive column / multi-PDF bundle exists.
// upgrade path: status = "ARCHIVED" migration + combined share sheet.
@Composable
private fun VoucherSelectionBar(
    controller: UniversalSelectionController,
    visibleItemCount: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    if (!controller.isSelectionActive) return
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = "Close selection",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "${controller.selectedCount} selected",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.MoreHoriz,
                        contentDescription = "More selection options",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(if (controller.isAllSelected(visibleItemCount)) "Deselect all" else "Select all")
                        },
                        onClick = {
                            menuOpen = false
                            onSelectAll()
                        }
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectionTile(
                icon = AppIcons.Download,
                label = "Export",
                onClick = onExport,
                modifier = Modifier.weight(1f)
            )
            SelectionTile(
                icon = AppIcons.Delete,
                label = "Delete",
                onClick = onDelete,
                isDestructive = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SelectionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    val contentTint = if (isDestructive) AppColors.error else MaterialTheme.colorScheme.onPrimaryContainer
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDestructive) ThemeColors.deleteBg else MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = contentTint
        )
    }
}

@Composable
private fun VoucherListRow(
    voucher: Voucher,
    partyName: String,
    selected: Boolean,
    selectionActive: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .premiumCombinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) AppColors.primary.copy(alpha = 0.06f) else Color.Transparent)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectionActive) {
                        UniversalSelectionIndicator(isSelected = selected)
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = partyName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (voucher.status == "DRAFT") {
                        Spacer(modifier = Modifier.width(8.dp))
                        DashedBadge(text = "DRAFT")
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = Utils.formatIndianCurrency(voucher.netAmount),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${voucherTypeLabel(voucher.type)} \u00B7 ${voucher.voucherNo} \u00B7 ${voucherShortDate(voucher.date)}",
                fontSize = 14.sp,
                color = AppColors.textSecondary
            )
        }
    }
}


/**
 * Dispatcher router for VouchersScreen.
 * Delegates cleanly to MobileVouchersScreen or TabletVouchersScreen based on device window size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    viewModel: AppViewModel,
    isDesktop: Boolean = false,
    navigateToNewVoucher: (String?) -> Unit,
    navigateToVoucherDetail: (String) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val windowSizeClass = com.mavo.app.ui.LocalAppWindowSizeClass.current
    val isTablet = windowSizeClass.usesNavigationRail() || isDesktop

    if (isTablet) {
        com.mavo.app.ui.screens.tablet.TabletVouchersScreen(
            viewModel = viewModel,
            navigateToNewVoucher = navigateToNewVoucher,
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

// Interactive Sub-screen for Voucher Add / Post Flow
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NewVoucherScreen(
    viewModel: AppViewModel,
    voucherId: String? = null,
    isDesktop: Boolean = false,
    onNavigateBack: () -> Unit,
    onNavigateToInvoice: (String) -> Unit,
    onNavigateToPartyDetail: (String) -> Unit = {}
) {
    val profile by viewModel.profile.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val products by viewModel.products.collectAsState()
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsState()
    val vouchers by viewModel.vouchers.collectAsState()
    val voucherPrefillRequest by viewModel.voucherPrefillRequest.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 600

    val coroutineScope = rememberCoroutineScope()
    val isEditMode = !voucherId.isNullOrBlank()
    
    var step by remember { mutableStateOf(voucherId?.let { 2 } ?: 1) } // 1: Type selection, 2: Form & Line items
    var formStep by remember { mutableStateOf(1) }
    
    // Voucher details
    var selectedType by remember { mutableStateOf("SALE") }
    var voucherNo by remember { mutableStateOf("") }
    var existingVoucherStatus by remember { mutableStateOf("POSTED") }
    var voucherDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dateText by remember { mutableStateOf(Utils.formatDate(System.currentTimeMillis())) }
    var isDateEditing by remember { mutableStateOf(false) }
    var voucherNoTouched by remember { mutableStateOf(false) }
    var selectedParty by remember { mutableStateOf<Party?>(null) }
    var paymentMode by remember { mutableStateOf("CASH") }
    var financialCategory by remember { mutableStateOf("") }
    var partialAmountPaidText by remember { mutableStateOf("") }
    var partialPaymentSubmode by remember { mutableStateOf("CASH") }
    var creditDueDateText by remember { mutableStateOf("") }
    var isAdvanceReceipt by remember { mutableStateOf(false) }
    var advanceForText by remember { mutableStateOf("") }
    var narration by remember { mutableStateOf("") }
    val pendingInvoiceChecks = remember { mutableStateMapOf<String, Boolean>() }
    var returnReason by remember { mutableStateOf("Damaged") }
    var selectedSourceVoucherId by remember { mutableStateOf<String?>(null) }
    var sourceInvoiceSearchQuery by remember { mutableStateOf("") }
    var showReturnInvoiceSheet by remember { mutableStateOf(false) }
    val originalReturnItems = remember { mutableStateMapOf<String, VoucherItem>() }
    var chequeNo by remember { mutableStateOf("") }
    var chequeDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var bankName by remember { mutableStateOf("") }
    var attachmentUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var attachmentName by remember { mutableStateOf("") }
    var savedAttachmentPath by remember { mutableStateOf<String?>(null) }
    var isExtractingBill by remember { mutableStateOf(false) }
    var billExtractMessage by remember { mutableStateOf("") }
    var showParsedBillDialog by remember { mutableStateOf(false) }
    val parsedBillItems = remember { mutableStateListOf<ParsedBillItemDraft>() }
    var bankIfsc by remember { mutableStateOf("") }
    var bankAccountHolder by remember { mutableStateOf("") }
    var bankNameDetail by remember { mutableStateOf("") }
    var memoNumber by remember { mutableStateOf("") }
    var branchName by remember { mutableStateOf("") }
    var transportName by remember { mutableStateOf("") }
    var transportVehicle by remember { mutableStateOf("") }
    var transportLrNo by remember { mutableStateOf("") }
    var transportGstin by remember { mutableStateOf("") }
    var transportDestination by remember { mutableStateOf("") }
    var saleReferenceNo by remember { mutableStateOf("") }
    var saleOtherReferences by remember { mutableStateOf("") }
    var showAdvanceReceiptEmailDialog by remember { mutableStateOf(false) }
    var pendingAdvanceReceiptVoucherId by remember { mutableStateOf<String?>(null) }
    var pendingAdvanceReceiptEmail by remember { mutableStateOf("") }
    var pendingAfterSaveAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var financialAmount by remember { mutableStateOf(0.0) }
    val journalRows = remember {
        mutableStateListOf(JournalUiRow(), JournalUiRow())
    }
    
    // Line items
    val lineItems = remember { mutableStateListOf<VoucherItem>() }
    val additionalCharges = remember { mutableStateListOf<AdditionalCharge>() }
    
    // Load existing data if editing
    LaunchedEffect(voucherId) {
        if (!voucherId.isNullOrBlank()) {
            val voucher = viewModel.getVoucherById(voucherId)
            if (voucher != null) {
                selectedType = voucher.type
                existingVoucherStatus = voucher.status
                formStep = if (voucher.type == "SALE" || voucher.type == "PURCHASE") 3 else 1
                voucherNo = voucher.voucherNo
                voucherDate = voucher.date
                dateText = Utils.formatDate(voucher.date)
                selectedParty = parties.find { it.id == voucher.partyId }
                paymentMode = voucher.paymentMode
                financialCategory = voucher.referenceNo.orEmpty()
                financialAmount = voucher.netAmount
                narration = voucher.narration ?: ""
                chequeNo = voucher.chequeNo.orEmpty()
                chequeDate = voucher.chequeDate ?: voucher.date
                bankName = voucher.bankName.orEmpty()
                savedAttachmentPath = voucher.attachmentPath
                attachmentName = voucher.attachmentPath?.let { File(it).name }.orEmpty()
                bankIfsc = voucher.bankIfsc.orEmpty()
                bankAccountHolder = voucher.bankAccountHolder.orEmpty()
                bankNameDetail = voucher.bankNameDetail.orEmpty()
                memoNumber = voucher.memoNumber.orEmpty()
                branchName = voucher.branchName.orEmpty()
                transportName = voucher.transporterName
                transportVehicle = voucher.vehicleNo
                transportLrNo = voucher.lrNo
                transportGstin = voucher.transportGstin
                transportDestination = voucher.destination
                val extras = viewModel.getVoucherSaveExtras(voucherId)
                partialAmountPaidText = extras.partialAmountPaid.takeIf { it > 0.0 }?.toString().orEmpty()
                partialPaymentSubmode = extras.partialPaymentSubmode.ifBlank { partialPaymentSubmode }
                creditDueDateText = extras.creditDueDate
                isAdvanceReceipt = extras.isAdvance
                advanceForText = extras.advanceFor
                val (referenceNo, otherReferences) = viewModel.getSaleVoucherReferenceFields(voucherId)
                saleReferenceNo = referenceNo
                saleOtherReferences = otherReferences
                
                val items = viewModel.getItemsForVoucher(voucherId).firstOrNull()
                if (voucher.type == "INCOME" || voucher.type == "EXPENSE") {
                    lineItems.clear()
                } else if (items != null) {
                    lineItems.clear()
                    lineItems.addAll(items)
                }
                if (voucher.type == "JOURNAL") {
                    val lines = viewModel.getJournalLinesForVoucher(voucherId)
                    journalRows.clear()
                    journalRows.addAll(
                        lines.map {
                            JournalUiRow(
                                accountHead = it.accountHead,
                                debitText = it.debit.takeIf { amount -> amount > 0.0 }?.toString().orEmpty(),
                                creditText = it.credit.takeIf { amount -> amount > 0.0 }?.toString().orEmpty()
                            )
                        }.ifEmpty { listOf(JournalUiRow(), JournalUiRow()) }
                    )
                }
                additionalCharges.clear()
                additionalCharges.addAll(InvoiceGenerator.parseAdditionalCharges(voucher.additionalChargesJson))
            }

        }
    }

    LaunchedEffect(selectedType) {
        val categories = when (selectedType) {
            "INCOME" -> incomeCategories
            "EXPENSE" -> expenseCategories
            else -> emptyList()
        }
        if (categories.isNotEmpty() && financialCategory !in categories) {
            financialCategory = categories.first()
        }
    }

    // GST control checking
    val hasGst = remember(profile) { !profile?.gstin.isNullOrBlank() }
    var globalGstEnabled by remember { mutableStateOf(false) }
    var globalGstRate by remember { mutableStateOf(18.0) }
    var showQuickAddPartyDialog by remember { mutableStateOf(false) }
    var showQuickAddProductDialog by remember { mutableStateOf(false) }
    var quickAddInitialProductName by remember { mutableStateOf("") }
    var pendingSelectedProduct by remember { mutableStateOf<Product?>(null) }
    var showItemEntrySheet by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var showStockReportSheet by remember { mutableStateOf(false) }
    var inlineCreatedProductId by remember { mutableStateOf<String?>(null) }
    var inlineEditProductId by remember { mutableStateOf<String?>(null) }

    var wasAddingParty by remember { mutableStateOf(false) }
    var previousPartyIds by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(showQuickAddPartyDialog) {
        if (showQuickAddPartyDialog) {
            wasAddingParty = true
            previousPartyIds = parties.map { it.id }.toSet()
        } else if (wasAddingParty) {
            wasAddingParty = false
            val newParty = parties.firstOrNull { it.id !in previousPartyIds }
            if (newParty != null) {
                selectedParty = newParty
            }
        }
    }

    var wasAddingProduct by remember { mutableStateOf(false) }
    var previousProductIds by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(showQuickAddProductDialog) {
        if (showQuickAddProductDialog) {
            wasAddingProduct = true
            previousProductIds = products.map { it.id }.toSet()
        } else if (wasAddingProduct) {
            wasAddingProduct = false
            val newProduct = products.firstOrNull { it.id !in previousProductIds }
            if (newProduct != null) {
                pendingSelectedProduct = newProduct
                showItemEntrySheet = true
            }
        }
    }

    // Dialog trigger flags
    var showUpiPaymentDialog by remember { mutableStateOf(false) }
    var showConfirmSaveDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var saveShouldPrint by remember { mutableStateOf(false) }
    var showPrintReceiptDialog by remember { mutableStateOf(false) }
    var printedVoucherId by remember { mutableStateOf<String?>(null) }
    var pendingSaveAsPdfFile by remember { mutableStateOf<File?>(null) }
    var navigateBackAfterPdfSave by remember { mutableStateOf(false) }
    val saveInvoicePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val sourceFile = pendingSaveAsPdfFile
        pendingSaveAsPdfFile = null
        if (uri == null || sourceFile == null) {
            navigateBackAfterPdfSave = false
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            runCatching {
                com.mavo.app.services.ExportStorageManager.writeFileToUri(context, sourceFile, uri)
                android.widget.Toast.makeText(
                    context,
                    "Invoice saved successfully",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }.onFailure {
                android.widget.Toast.makeText(
                    context,
                    it.message ?: "Failed to save PDF",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            if (navigateBackAfterPdfSave) {
                navigateBackAfterPdfSave = false
                onNavigateBack()
            }
        }
    }

// Keep a sensible voucher number in the background until the user edits it.
    // There is intentionally no manual/automatic toggle: the field is always editable.
    LaunchedEffect(selectedType, voucherDate, voucherNoTouched) {
        if (!isEditMode && !voucherNoTouched) {
            val nextNo = viewModel.generateNextVoucherNo(selectedType, voucherDate)
            voucherNo = nextNo
        }
    }

    LaunchedEffect(selectedType) {
        if (selectedType != "SALE_RETURN" && selectedType != "PURCHASE_RETURN") {
            selectedSourceVoucherId = null
            originalReturnItems.clear()
            sourceInvoiceSearchQuery = ""
        } else {
            additionalCharges.clear()
        }
    }

    // Party selection
    var showPartyPickerSheet by remember { mutableStateOf(false) }
    var partySearchQuery by remember { mutableStateOf("") }

    // Calculations
    val isFinancialVoucher = selectedType == "INCOME" || selectedType == "EXPENSE"
    val taxableAmount = remember(isFinancialVoucher) {
        derivedStateOf {
            if (isFinancialVoucher) financialAmount else lineItems.sumOf { it.taxableAmount }
        }
    }
    val cgst = remember { derivedStateOf { lineItems.sumOf { it.cgstAmount } } }
    val sgst = remember { derivedStateOf { lineItems.sumOf { it.sgstAmount } } }
    val igst = remember { derivedStateOf { lineItems.sumOf { it.igstAmount } } }
    val additionalChargesTotal = remember { derivedStateOf { additionalCharges.sumOf { it.amount } } }
    val rawTotal = remember(taxableAmount, cgst, sgst, igst, additionalChargesTotal) {
        derivedStateOf { taxableAmount.value + cgst.value + sgst.value + igst.value + additionalChargesTotal.value }
    }
    val netAmount = remember(isFinancialVoucher, rawTotal) {
        derivedStateOf { if (isFinancialVoucher) rawTotal.value else Math.round(rawTotal.value).toDouble() }
    }
    val roundOff = remember(isFinancialVoucher, netAmount, rawTotal) {
        derivedStateOf { if (isFinancialVoucher) 0.0 else netAmount.value - rawTotal.value }
    }

    val isInterstate = remember(selectedParty, profile) {
        val party = selectedParty
        if (party == null) {
            false
        } else {
            val pstate = party.stateCode.ifBlank { party.state }
            val bstate = profile?.stateCode?.ifBlank { profile?.state } ?: ""
            when {
                bstate.isNotEmpty() && pstate.isEmpty() -> true
                pstate.isNotEmpty() && bstate.isNotEmpty() && pstate != bstate -> true
                else -> false
            }
        }
    }
    val isCustomerVoucher = selectedType in setOf("SALE", "RECEIPT", "SALE_RETURN", "SALES_ORDER", "PROFORMA")
    // Edit mode stays on one page; new vouchers use the three-step phone flow.
    val isThreeStepVoucher = !isEditMode
    val pagerState = rememberPagerState(initialPage = (formStep - 1).coerceIn(0, 2), pageCount = { 3 })
    val voucherTabs = remember(selectedType) {
        if (selectedType == "PURCHASE" || selectedType == "PURCHASE_ORDER" || selectedType == "GOODS_RECEIPT_NOTE") {
            listOf(
                Triple("Supplier & Items", AppIcons.Store, 0),
                Triple("Payment & Charges", AppIcons.Card, 1),
                Triple("Review", AppIcons.Check, 2)
            )
        } else {
            listOf(
                Triple("Party & Items", AppIcons.ClipboardText, 0),
                Triple("Payment & Charges", AppIcons.Card, 1),
                Triple("Review", AppIcons.Check, 2)
            )
        }
    }

    LaunchedEffect(isThreeStepVoucher, formStep) {
        if (isThreeStepVoucher) {
            pagerState.scrollToPage((formStep - 1).coerceIn(0, 2))
        }
    }

    LaunchedEffect(isThreeStepVoucher, pagerState.currentPage) {
        if (isThreeStepVoucher) {
            formStep = pagerState.currentPage + 1
        }
    }
    val partyTypeLabel = if (isCustomerVoucher) "customer" else "supplier"
    val hasTransportDetails = remember(
        transportName,
        transportVehicle,
        transportLrNo,
        transportGstin,
        transportDestination
    ) {
        transportName.isNotBlank() ||
            transportVehicle.isNotBlank() ||
            transportLrNo.isNotBlank() ||
            transportGstin.isNotBlank() ||
            transportDestination.isNotBlank()
    }

    fun isTransportChargeType(label: String): Boolean {
        return label.equals("Transport", ignoreCase = true) ||
            label.equals("Carriage Inward", ignoreCase = true) ||
            label.equals("Carriage Outward", ignoreCase = true) ||
            label.equals("Freight", ignoreCase = true)
    }
    val createPartyLabel = if (isCustomerVoucher) "Create new customer" else "Create new supplier"
    val visibleParties = remember(parties, selectedType) {
        parties.filter { party ->
            when {
                isCustomerVoucher -> party.type == "CUSTOMER" || party.type == "BOTH"
                selectedType == "PURCHASE" || selectedType == "PAYMENT" || selectedType == "PURCHASE_RETURN" ||
                    selectedType == "PURCHASE_ORDER" || selectedType == "GOODS_RECEIPT_NOTE" ->
                    party.type == "SUPPLIER" || party.type == "BOTH"
                else -> true
            }
        }
    }
    val partyBalanceMap = remember(visibleParties, ledgerEntries) {
        visibleParties.associate { party ->
            val openingSign = if (party.balanceType == "CR") -1 else 1
            val runningBalance = ledgerEntries
                .filter { it.partyId == party.id }
                .sumOf { it.debit - it.credit }
            party.id to (party.openingBalance * openingSign + runningBalance)
        }
    }
    val filteredParties = remember(visibleParties, partySearchQuery) {
        if (partySearchQuery.isBlank()) {
            visibleParties
        } else {
            visibleParties.filter { party ->
                party.name.contains(partySearchQuery, ignoreCase = true) ||
                    party.phone.contains(partySearchQuery, ignoreCase = true)
            }
        }
    }

    fun Double?.orEmptyBalance(): Double = this ?: 0.0

    fun parseDueDateInput(value: String): Long? {
        value.toLongOrNull()?.let { return it }
        return runCatching {
            SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).parse(value)?.time
        }.getOrNull()
    }

    fun parseShorthandDate(input: String): Long? = Utils.parseShorthandDate(input)

    fun showDatePicker(
        currentValue: String,
        onDateSelected: (Long) -> Unit
    ) {
        val baseCalendar = Calendar.getInstance().apply {
            parseDueDateInput(currentValue)?.let { timeInMillis = it }
        }
        DatePickerDialog(
            ContextThemeWrapper(context, R.style.Theme_Mavo_DatePicker),
            { _, year, month, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onDateSelected(selectedCalendar.timeInMillis)
            },
            baseCalendar.get(Calendar.YEAR),
            baseCalendar.get(Calendar.MONTH),
            baseCalendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun setDirectAmount(amount: Double) {
        if (isFinancialVoucher) {
            financialAmount = amount
            return
        }
        lineItems.clear()
        lineItems.add(
            VoucherItem(
                id = UUID.randomUUID().toString(),
                voucherId = "",
                productId = "",
                productName = "Direct Transaction",
                hsnCode = "",
                qty = 1.0,
                unit = "",
                rate = amount,
                discount = 0.0,
                discountType = "AMOUNT",
                taxableAmount = amount,
                gstRate = 0.0,
                cgstAmount = 0.0,
                sgstAmount = 0.0,
                igstAmount = 0.0,
                totalAmount = amount
            )
        )
    }

    suspend fun restoreReturnSourceInvoice(invoice: Voucher) {
        val sourceItems = viewModel.getItemsForVoucher(invoice.id).firstOrNull().orEmpty()
        selectedSourceVoucherId = invoice.id
        selectedParty = parties.find { it.id == invoice.partyId }
        originalReturnItems.clear()
        lineItems.clear()
        additionalCharges.clear()
        sourceItems.forEach { sourceItem ->
            val returnItemId = UUID.randomUUID().toString()
            originalReturnItems[returnItemId] = sourceItem
            lineItems.add(sourceItem.copy(id = returnItemId, voucherId = ""))
        }
        narration = returnReason
    }

    val pendingInvoices = remember(selectedType, selectedParty, vouchers) {
        val invoiceType = when (selectedType) {
            "RECEIPT" -> "SALE"
            "PAYMENT" -> "PURCHASE"
            else -> ""
        }
        if (invoiceType.isBlank() || selectedParty == null || (selectedType == "RECEIPT" && isAdvanceReceipt)) {
            emptyList()
        } else {
            vouchers.filter {
                it.type == invoiceType &&
                    it.partyId == selectedParty?.id &&
                    it.status == "POSTED" &&
                    (it.outstandingAmount > 0.0 ||
                        ((it.paymentMode == "CREDIT" || it.paymentMode == "PART PAYMENT") && it.netAmount > 0.0))
            }.sortedBy { it.date }
        }
    }
    val checkedInvoicesTotal = remember(pendingInvoices, pendingInvoiceChecks) {
        pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }.sumOf { it.outstandingAmount }
    }
    val returnInvoiceType = when (selectedType) {
        "SALE_RETURN" -> "SALE"
        "PURCHASE_RETURN" -> "PURCHASE"
        else -> ""
    }
    val returnSourceInvoices = remember(returnInvoiceType, vouchers, parties, sourceInvoiceSearchQuery) {
        if (returnInvoiceType.isBlank()) {
            emptyList()
        } else {
            vouchers.filter { it.type == returnInvoiceType && it.status == "POSTED" }
                .filter { invoice ->
                    if (sourceInvoiceSearchQuery.isBlank()) true else {
                        val partyName = parties.find { it.id == invoice.partyId }?.name.orEmpty()
                        invoice.voucherNo.contains(sourceInvoiceSearchQuery, ignoreCase = true) ||
                            partyName.contains(sourceInvoiceSearchQuery, ignoreCase = true)
                    }
                }
                .sortedByDescending { it.date }
        }
    }

    LaunchedEffect(selectedType, selectedParty?.id, pendingInvoices.map { it.id + it.outstandingAmount }) {
        if ((selectedType == "RECEIPT" && !isAdvanceReceipt) || selectedType == "PAYMENT") {
            pendingInvoiceChecks.clear()
            pendingInvoices.forEach { pendingInvoiceChecks[it.id] = true }
            if (selectedParty != null) {
                setDirectAmount(checkedInvoicesTotal)
            }
        }
    }

    LaunchedEffect(voucherPrefillRequest, parties, pendingInvoices.map { it.id + it.outstandingAmount }) {
        val request = voucherPrefillRequest ?: return@LaunchedEffect
        if (request.voucherType == "RECEIPT" || request.voucherType == "PAYMENT") {
            selectedType = request.voucherType
            step = 2
            selectedParty = parties.find { it.id == request.partyId }
            if (selectedParty != null) {
                pendingInvoiceChecks.clear()
                pendingInvoices.forEach { invoice ->
                    pendingInvoiceChecks[invoice.id] = request.invoiceId == null || invoice.id == request.invoiceId
                }
                setDirectAmount(request.amount ?: pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }.sumOf { it.outstandingAmount })
            }
            viewModel.setVoucherPrefillRequest(null)
        } else if (request.voucherType in setOf("SALE", "PURCHASE") && !request.sourceVoucherId.isNullOrBlank()) {
            val sourceVoucher = vouchers.find { it.id == request.sourceVoucherId }
            if (sourceVoucher != null) {
                selectedType = request.voucherType
                step = 2
                selectedParty = parties.find { it.id == sourceVoucher.partyId }
                lineItems.clear()
                lineItems.addAll(viewModel.getItemsForVoucher(sourceVoucher.id).firstOrNull().orEmpty().map {
                    it.copy(id = UUID.randomUUID().toString(), voucherId = "")
                })
                additionalCharges.clear()
                if (sourceVoucher.type == "QUOTATION") {
                    paymentMode = "CREDIT"
                }
            }
            viewModel.setVoucherPrefillRequest(null)
        } else if (request.voucherType == "PURCHASE" && request.sourceVoucherId.isNullOrBlank()) {
            // ponytail: type preselect only, no line-item prefill â€” upgrade path: productIds in VoucherPrefillRequest.
            selectedType = "PURCHASE"
            viewModel.setVoucherPrefillRequest(null)
        }
    }

    fun applyGstToItem(item: VoucherItem, rate: Double): VoucherItem {
        val dynamicGst = if (hasGst) (item.taxableAmount * rate / 100.0) else 0.0
        return item.copy(
            gstRate = rate,
            cgstAmount = if (isInterstate || !hasGst) 0.0 else dynamicGst / 2.0,
            sgstAmount = if (isInterstate || !hasGst) 0.0 else dynamicGst / 2.0,
            igstAmount = if (isInterstate && hasGst) dynamicGst else 0.0,
            totalAmount = item.taxableAmount + dynamicGst
        )
    }

    fun applyGlobalGstToAll() {
        for (i in lineItems.indices) {
            lineItems[i] = applyGstToItem(lineItems[i], globalGstRate)
        }
    }

    val validateAndSave: (Boolean) -> Unit = { shouldPrint ->
        if (selectedType == "JOURNAL") {
            val totalDr = journalRows.sumOf { it.debitText.toDoubleOrNull() ?: 0.0 }
            val totalCr = journalRows.sumOf { it.creditText.toDoubleOrNull() ?: 0.0 }
            val hasValidRows = journalRows.count { row ->
                val debit = row.debitText.toDoubleOrNull() ?: 0.0
                val credit = row.creditText.toDoubleOrNull() ?: 0.0
                row.accountHead.isNotBlank() && ((debit > 0.0) xor (credit > 0.0))
            } >= 2
            val hasInvalidRows = journalRows.any { row ->
                val debit = row.debitText.toDoubleOrNull() ?: 0.0
                val credit = row.creditText.toDoubleOrNull() ?: 0.0
                (debit > 0.0 && credit > 0.0) ||
                    ((debit > 0.0 || credit > 0.0) && row.accountHead.isBlank())
            }
            if (voucherNo.trim().isBlank()) {
                android.widget.Toast.makeText(context, "Cannot save: Voucher Number is missing", android.widget.Toast.LENGTH_LONG).show()
            } else if (hasInvalidRows) {
                android.widget.Toast.makeText(context, "Each journal row needs an account and one amount.", android.widget.Toast.LENGTH_LONG).show()
            } else if (!hasValidRows) {
                android.widget.Toast.makeText(context, "Add at least two journal rows.", android.widget.Toast.LENGTH_LONG).show()
            } else if (totalDr <= 0.0 || totalCr <= 0.0 || kotlin.math.abs(totalDr - totalCr) > 0.009) {
                android.widget.Toast.makeText(context, "Total DR must equal total CR.", android.widget.Toast.LENGTH_LONG).show()
            } else {
                saveShouldPrint = false
                showConfirmSaveDialog = true
            }
        } else {
            val partyRequiredTypes = setOf("PURCHASE", "PAYMENT", "PURCHASE_ORDER", "GOODS_RECEIPT_NOTE")
            val isBill = selectedType !in itemlessVoucherTypes
            if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && selectedSourceVoucherId == null) {
                android.widget.Toast.makeText(context, "Cannot save: Select the original invoice first.", android.widget.Toast.LENGTH_LONG).show()
            } else if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && lineItems.none { it.qty > 0.0 }) {
                android.widget.Toast.makeText(context, "Cannot save: Keep at least one return quantity above zero.", android.widget.Toast.LENGTH_LONG).show()
            } else if (isBill && lineItems.isEmpty()) {
                android.widget.Toast.makeText(context, "Cannot save: Add at least 1 item", android.widget.Toast.LENGTH_LONG).show()
            } else if (isBill && lineItems.any { it.qty <= 0.0 }) {
                android.widget.Toast.makeText(context, "Cannot save: Invalid quantities", android.widget.Toast.LENGTH_LONG).show()
            } else if (!isBill && netAmount.value <= 0.0) {
                android.widget.Toast.makeText(context, "Cannot save: Invalid amount", android.widget.Toast.LENGTH_LONG).show()
            } else if (selectedType in setOf("INCOME", "EXPENSE") && financialCategory.isBlank()) {
                android.widget.Toast.makeText(context, "Choose a category before posting.", android.widget.Toast.LENGTH_LONG).show()
            } else if (selectedType == "SALE" && paymentMode == "PART PAYMENT" && (partialAmountPaidText.toDoubleOrNull() ?: 0.0) <= 0.0) {
                android.widget.Toast.makeText(context, "Cannot save: Enter part payment amount.", android.widget.Toast.LENGTH_LONG).show()
            } else if (selectedType == "SALE" && paymentMode == "PART PAYMENT" && (partialAmountPaidText.toDoubleOrNull() ?: 0.0) >= netAmount.value) {
                android.widget.Toast.makeText(context, "Cannot save: Part payment must be less than net total.", android.widget.Toast.LENGTH_LONG).show()
            } else if (paymentMode == "CHEQUE" && (chequeNo.isBlank() || bankName.isBlank())) {
                android.widget.Toast.makeText(context, "Cannot save: Main Cheque details are missing", android.widget.Toast.LENGTH_LONG).show()
            } else if (voucherNo.trim().isBlank()) {
                android.widget.Toast.makeText(context, "Cannot save: Voucher Number is missing", android.widget.Toast.LENGTH_LONG).show()
            } else if (selectedType in partyRequiredTypes && selectedParty == null) {
                android.widget.Toast.makeText(context, "Cannot save: Party is required for this voucher type", android.widget.Toast.LENGTH_LONG).show()
            } else {
                saveShouldPrint = shouldPrint
                showConfirmSaveDialog = true
            }
        }
    }

    val saveTheVoucher: (Boolean, Boolean) -> Unit = { shouldPrint, saveAsDraft ->
        if (selectedType == "JOURNAL") {
            val finalId = voucherId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val lines = journalRows.mapNotNull { row ->
                val debit = row.debitText.toDoubleOrNull() ?: 0.0
                val credit = row.creditText.toDoubleOrNull() ?: 0.0
                if (!saveAsDraft && (row.accountHead.isBlank() || debit == 0.0 && credit == 0.0)) {
                    null
                } else {
                    com.mavo.app.data.JournalLine(
                        accountHead = row.accountHead,
                        debit = debit,
                        credit = credit
                    )
                }
            }
            val journalTotal = maxOf(lines.sumOf { it.debit }, lines.sumOf { it.credit })
            viewModel.saveJournalVoucher(
                voucher = Voucher(
                    id = finalId,
                    voucherNo = voucherNo.trim(),
                    type = "JOURNAL",
                    date = voucherDate,
                    partyId = null,
                    narration = narration,
                    taxableAmount = journalTotal,
                    cgst = 0.0,
                    sgst = 0.0,
                    igst = 0.0,
                    roundOff = 0.0,
                    netAmount = journalTotal,
                    paymentMode = "JOURNAL",
                    chequeNo = null,
                    chequeDate = null,
                    bankName = null,
                    isIgst = false,
                    status = if (saveAsDraft) "DRAFT" else "POSTED"
                ),
                lines = lines
            ) {
                onNavigateBack()
            }
        } else {
            val finalId = voucherId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val finalLineItems = if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                lineItems.filter { it.qty > 0.0 }
            } else {
                lineItems.toList()
            }
            val finalAdditionalCharges = if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                emptyList()
            } else {
                additionalCharges.toList()
            }
            val partialAmountPaid = partialAmountPaidText.toDoubleOrNull() ?: 0.0
            val remainingCreditAmount = when {
                selectedType == "SALE" && paymentMode == "PART PAYMENT" -> (netAmount.value - partialAmountPaid).coerceAtLeast(0.0)
                selectedType == "SALE" && paymentMode == "CREDIT" -> netAmount.value
                else -> 0.0
            }
            val voucherObj = Voucher(
                id = finalId,
                voucherNo = voucherNo.trim(),
                type = selectedType,
                date = voucherDate,
                partyId = selectedParty?.id,
                narration = if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") returnReason else narration,
                taxableAmount = taxableAmount.value,
                cgst = cgst.value,
                sgst = sgst.value,
                igst = igst.value,
                roundOff = roundOff.value,
                netAmount = netAmount.value,
                additionalChargesJson = InvoiceGenerator.additionalChargesToJson(finalAdditionalCharges),
                transporterName = transportName,
                lrNo = transportLrNo,
                vehicleNo = transportVehicle,
                transportGstin = transportGstin,
                destination = transportDestination,
                referenceNo = when (selectedType) {
                    "INCOME", "EXPENSE" -> financialCategory
                    "SALE", "PURCHASE", "RECEIPT", "PAYMENT" -> saleReferenceNo
                    else -> ""
                },
                paymentMode = paymentMode,
                chequeNo = if (paymentMode == "CHEQUE") chequeNo else null,
                chequeDate = if (paymentMode == "CHEQUE") chequeDate else null,
                bankName = if (paymentMode == "CHEQUE") bankName else null,
                isIgst = isInterstate,
                documentType = if (selectedType == "PROFORMA") "PROFORMA" else "",
                status = when {
                    saveAsDraft -> "DRAFT"
                    selectedType in setOf("QUOTATION", "DELIVERY_CHALLAN", "SALES_ORDER", "PURCHASE_ORDER", "INQUIRY") -> "DRAFT"
                    else -> "POSTED"
                },
                receiptImagePath = null,
                attachmentPath = savedAttachmentPath,
                bankIfsc = if (paymentMode == "BANK") bankIfsc else null,
                bankAccountHolder = if (paymentMode == "BANK") bankAccountHolder else null,
                bankNameDetail = if (paymentMode == "BANK" || paymentMode == "UPI") bankNameDetail else null,
                memoNumber = if (paymentMode == "CHEQUE") memoNumber else null,
                branchName = if (paymentMode == "BANK" || paymentMode == "CHEQUE") branchName else null,
                outstandingAmount = when {
                    selectedType == "SALE" && (paymentMode == "CREDIT" || paymentMode == "PART PAYMENT") -> remainingCreditAmount
                    selectedType == "PURCHASE" && selectedParty != null -> netAmount.value
                    selectedType == "GOODS_RECEIPT_NOTE" && selectedParty != null -> netAmount.value
                    else -> 0.0
                }
            )
            viewModel.saveVoucher(
                voucherObj,
                finalLineItems,
                selectedParty?.name,
                VoucherSaveExtras(
                    partialAmountPaid = partialAmountPaid,
                    partialPaymentSubmode = partialPaymentSubmode,
                    creditDueDate = creditDueDateText,
                    remainingCreditAmount = remainingCreditAmount,
                    isAdvance = selectedType == "RECEIPT" && isAdvanceReceipt,
                    advanceFor = advanceForText,
                    referenceNo = saleReferenceNo,
                    otherReferences = saleOtherReferences
                )
            ) {
                val completeSaveFlow = {
                    if (shouldPrint) {
                        printedVoucherId = finalId
                        showPrintReceiptDialog = true
                    } else if (selectedType == "SALE" || selectedType == "PROFORMA" || isEditMode) {
                        onNavigateToInvoice(finalId)
                    } else {
                        onNavigateBack()
                    }
                }
                if (saveAsDraft) {
                    onNavigateBack()
                } else {
                    if (selectedType in setOf("SALE", "PURCHASE", "RECEIPT", "PAYMENT", "PROFORMA", "SALES_ORDER", "PURCHASE_ORDER")) {
                        viewModel.syncSaleVoucherReferenceFields(finalId, saleReferenceNo, saleOtherReferences)
                    }
                    if (selectedType == "RECEIPT" || selectedType == "PAYMENT") {
                        var remainingAllocation = netAmount.value
                        pendingInvoices
                            .filter { pendingInvoiceChecks[it.id] != false }
                            .forEach { invoice ->
                                if (remainingAllocation > 0.0) {
                                    val allocated = minOf(remainingAllocation, invoice.outstandingAmount)
                                    if (allocated > 0.0) {
                                        viewModel.insertAllocation(
                                            ReceiptAllocation(
                                                id = UUID.randomUUID().toString(),
                                                receiptId = finalId,
                                                invoiceId = invoice.id,
                                                allocatedAmount = allocated,
                                                createdAt = System.currentTimeMillis()
                                            )
                                        )
                                        remainingAllocation -= allocated
                                    }
                                }
                            }
                    }
                    if (
                        selectedType == "RECEIPT" &&
                        isAdvanceReceipt &&
                        !selectedParty?.email.isNullOrBlank()
                    ) {
                        pendingAdvanceReceiptVoucherId = finalId
                        pendingAdvanceReceiptEmail = selectedParty?.email.orEmpty()
                        pendingAfterSaveAction = completeSaveFlow
                        showAdvanceReceiptEmailDialog = true
                    } else {
                        completeSaveFlow()
                    }
                }
            }
        }
    }

    if (showAdvanceReceiptEmailDialog) {
        AlertDialog(
            onDismissRequest = {
                showAdvanceReceiptEmailDialog = false
                pendingAfterSaveAction?.invoke()
                pendingAfterSaveAction = null
            },
            title = { Text("Send advance receipt") },
            text = { Text("Send advance receipt to ${pendingAdvanceReceiptEmail}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val receiptVoucherId = pendingAdvanceReceiptVoucherId
                        val recipient = pendingAdvanceReceiptEmail
                        showAdvanceReceiptEmailDialog = false
                        if (!receiptVoucherId.isNullOrBlank() && recipient.isNotBlank()) {
                            coroutineScope.launch {
                                runCatching {
                                    val bundle = viewModel.getInvoiceRenderBundle(receiptVoucherId)
                                    if (bundle != null) {
                                        val pdfFile = InvoiceGenerator.renderBundleToPdf(context, bundle)
                                        InvoiceGenerator.emailInvoicePdf(
                                            context = context,
                                            pdfFile = pdfFile,
                                            recipient = recipient,
                                            subject = "Advance Receipt - ${bundle.document.invoiceNumber}",
                                            body = "Please find attached the advance receipt ${bundle.document.invoiceNumber} from ${bundle.document.business.businessName}."
                                        )
                                    }
                                }
                                pendingAfterSaveAction?.invoke()
                                pendingAfterSaveAction = null
                            }
                        } else {
                            pendingAfterSaveAction?.invoke()
                            pendingAfterSaveAction = null
                        }
                    }
                ) { Text("Yes") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAdvanceReceiptEmailDialog = false
                        pendingAfterSaveAction?.invoke()
                        pendingAfterSaveAction = null
                    }
                ) { Text("No") }
            }
        )
    }

    if (step == 1) {
        var searchQuery by remember { mutableStateOf("") }
        val typeTiles = remember(searchQuery) {
            if (searchQuery.isBlank()) orderedVoucherTypeTiles()
            else {
                val q = searchQuery.lowercase().trim()
                orderedVoucherTypeTiles().filter {
                    it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.key.lowercase().contains(q)
                }
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Create new entries",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    SearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search voucher types...",
                        shape = RoundedCornerShape(28.dp)
                    )
                }

                if (typeTiles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching voucher types found",
                            fontSize = 14.sp,
                            color = AppColors.textTertiary
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isTablet) 4 else 3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(typeTiles.size) { index ->
                            val type = typeTiles[index]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(108.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .premiumClickable {
                                        selectedType = type.key
                                        formStep = 1
                                        step = 2
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    type.icon,
                                    contentDescription = type.title,
                                    tint = AppColors.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    type.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Step 2: Main Entry layout
        if (selectedType == "BILLS_RECEIVABLE") {
            val billsReceivable by viewModel.billsReceivable.collectAsState()
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Bills Receivable", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { step = 1 }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                    AgedBillsListView(
                        bills = billsReceivable,
                        parties = parties,
                        viewModel = viewModel,
                        navigateToNewVoucher = { step = 2 }
                    )
                }
            }
            return
        }
        if (selectedType == "BILLS_PAYABLE") {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Bills Payable", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { step = 1 }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                    PayablesBillsListView(
                        vouchers = vouchers,
                        parties = parties,
                        navigateToNewVoucher = { step = 2 },
                        viewModel = viewModel
                    )
                }
            }
            return
        }
        if (selectedType == "JOURNAL" && isEditMode) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Journal Entry", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { step = 1 }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                },
                bottomBar = {
                    StickyBottomBar(
                        selectedType = "JOURNAL",
                        saveButtonLabel = "Save & Post",
                        onSaveClick = { validateAndSave(false) }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Voucher identity",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textTertiary,
                        letterSpacing = 0.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RetailTextField(
                            value = voucherNo,
                            onValueChange = {
                                voucherNoTouched = true
                                voucherNo = it
                            },
                                label = "Voucher No.",
                                placeholder = "e.g. JNL-00012",
                            modifier = Modifier.weight(1f)
                        )
                        if (isDateEditing) {
                            val dateFocusRequester = remember { FocusRequester() }
                            val focusManager = LocalFocusManager.current
                            LaunchedEffect(Unit) {
                                dateFocusRequester.requestFocus()
                            }
                            RetailTextField(
                                value = dateText,
                                onValueChange = { newText ->
                                    dateText = newText
                                    val parsed = parseShorthandDate(newText)
                                    if (parsed != null) {
                                        voucherDate = parsed
                                    }
                                },
                                label = "Date",
                                placeholder = "dd/MM/yyyy",
                                readOnly = false,
                                trailingIcon = {
                                    Icon(
                                        AppIcons.Calendar,
                                        contentDescription = "Pick date",
                                        modifier = Modifier.clickable {
                                            showDatePicker(voucherDate.toString()) { newDate ->
                                                voucherDate = newDate
                                                dateText = Utils.formatDate(newDate)
                                                isDateEditing = false
                                                focusManager.clearFocus()
                                            }
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val parsed = parseShorthandDate(dateText)
                                        if (parsed != null) {
                                            voucherDate = parsed
                                            dateText = Utils.formatDate(parsed)
                                        } else {
                                            dateText = Utils.formatDate(voucherDate)
                                        }
                                        isDateEditing = false
                                        focusManager.clearFocus()
                                    }
                                ),
                                modifier = Modifier.weight(1f),
                                fieldModifier = Modifier
                                    .focusRequester(dateFocusRequester)
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused && !isDateEditing) {
                                            val parsed = parseShorthandDate(dateText)
                                            if (parsed != null) {
                                                voucherDate = parsed
                                                dateText = Utils.formatDate(parsed)
                                            } else {
                                                dateText = Utils.formatDate(voucherDate)
                                            }
                                        }
                                    }
                            )
                        } else {
                            RetailTextField(
                                value = dateText,
                                onValueChange = {},
                                label = "Date",
                                readOnly = true,
                                trailingIcon = {
                                    Icon(
                                        AppIcons.Calendar,
                                        contentDescription = "Pick date",
                                        modifier = Modifier.clickable {
                                            showDatePicker(voucherDate.toString()) { newDate ->
                                                voucherDate = newDate
                                                dateText = Utils.formatDate(newDate)
                                            }
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                fieldModifier = Modifier.clickable { isDateEditing = true }
                            )
                        }
                    }
                    RetailTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = "Narration",
                        modifier = Modifier.fillMaxWidth()
                    )
                    journalRows.forEachIndexed { index, row ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            border = BorderStroke(1.dp, AppColors.border)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                var accountExpanded by remember(row.id) { mutableStateOf(false) }
                                OutlinedTextField(
                                    value = row.accountHead,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Account name") },
                                    trailingIcon = {
                                        Icon(
                                            AppIcons.ChevronDown,
                                            contentDescription = null,
                                            modifier = Modifier.clickable { accountExpanded = true }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                DropdownMenu(
                                    expanded = accountExpanded,
                                    onDismissRequest = { accountExpanded = false }
                                ) {
                                    ledgerAccounts.forEach { account ->
                                        DropdownMenuItem(
                                            text = { Text(account.name) },
                                            onClick = {
                                                journalRows[index] = row.copy(accountHead = account.name)
                                                accountExpanded = false
                                            }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    RetailTextField(
                                        value = row.debitText,
                                        onValueChange = { journalRows[index] = row.copy(debitText = filterDecimalInput(it), creditText = if (it.isNotBlank()) "" else row.creditText) },
                                        label = "DR amount",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    RetailTextField(
                                        value = row.creditText,
                                        onValueChange = { journalRows[index] = row.copy(creditText = filterDecimalInput(it), debitText = if (it.isNotBlank()) "" else row.debitText) },
                                        label = "CR amount",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { journalRows.add(JournalUiRow()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add row")
                    }
                    val totalDr = journalRows.sumOf { it.debitText.toDoubleOrNull() ?: 0.0 }
                    val totalCr = journalRows.sumOf { it.creditText.toDoubleOrNull() ?: 0.0 }
                    Text("Total DR: ${Utils.formatIndianCurrency(totalDr)}", fontWeight = FontWeight.SemiBold)
                    Text("Total CR: ${Utils.formatIndianCurrency(totalCr)}", fontWeight = FontWeight.SemiBold)
                }
            }
            return
        }
        val listState = rememberLazyListState()
        val financialYearState by viewModel.financialYear.collectAsState()
        val fyLabel = profile?.fyLabel?.takeIf { it.isNotBlank() } ?: financialYearState
        // ponytail: wizard chrome only â€” list/detail screens keep voucherTypeLabel wording.
        val wizardName = when (selectedType) {
            "SALE" -> "Sales"
            "PURCHASE" -> "Purchase"
            "GOODS_RECEIPT_NOTE" -> "GRN"
            "INQUIRY" -> "Inquiry RFQ"
            else -> voucherTypeLabel(selectedType)
        }
        val wizardTitle = when {
            isThreeStepVoucher && formStep == 2 -> "$wizardName Â· Line items"
            isThreeStepVoucher && formStep == 3 -> "$wizardName Â· Review"
            isEditMode -> "Editing voucher"
            else -> "New $wizardName"
        }
        val wizardSubtitle = when {
            isThreeStepVoucher && formStep == 2 -> "Add products with rate & quantity"
            isThreeStepVoucher && formStep == 3 -> "Tax, totals and posting"
            isEditMode -> listOfNotNull(
                voucherNo.trim().takeIf { it.isNotBlank() },
                selectedParty?.name ?: "FY $fyLabel"
            ).joinToString(" Â· ")
            else -> listOfNotNull(voucherNo.trim().takeIf { it.isNotBlank() }, "FY $fyLabel")
                .joinToString(" Â· ")
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(modifier = Modifier) {
                    WizardHeader(
                        title = voucherTypeLabel(selectedType),
                        onBack = {
                            if (isThreeStepVoucher && pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            } else if (isEditMode || selectedParty != null || lineItems.isNotEmpty() || narration.isNotBlank()) {
                                showDiscardConfirm = true
                            } else step = 1
                        },
                        onClose = {
                            if (isEditMode || selectedParty != null || lineItems.isNotEmpty() || narration.isNotBlank()) {
                                showDiscardConfirm = true
                            } else {
                                onNavigateBack()
                            }
                        }
                    )
                    if (isThreeStepVoucher) {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 28.dp
                            )
                        ) {
                            LabeledStepProgress(
                                step = formStep,
                                total = 3,
                                stepLabels = listOf("Details", "Items", "Review")
                            )
                        }
                    }
                    HorizontalDivider(color = ScreenBorder)
                    if (isDesktop && isThreeStepVoucher) {
                        TabRow(selectedTabIndex = pagerState.currentPage) {
                            voucherTabs.forEachIndexed { index, tab ->
                                Tab(
                                    selected = pagerState.currentPage == index,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    },
                                    text = { Text(tab.first) },
                                    icon = { Icon(tab.second, contentDescription = null) }
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isDesktop) {
                    if (isThreeStepVoucher) {
                        Surface(
                            color = AppColors.cardBg,
                            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        ) {
                            Column {
                                HorizontalDivider(color = ScreenBorder)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp)
                                ) {
                                    when (formStep) {
                                        1 -> {
                                            PrimaryButton(
                                                label = "Continue",
                                                onClick = {
                                                    val needsParty = selectedType in setOf(
                                                        "PURCHASE", "PAYMENT", "RECEIPT", "PURCHASE_ORDER",
                                                        "GOODS_RECEIPT_NOTE", "SALE_RETURN", "PURCHASE_RETURN",
                                                        "CREDIT_NOTE", "DEBIT_NOTE"
                                                    ) || (selectedType == "SALE" && paymentMode in setOf("CREDIT", "PART PAYMENT"))
                                                    when {
                                                        voucherNo.trim().isBlank() -> android.widget.Toast.makeText(context, "Voucher number is required", android.widget.Toast.LENGTH_SHORT).show()
                                                        needsParty && selectedParty == null -> android.widget.Toast.makeText(context, "Select a party to continue", android.widget.Toast.LENGTH_SHORT).show()
                                                        else -> coroutineScope.launch {
                                                            pagerState.animateScrollToPage(1)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        2 -> {
                                            PrimaryButton(
                                                label = "Review",
                                                onClick = {
                                                    if (selectedType !in itemlessVoucherTypes && lineItems.isEmpty()) {
                                                        android.widget.Toast.makeText(context, "Add at least one item", android.widget.Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(2)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        else -> {
                                            PrimaryButton(
                                                label = if (isEditMode) "Update" else "Post",
                                                onClick = { validateAndSave(false) },
                                                modifier = Modifier.fillMaxWidth().testTag("save_voucher_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        StickyBottomBar(
                            selectedType = selectedType,
                            saveButtonLabel = if (selectedType in setOf("QUOTATION", "DELIVERY_CHALLAN", "SALES_ORDER", "PURCHASE_ORDER", "INQUIRY", "PROFORMA")) {
                                if (isEditMode) "Update" else "Save"
                            } else {
                                if (isEditMode) "Update & Post" else "Save & Post"
                            },
                            onSaveClick = { shouldPrint -> validateAndSave(shouldPrint) }
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            @Composable
            fun FormContent(showStickyBar: Boolean, forcedStep: Int? = null) {
                val activeStep = forcedStep ?: formStep
                val showDetailsStep = !isThreeStepVoucher || activeStep == 1
                val showItemsStep = !isThreeStepVoucher || activeStep == 2
                val showPaymentChargesStep = !isThreeStepVoucher || activeStep == 2
                val showReviewStep = !isThreeStepVoucher || activeStep == 3
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (showStickyBar) 180.dp else 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    item(key = "voucher_form_content") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    if (showDetailsStep) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetailTextField(
                            value = voucherNo,
                            onValueChange = {
                                voucherNoTouched = true
                                voucherNo = it
                            },
                            label = "Voucher No.",
                            placeholder = "e.g. INV-00143",
                            readOnly = isEditMode,
                            modifier = Modifier.weight(1f)
                        )

                        if (isDateEditing) {
                            val dateFocusRequester2 = remember { FocusRequester() }
                            val focusManager2 = LocalFocusManager.current
                            LaunchedEffect(Unit) {
                                dateFocusRequester2.requestFocus()
                            }
                            RetailTextField(
                                value = dateText,
                                onValueChange = { newText ->
                                    dateText = newText
                                    val parsed = parseShorthandDate(newText)
                                    if (parsed != null) {
                                        voucherDate = parsed
                                        if (!isEditMode && !voucherNoTouched) {
                                            coroutineScope.launch {
                                                val nextNo = viewModel.generateNextVoucherNo(selectedType, parsed)
                                                voucherNo = nextNo
                                            }
                                        }
                                    }
                                },
                                label = "Date",
                                placeholder = "dd/MM/yyyy",
                                readOnly = false,
                                trailingIcon = {
                                    Icon(
                                        AppIcons.Calendar,
                                        contentDescription = "Pick date",
                                        modifier = Modifier.clickable {
                                            showDatePicker(voucherDate.toString()) { newDate ->
                                                voucherDate = newDate
                                                dateText = Utils.formatDate(newDate)
                                                if (!isEditMode && !voucherNoTouched) {
                                                    coroutineScope.launch {
                                                        val nextNo = viewModel.generateNextVoucherNo(selectedType, newDate)
                                                        voucherNo = nextNo
                                                    }
                                                }
                                                isDateEditing = false
                                                focusManager2.clearFocus()
                                            }
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val parsed = parseShorthandDate(dateText)
                                        if (parsed != null) {
                                            voucherDate = parsed
                                            dateText = Utils.formatDate(parsed)
                                            if (!isEditMode && !voucherNoTouched) {
                                                coroutineScope.launch {
                                                    val nextNo = viewModel.generateNextVoucherNo(selectedType, parsed)
                                                    voucherNo = nextNo
                                                }
                                            }
                                        } else {
                                            dateText = Utils.formatDate(voucherDate)
                                        }
                                        isDateEditing = false
                                        focusManager2.clearFocus()
                                    }
                                ),
                                modifier = Modifier.weight(1f),
                                fieldModifier = Modifier
                                    .focusRequester(dateFocusRequester2)
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused && !isDateEditing) {
                                            val parsed = parseShorthandDate(dateText)
                                            if (parsed != null) {
                                                voucherDate = parsed
                                                dateText = Utils.formatDate(parsed)
                                            } else {
                                                dateText = Utils.formatDate(voucherDate)
                                            }
                                        }
                                    }
                            )
                        } else {
                            RetailTextField(
                                value = dateText,
                                onValueChange = {},
                                label = "Date",
                                readOnly = true,
                                trailingIcon = {
                                    Icon(
                                        AppIcons.Calendar,
                                        contentDescription = "Pick date",
                                        modifier = Modifier.clickable {
                                            showDatePicker(voucherDate.toString()) { newDate ->
                                                voucherDate = newDate
                                                dateText = Utils.formatDate(newDate)
                                                if (!isEditMode && !voucherNoTouched) {
                                                    coroutineScope.launch {
                                                        val nextNo = viewModel.generateNextVoucherNo(selectedType, newDate)
                                                        voucherNo = nextNo
                                                    }
                                                }
                                            }
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                fieldModifier = Modifier.clickable { isDateEditing = true }
                            )
                        }
                    }

                    if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                        val sourceVoucher = vouchers.find { it.id == selectedSourceVoucherId }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sourceInvoiceSearchQuery = ""
                                    showReturnInvoiceSheet = true
                                },
                            shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Return against which invoice?", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                if (sourceVoucher == null) {
                                        Text("Tap to search by voucher number or party name", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    val sourcePartyName = parties.find { it.id == sourceVoucher.partyId }?.name.orEmpty()
                                        Text(sourceVoucher.voucherNo, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "$sourcePartyName  â€¢  ${Utils.formatDate(sourceVoucher.date)}  â€¢  ${Utils.formatIndianCurrency(sourceVoucher.netAmount)}",
                                        fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (sourceVoucher != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Original Invoice Amount: ${Utils.formatIndianCurrency(sourceVoucher.netAmount)}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Return Amount: ${Utils.formatIndianCurrency(netAmount.value)}",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "Invoice-level additional charges are not copied into return vouchers.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    restoreReturnSourceInvoice(sourceVoucher)
                                                }
                                            },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Restore Original Items")
                                        }
                                        Text(
                                            "Party locked from source invoice",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        val reasonOptions = listOf("Damaged", "Wrong Item", "Quality Issue", "Customer Rejected", "Other")
                        var reasonExpanded by remember(selectedType) { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = returnReason,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Reason", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    Icon(
                                        AppIcons.ChevronDown,
                                        contentDescription = null,
                                        modifier = Modifier.clickable { reasonExpanded = true }
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            DropdownMenu(
                                expanded = reasonExpanded,
                                onDismissRequest = { reasonExpanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                reasonOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, color = MaterialTheme.colorScheme.onSurface) },
                                        onClick = {
                                            returnReason = option
                                            reasonExpanded = false
                                        },
                                        colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            }
                        }
                    }

                    if (selectedType == "INCOME" || selectedType == "EXPENSE") {
                        val categories = if (selectedType == "INCOME") incomeCategories else expenseCategories
                        var categoryExpanded by remember(selectedType) { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = financialCategory,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (selectedType == "INCOME") "Income category" else "Expense category") },
                                trailingIcon = {
                                    Icon(
                                        AppIcons.ChevronDown,
                                        contentDescription = "Choose category",
                                        modifier = Modifier.clickable { categoryExpanded = true }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category) },
                                        onClick = {
                                            financialCategory = category
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else if (selectedType != "JOURNAL") {
                        val isPartyLocked = (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && selectedSourceVoucherId != null
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Party/Customer", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = com.mavo.app.ui.theme.TextDark)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!isPartyLocked) {
                                    Button(
                                        onClick = {
                                            partySearchQuery = ""
                                            showPartyPickerSheet = true
                                        },
                                        shape = ShapeTokens.pillShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ThemeColors.utilityBg,
                                            contentColor = ThemeColors.utilityContent
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("select_party_button")
                                    ) {
                                        Text(
                                            if (selectedParty == null) "Add Party" else "Change",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("select_party_input"),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            elevation = CardDefaults.cardElevation(0.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (selectedParty == null) AppColors.border else AppColors.primary)
                        ) {
                            if (selectedParty == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clickable(enabled = !isPartyLocked) {
                                            partySearchQuery = ""
                                            showPartyPickerSheet = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Surface.sectionHeaderBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.User,
                                                contentDescription = null,
                                                tint = AppColors.textSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "No party selected",
                                                color = AppColors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Tap to add a customer",
                                                color = AppColors.textTertiary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(selectedParty?.name.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = com.mavo.app.ui.theme.TextDark)
                                        Text(
                                            "Balance ${Utils.formatIndianCurrency(partyBalanceMap[selectedParty?.id].orEmptyBalance())}",
                                            fontSize = 11.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (!isPartyLocked) {
                                        IconButton(
                                            onClick = { selectedParty = null },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Close,
                                                contentDescription = "Clear party",
                                                tint = AppColors.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val isPurchaseType = selectedType == "PURCHASE" || selectedType == "PURCHASE_RETURN"
                    if (isPurchaseType) {
                        val attachContext = LocalContext.current
                        val attachScope = rememberCoroutineScope()
                        val attachLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.OpenDocument()
                        ) { uri ->
                            uri?.let {
                                attachmentUri = it
                                attachmentName = it.lastPathSegment ?: "bill_attachment"
                                attachScope.launch {
                                    val extension = when {
                                        attachContext.contentResolver.getType(it)?.contains("pdf", ignoreCase = true) == true -> ".pdf"
                                        attachContext.contentResolver.getType(it)?.contains("png", ignoreCase = true) == true -> ".png"
                                        attachContext.contentResolver.getType(it)?.contains("webp", ignoreCase = true) == true -> ".webp"
                                        else -> ".jpg"
                                    }
                                    savedAttachmentPath = copyUriToInternalStorage(
                                        attachContext, it,
                                        "purchase_bill_${System.currentTimeMillis()}$extension"
                                    )
                                }
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            border = BorderStroke(1.dp, AppColors.border),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Attach Supplier Bill", color = AppColors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Upload image or PDF to auto-read items", color = AppColors.textTertiary, fontSize = 11.sp)
                                Spacer(Modifier.height(12.dp))
                                if (!savedAttachmentPath.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(AppColors.primaryLight, RoundedCornerShape(8.dp))
                                            .padding(12.dp)
                                    ) {
                                        Icon(AppIcons.Paperclip, null, tint = AppColors.primaryText, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            attachmentName,
                                            color = AppColors.primaryText,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(onClick = {
                                            attachmentUri = null
                                            attachmentName = ""
                                            savedAttachmentPath = null
                                        }) {
                                            Icon(AppIcons.Close, null, tint = AppColors.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            val attachmentFile = savedAttachmentPath?.let(::File)
                                            if (attachmentFile == null || !attachmentFile.exists()) {
                                                billExtractMessage = "Bill attached for reference. Add items manually."
                                            } else {
                                                attachScope.launch {
                                                    isExtractingBill = true
                                                    billExtractMessage = "Reading bill..."
                                                    val parsedItems = runCatching {
                                                        parseBillItemsFromText(extractBillText(attachmentFile))
                                                    }.getOrElse { emptyList() }
                                                    isExtractingBill = false
                                                    if (parsedItems.isEmpty()) {
                                                        billExtractMessage = "Could not read items automatically. Please add items manually."
                                                    } else {
                                                        parsedBillItems.clear()
                                                        parsedBillItems.addAll(parsedItems)
                                                        billExtractMessage = ""
                                                        showParsedBillDialog = true
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isExtractingBill,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                                    ) {
                                        if (isExtractingBill) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Reading bill...", color = Color.White)
                                        } else {
                                            Text("Extract Items from Bill", color = Color.White)
                                        }
                                    }
                                    if (billExtractMessage.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            billExtractMessage,
                                            color = if (billExtractMessage.startsWith("Could not") || billExtractMessage.startsWith("Bill attached")) AppColors.textHint else AppColors.credit,
                                            fontSize = 11.sp
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { attachLauncher.launch(arrayOf("image/*", "application/pdf")) },
                                        modifier = Modifier.fillMaxWidth(),
                                        border = BorderStroke(1.dp, AppColors.primary)
                                    ) {
                                        Icon(AppIcons.Upload, null, tint = AppColors.primaryText, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Upload Supplier Bill", color = AppColors.primaryText)
                                    }
                                }
                            }
                        }
                    }
                    RetailTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = if (selectedType == "INCOME" || selectedType == "EXPENSE") "Description" else "Narration"
                    )
                    }

                    if (showItemsStep) {
                    val isSaleType = selectedType == "SALE" || selectedType == "SALE_RETURN"
                    if (hasGst && isSaleType) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (globalGstEnabled) AppColors.primaryLight else AppColors.cardBg
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (globalGstEnabled) AppColors.primary else AppColors.border
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            "Apply Same GST to All Items",
                                            color = AppColors.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            if (globalGstEnabled) "All items: ${globalGstRate.toInt()}% GST"
                                            else "Each item uses its own rate",
                                            color = AppColors.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = globalGstEnabled,
                                        onCheckedChange = {
                                            globalGstEnabled = it
                                            if (it) applyGlobalGstToAll()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AppColors.textOnPrimary,
                                            checkedTrackColor = AppColors.primary,
                                            uncheckedThumbColor = AppColors.textTertiary,
                                            uncheckedTrackColor = AppColors.border
                                        )
                                    )
                                }
                                if (globalGstEnabled) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        "GST Rate for All Items",
                                        color = AppColors.labelText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0.0, 5.0, 12.0, 18.0, 28.0).forEach { rate ->
                                            FilterChip(
                                                selected = globalGstRate == rate,
                                                onClick = {
                                                    globalGstRate = rate
                                                    applyGlobalGstToAll()
                                                },
                                                label = {
                                                    Text(
                                                        "${rate.toInt()}%",
                                                        fontWeight = if (globalGstRate == rate) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ThemeColors.chipSelectedBg,
                                                    selectedLabelColor = ThemeColors.chipSelectedContent,
                                                    containerColor = AppColors.cardBg,
                                                    labelColor = AppColors.textPrimary
                                                )
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "This rate stays on until you toggle it off",
                                        color = AppColors.textTertiary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Line Items Panel for every bill type (itemless types get a direct amount below)
                    val showsItemsPanel = selectedType !in itemlessVoucherTypes

                    if (showsItemsPanel) {
                        val isReturnType = selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Items", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = com.mavo.app.ui.theme.TextDark)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!isReturnType) {
                                    Button(
                                        onClick = {
                                            editingItemIndex = null
                                            showItemEntrySheet = true
                                        },
                                        shape = ShapeTokens.pillShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ThemeColors.utilityBg,
                                            contentColor = ThemeColors.utilityContent
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("add_item_button")
                                    ) {
                                        Text("Add Item", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            elevation = CardDefaults.cardElevation(0.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AppColors.border)
                        ) {
                            if (lineItems.isEmpty()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!isReturnType) {
                                                editingItemIndex = null
                                                showItemEntrySheet = true
                                            }
                                        },
                                    color = AppColors.cardBg
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Surface.sectionHeaderBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Items,
                                                    contentDescription = null,
                                                    tint = AppColors.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "No items yet",
                                                    color = AppColors.textPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Tap to add an item",
                                                    color = AppColors.textTertiary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                val itemScrollState = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 200.dp)
                                        .verticalScroll(itemScrollState)
                                ) {
                                    lineItems.forEachIndexed { index, item ->
                                        key(item.id) {
                                            val originalItem = originalReturnItems[item.id]
                                            if (index > 0) {
                                                HorizontalDivider(
                                                    color = AppColors.divider,
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = !isReturnType) {
                                                        editingItemIndex = index
                                                        showItemEntrySheet = true
                                                    }
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        item.productName,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = com.mavo.app.ui.theme.TextDark
                                                    )
                                                    if (item.hsnCode.isNotBlank()) {
                                                        Text(
                                                            "HSN ${item.hsnCode}",
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Text(
                                                        "${item.qty} ${item.unit} × ${Utils.formatIndianCurrency(item.rate)}",
                                                        fontSize = 11.sp,
                                                        color = AppColors.textSecondary
                                                    )
                                                    if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && originalItem != null) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Text("Original Qty: ${originalItem.qty}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            OutlinedTextField(
                                                                value = if (item.qty == 0.0) "" else item.qty.toString(),
                                                                onValueChange = { qtyText ->
                                                                    val parsedQty = filterDecimalInput(qtyText).toDoubleOrNull() ?: 0.0
                                                                    val newQty = parsedQty.coerceIn(0.0, originalItem.qty)
                                                                    val ratio = if (originalItem.qty <= 0.0) 0.0 else newQty / originalItem.qty
                                                                    lineItems[index] = item.copy(
                                                                        qty = newQty,
                                                                        taxableAmount = originalItem.taxableAmount * ratio,
                                                                        cgstAmount = originalItem.cgstAmount * ratio,
                                                                        sgstAmount = originalItem.sgstAmount * ratio,
                                                                        igstAmount = originalItem.igstAmount * ratio,
                                                                        totalAmount = originalItem.totalAmount * ratio
                                                                    )
                                                                },
                                                                label = { Text("Return Qty", fontSize = 10.sp) },
                                                                modifier = Modifier.width(120.dp),
                                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                                singleLine = true,
                                                                colors = OutlinedTextFieldDefaults.colors(
                                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            )
                                                        }
                                                        Text(
                                                            "Return quantity cannot exceed the original invoice quantity.",
                                                            fontSize = 10.sp,
                                                            color = AppColors.textTertiary
                                                        )
                                                    }
                                                    if (hasGst && item.gstRate > 0) {
                                                        Text(
                                                            "GST ${item.gstRate.toInt()}%",
                                                            fontSize = 10.sp,
                                                            color = AppColors.textTertiary
                                                        )
                                                    }
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        Utils.formatIndianCurrency(item.totalAmount),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = com.mavo.app.ui.theme.TextDark
                                                    )
                                                    if (!isReturnType) {
                                                        IconButton(
                                                            onClick = { lineItems.removeAt(index) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                AppIcons.Delete,
                                                                contentDescription = "Remove",
                                                                tint = AppColors.error,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isThreeStepVoucher) {
                            val gstRateDisplay = if (globalGstEnabled) "${globalGstRate.toInt()}%" else "${lineItems.maxOfOrNull { it.gstRate }?.toInt() ?: globalGstRate.toInt()}%"
                            val gstText = if (hasGst) " | GST $gstRateDisplay" else ""
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                border = BorderStroke(1.dp, AppColors.border)
                            ) {
                                Text(
                                    text = "Items ${lineItems.size} | Total ${Utils.formatIndianCurrency(netAmount.value)}$gstText",
                                    modifier = Modifier.padding(12.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                            }
                        }
                    } else {
                        // Non-invoice: direct Receipt/Payment amount dialog
                        if (selectedType == "RECEIPT") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                border = BorderStroke(1.dp, AppColors.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("This is an advance receipt", fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                        Text(
                                            if (isAdvanceReceipt) "No pending invoices will be allocated." else "Pending invoices will auto-populate from this party.",
                                            fontSize = 11.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    Switch(checked = isAdvanceReceipt, onCheckedChange = { isAdvanceReceipt = it })
                                }
                            }
                        }
                        if ((selectedType == "RECEIPT" || selectedType == "PAYMENT") && selectedParty != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
                                border = BorderStroke(1.dp, AppColors.inputBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(selectedParty?.name.orEmpty(), fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                    Text(
                                        "Total Outstanding: ${Utils.formatIndianCurrency(checkedInvoicesTotal)}",
                                        color = AppColors.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("(${pendingInvoices.size} pending invoices)", color = AppColors.textHint, fontSize = 12.sp)
                                }
                            }

                            pendingInvoices.forEach { invoice ->
                                key(invoice.id) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
                                    border = BorderStroke(1.dp, AppColors.inputBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Checkbox(
                                            checked = pendingInvoiceChecks[invoice.id] != false,
                                            onCheckedChange = { checked ->
                                                pendingInvoiceChecks[invoice.id] = checked
                                                setDirectAmount(
                                                    pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }
                                                        .sumOf { it.outstandingAmount }
                                                )
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(invoice.voucherNo, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                            Text("Invoice date: ${Utils.formatDate(invoice.date)}", fontSize = 12.sp, color = AppColors.textHint)
                                            val invoiceOutstanding = invoice.outstandingAmount.coerceAtLeast(0.0)
                                            Text("Original: ${Utils.formatIndianCurrency(invoice.netAmount)}", fontSize = 12.sp, color = AppColors.textSecondary)
                                            Text("Paid so far: ${Utils.formatIndianCurrency((invoice.netAmount - invoiceOutstanding).coerceAtLeast(0.0))}", fontSize = 12.sp, color = AppColors.textSecondary)
                                            Text("Remaining: ${Utils.formatIndianCurrency(invoiceOutstanding)}", fontSize = 12.sp, color = AppColors.error, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                }
                            }
                        }
                        if (selectedType == "JOURNAL") {
                            JournalLinesEditor(journalRows, ledgerAccounts)
                        }
                        if (selectedType != "JOURNAL") {
                            if (selectedType == "RECEIPT" && isAdvanceReceipt) {
                                RetailTextField(
                                    value = advanceForText,
                                    onValueChange = { advanceForText = it },
                                    label = "For",
                                    placeholder = "What is this advance for?"
                                )
                            }
                            RetailTextField(
                                value = netAmount.value.toString(),
                                onValueChange = {
                                    val valueDouble = filterDecimalInput(it).toDoubleOrNull() ?: 0.0
                                    setDirectAmount(valueDouble)
                                },
                                label = if (selectedType == "RECEIPT" && isAdvanceReceipt) "Advance Amount (â‚¹) *" else "Amount (â‚¹) *",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_amount_input"),
                                fieldModifier = Modifier.onFocusChanged { focusState ->
                                    if (!focusState.isFocused && netAmount.value == 0.0) {
                                        setDirectAmount(0.0)
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                        }
                        if ((selectedType == "RECEIPT" && !isAdvanceReceipt) || selectedType == "PAYMENT") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(25, 50, 75, 100).forEach { percent ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { setDirectAmount(checkedInvoicesTotal * percent / 100.0) },
                                        label = { Text(if (percent == 100) "Full" else "$percent%") }
                                    )
                                }
                            }
                            val amountValue = netAmount.value
                            val statusText = when {
                                amountValue == checkedInvoicesTotal -> "Full payment"
                                amountValue < checkedInvoicesTotal -> "Partial payment: ${Utils.formatIndianCurrency(checkedInvoicesTotal - amountValue)} still due"
                                else -> "Advance of ${Utils.formatIndianCurrency(amountValue - checkedInvoicesTotal)} will be credited to your account"
                            }
                            val statusColor = when {
                                amountValue == checkedInvoicesTotal -> AppColors.success
                                amountValue < checkedInvoicesTotal -> AppColors.warning
                                else -> AppColors.primaryText
                            }
                            Text(statusText, color = statusColor, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                        }
                    }
                }

                if (selectedType in setOf("SALE", "PURCHASE", "RECEIPT", "PAYMENT")) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        border = BorderStroke(1.dp, AppColors.inputBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("References", fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                            RetailTextField(
                                value = saleReferenceNo,
                                onValueChange = { saleReferenceNo = it },
                                label = "Reference No. & Date",
                                placeholder = "e.g. PO number or order reference"
                            )
                            RetailTextField(
                                value = saleOtherReferences,
                                onValueChange = { saleOtherReferences = it },
                                label = "Other References",
                                placeholder = "Any other reference"
                            )
                        }
                    }
                }

                if (showPaymentChargesStep) {
                // Payment Mode Selector (Individual chips at bottom, no container)
                val modes = if (selectedType == "SALE") {
                    listOf("CASH", "BANK", "UPI", "CHEQUE", "PART PAYMENT", "CREDIT")
                } else {
                    listOf("CASH", "BANK", "UPI", "CHEQUE")
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mode of payment",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    modes.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = {
                                Text(
                                    text = mode,
                                    fontSize = 11.sp,
                                    fontWeight = if (paymentMode == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ThemeColors.chipSelectedBg,
                                selectedLabelColor = ThemeColors.chipSelectedContent,
                                containerColor = AppColors.cardBg,
                                labelColor = AppColors.textPrimary
                            ),
                            shape = ShapeTokens.pillShape
                        )
                    }
                    }
                }

                // Payment Mode Details
                if (paymentMode != "CASH") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        border = BorderStroke(1.dp, AppColors.inputBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Details",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = AppColors.primaryText,
                                letterSpacing = 0.5.sp
                            )

                            if (paymentMode == "BANK") {
                                RetailTextField(
                                    value = bankNameDetail,
                                    onValueChange = { bankNameDetail = it },
                                    label = "Bank Name"
                                )
                                RetailTextField(
                                    value = bankAccountHolder,
                                    onValueChange = { bankAccountHolder = it },
                                    label = "Account Holder Name"
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RetailTextField(
                                        value = bankIfsc,
                                        onValueChange = { bankIfsc = it },
                                        label = "IFSC Code",
                                        modifier = Modifier.weight(1f)
                                    )
                                    RetailTextField(
                                        value = branchName,
                                        onValueChange = { branchName = it },
                                        label = "Branch Name",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }

                            if (paymentMode == "CHEQUE") {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RetailTextField(
                                        value = chequeNo,
                                        onValueChange = { chequeNo = it },
                                        label = "Cheque No",
                                        modifier = Modifier.weight(1f)
                                    )
                                    RetailTextField(
                                        value = bankName,
                                        onValueChange = { bankName = it },
                                        label = "Bank Name",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RetailTextField(
                                        value = branchName,
                                        onValueChange = { branchName = it },
                                        label = "Branch Name",
                                        modifier = Modifier.weight(1f)
                                    )
                                    RetailTextField(
                                        value = memoNumber,
                                        onValueChange = { memoNumber = it },
                                        label = "Memo/Voucher No",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }

                            if (paymentMode == "UPI") {
                                RetailTextField(
                                    value = bankNameDetail,
                                    onValueChange = { bankNameDetail = it },
                                    label = "Paying UPI / Reference App ID"
                                )
                            }

                            if (paymentMode == "PART PAYMENT") {
                                val paidNow = partialAmountPaidText.toDoubleOrNull() ?: 0.0
                                val remainingDue = (netAmount.value - paidNow).coerceAtLeast(0.0)
                                RetailTextField(
                                    value = partialAmountPaidText,
                                    onValueChange = { partialAmountPaidText = filterDecimalInput(it) },
                                    label = "Amount Paid Now",
                                    fieldModifier = Modifier.onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            if (partialAmountPaidText == "0" || partialAmountPaidText == "0.0" || partialAmountPaidText == "0.00") {
                                                partialAmountPaidText = ""
                                            }
                                        } else if (partialAmountPaidText.isBlank()) {
                                            partialAmountPaidText = "0"
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("CASH", "BANK", "UPI", "CHEQUE").forEach { mode ->
                                        FilterChip(
                                            selected = partialPaymentSubmode == mode,
                                            onClick = { partialPaymentSubmode = mode },
                                            label = { Text(mode, fontSize = 10.sp) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Balance Due: ${Utils.formatIndianCurrency(remainingDue)}",
                                    color = AppColors.debit,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showDatePicker(creditDueDateText) { selectedMillis ->
                                                creditDueDateText = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(selectedMillis))
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppColors.inputBg,
                                    border = BorderStroke(1.dp, AppColors.border)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text("Credit due date for remaining amount", fontSize = 11.sp, color = AppColors.textSecondary)
                                        Text(
                                            text = creditDueDateText.ifBlank { "Select optional due date" },
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            if (paymentMode == "CREDIT") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showDatePicker(creditDueDateText) { selectedMillis ->
                                                creditDueDateText = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(selectedMillis))
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppColors.inputBg,
                                    border = BorderStroke(1.dp, AppColors.border)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text("Due Date", fontSize = 11.sp, color = AppColors.textSecondary)
                                        Text(
                                            text = creditDueDateText.ifBlank { "Select optional due date" },
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Text(
                                    text = "${Utils.formatIndianCurrency(netAmount.value)} due",
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (selectedType == "SALE") {
                    val chargeTypes = listOf(
                        "Transport",
                        "Freight",
                        "Carriage Inward",
                        "Carriage Outward",
                        "Loading / Unloading",
                        "Labour Charges",
                        "Packing Charges",
                        "Forwarding Charges",
                        "Insurance",
                        "Other"
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Additional Charges", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                                IconButton(
                                    onClick = {
                                        additionalCharges.add(
                                            AdditionalCharge(
                                                label = "Transport",
                                                amount = 0.0,
                                                isTaxable = false,
                                                gstRate = 0.0,
                                                gstAmount = 0.0
                                            )
                                        )
                                    }
                                ) {
                                    Icon(AppIcons.Add, contentDescription = "Add charge", tint = MaterialTheme.colorScheme.primary)
                                }
                            }

                            additionalCharges.forEachIndexed { index, charge ->
                                key("charge-row-$index") {
                                val isOtherCharge = charge.label.isBlank() || chargeTypes.none { it == charge.label }
                                val isTransportCharge = isTransportChargeType(charge.label)
                                var chargeTypeExpanded by remember(index, charge.label) { mutableStateOf(false) }
                                var transportExpanded by remember(index, charge.label) {
                                    mutableStateOf(isTransportCharge && hasTransportDetails)
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isTablet) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                OutlinedTextField(
                                                    value = if (isOtherCharge) "Other" else charge.label,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text("Charge type", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    trailingIcon = {
                                                        Icon(
                                                            AppIcons.ChevronDown,
                                                            contentDescription = null,
                                                            modifier = Modifier.clickable { chargeTypeExpanded = true }
                                                        )
                                                    },
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                                DropdownMenu(
                                                    expanded = chargeTypeExpanded,
                                                    onDismissRequest = { chargeTypeExpanded = false },
                                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                                ) {
                                                    chargeTypes.forEach { type ->
                                                        DropdownMenuItem(
                                                            text = { Text(type, color = MaterialTheme.colorScheme.onSurface) },
                                                            onClick = {
                                                                additionalCharges[index] = charge.copy(label = if (type == "Other") "" else type)
                                                                transportExpanded = isTransportChargeType(type)
                                                                chargeTypeExpanded = false
                                                            },
                                                            colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface)
                                                        )
                                                    }
                                                }
                                            }

                                            if (isOtherCharge) {
                                                OutlinedTextField(
                                                    value = charge.label,
                                                    onValueChange = { additionalCharges[index] = charge.copy(label = it) },
                                                    label = { Text("Label", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = if (charge.amount == 0.0) "" else charge.amount.toString(),
                                                    onValueChange = {
                                                        additionalCharges[index] = charge.copy(amount = filterDecimalInput(it).toDoubleOrNull() ?: 0.0)
                                                    },
                                                    label = { Text("Amount", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                    modifier = Modifier.weight(1f),
                                                    prefix = { Text("Rs", color = MaterialTheme.colorScheme.onSurface) },
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Decimal,
                                                        imeAction = ImeAction.Next
                                                    ),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = Color(0xFFFFFFFF),
                                                        unfocusedContainerColor = Color(0xFFFFFFFF),
                                                        focusedTextColor = AppColors.textPrimary,
                                                        unfocusedTextColor = AppColors.textPrimary
                                                    )
                                                )

                                                IconButton(onClick = { additionalCharges.removeAt(index) }) {
                                                    Icon(AppIcons.Delete, contentDescription = "Delete charge", tint = AppColors.error)
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(modifier = Modifier.weight(1.2f)) {
                                                OutlinedTextField(
                                                    value = if (isOtherCharge) "Other" else charge.label,
                                                    onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Charge type", color = AppColors.textSecondary) },
                                                modifier = Modifier.fillMaxWidth(),
                                                trailingIcon = {
                                                    Icon(
                                                        AppIcons.ChevronDown,
                                                        contentDescription = null,
                                                        modifier = Modifier.clickable { chargeTypeExpanded = true }
                                                    )
                                                },
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = Color(0xFFFFFFFF),
                                                    unfocusedContainerColor = Color(0xFFFFFFFF),
                                                    focusedTextColor = AppColors.textPrimary,
                                                    unfocusedTextColor = AppColors.textPrimary
                                                )
                                            )
                                            DropdownMenu(
                                                expanded = chargeTypeExpanded,
                                                onDismissRequest = { chargeTypeExpanded = false },
                                                modifier = Modifier.background(Color(0xFFFFFFFF))
                                            ) {
                                                chargeTypes.forEach { type ->
                                                    DropdownMenuItem(
                                                        text = { Text(type, color = AppColors.textPrimary) },
                                                        onClick = {
                                                            additionalCharges[index] = charge.copy(label = if (type == "Other") "" else type)
                                                            transportExpanded = isTransportChargeType(type)
                                                            chargeTypeExpanded = false
                                                        },
                                                        colors = MenuDefaults.itemColors(textColor = AppColors.textPrimary)
                                                    )
                                                }
                                            }
                                        }

                                            if (isOtherCharge) {
                                                OutlinedTextField(
                                                    value = charge.label,
                                                    onValueChange = { additionalCharges[index] = charge.copy(label = it) },
                                                    label = { Text("Label", color = AppColors.textSecondary) },
                                                    modifier = Modifier.weight(1f),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = Color(0xFFFFFFFF),
                                                        unfocusedContainerColor = Color(0xFFFFFFFF),
                                                        focusedTextColor = AppColors.textPrimary,
                                                        unfocusedTextColor = AppColors.textPrimary
                                                    )
                                                )
                                            }

                                            OutlinedTextField(
                                                value = if (charge.amount == 0.0) "" else charge.amount.toString(),
                                                onValueChange = {
                                                    additionalCharges[index] = charge.copy(amount = filterDecimalInput(it).toDoubleOrNull() ?: 0.0)
                                                },
                                                label = { Text("Amount", color = AppColors.textSecondary) },
                                                modifier = Modifier.weight(0.9f),
                                                prefix = { Text("Rs", color = AppColors.textPrimary) },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Decimal,
                                                    imeAction = ImeAction.Next
                                                ),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = Color(0xFFFFFFFF),
                                                    unfocusedContainerColor = Color(0xFFFFFFFF),
                                                    focusedTextColor = AppColors.textPrimary,
                                                    unfocusedTextColor = AppColors.textPrimary
                                                )
                                            )

                                            IconButton(onClick = { additionalCharges.removeAt(index) }) {
                                                Icon(AppIcons.Delete, contentDescription = "Delete charge", tint = AppColors.error)
                                            }
                                        }
                                    }

                                    if (isTransportCharge) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Transport Details",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = AppColors.textPrimary
                                            )
                                            TextButton(onClick = { transportExpanded = !transportExpanded }) {
                                                Text(if (transportExpanded) "Hide" else "Add Details", color = AppColors.textSecondary)
                                            }
                                        }

                                        if (transportExpanded) {
                                            TransportDetailsSection(
                                                isTablet = isTablet,
                                                amount = charge.amount,
                                                transportName = transportName,
                                                onTransportNameChange = { transportName = it },
                                                transportVehicle = transportVehicle,
                                                onTransportVehicleChange = { transportVehicle = it.uppercase() },
                                                transportLrNo = transportLrNo,
                                                onTransportLrNoChange = { transportLrNo = it },
                                                transportGstin = transportGstin,
                                                onTransportGstinChange = { transportGstin = it.uppercase() },
                                                transportDestination = transportDestination,
                                                onTransportDestinationChange = { transportDestination = it }
                                            )
                                        }
                                    }
                                }
                                }
                                }
                            }
                        }
                    }
                }
                }
                    }

                if (showParsedBillDialog) {
                    ParsedBillItemsDialog(
                        items = parsedBillItems,
                        onDismiss = { showParsedBillDialog = false },
                        onItemsChange = {
                            parsedBillItems.clear()
                            parsedBillItems.addAll(it)
                        },
                        onConfirm = {
                            parsedBillItems.filter { it.included }.forEach { parsedItem ->
                                val qty = parsedItem.qty.toDoubleOrNull() ?: 1.0
                                val rate = parsedItem.rate.toDoubleOrNull() ?: 0.0
                                val taxable = qty * rate
                                lineItems.add(
                                    VoucherItem(
                                        id = UUID.randomUUID().toString(),
                                        voucherId = voucherId ?: "",
                                        productId = "CUSTOM",
                                        productName = parsedItem.name,
                                        hsnCode = parsedItem.hsn.ifBlank { "9900" },
                                        qty = qty,
                                        unit = parsedItem.unit.ifBlank { "PCS" },
                                        rate = rate,
                                        discount = 0.0,
                                        discountType = "PERCENT",
                                        taxableAmount = taxable,
                                        gstRate = 0.0,
                                        cgstAmount = 0.0,
                                        sgstAmount = 0.0,
                                        igstAmount = 0.0,
                                        totalAmount = taxable
                                    )
                                )
                            }
                            showParsedBillDialog = false
                        }
                    )
                }

                if (showReviewStep) {
                    VoucherTicketPreview(
                        profile = profile,
                        party = selectedParty,
                        voucherNo = voucherNo.trim(),
                        voucherDate = voucherDate,
                        lineItems = lineItems,
                        additionalCharges = additionalCharges.toList(),
                        taxableAmount = taxableAmount.value,
                        cgst = cgst.value,
                        sgst = sgst.value,
                        igst = igst.value,
                        netAmount = netAmount.value,
                        selectedType = selectedType,
                        narration = narration
                    )
                }
                    }
                    }
            }

            if (showStickyBar) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    StickyBottomBar(
                        selectedType = selectedType,
                        onSaveDraft = if (isThreeStepVoucher && selectedType != "PROFORMA") {
                            { saveTheVoucher(false, true) }
                        } else null,
                        saveButtonLabel = if (selectedType in setOf("QUOTATION", "DELIVERY_CHALLAN", "SALES_ORDER", "PURCHASE_ORDER", "INQUIRY", "PROFORMA")) {
                            if (isEditMode) "Update" else "Save"
                        } else {
                            if (isEditMode) "Update & Post" else "Save & Post"
                        },
                        onSaveClick = { shouldPrint -> validateAndSave(shouldPrint) }
                    )
                }
            }
        }

        if (isDesktop) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppColors.screenBg)
                    .padding(innerPadding)
            ) {
                Box(modifier = Modifier.weight(1.2f).fillMaxHeight()) {
                    FormContent(showStickyBar = true)
                }
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(AppColors.border))
                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .background(AppColors.screenBg)
                ) {
                    if (!isThreeStepVoucher || formStep == 3) {
                        VoucherTicketPreview(
                            profile = profile,
                            party = selectedParty,
                            voucherNo = voucherNo.trim(),
                            voucherDate = voucherDate,
                            lineItems = lineItems,
                            additionalCharges = additionalCharges.toList(),
                            taxableAmount = taxableAmount.value,
                            cgst = cgst.value,
                            sgst = sgst.value,
                            igst = igst.value,
                            netAmount = netAmount.value,
                            selectedType = selectedType,
                            narration = narration
                        )
                    } else {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                            border = BorderStroke(1.dp, AppColors.border),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Preview unlocks on Step 3", fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                Text(
                                    "Finish the details and items steps to review the live voucher preview before saving.",
                                    color = AppColors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppColors.screenBg)
                    .padding(innerPadding)
            ) {
                if (isThreeStepVoucher) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false
                    ) { page ->
                        Box(
                            modifier = Modifier.graphicsLayer {
                                val offset = ((page - pagerState.currentPage) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                                alpha = 1f - kotlin.math.abs(offset) * 0.35f
                                val scale = 1f - kotlin.math.abs(offset) * 0.03f
                                scaleX = scale
                                scaleY = scale
                            }
                        ) {
                            FormContent(showStickyBar = false, forcedStep = page + 1)
                        }
                    }
                } else {
                    FormContent(showStickyBar = false)
                }
            }
        }
    }
}

    // Interactive UPI Verification & Scanning Dialog
    if (showUpiPaymentDialog) {
        var simulationProgress by remember { mutableStateOf(0f) }
        var simulationStatus by remember { mutableStateOf("Generating secure merchant settlement QR...") }
        var showSimulatedCheckMark by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            // Step 1: Generating QR
            delay(1000)
            simulationProgress = 0.3f
            simulationStatus = "QR Generated. Listening for bank transaction broadcast..."
            
            // Step 2: Simulating scanned status
            delay(1500)
            simulationProgress = 0.7f
            simulationStatus = "Customer scanned. Awaiting PIN authentication..."
            
            // Step 3: Simulating settlement
            delay(2000)
            simulationProgress = 1.0f
            simulationStatus = "PIN verified. Settling ${Utils.formatIndianCurrency(netAmount.value)} to account..."
            
            // Step 4: Complete!
            delay(1000)
            showSimulatedCheckMark = true
            simulationStatus = "Payment confirmed. ${Utils.formatIndianCurrency(netAmount.value)} credited"
            
            // Step 5: Save and Auto-trigger print
            delay(1200)
            showUpiPaymentDialog = false
            saveTheVoucher(true, false)
        }

        AlertDialog(
            onDismissRequest = { /* Prevent dismiss during active settlement transaction */ },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = AppColors.success,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mavo UPI Cash Terminal", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Scan with GPay, PhonePe, Paytm, BHIM, or any Banking App",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    // A beautiful custom visual QR Code mock inside a neat target box
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .border(2.dp, AppColors.primary, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showSimulatedCheckMark) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = "Success",
                                    tint = AppColors.success,
                                    modifier = Modifier.size(80.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("TRANSACTION DONE", color = AppColors.success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            // Draws a highly realistic abstract QR Code graphic using Canvas
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val grid = 12
                                val unitW = w / grid
                                val unitH = h / grid

                                // Draw position detection patterns (outer corners)
                                val strokeWidth = 14f
                                // Top-Left
                                drawRect(AppColors.textPrimary, Offset(0f, 0f), Size(unitW * 3, unitH * 3))
                                drawRect(Color.White, Offset(unitW * 0.5f, unitH * 0.5f), Size(unitW * 2, unitH * 2))
                                drawRect(AppColors.textPrimary, Offset(unitW * 1f, unitH * 1f), Size(unitW, unitH))

                                // Top-Right
                                drawRect(AppColors.textPrimary, Offset(w - unitW * 3, 0f), Size(unitW * 3, unitH * 3))
                                drawRect(Color.White, Offset(w - unitW * 2.5f, unitH * 0.5f), Size(unitW * 2, unitH * 2))
                                drawRect(AppColors.textPrimary, Offset(w - unitW * 2f, unitH * 1f), Size(unitW, unitH))

                                // Bottom-Left
                                drawRect(AppColors.textPrimary, Offset(0f, h - unitH * 3), Size(unitW * 3, unitH * 3))
                                drawRect(Color.White, Offset(unitW * 0.5f, h - unitH * 2.5f), Size(unitW * 2, unitH * 2))
                                drawRect(AppColors.textPrimary, Offset(unitW * 1f, h - unitH * 2f), Size(unitW, unitH))

                                // Dynamic center accent logo from dynamic colors
                                drawCircle(AppColors.primary, radius = unitW * 1.5f, center = Offset(w/2, h/2))

                                // Draw abstract QR dots / blocks randomly
                                val random = java.util.Random(123456)
                                for (col in 0 until grid) {
                                    for (row in 0 until grid) {
                                        // Skip position pattern zones
                                        if ((col < 3 && row < 3) || (col > 8 && row < 3) || (col < 3 && row > 8)) continue
                                        // Skip center logo zone
                                        if (col in 4..7 && row in 4..7) continue

                                        if (random.nextBoolean()) {
                                            drawRect(
                                                color = AppColors.textPrimary,
                                                topLeft = Offset(col * unitW + unitW * 0.1f, row * unitH + unitH * 0.1f),
                                                size = Size(unitW * 0.8f, unitH * 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "AMOUNT DUE: ${Utils.formatIndianCurrency(netAmount.value)}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.primaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val upiId = "${profile?.accountNo?.ifBlank { "98700" } ?: "98700"}@${profile?.bankName?.lowercase()?.filter { it.isLetter() }?.ifBlank { "icici" } ?: "icici"}"
                        Text(
                            text = "Merchant ID: $upiId",
                            fontSize = 11.sp,
                            color = AppColors.textTertiary
                        )
                        Text(
                            text = "Business: ${profile?.businessName?.ifBlank { "Mavo Pvt" } ?: "Mavo Pvt"}",
                            fontSize = 11.sp,
                            color = AppColors.textTertiary
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = simulationStatus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showSimulatedCheckMark) AppColors.success else AppColors.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { simulationProgress },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = if (showSimulatedCheckMark) AppColors.success else AppColors.primary,
                                trackColor = AppColors.borderLight
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showUpiPaymentDialog = false
                    // Backup manual confirm override
                    saveTheVoucher(true, false)
                }) {
                    Text("Manual Code Override (Bypass)", color = AppColors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpiPaymentDialog = false }) {
                    Text("Cancel", color = AppColors.error)
                }
            }
        )
    }

    // Direct Receipt Thermal-style Print Dialog
    if (showPrintReceiptDialog) {
        var savedInvoiceHtml by remember(printedVoucherId) { mutableStateOf<String?>(null) }
        var savedInvoiceLoading by remember(printedVoucherId) { mutableStateOf(true) }
        var savedInvoiceError by remember(printedVoucherId) { mutableStateOf<String?>(null) }

        LaunchedEffect(printedVoucherId) {
            val voucherId = printedVoucherId
            savedInvoiceLoading = true
            savedInvoiceError = null
            savedInvoiceHtml = null
            if (voucherId.isNullOrBlank()) {
                savedInvoiceLoading = false
                savedInvoiceError = "Invoice preview unavailable."
            } else {
                runCatching { viewModel.getInvoiceRenderBundle(voucherId)?.html }
                    .onSuccess { html ->
                        savedInvoiceHtml = html
                        savedInvoiceError = if (html == null) "Invoice preview unavailable." else null
                    }
                    .onFailure { error ->
                        savedInvoiceError = error.message ?: "Invoice preview unavailable."
                    }
                savedInvoiceLoading = false
            }
        }

        AlertDialog(
            onDismissRequest = { 
                showPrintReceiptDialog = false
                onNavigateBack() // Must navigate back as specified by "save and print means saving it and then printing directly"
            },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = AppIcons.Check, contentDescription = null, tint = AppColors.success, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Transaction Saved Successfully", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AppColors.textPrimary)
                }
            },
            text = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AppColors.inputBorder),
                    tonalElevation = 4.dp
                ) {
                    when {
                        savedInvoiceLoading -> VoucherPrintPreviewSkeleton()
                        savedInvoiceHtml != null -> {
                            val invoiceHtml = savedInvoiceHtml.orEmpty()
                            AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.allowFileAccess = true
                                    settings.allowContentAccess = true
                                    @Suppress("DEPRECATION")
                                    settings.allowFileAccessFromFileURLs = true
                                    @Suppress("DEPRECATION")
                                    settings.allowUniversalAccessFromFileURLs = true
                                    settings.javaScriptEnabled = false
                                    settings.setSupportZoom(true)
                                    settings.builtInZoomControls = true
                                    settings.displayZoomControls = false
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = WebViewClient()
                                }
                            },
                            update = { webView ->
                                webView.loadDataWithBaseURL(
                                    "file:///",
                                    invoiceHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        )
                        }
                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = savedInvoiceError ?: "Invoice preview unavailable.",
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showPrintReceiptDialog = false
                            coroutineScope.launch {
                                val savedVoucherId = printedVoucherId
                                if (savedVoucherId.isNullOrBlank()) {
                                    android.widget.Toast.makeText(context, "Saved invoice not found", android.widget.Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                    return@launch
                                }
                                runCatching {
                                    val bundle = viewModel.getInvoiceRenderBundle(savedVoucherId)
                                        ?: error("Failed to load latest invoice data")
                                    val pdfFile = InvoiceGenerator.renderBundleToPdf(context, bundle)
                                    pendingSaveAsPdfFile = pdfFile
                                    navigateBackAfterPdfSave = true
                                    saveInvoicePdfLauncher.launch(bundle.exportFileName)
                                }.onFailure {
                                    android.widget.Toast.makeText(
                                        context,
                                        it.message ?: "Failed to save PDF",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                    navigateBackAfterPdfSave = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                    ) {
                        Icon(imageVector = AppIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PDF As", color = Color.White)
                    }
                    Button(
                        onClick = {
                            showPrintReceiptDialog = false
                            coroutineScope.launch {
                                val savedVoucherId = printedVoucherId
                                if (savedVoucherId.isNullOrBlank()) {
                                    android.widget.Toast.makeText(context, "Saved invoice not found", android.widget.Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                    return@launch
                                }
                                runCatching {
                                    val bundle = viewModel.getInvoiceRenderBundle(savedVoucherId)
                                        ?: error("Failed to load latest invoice data")
                                    val pdfFile = InvoiceGenerator.renderBundleToPdf(context, bundle)
                                    com.mavo.app.services.shareInvoicePdfToWhatsApp(context, pdfFile)
                                }.onFailure {
                                    android.widget.Toast.makeText(
                                        context,
                                        it.message ?: "Failed to share PDF",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                                onNavigateBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                    ) {
                        Icon(imageVector = AppIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share via WhatsApp / Other", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPrintReceiptDialog = false
                    onNavigateBack()
                }) {
                    Text("Close & Exit", color = AppColors.error)
                }
            }
        )
    }

    if (showConfirmSaveDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmSaveDialog = false },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Text(
                    if (isEditMode) "Update this voucher?" else "Confirm Save",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Text(
                    if (isEditMode) {
                        "Ledger entries will be recalculated."
                    } else {
                        "Are you sure you want to save this transaction?"
                    },
                    fontSize = 14.sp,
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmSaveDialog = false
                    val isSaleOrReturn = selectedType == "SALE" || selectedType == "SALE_RETURN"
                    if (saveShouldPrint && paymentMode == "UPI" && isSaleOrReturn) {
                        showUpiPaymentDialog = true
                    } else {
                        saveTheVoucher(saveShouldPrint, false)
                    }
                }) {
                    Text(if (isEditMode) "Update" else "Save", color = AppColors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSaveDialog = false }) {
                    Text("Cancel", color = AppColors.textSecondary)
                }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Text(
                    "Discard changes?",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Text(
                    if (isEditMode) {
                        "Your edits to this voucher will be lost."
                    } else {
                        "This voucher has not been saved yet. Your entries will be lost."
                    },
                    fontSize = 14.sp,
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    if (isThreeStepVoucher && step == 2 && pagerState.currentPage == 0) {
                        step = 1
                    } else {
                        onNavigateBack()
                    }
                }) {
                    Text("Discard", color = AppColors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep editing", color = AppColors.primaryText)
                }
            }
        )
    }

    if (showQuickAddPartyDialog) {
        AddPartyForm(
            viewModel = viewModel,
            onDismiss = { showQuickAddPartyDialog = false }
        )
    }

    if (showStockReportSheet) {
        BackHandler { showStockReportSheet = false }
        ModalBottomSheet(
            onDismissRequest = { showStockReportSheet = false },
            containerColor = AppColors.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Current Stock Levels", fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                StockReportScreen(products = products)
            }
        }
    }

    inlineCreatedProductId?.let { productId ->
        val inlineProduct = products.find { it.id == productId }
        if (inlineProduct != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                border = BorderStroke(1.dp, AppColors.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Product added: ${inlineProduct.name}", color = AppColors.textPrimary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { inlineEditProductId = inlineProduct.id }) {
                        Text("Edit details later")
                    }
                }
            }
        }
    }

    inlineEditProductId?.let { productId ->
        val product = products.find { it.id == productId }
        if (product != null) {
            ProductEditorScreen(
                viewModel = viewModel,
                mode = ProductSheetMode.EDIT,
                existingProduct = product,
                onDismiss = { inlineEditProductId = null }
            )
        }
    }

    if (showPartyPickerSheet) {
        val partySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = partySheetState,
            onDismissRequest = { showPartyPickerSheet = false },
            containerColor = AppColors.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add Customer/Party",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )

                OutlinedTextField(
                    value = partySearchQuery,
                    onValueChange = { partySearchQuery = it },
                    placeholder = { Text("Search customer name or phone", color = AppColors.textTertiary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    leadingIcon = {
                        Icon(AppIcons.Search, contentDescription = null, tint = AppColors.textTertiary)
                    },
                    colors = mavoInputColors()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .clickable {
                                selectedParty = null
                                showPartyPickerSheet = false
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.cardBg,
                        border = BorderStroke(1.dp, AppColors.inputBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cash / Bank (Walk-in)",
                                color = AppColors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = {
                            showPartyPickerSheet = false
                            showQuickAddPartyDialog = true
                        },
                        shape = ShapeTokens.pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThemeColors.utilityBg,
                            contentColor = ThemeColors.utilityContent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Create new",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }

                val partyScrollState = rememberScrollState()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    elevation = CardDefaults.cardElevation(0.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customer",
                                color = AppColors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Balance",
                                color = AppColors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                        HorizontalDivider(color = AppColors.divider)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp) // Bounded region always scrollable inside
                                .verticalScroll(partyScrollState)
                        ) {
                            if (filteredParties.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No parties found", color = AppColors.textTertiary, fontSize = 12.sp)
                                }
                            } else {
                                filteredParties.forEachIndexed { index, party ->
                                    val partyBalance = partyBalanceMap[party.id].orEmptyBalance()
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
                                                selectedParty = party
                                                showPartyPickerSheet = false
                                            }
                                            .padding(horizontal = 16.dp, vertical = 24.dp), // Generous tap target
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = party.name,
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = Utils.formatIndianCurrency(partyBalance),
                                            color = AppColors.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReturnInvoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReturnInvoiceSheet = false },
            containerColor = Color(0xFFFFFFFF)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = sourceInvoiceSearchQuery,
                    onValueChange = { sourceInvoiceSearchQuery = it },
                    placeholder = { Text("Search by voucher number or party name", color = AppColors.textHint) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, tint = AppColors.textHint) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFFFFFFF),
                        unfocusedContainerColor = Color(0xFFFFFFFF),
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(returnSourceInvoices, key = { it.id }) { invoice ->
                        val partyName = parties.find { it.id == invoice.partyId }?.name.orEmpty()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    coroutineScope.launch {
                                        restoreReturnSourceInvoice(invoice)
                                        showReturnInvoiceSheet = false
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFFFF),
                            border = BorderStroke(1.dp, AppColors.inputBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(invoice.voucherNo, fontWeight = FontWeight.Bold, color = AppColors.textPrimary)
                                Text(partyName, fontSize = 12.sp, color = AppColors.textHint)
                                Text(
                                    "${Utils.formatDate(invoice.date)}  â€¢  ${Utils.formatIndianCurrency(invoice.netAmount)}",
                                    fontSize = 12.sp,
                                    color = AppColors.textHint
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemEntrySheet) {
        val isPurchaseType = selectedType == "PURCHASE" || selectedType == "PURCHASE_RETURN"
        val isSaleTypeLocal = selectedType == "SALE" || selectedType == "SALE_RETURN"
        VoucherItemEntrySheet(
            products = products,
            existingItem = editingItemIndex?.let { lineItems.getOrNull(it) },
            isPurchase = isPurchaseType,
            hasGst = hasGst,
            globalGstEnabled = globalGstEnabled && isSaleTypeLocal,
            globalGstRate = globalGstRate,
            isInterstate = isInterstate,
            preselectedProduct = pendingSelectedProduct,
            onDismiss = { showItemEntrySheet = false },
            onSave = { item ->
                val idx = editingItemIndex
                if (idx != null && idx < lineItems.size) {
                    lineItems[idx] = item
                } else {
                    lineItems.add(item)
                }
                editingItemIndex = null
            },
            onCreateProduct = { initialName ->
                showItemEntrySheet = false
                quickAddInitialProductName = initialName
                showQuickAddProductDialog = true
            },
            onProductConsumed = { pendingSelectedProduct = null }
        )
    }

    if (showQuickAddProductDialog) {
        ProductEditorScreen(
            viewModel = viewModel,
            mode = ProductSheetMode.ADD,
            existingProduct = null,
            onDismiss = {
                showQuickAddProductDialog = false
                quickAddInitialProductName = ""
            }
        )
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(32.dp).padding(vertical = 8.dp), contentAlignment = Alignment.Center) { col1() }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) { col2() }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
        Box(modifier = Modifier.width(40.dp).padding(vertical = 8.dp), contentAlignment = Alignment.Center) { col3() }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
        Box(modifier = Modifier.width(78.dp).padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) { col4() }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
        Box(modifier = Modifier.width(86.dp).padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) { col5() }
    }
}

class TicketShape(
    private val sideCutoutY: Float = 0f,
    private val sideCutoutRadiusPx: Float = 9f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val width = size.width
        val height = size.height

        if (width <= 0f || height <= 0f) {
            return Outline.Rectangle(Rect(0f, 0f, width.coerceAtLeast(1f), height.coerceAtLeast(1f)))
        }

        val sideR = sideCutoutRadiusPx
        val targetCutoutY = if (sideCutoutY > 0f) sideCutoutY.coerceIn(50f, height - 50f) else height * 0.75f

        val path = Path().apply {
            // 1. Top Edge: plain straight line
            moveTo(0f, 0f)
            lineTo(width, 0f)

            // 2. Right Edge & Right Side Cutout
            val rightCutoutTop = (targetCutoutY - sideR).coerceAtLeast(0f)
            val rightCutoutBottom = (targetCutoutY + sideR).coerceAtMost(height)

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
            lineTo(width, height)

            // 3. Bottom Edge: plain straight line
            lineTo(0f, height)

            // 4. Left Edge & Left Side Cutout
            val leftCutoutBottom = (targetCutoutY + sideR).coerceAtMost(height)
            val leftCutoutTop = (targetCutoutY - sideR).coerceAtLeast(0f)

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
            lineTo(0f, 0f)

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
    lineItems: List<com.mavo.app.data.VoucherItem>,
    additionalCharges: List<com.mavo.app.data.AdditionalCharge>,
    taxableAmount: Double,
    cgst: Double,
    sgst: Double,
    igst: Double,
    netAmount: Double,
    selectedType: String,
    narration: String
) {
    val voucherTitle = when {
        selectedType.equals("PROFORMA", ignoreCase = true) || selectedType.equals("PRO_FORMA_INVOICE", ignoreCase = true) -> "PROFORMA INVOICE"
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

    val dateFormat = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH)
    val dateStr = dateFormat.format(java.util.Date(voucherDate))

    val totalDiscount = lineItems.sumOf { item ->
        val gross = item.rate * item.qty
        if (item.discountType == "PERCENT") gross * (item.discount / 100.0) else item.discount
    }

    val subtotal = taxableAmount + totalDiscount
    var sideCutoutY by remember { mutableStateOf(0f) }
    var ticketCoordinates by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var spacerCoordinates by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val sideCutoutRadiusPx = with(density) { 9.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }
    val toothWidthPx = with(density) { 14.dp.toPx() }
    val toothDepthPx = with(density) { 10.dp.toPx() }

    val updateCutoutY = {
        val ticket = ticketCoordinates
        val spacer = spacerCoordinates
        if (ticket != null && spacer != null && ticket.isAttached && spacer.isAttached) {
            try {
                val localOffset = ticket.localPositionOf(spacer, Offset(0f, spacer.size.height / 2f))
                val offsetPx = with(density) { 2.dp.toPx() }
                sideCutoutY = localOffset.y + offsetPx
            } catch (e: Exception) {
                // ignore if unattached
            }
        }
    }

    val ticketShape = remember(sideCutoutY, sideCutoutRadiusPx) {
        TicketShape(
            sideCutoutY = sideCutoutY,
            sideCutoutRadiusPx = sideCutoutRadiusPx
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .onGloballyPositioned { coords ->
                ticketCoordinates = coords
                updateCutoutY()
            }
            .graphicsLayer {
                shape = ticketShape
                clip = true
            }
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Black Ticket Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(24.dp)
                            .background(AppColors.success, RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = voucherTitle.uppercase(java.util.Locale.ENGLISH),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.5f))
                    )
                    Text(
                        text = if (voucherNo.isNotBlank()) "#$voucherNo" else "#PI-2026-0012",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            // 2. Customer and Date Grid (Strict alignment)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(14.dp),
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = party?.name ?: "Cash / Walk-in Customer",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.Black.copy(alpha = 0.3f))
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Date",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dateStr,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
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
                    .border(1.dp, Color.Black, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
            ) {
                TableRowLayout(
                    col1 = { Text("#", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black) },
                    col2 = { Text("Item", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black) },
                    col3 = { Text("Qty", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black) },
                    col4 = { Text("Unit Price", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black) },
                    col5 = { Text("Total", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black) },
                    backgroundColor = Color(0xFFF0F0F0)
                )
                HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)

                if (lineItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No items added yet", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    lineItems.forEachIndexed { index, item ->
                        val lineTotal = item.taxableAmount + item.cgstAmount + item.sgstAmount + item.igstAmount
                        TableRowLayout(
                            col1 = { Text("${index + 1}", fontSize = 13.sp, color = Color.Black) },
                            col2 = { Text(item.productName.ifBlank { "Product" }, fontSize = 13.sp, color = Color.Black) },
                            col3 = { Text("${item.qty}", fontSize = 13.sp, color = Color.Black) },
                            col4 = { Text(Utils.formatIndianCurrency(item.rate), fontSize = 13.sp, color = Color.Black) },
                            col5 = { Text(Utils.formatIndianCurrency(lineTotal), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black) }
                        )
                        if (index < lineItems.size - 1) {
                            HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                        }
                    }
                }
            }

            // 4. Financial Breakdown & Net Total
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.Black, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                        Text("Sub Total", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                    Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                        Text(Utils.formatIndianCurrency(subtotal), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                    }
                }

                if (totalDiscount > 0.0) {
                    HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("Discount", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                        Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("−" + Utils.formatIndianCurrency(totalDiscount), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                        }
                    }
                }

                if (cgst > 0.0) {
                    HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("CGST", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                        Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text(Utils.formatIndianCurrency(cgst), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                        }
                    }
                }

                if (sgst > 0.0) {
                    HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("SGST", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                        Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text(Utils.formatIndianCurrency(sgst), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                        }
                    }
                }

                if (igst > 0.0) {
                    HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("IGST", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                        Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                            Text(Utils.formatIndianCurrency(igst), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                        }
                    }
                }

                additionalCharges.forEach { charge ->
                    if (charge.amount > 0.0) {
                        HorizontalDivider(color = Color.Black.copy(alpha = 0.3f), thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                                Text(charge.label.ifBlank { "Other Charge" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.3f)))
                            Box(modifier = Modifier.width(110.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                                Text(Utils.formatIndianCurrency(charge.amount), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.Black, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.goldLight)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Net Total",
                        fontSize = 17.sp,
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
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.5f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }
            }

            // 6. Description Section (Below Tear Line)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Description", fontSize = 12.sp, color = Color(0xFF666666), fontWeight = FontWeight.Medium)
                    Text(
                        text = narration.ifBlank { "Thank you for your business!" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

private suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String =
    suspendCancellableCoroutine { continuation ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                continuation.resume(result.text)
                recognizer.close()
            }
            .addOnFailureListener {
                continuation.resume("")
                recognizer.close()
            }
    }

private suspend fun extractBillText(file: File): String {
    if (!file.exists()) return ""
    val lowerName = file.name.lowercase(Locale.ENGLISH)
    return if (lowerName.endsWith(".pdf")) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        try {
            buildString {
                val totalPages = minOf(renderer.pageCount, 3)
                repeat(totalPages) { index ->
                    val page = renderer.openPage(index)
                    val scale = 2
                    val bitmap = Bitmap.createBitmap(
                        page.width * scale,
                        page.height * scale,
                        Bitmap.Config.ARGB_8888
                    )
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    append(recognizeTextFromBitmap(bitmap))
                    append('\n')
                    page.close()
                }
            }
        } finally {
            renderer.close()
            pfd.close()
        }
    } else {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return ""
        recognizeTextFromBitmap(bitmap)
    }
}

private fun parseBillItemsFromText(text: String): List<ParsedBillItemDraft> {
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

            val qty = numberMatches.firstOrNull()?.takeIf { it.toDoubleOrNull() != null } ?: return@mapNotNull null
            val rate = numberMatches.drop(1).lastOrNull()?.takeIf { it.toDoubleOrNull() != null } ?: return@mapNotNull null
            val hsn = Regex("""\b\d{4,8}\b""").find(normalized)?.value.orEmpty()
            val unit = units.firstOrNull { normalized.uppercase(Locale.ENGLISH).contains(it) } ?: "PCS"
            val cleanedName = normalized
                .replace(hsn, "")
                .replace(qty, "")
                .replace(rate, "")
                .replace(unit, "", ignoreCase = true)
                .replace(Regex("""\s+"""), " ")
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
private fun ParsedBillItemsDialog(
    items: List<ParsedBillItemDraft>,
    onDismiss: () -> Unit,
    onItemsChange: (List<ParsedBillItemDraft>) -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Items found in bill") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Review and confirm. Edit if needed.", fontSize = 12.sp, color = AppColors.textSecondary)
                items.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, AppColors.border)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.included,
                                    onCheckedChange = { checked ->
                                        onItemsChange(items.map {
                                            if (it.id == item.id) it.copy(included = checked) else it
                                        })
                                    }
                                )
                                Text("Include", fontSize = 12.sp, color = AppColors.textSecondary)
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
                                        onItemsChange(items.map { if (it.id == item.id) it.copy(qty = filterDecimalInput(value)) else it })
                                    },
                                    label = "Qty",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                RetailTextField(
                                    value = item.rate,
                                    onValueChange = { value ->
                                        onItemsChange(items.map { if (it.id == item.id) it.copy(rate = filterDecimalInput(value)) else it })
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
                                        onItemsChange(items.map { if (it.id == item.id) it.copy(hsn = value.filter(Char::isDigit)) else it })
                                    },
                                    label = "HSN",
                                    modifier = Modifier.weight(1f)
                                )
                                RetailTextField(
                                    value = item.unit,
                                    onValueChange = { value ->
                                        onItemsChange(items.map { if (it.id == item.id) it.copy(unit = value.uppercase(Locale.ENGLISH)) else it })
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
            TextButton(onClick = onDismiss) { Text("Skip â€” add manually") }
        }
    )
}

@Composable
fun StickyBottomBar(
    selectedType: String,
    saveButtonLabel: String,
    onSaveClick: (shouldPrint: Boolean) -> Unit,
    onSaveDraft: (() -> Unit)? = null
) {
    Surface(
        color = AppColors.cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column {
            HorizontalDivider(color = ScreenBorder)
            if (onSaveDraft != null) {
                TextButton(
                    onClick = onSaveDraft,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Save Draft", color = AppColors.primaryText)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isSaleOrReturn = selectedType == "SALE" || selectedType == "SALE_RETURN"
                if (isSaleOrReturn) {
                    PrimaryButton(
                        label = saveButtonLabel,
                        onClick = { onSaveClick(false) },
                        modifier = Modifier.weight(2f).pressScale().testTag("save_and_exit_button")
                    )
                    SecondaryButton(
                        label = "Print",
                        onClick = { onSaveClick(true) },
                        modifier = Modifier.weight(1f).pressScale().testTag("save_and_print_button")
                    )
                } else {
                    PrimaryButton(
                        label = saveButtonLabel,
                        onClick = { onSaveClick(false) },
                        modifier = Modifier.weight(1f).pressScale().testTag("save_voucher_button")
                    )
                }
            }
        }
    }
}


@Composable
private fun VoucherPrintPreviewSkeleton() {
    LoadingCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .padding(12.dp)
    ) {
        LoadingRoundedPlaceholder(
            modifier = Modifier.fillMaxWidth(),
            height = 28.dp,
            cornerRadius = 8.dp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LoadingText(
                modifier = Modifier.weight(1f),
                height = 16.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            LoadingRoundedPlaceholder(
                width = 96.dp,
                height = 48.dp,
                cornerRadius = 8.dp
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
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
