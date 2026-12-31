package com.mavo.app.ui.screens

import android.app.DatePickerDialog
import android.view.ContextThemeWrapper
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.R
import com.mavo.app.data.AdditionalCharge
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.Party
import com.mavo.app.data.Product
import com.mavo.app.data.ReceiptAllocation
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.VoucherSaveExtras
import com.mavo.app.data.allowedVoucherTypes
import com.mavo.app.data.copyUriToInternalStorage
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.data.isCreditNotePastDeclarationDeadline
import com.mavo.app.data.isServicesBusiness
import com.mavo.app.data.remainingVoucherItems
import com.mavo.app.data.saleInvoiceTitle
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.RestrictedInvoiceWebViewClient
import com.mavo.app.services.configureInvoiceWebView
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.LabeledStepProgress
import com.mavo.app.ui.PrimaryButton
import com.mavo.app.ui.RetailTextField
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.WizardHeader
import com.mavo.app.ui.horizontalFadeEdges
import com.mavo.app.ui.mavoInputColors
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.rememberBoundedListScrollBlocker
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class ParsedBillItemDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val hsn: String,
    val qty: String,
    val unit: String,
    val rate: String,
    val included: Boolean = true
)

internal fun orderedVoucherTypeTiles(
    allowedTypes: Set<String> = com.mavo.app.data.ALL_VOUCHER_TYPES.toSet(),
    saleTitle: String = "Sales Invoice"
): List<VoucherTypeCardData> = listOf(
    VoucherTypeCardData(
        "QUOTATION",
        "Quotation",
        "Create estimate or quote",
        AppIcons.RequestQuote,
        voucherBadgeColor("QUOTATION")
    ),
    VoucherTypeCardData(
        "SALES_ORDER",
        "Sales Order",
        "Confirm customer order",
        AppIcons.ArrowsLeftRight,
        voucherBadgeColor("SALES_ORDER")
    ),
    VoucherTypeCardData(
        "PROFORMA",
        "Proforma Invoice",
        "Draft invoice for approval",
        AppIcons.ClipboardText,
        voucherBadgeColor("PROFORMA")
    ),

    VoucherTypeCardData(
        "DELIVERY_CHALLAN",
        "Delivery Challan",
        "Record goods dispatch",
        AppIcons.Truck,
        voucherBadgeColor("DELIVERY_CHALLAN")
    ),
    VoucherTypeCardData(
        "SALE",
        saleTitle,
        "Record sales to customers",
        AppIcons.ReceiptLong,
        voucherBadgeColor("SALE")
    ),
    VoucherTypeCardData(
        "RECEIPT",
        "Receipt",
        "Receive customer payments",
        AppIcons.Money,
        voucherBadgeColor("RECEIPT")
    ),

    VoucherTypeCardData(
        "CREDIT_NOTE",
        "Credit Note",
        "Issue credit to party",
        AppIcons.Description,
        voucherBadgeColor("CREDIT_NOTE")
    ),
    VoucherTypeCardData(
        "DEBIT_NOTE",
        "Debit Note",
        "Raise debit against party",
        AppIcons.Description,
        voucherBadgeColor("DEBIT_NOTE")
    ),
    VoucherTypeCardData(
        "INCOME",
        "Income",
        "Track incoming funds",
        AppIcons.Money,
        voucherBadgeColor("INCOME")
    ),

    VoucherTypeCardData(
        "EXPENSE",
        "Expense",
        "Record a business expense",
        AppIcons.Items,
        voucherBadgeColor("EXPENSE")
    ),
    VoucherTypeCardData(
        "PAYMENT",
        "Payment",
        "Record outgoing payments",
        AppIcons.Card,
        voucherBadgeColor("PAYMENT")
    ),
    VoucherTypeCardData(
        "PETTY_CASH",
        "Petty Cash",
        "Record small cash expenses",
        AppIcons.Money,
        voucherBadgeColor("PETTY_CASH")
    ),

    VoucherTypeCardData(
        "PURCHASE_ORDER",
        "Purchase Order",
        "Place order with supplier",
        AppIcons.Store,
        voucherBadgeColor("PURCHASE_ORDER")
    ),
    VoucherTypeCardData(
        "GOODS_RECEIPT_NOTE",
        "Goods Receipt Note",
        "Record goods received",
        AppIcons.Items,
        voucherBadgeColor("GOODS_RECEIPT_NOTE")
    ),
    VoucherTypeCardData(
        "PURCHASE",
        "Purchase Invoice",
        "Record purchases from suppliers",
        AppIcons.Store,
        voucherBadgeColor("PURCHASE")
    ),

    VoucherTypeCardData(
        "MATERIAL_NOTE",
        "Material In/Out",
        "Transfer stock between godowns",
        AppIcons.Items,
        voucherBadgeColor("MATERIAL_NOTE")
    ),
    VoucherTypeCardData(
        "REJECTION_NOTE",
        "Rejection In/Out",
        "Record rejected items",
        AppIcons.ArrowsLeftRight,
        voucherBadgeColor("REJECTION_NOTE")
    ),
    VoucherTypeCardData(
        "INQUIRY",
        "Inquiry / RFQ",
        "Request price from supplier",
        AppIcons.RequestQuote,
        voucherBadgeColor("INQUIRY")
    ),

    VoucherTypeCardData(
        "JOURNAL",
        "Journal",
        "Manual ledger adjustment",
        AppIcons.Edit,
        voucherBadgeColor("JOURNAL")
    ),
    VoucherTypeCardData(
        "CONTRA",
        "Contra",
        "Transfer cash / bank funds",
        AppIcons.ArrowsLeftRight,
        voucherBadgeColor("CONTRA")
    )
).filter { it.key in allowedTypes }

internal fun isInterstateSupply(party: Party?, profile: BusinessProfile?): Boolean {
    if (party == null) return false
    val pCode = Utils.resolveIndianStateInfo(party.stateCode.ifBlank { party.state })?.second
        ?: party.stateCode.trim().takeIf { it.isNotEmpty() }
        ?: party.state.trim()
    val bCode = profile?.let {
        Utils.resolveIndianStateInfo(it.stateCode.ifBlank { it.state })?.second
            ?: it.stateCode.trim().takeIf { c -> c.isNotEmpty() }
            ?: it.state.trim()
    }.orEmpty()
    return when {
        pCode.isNotEmpty() && bCode.isNotEmpty() && !pCode.equals(bCode, ignoreCase = true) -> true
        else -> false
    }
}

internal fun requiresPartyForVoucher(type: String, paymentMode: String): Boolean =
    type in setOf(
        "PURCHASE", "PURCHASE_ORDER",
        "GOODS_RECEIPT_NOTE", "SALE_RETURN", "PURCHASE_RETURN",
        "CREDIT_NOTE", "DEBIT_NOTE"
    ) || (type == "SALE" && paymentMode in setOf("CREDIT", "PART PAYMENT"))

private val itemlessVoucherTypes =
    setOf("RECEIPT", "PAYMENT", "INCOME", "EXPENSE", "JOURNAL", "PETTY_CASH", "INQUIRY", "CONTRA")

@Composable
private fun VoucherDateField(
    dateText: String,
    isDateEditing: Boolean,
    onDateEditingChange: (Boolean) -> Unit,
    onDateTextChange: (String) -> Unit,
    onCommitText: () -> Unit,
    onPickDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isDateEditing) {
        val dateFocusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        LaunchedEffect(Unit) { dateFocusRequester.requestFocus() }
        RetailTextField(
            value = dateText,
            onValueChange = onDateTextChange,
            label = "Date",
            placeholder = "dd/MM/yyyy",
            readOnly = false,
            trailingIcon = {
                Icon(
                    AppIcons.Calendar,
                    contentDescription = "Pick date",
                    modifier = Modifier.clickable {
                        onPickDateClick()
                        onDateEditingChange(false)
                        focusManager.clearFocus()
                    }
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    onCommitText()
                    onDateEditingChange(false)
                    focusManager.clearFocus()
                }
            ),
            modifier = modifier,
            fieldModifier = Modifier
                .focusRequester(dateFocusRequester)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused) {
                        onCommitText()
                        onDateEditingChange(false)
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
                    modifier = Modifier.clickable { onPickDateClick() }
                )
            },
            modifier = modifier,
            fieldModifier = Modifier.clickable { onDateEditingChange(true) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NewVoucherScreen(
    viewModel: AppViewModel,
    voucherId: String? = null,
    initialType: String? = null,
    openedFromPicker: Boolean = false,
    onNavigateBack: () -> Unit,
    onNavigateToInvoice: (String) -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val ledgerTotalsState by viewModel.dashboardBalancesUiState.collectAsStateWithLifecycle()
    val ledgerTotals = ledgerTotalsState.valueOrEmpty()
    val ledgerAccounts by viewModel.ledgerAccounts.collectAsStateWithLifecycle()
    val godowns by viewModel.godowns.collectAsStateWithLifecycle()
    val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
    val voucherPrefillRequest by viewModel.voucherPrefillRequest.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isTablet = com.mavo.app.ui.LocalUseTabletScreens.current
    val voucherConfig = LocalConfiguration.current
    val isTabletLandscapeWindow = isTablet &&
            voucherConfig.screenWidthDp > voucherConfig.screenHeightDp

    val coroutineScope = rememberCoroutineScope()
    val isEditMode = !voucherId.isNullOrBlank()

    var step by remember { mutableStateOf(if (voucherId != null || initialType != null) 2 else 1) }
    var formStep by remember { mutableStateOf(1) }

    var selectedType by remember { mutableStateOf(initialType ?: "SALE") }
    var voucherNo by remember { mutableStateOf("") }
    var voucherDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dateText by remember { mutableStateOf(Utils.formatDate(System.currentTimeMillis())) }
    var isDateEditing by remember { mutableStateOf(false) }
    var voucherNoTouched by remember { mutableStateOf(false) }
    var loadedVoucherPartyId by remember { mutableStateOf<String?>(null) }
    var selectedParty by remember { mutableStateOf<Party?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var paymentMode by remember { mutableStateOf("CASH") }
    var financialCategory by remember { mutableStateOf("") }
    var contraFrom by remember { mutableStateOf("Cash") }
    var contraTo by remember { mutableStateOf("Bank") }
    var ewayBillNo by remember { mutableStateOf("") }
    var partialAmountPaidText by remember { mutableStateOf("") }
    var partialPaymentSubmode by remember { mutableStateOf("CASH") }
    var creditDueDateText by remember { mutableStateOf("") }
    var isAdvanceReceipt by remember { mutableStateOf(false) }
    var advanceForText by remember { mutableStateOf("") }
    var narration by remember { mutableStateOf("") }
    val pendingInvoiceChecks = remember { mutableStateMapOf<String, Boolean>() }
    val loadedAllocationsByInvoice = remember { mutableStateMapOf<String, Double>() }
    var returnReason by remember { mutableStateOf("Damaged") }
    var selectedSourceVoucherId by remember { mutableStateOf<String?>(null) }
    var sourceInvoiceSearchQuery by remember { mutableStateOf("") }
    var showReturnInvoiceSheet by remember { mutableStateOf(false) }
    val originalReturnItems = remember { mutableStateMapOf<String, VoucherItem>() }
    val returnQtyTexts = remember { mutableStateMapOf<String, String>() }
    val conversionQtyLimits = remember { mutableStateMapOf<String, Double>() }
    var chequeNo by remember { mutableStateOf("") }
    var chequeDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var bankName by remember { mutableStateOf("") }
    var attachmentUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var attachmentName by remember { mutableStateOf("") }
    var savedAttachmentPath by remember { mutableStateOf<String?>(null) }
    var isCopyingAttachment by remember { mutableStateOf(false) }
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
    var directAmountText by remember { mutableStateOf("") }
    var directAmountTouched by remember { mutableStateOf(false) }
    var gstContextTouched by remember { mutableStateOf(false) }
    val journalRows = remember {
        mutableStateListOf(JournalUiRow(), JournalUiRow())
    }

    val lineItems = remember { mutableStateListOf<VoucherItem>() }
    val additionalCharges = remember { mutableStateListOf<AdditionalCharge>() }
    val chargeRowIds = remember { mutableStateListOf<String>() }
    val chargeAmountTexts = remember { mutableStateMapOf<String, String>() }
    var removingChargeIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun resetDraft() {
        if (!isEditMode) com.mavo.app.services.DraftStore.clear(context)
        voucherNoTouched = false
        loadedVoucherPartyId = null
        selectedParty = null
        paymentMode = "CASH"
        financialCategory = ""
        partialAmountPaidText = ""
        partialPaymentSubmode = "CASH"
        creditDueDateText = ""
        isAdvanceReceipt = false
        advanceForText = ""
        narration = ""
        pendingInvoiceChecks.clear()
        loadedAllocationsByInvoice.clear()
        selectedSourceVoucherId = null
        originalReturnItems.clear()
        returnQtyTexts.clear()
        conversionQtyLimits.clear()
        chequeNo = ""
        bankName = ""
        attachmentUri = null
        attachmentName = ""
        savedAttachmentPath = null
        bankIfsc = ""
        bankAccountHolder = ""
        bankNameDetail = ""
        memoNumber = ""
        branchName = ""
        transportName = ""
        transportVehicle = ""
        transportLrNo = ""
        transportGstin = ""
        transportDestination = ""
        saleReferenceNo = ""
        saleOtherReferences = ""
        financialAmount = 0.0
        directAmountText = ""
        directAmountTouched = false
        gstContextTouched = false
        journalRows.clear()
        journalRows.addAll(listOf(JournalUiRow(), JournalUiRow()))
        lineItems.clear()
        additionalCharges.clear()
        chargeRowIds.clear()
        chargeAmountTexts.clear()
    }

    val isDirty = isEditMode || selectedParty != null || lineItems.isNotEmpty() ||
            narration.isNotBlank() || chequeNo.isNotBlank() || bankName.isNotBlank() ||
            bankIfsc.isNotBlank() || bankAccountHolder.isNotBlank() || bankNameDetail.isNotBlank() ||
            memoNumber.isNotBlank() || branchName.isNotBlank() ||
            transportName.isNotBlank() || transportVehicle.isNotBlank() || transportLrNo.isNotBlank() ||
            transportGstin.isNotBlank() || transportDestination.isNotBlank() ||
            saleReferenceNo.isNotBlank() || saleOtherReferences.isNotBlank() ||
            additionalCharges.isNotEmpty() || attachmentUri != null ||
            partialAmountPaidText.isNotBlank() || creditDueDateText.isNotBlank() ||
            advanceForText.isNotBlank() || isAdvanceReceipt || financialAmount > 0.0 ||
            journalRows.any { it.accountHead.isNotBlank() || it.debitText.isNotBlank() || it.creditText.isNotBlank() }

    var draftSuppressed by remember { mutableStateOf(false) }

    fun isDraftDirty(): Boolean =
        selectedParty != null || lineItems.isNotEmpty() || narration.isNotBlank() ||
                chequeNo.isNotBlank() || bankName.isNotBlank() || bankIfsc.isNotBlank() ||
                bankAccountHolder.isNotBlank() || bankNameDetail.isNotBlank() ||
                memoNumber.isNotBlank() || branchName.isNotBlank() ||
                transportName.isNotBlank() || transportVehicle.isNotBlank() || transportLrNo.isNotBlank() ||
                transportGstin.isNotBlank() || transportDestination.isNotBlank() ||
                saleReferenceNo.isNotBlank() || saleOtherReferences.isNotBlank() ||
                additionalCharges.isNotEmpty() || attachmentUri != null || savedAttachmentPath != null ||
                partialAmountPaidText.isNotBlank() || creditDueDateText.isNotBlank() ||
                advanceForText.isNotBlank() || isAdvanceReceipt || financialAmount > 0.0 ||
                journalRows.any { it.accountHead.isNotBlank() || it.debitText.isNotBlank() || it.creditText.isNotBlank() }

    fun draftSnapshotJson(): String {
        val root = JSONObject()
        root.put("selectedType", selectedType)
        root.put("voucherNo", voucherNo)
        root.put("voucherDate", voucherDate)
        root.put("formStep", formStep)
        root.put("paymentMode", paymentMode)
        root.put("financialCategory", financialCategory)
        root.put("partialAmountPaidText", partialAmountPaidText)
        root.put("partialPaymentSubmode", partialPaymentSubmode)
        root.put("creditDueDateText", creditDueDateText)
        root.put("isAdvanceReceipt", isAdvanceReceipt)
        root.put("advanceForText", advanceForText)
        root.put("narration", narration)
        root.put("returnReason", returnReason)
        root.put("selectedSourceVoucherId", selectedSourceVoucherId ?: "")
        root.put("chequeNo", chequeNo)
        root.put("chequeDate", chequeDate)
        root.put("bankName", bankName)
        root.put("bankIfsc", bankIfsc)
        root.put("bankAccountHolder", bankAccountHolder)
        root.put("bankNameDetail", bankNameDetail)
        root.put("memoNumber", memoNumber)
        root.put("branchName", branchName)
        root.put("transportName", transportName)
        root.put("transportVehicle", transportVehicle)
        root.put("transportLrNo", transportLrNo)
        root.put("transportGstin", transportGstin)
        root.put("transportDestination", transportDestination)
        root.put("saleReferenceNo", saleReferenceNo)
        root.put("saleOtherReferences", saleOtherReferences)
        root.put("financialAmount", financialAmount)
        root.put("directAmountText", directAmountText)
        root.put("partyId", selectedParty?.id ?: "")
        root.put("savedAttachmentPath", savedAttachmentPath ?: "")
        val itemsArray = JSONArray()
        lineItems.forEach { item ->
            itemsArray.put(JSONObject().apply {
                put("id", item.id); put("productId", item.productId)
                put("productName", item.productName); put("hsnCode", item.hsnCode)
                put("qty", item.qty); put("unit", item.unit); put("rate", item.rate)
                put("discount", item.discount); put("discountType", item.discountType)
                put("taxableAmount", item.taxableAmount); put("gstRate", item.gstRate)
                put("cgstAmount", item.cgstAmount); put("sgstAmount", item.sgstAmount)
                put("igstAmount", item.igstAmount); put("totalAmount", item.totalAmount)
                put("financialYearCode", item.financialYearCode)
            })
        }
        root.put("lineItems", itemsArray)
        val chargesArray = JSONArray()
        additionalCharges.forEachIndexed { index, charge ->
            chargesArray.put(JSONObject().apply {
                put("label", charge.label); put("amount", charge.amount)
                put("isTaxable", charge.isTaxable); put("gstRate", charge.gstRate)
                put("gstAmount", charge.gstAmount)
                put("rowId", chargeRowIds.getOrNull(index) ?: "")
                put(
                    "amountText",
                    chargeRowIds.getOrNull(index)?.let { chargeAmountTexts[it] } ?: "")
            })
        }
        root.put("additionalCharges", chargesArray)
        val journalArray = JSONArray()
        journalRows.forEach { row ->
            journalArray.put(JSONObject().apply {
                put("accountHead", row.accountHead); put("debitText", row.debitText)
                put("creditText", row.creditText)
            })
        }
        root.put("journalRows", journalArray)
        val checksObject = JSONObject()
        pendingInvoiceChecks.forEach { (invoiceId, checked) ->
            checksObject.put(
                invoiceId,
                checked
            )
        }
        root.put("pendingInvoiceChecks", checksObject)
        return root.toString()
    }

    LaunchedEffect(Unit) {
        if (isEditMode) return@LaunchedEffect
        val raw = withContext(Dispatchers.IO) { com.mavo.app.services.DraftStore.read(context) }
            ?: return@LaunchedEffect
        runCatching {
            val draft = JSONObject(raw)
            selectedType = draft.optString("selectedType", selectedType)
            voucherNo = draft.optString("voucherNo")
            if (voucherNo.isNotBlank()) voucherNoTouched = true
            voucherDate = draft.optLong("voucherDate", voucherDate)
            dateText = Utils.formatDate(voucherDate)
            formStep = draft.optInt("formStep", 1).coerceIn(1, 3)
            paymentMode = draft.optString("paymentMode", paymentMode)
            financialCategory = draft.optString("financialCategory")
            partialAmountPaidText = draft.optString("partialAmountPaidText")
            partialPaymentSubmode = draft.optString("partialPaymentSubmode", partialPaymentSubmode)
            creditDueDateText = draft.optString("creditDueDateText")
            isAdvanceReceipt = draft.optBoolean("isAdvanceReceipt")
            advanceForText = draft.optString("advanceForText")
            narration = draft.optString("narration")
            returnReason = draft.optString("returnReason", returnReason)
            selectedSourceVoucherId = draft.optString("selectedSourceVoucherId").ifBlank { null }
            chequeNo = draft.optString("chequeNo")
            chequeDate = draft.optLong("chequeDate", chequeDate)
            bankName = draft.optString("bankName")
            bankIfsc = draft.optString("bankIfsc")
            bankAccountHolder = draft.optString("bankAccountHolder")
            bankNameDetail = draft.optString("bankNameDetail")
            memoNumber = draft.optString("memoNumber")
            branchName = draft.optString("branchName")
            transportName = draft.optString("transportName")
            transportVehicle = draft.optString("transportVehicle")
            transportLrNo = draft.optString("transportLrNo")
            transportGstin = draft.optString("transportGstin")
            transportDestination = draft.optString("transportDestination")
            saleReferenceNo = draft.optString("saleReferenceNo")
            saleOtherReferences = draft.optString("saleOtherReferences")
            financialAmount = draft.optDouble("financialAmount", 0.0)
            directAmountText = draft.optString("directAmountText")
            loadedVoucherPartyId = draft.optString("partyId").ifBlank { null }
            savedAttachmentPath = draft.optString("savedAttachmentPath").ifBlank { null }
            attachmentName = savedAttachmentPath?.let {
                com.mavo.app.data.storage.EncryptedFileVault.displayName(it)
            }.orEmpty()
            val itemsArray = draft.optJSONArray("lineItems")
            if (itemsArray != null) {
                lineItems.clear()
                for (i in 0 until itemsArray.length()) {
                    val item = itemsArray.optJSONObject(i) ?: continue
                    lineItems.add(
                        VoucherItem(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            voucherId = "",
                            productId = item.optString("productId"),
                            productName = item.optString("productName"),
                            hsnCode = item.optString("hsnCode"),
                            qty = item.optDouble("qty"),
                            unit = item.optString("unit"),
                            rate = item.optDouble("rate"),
                            discount = item.optDouble("discount"),
                            discountType = item.optString("discountType", "PERCENT"),
                            taxableAmount = item.optDouble("taxableAmount"),
                            gstRate = item.optDouble("gstRate"),
                            cgstAmount = item.optDouble("cgstAmount"),
                            sgstAmount = item.optDouble("sgstAmount"),
                            igstAmount = item.optDouble("igstAmount"),
                            totalAmount = item.optDouble("totalAmount"),
                            financialYearCode = item.optString(
                                "financialYearCode",
                                com.mavo.app.data.FinancialYearUtils.currentFinancialYearCode()
                            )
                        )
                    )
                }
            }
            val chargesArray = draft.optJSONArray("additionalCharges")
            if (chargesArray != null) {
                additionalCharges.clear(); chargeRowIds.clear(); chargeAmountTexts.clear()
                for (i in 0 until chargesArray.length()) {
                    val charge = chargesArray.optJSONObject(i) ?: continue
                    additionalCharges.add(
                        AdditionalCharge(
                            label = charge.optString("label"),
                            amount = charge.optDouble("amount"),
                            isTaxable = charge.optBoolean("isTaxable"),
                            gstRate = charge.optDouble("gstRate"),
                            gstAmount = charge.optDouble("gstAmount")
                        )
                    )
                    val rowId = charge.optString("rowId").ifBlank { UUID.randomUUID().toString() }
                    chargeRowIds.add(rowId)
                    chargeAmountTexts[rowId] = charge.optString("amountText")
                }
            }
            val journalArray = draft.optJSONArray("journalRows")
            if (journalArray != null && journalArray.length() > 0) {
                journalRows.clear()
                for (i in 0 until journalArray.length()) {
                    val row = journalArray.optJSONObject(i) ?: continue
                    journalRows.add(
                        JournalUiRow(
                            accountHead = row.optString("accountHead"),
                            debitText = row.optString("debitText"),
                            creditText = row.optString("creditText")
                        )
                    )
                }
            }
            val checksObject = draft.optJSONObject("pendingInvoiceChecks")
            if (checksObject != null) {
                pendingInvoiceChecks.clear()
                checksObject.keys().forEach { invoiceId ->
                    pendingInvoiceChecks[invoiceId] = checksObject.optBoolean(invoiceId)
                }
            }
            step = 2
        }
    }

    LaunchedEffect(isEditMode) {
        if (isEditMode) return@LaunchedEffect
        var lastWritten: String? = null
        while (true) {
            delay(5_000)
            if (draftSuppressed || !isDraftDirty()) continue
            val snapshot = runCatching { draftSnapshotJson() }.getOrNull() ?: continue
            if (snapshot == lastWritten) continue
            lastWritten = snapshot
            withContext(Dispatchers.IO) {
                runCatching { com.mavo.app.services.DraftStore.write(context, snapshot) }
            }
        }
    }

    val draftLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(draftLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE && !isEditMode && !draftSuppressed && isDraftDirty()) {
                val snapshot = runCatching { draftSnapshotJson() }.getOrNull()
                if (snapshot != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        runCatching { com.mavo.app.services.DraftStore.write(context, snapshot) }
                    }
                }
            }
        }
        draftLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { draftLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(voucherId) {
        if (!voucherId.isNullOrBlank()) {
            val voucher = viewModel.getVoucherByIdSync(voucherId)
            if (voucher == null) {
                Toast.makeText(context, "Voucher not found.", Toast.LENGTH_LONG).show()
                onNavigateBack()
                return@LaunchedEffect
            }
            selectedType = voucher.type
            formStep = 1
            voucherNo = voucher.voucherNo
            voucherDate = voucher.date
            dateText = Utils.formatDate(voucher.date)
            loadedVoucherPartyId = voucher.partyId
            selectedParty = parties.find { it.id == voucher.partyId }
            paymentMode = voucher.paymentMode
            financialCategory = voucher.referenceNo.orEmpty()
            financialAmount = voucher.netAmount
            directAmountText = voucher.netAmount.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
            narration = voucher.narration
            chequeNo = voucher.chequeNo.orEmpty()
            chequeDate = voucher.chequeDate ?: voucher.date
            bankName = voucher.bankName.orEmpty()
            savedAttachmentPath = voucher.attachmentPath
            attachmentName = voucher.attachmentPath?.let {
                com.mavo.app.data.storage.EncryptedFileVault.displayName(it)
            }.orEmpty()
            bankIfsc = voucher.bankIfsc.orEmpty()
            bankAccountHolder = voucher.bankAccountHolder.orEmpty()
            bankNameDetail = voucher.bankNameDetail.orEmpty()
            if (voucher.type == "CONTRA") {
                contraFrom = voucher.paymentMode.ifBlank { "Cash" }
                contraTo = voucher.bankNameDetail.orEmpty()
                    .ifBlank { if (contraFrom == "Cash") "Bank" else "Cash" }
            }
            ewayBillNo = voucher.ewayBillNo
            selectedSourceVoucherId = voucher.sourceVoucherId.ifBlank { null }
            memoNumber = voucher.memoNumber.orEmpty()
            branchName = voucher.branchName.orEmpty()
            transportName = voucher.transporterName
            transportVehicle = voucher.vehicleNo
            transportLrNo = voucher.lrNo
            transportGstin = voucher.transportGstin
            transportDestination = voucher.destination
            val extras = viewModel.getVoucherSaveExtras(voucherId)
            partialAmountPaidText =
                extras.partialAmountPaid.takeIf { it > 0.0 }?.toString().orEmpty()
            partialPaymentSubmode =
                extras.partialPaymentSubmode.ifBlank { partialPaymentSubmode }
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
            if (voucher.sourceVoucherId.isNotBlank()) {
                val sourceItems =
                    viewModel.getItemsForVoucher(voucher.sourceVoucherId).firstOrNull().orEmpty()
                val previousLinkedItems = vouchers
                    .filter { it.sourceVoucherId == voucher.sourceVoucherId && it.id != voucher.id }
                    .flatMap { linked ->
                        viewModel.getItemsForVoucher(linked.id).firstOrNull().orEmpty()
                    }
                remainingVoucherItems(sourceItems, previousLinkedItems).forEach { available ->
                    conversionQtyLimits[available.sourceItemId] = available.qty
                }
            }
            if (voucher.type == "RECEIPT" || voucher.type == "PAYMENT") {
                val existingAllocs = viewModel.getAllocationsForReceiptSync(voucherId)
                pendingInvoiceChecks.clear()
                loadedAllocationsByInvoice.clear()
                existingAllocs.forEach { alloc ->
                    pendingInvoiceChecks[alloc.invoiceId] = true
                    loadedAllocationsByInvoice[alloc.invoiceId] = alloc.allocatedAmount
                }
            }
            if (voucher.type == "SALE_RETURN" || voucher.type == "PURCHASE_RETURN") {
                returnReason = voucher.narration.ifBlank { returnReason }
                val sourceType = if (voucher.type == "SALE_RETURN") "SALE" else "PURCHASE"
                val sourceRef = saleReferenceNo.ifBlank { voucher.referenceNo }
                val sourceVoucher =
                    vouchers.firstOrNull {
                        it.type == sourceType &&
                                it.voucherNo.equals(sourceRef, ignoreCase = true)
                    } ?: vouchers.firstOrNull {
                        it.voucherNo.equals(sourceRef, ignoreCase = true)
                    }
                if (sourceVoucher != null) {
                    selectedSourceVoucherId = sourceVoucher.id
                    saleReferenceNo = sourceVoucher.voucherNo
                    val sourceItems =
                        viewModel.getItemsForVoucher(sourceVoucher.id).firstOrNull().orEmpty()
                    val alreadyReturnedBySourceItem = mutableMapOf<String, Double>()
                    val legacyReturnedByProduct = mutableMapOf<String, Double>()
                    vouchers.filter {
                        it.type == voucher.type && it.status == "POSTED" &&
                                it.id != voucher.id && it.sourceVoucherId == sourceVoucher.id
                    }.forEach { ret ->
                        viewModel.getItemsForVoucher(ret.id).firstOrNull().orEmpty().forEach { ri ->
                            if (ri.sourceItemId.isNotBlank()) {
                                alreadyReturnedBySourceItem[ri.sourceItemId] =
                                    (alreadyReturnedBySourceItem[ri.sourceItemId] ?: 0.0) + ri.qty
                            } else {
                                val legacyKey = ri.productId.ifBlank { ri.productName }
                                legacyReturnedByProduct[legacyKey] =
                                    (legacyReturnedByProduct[legacyKey] ?: 0.0) + ri.qty
                            }
                        }
                    }
                    val loadedItems = lineItems.toList()
                    sourceItems.forEach { src ->
                        val loaded = loadedItems.firstOrNull {
                            it.sourceItemId == src.id || it.productId == src.productId && it.productName == src.productName
                        } ?: return@forEach
                        val legacyKey = src.productId.ifBlank { src.productName }
                        val alreadyReturned = alreadyReturnedBySourceItem[src.id]
                            ?: legacyReturnedByProduct[legacyKey]
                            ?: 0.0
                        val maxReturnable = (src.qty - alreadyReturned).coerceAtLeast(0.0)
                        val returnQty = loaded.qty.coerceAtMost(maxReturnable)
                        val sourceRatio = if (src.qty <= 0.0) 0.0 else maxReturnable / src.qty
                        val returnRatio = if (src.qty <= 0.0) 0.0 else returnQty / src.qty
                        originalReturnItems[loaded.id] = src.copy(
                            id = loaded.id,
                            qty = maxReturnable,
                            taxableAmount = src.taxableAmount * sourceRatio,
                            cgstAmount = src.cgstAmount * sourceRatio,
                            sgstAmount = src.sgstAmount * sourceRatio,
                            igstAmount = src.igstAmount * sourceRatio,
                            totalAmount = src.totalAmount * sourceRatio
                        )
                        val loadedIndex = lineItems.indexOfFirst { it.id == loaded.id }
                        if (loadedIndex >= 0) lineItems[loadedIndex] = loaded.copy(
                            sourceItemId = src.id,
                            qty = returnQty,
                            taxableAmount = src.taxableAmount * returnRatio,
                            cgstAmount = src.cgstAmount * returnRatio,
                            sgstAmount = src.sgstAmount * returnRatio,
                            igstAmount = src.igstAmount * returnRatio,
                            totalAmount = src.totalAmount * returnRatio
                        )
                        returnQtyTexts[loaded.id] = Utils.formatQtyCompact(returnQty)
                    }
                } else {
                    selectedSourceVoucherId = sourceRef.ifBlank { voucher.id }
                    lineItems.forEach { item ->
                        originalReturnItems[item.id] = item
                        returnQtyTexts[item.id] = Utils.formatQtyCompact(item.qty)
                    }
                }
            }
            if (voucher.type == "JOURNAL") {
                val lines = viewModel.getJournalLinesForVoucher(voucherId)
                journalRows.clear()
                journalRows.addAll(
                    lines.map {
                        JournalUiRow(
                            accountHead = it.accountHead,
                            debitText = it.debit.takeIf { amount -> amount > 0.0 }?.toString()
                                .orEmpty(),
                            creditText = it.credit.takeIf { amount -> amount > 0.0 }?.toString()
                                .orEmpty()
                        )
                    }.ifEmpty { listOf(JournalUiRow(), JournalUiRow()) }
                )
            }
            additionalCharges.clear()
            chargeRowIds.clear()
            chargeAmountTexts.clear()
            InvoiceGenerator.parseAdditionalCharges(voucher.additionalChargesJson).forEach { c ->
                val rowId = UUID.randomUUID().toString()
                additionalCharges.add(c)
                chargeRowIds.add(rowId)
                chargeAmountTexts[rowId] = if (c.amount == 0.0) "" else c.amount.toString()
            }
        }
    }

    LaunchedEffect(parties, loadedVoucherPartyId) {
        val targetId = loadedVoucherPartyId
        if (!targetId.isNullOrBlank() && selectedParty == null) {
            selectedParty = parties.find { it.id == targetId }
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

    val hasGst = remember(profile, selectedType) {
        !profile?.gstin.isNullOrBlank() &&
                !(profile?.compositionScheme == true && selectedType in setOf(
                    "SALE",
                    "SALE_RETURN",
                    "CREDIT_NOTE"
                ))
    }
    var globalGstEnabled by remember { mutableStateOf(false) }
    var globalGstRate by remember { mutableStateOf(18.0) }
    var showQuickAddPartyDialog by remember { mutableStateOf(false) }
    var showQuickAddProductDialog by remember { mutableStateOf(false) }
    var pendingSelectedProduct by remember { mutableStateOf<Product?>(null) }
    var showItemEntrySheet by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var showStockReportSheet by remember { mutableStateOf(false) }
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
                gstContextTouched = true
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
                editingItemIndex = null
                showItemEntrySheet = true
            }
        }
    }

    var showUpiPaymentDialog by remember { mutableStateOf(false) }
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
            if (navigateBackAfterPdfSave) {
                navigateBackAfterPdfSave = false
                onNavigateBack()
            }
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            runCatching {
                com.mavo.app.services.ExportStorageManager.writeFileToUri(context, sourceFile, uri)
                Toast.makeText(
                    context,
                    "Invoice saved successfully",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    it.message ?: "Failed to save PDF",
                    Toast.LENGTH_LONG
                ).show()
            }
            if (navigateBackAfterPdfSave) {
                navigateBackAfterPdfSave = false
                onNavigateBack()
            }
        }
    }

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

    var showPartyPickerSheet by remember { mutableStateOf(false) }
    var partySearchQuery by remember { mutableStateOf("") }

    val isFinancialVoucher =
        selectedType == "INCOME" || selectedType == "EXPENSE" || selectedType == "CONTRA"
    val taxableAmount = remember(isFinancialVoucher) {
        derivedStateOf {
            if (isFinancialVoucher) financialAmount else lineItems.sumOf { it.taxableAmount }
        }
    }
    val cgst = remember { derivedStateOf { lineItems.sumOf { it.cgstAmount } } }
    val sgst = remember { derivedStateOf { lineItems.sumOf { it.sgstAmount } } }
    val igst = remember { derivedStateOf { lineItems.sumOf { it.igstAmount } } }
    val additionalChargesTotal =
        remember { derivedStateOf { additionalCharges.sumOf { it.amount } } }
    val rawTotal = remember(taxableAmount, cgst, sgst, igst, additionalChargesTotal) {
        derivedStateOf { taxableAmount.value + cgst.value + sgst.value + igst.value + additionalChargesTotal.value }
    }
    val netAmount = remember(isFinancialVoucher, rawTotal) {
        derivedStateOf {
            if (isFinancialVoucher) rawTotal.value else Math.round(rawTotal.value).toDouble()
        }
    }
    val roundOff = remember(isFinancialVoucher, netAmount, rawTotal) {
        derivedStateOf { if (isFinancialVoucher) 0.0 else netAmount.value - rawTotal.value }
    }

    val isInterstate = remember(selectedParty, profile) {
        isInterstateSupply(selectedParty, profile)
    }
    val isCustomerVoucher =
        selectedType in setOf("SALE", "RECEIPT", "SALE_RETURN", "SALES_ORDER", "PROFORMA")
    val needsPartyForVoucher = requiresPartyForVoucher(selectedType, paymentMode)
    val pagerState =
        rememberPagerState(initialPage = (formStep - 1).coerceIn(0, 2), pageCount = { 3 })
    LaunchedEffect(formStep) {
        pagerState.scrollToPage((formStep - 1).coerceIn(0, 2))
    }

    LaunchedEffect(pagerState.currentPage) {
        formStep = pagerState.currentPage + 1
    }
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
    val partyBalanceMap = remember(visibleParties, ledgerTotals) {
        val totalsByParty = ledgerTotals
            .filter { it.partyId != null }
            .groupBy { it.partyId!! }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        visibleParties.associate { party ->
            val openingSign = if (party.balanceType == "CR") -1 else 1
            val runningBalance = totalsByParty[party.id] ?: 0.0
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

    fun setDirectAmount(amount: Double, updateText: Boolean = true) {
        if (updateText) {
            directAmountText = if (amount <= 0.0) "" else {
                if (amount % 1.0 == 0.0) amount.toLong()
                    .toString() else java.math.BigDecimal.valueOf(amount).stripTrailingZeros()
                    .toPlainString()
            }
        }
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
        val expectedReturnType = if (invoice.type == "SALE") "SALE_RETURN" else "PURCHASE_RETURN"
        val priorReturns = vouchers.filter {
            it.type == expectedReturnType &&
                    it.status == "POSTED" &&
                    it.id != voucherId &&
                    it.partyId == invoice.partyId &&
                    (it.sourceVoucherId == invoice.id || it.referenceNo == invoice.voucherNo)
        }
        val alreadyReturnedBySourceItem = mutableMapOf<String, Double>()
        val legacyReturnedByProduct = mutableMapOf<String, Double>()
        for (ret in priorReturns) {
            val retItems = viewModel.getItemsForVoucher(ret.id).firstOrNull().orEmpty()
            retItems.forEach { ri ->
                if (ri.sourceItemId.isNotBlank()) {
                    alreadyReturnedBySourceItem[ri.sourceItemId] =
                        (alreadyReturnedBySourceItem[ri.sourceItemId] ?: 0.0) + ri.qty
                } else {
                    val pKey = ri.productId.ifBlank { ri.productName }
                    legacyReturnedByProduct[pKey] = (legacyReturnedByProduct[pKey] ?: 0.0) + ri.qty
                }
            }
        }
        selectedSourceVoucherId = invoice.id
        saleReferenceNo = invoice.voucherNo
        if (invoice.paymentMode in setOf("CREDIT", "PART PAYMENT")) {
            paymentMode = "CREDIT"
        }
        selectedParty = parties.find { it.id == invoice.partyId }
        originalReturnItems.clear()
        returnQtyTexts.clear()
        lineItems.clear()
        additionalCharges.clear()
        chargeRowIds.clear()
        chargeAmountTexts.clear()
        sourceItems.forEach { sourceItem ->
            val pKey = sourceItem.productId.ifBlank { sourceItem.productName }
            val alreadyReturned = alreadyReturnedBySourceItem[sourceItem.id]
                ?: legacyReturnedByProduct[pKey]
                ?: 0.0
            val maxReturnable = (sourceItem.qty - alreadyReturned).coerceAtLeast(0.0)
            val ratio = if (sourceItem.qty <= 0.0) 0.0 else maxReturnable / sourceItem.qty
            val returnItemId = UUID.randomUUID().toString()
            val clampedSource = sourceItem.copy(
                id = returnItemId,
                voucherId = "",
                sourceItemId = sourceItem.id,
                qty = maxReturnable,
                taxableAmount = sourceItem.taxableAmount * ratio,
                cgstAmount = sourceItem.cgstAmount * ratio,
                sgstAmount = sourceItem.sgstAmount * ratio,
                igstAmount = sourceItem.igstAmount * ratio,
                totalAmount = sourceItem.totalAmount * ratio
            )
            if (maxReturnable > 0.0) {
                originalReturnItems[returnItemId] = clampedSource
                returnQtyTexts[returnItemId] = Utils.formatQtyCompact(maxReturnable)
                lineItems.add(clampedSource)
            }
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
                                loadedAllocationsByInvoice.containsKey(it.id))
            }.sortedBy { it.date }
        }
    }
    val checkedInvoicesTotal by remember(pendingInvoices) {
        derivedStateOf {
            pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }
                .sumOf { it.outstandingAmount }
        }
    }
    val returnInvoiceType = when (selectedType) {
        "SALE_RETURN" -> "SALE"
        "PURCHASE_RETURN" -> "PURCHASE"
        else -> ""
    }
    val partyNameById = remember(parties) { parties.associate { it.id to it.name } }
    val returnSourceInvoices =
        remember(returnInvoiceType, vouchers, partyNameById, sourceInvoiceSearchQuery) {
            if (returnInvoiceType.isBlank()) {
                emptyList()
            } else {
                vouchers.filter { it.type == returnInvoiceType && it.status == "POSTED" }
                    .filter { invoice ->
                        if (sourceInvoiceSearchQuery.isBlank()) true else {
                            val partyName = partyNameById[invoice.partyId].orEmpty()
                            invoice.voucherNo.contains(
                                sourceInvoiceSearchQuery,
                                ignoreCase = true
                            ) ||
                                    partyName.contains(sourceInvoiceSearchQuery, ignoreCase = true)
                        }
                    }
                    .sortedByDescending { it.date }
            }
        }

    LaunchedEffect(
        isEditMode,
        selectedType,
        selectedParty?.id,
        pendingInvoices.map { it.id + it.outstandingAmount }) {
        if (!isEditMode && ((selectedType == "RECEIPT" && !isAdvanceReceipt) || selectedType == "PAYMENT")) {
            pendingInvoiceChecks.clear()
            pendingInvoices.forEach { pendingInvoiceChecks[it.id] = true }
            if (selectedParty != null && !directAmountTouched) {
                setDirectAmount(checkedInvoicesTotal)
            }
        }
    }

    LaunchedEffect(
        voucherPrefillRequest,
        parties,
        pendingInvoices.map { it.id + it.outstandingAmount }) {
        val request = voucherPrefillRequest ?: return@LaunchedEffect
        if (request.voucherType == "RECEIPT" || request.voucherType == "PAYMENT") {
            selectedType = request.voucherType
            step = 2
            selectedParty = parties.find { it.id == request.partyId }
            if (selectedParty != null) {
                pendingInvoiceChecks.clear()
                pendingInvoices.forEach { invoice ->
                    pendingInvoiceChecks[invoice.id] =
                        request.invoiceId == null || invoice.id == request.invoiceId
                }
                setDirectAmount(
                    request.amount
                        ?: pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }
                            .sumOf { it.outstandingAmount })
            }
            viewModel.setVoucherPrefillRequest(null)
        } else if (request.voucherType in setOf(
                "SALE",
                "PURCHASE"
            ) && !request.sourceVoucherId.isNullOrBlank()
        ) {
            val sourceVoucher = vouchers.find { it.id == request.sourceVoucherId }
            if (sourceVoucher != null) {
                selectedType = request.voucherType
                step = 2
                selectedSourceVoucherId = sourceVoucher.id
                saleReferenceNo = sourceVoucher.voucherNo
                selectedParty = parties.find { it.id == sourceVoucher.partyId }
                lineItems.clear()
                conversionQtyLimits.clear()
                val sourceItems =
                    viewModel.getItemsForVoucher(sourceVoucher.id).firstOrNull().orEmpty()
                val alreadyConvertedItems = vouchers
                    .filter { it.sourceVoucherId == sourceVoucher.id && it.id != voucherId }
                    .flatMap { linkedVoucher ->
                        viewModel.getItemsForVoucher(linkedVoucher.id).firstOrNull().orEmpty()
                    }
                val availableItems = remainingVoucherItems(sourceItems, alreadyConvertedItems)
                lineItems.addAll(availableItems)
                availableItems.forEach { available ->
                    conversionQtyLimits[available.sourceItemId] = available.qty
                }
                additionalCharges.clear()
                if (sourceVoucher.type == "QUOTATION") {
                    paymentMode = "CREDIT"
                }
            }
            viewModel.setVoucherPrefillRequest(null)
        } else if (request.voucherType == "PURCHASE" && request.sourceVoucherId.isNullOrBlank()) {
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

    LaunchedEffect(isInterstate, hasGst) {
        if (isEditMode && !gstContextTouched) return@LaunchedEffect
        if (selectedType !in itemlessVoucherTypes) {
            for (i in lineItems.indices) {
                lineItems[i] = applyGstToItem(lineItems[i], lineItems[i].gstRate)
            }
        }
    }

    fun applyGlobalGstToAll() {
        for (i in lineItems.indices) {
            lineItems[i] = applyGstToItem(lineItems[i], globalGstRate)
        }
    }

    var saveTheVoucher: (Boolean, Boolean) -> Unit = { _, _ -> }

    fun isLateCreditNote(): Boolean {
        if (selectedType != "CREDIT_NOTE") return false
        val source = selectedSourceVoucherId?.let { id -> vouchers.firstOrNull { it.id == id } }
            ?: vouchers.firstOrNull {
                it.type == "SALE" && it.voucherNo.equals(saleReferenceNo.trim(), ignoreCase = true)
            }
        return source != null && isCreditNotePastDeclarationDeadline(source.date, voucherDate)
    }

    fun postValidatedVoucher() {
        val isSaleOrReturn = selectedType == "SALE" || selectedType == "SALE_RETURN"
        if (saveShouldPrint && paymentMode == "UPI" && isSaleOrReturn) {
            showUpiPaymentDialog = true
        } else {
            saveTheVoucher(saveShouldPrint, false)
        }
    }

    val validateAndSave: (Boolean) -> Unit = { shouldPrint ->
        if (isCopyingAttachment) {
            Toast.makeText(
                context,
                "Please wait for the attachment to finish copying",
                Toast.LENGTH_LONG
            ).show()
        } else if (isSaving) {
        } else if (selectedType == "JOURNAL") {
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
                Toast.makeText(
                    context,
                    "Cannot save: Voucher Number is missing",
                    Toast.LENGTH_LONG
                ).show()
            } else if (hasInvalidRows) {
                Toast.makeText(
                    context,
                    "Each journal row needs an account and one amount.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (!hasValidRows) {
                Toast.makeText(
                    context,
                    "Add at least two journal rows.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (totalDr <= 0.0 || totalCr <= 0.0 || kotlin.math.abs(totalDr - totalCr) > 0.005) {
                Toast.makeText(
                    context,
                    "Total DR must equal total CR.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                saveShouldPrint = false
                postValidatedVoucher()
            }
        } else {
            val isBill = selectedType !in itemlessVoucherTypes
            if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && selectedSourceVoucherId == null) {
                Toast.makeText(
                    context,
                    "Cannot save: Select the original invoice first.",
                    Toast.LENGTH_LONG
                ).show()
            } else if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && lineItems.none { it.qty > 0.0 }) {
                Toast.makeText(
                    context,
                    "Cannot save: Keep at least one return quantity above zero.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (isBill && lineItems.isEmpty()) {
                Toast.makeText(
                    context,
                    "Cannot save: Add at least 1 item",
                    Toast.LENGTH_LONG
                ).show()
            } else if (isBill && selectedType !in setOf("SALE_RETURN", "PURCHASE_RETURN") &&
                lineItems.any { it.qty <= 0.0 || it.rate <= 0.0 }
            ) {
                Toast.makeText(
                    context,
                    "Cannot save: Every item needs quantity and rate above zero",
                    Toast.LENGTH_LONG
                ).show()
            } else if (netAmount.value <= 0.0) {
                Toast.makeText(
                    context,
                    "Cannot save: Total amount must be greater than zero",
                    Toast.LENGTH_LONG
                ).show()
            } else if (selectedType in setOf("INCOME", "EXPENSE") && financialCategory.isBlank()) {
                Toast.makeText(
                    context,
                    "Choose a category before posting.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (selectedType in setOf(
                    "CREDIT_NOTE",
                    "DEBIT_NOTE"
                ) && saleReferenceNo.isBlank()
            ) {
                Toast.makeText(
                    context,
                    "Enter the original invoice number in References.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (selectedType == "CONTRA" && contraFrom.equals(contraTo, ignoreCase = true)) {
                Toast.makeText(
                    context,
                    "Cannot save: Transfer from and to accounts must differ.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (selectedType == "SALE" && paymentMode == "PART PAYMENT" && (partialAmountPaidText.toDoubleOrNull()
                    ?: 0.0) <= 0.0
            ) {
                Toast.makeText(
                    context,
                    "Cannot save: Enter part payment amount.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (selectedType == "SALE" && paymentMode == "PART PAYMENT" && (partialAmountPaidText.toDoubleOrNull()
                    ?: 0.0) >= netAmount.value
            ) {
                Toast.makeText(
                    context,
                    "Cannot save: Part payment must be less than net total.",
                    Toast.LENGTH_LONG
                ).show()
            } else if (paymentMode == "CHEQUE" && (chequeNo.isBlank() || bankName.isBlank())) {
                Toast.makeText(
                    context,
                    "Cannot save: Main Cheque details are missing",
                    Toast.LENGTH_LONG
                ).show()
            } else if (voucherNo.trim().isBlank()) {
                Toast.makeText(
                    context,
                    "Cannot save: Voucher Number is missing",
                    Toast.LENGTH_LONG
                ).show()
            } else if (needsPartyForVoucher && selectedParty == null) {
                Toast.makeText(
                    context,
                    "Cannot save: Party is required for this voucher type",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                saveShouldPrint = shouldPrint
                postValidatedVoucher()
            }
        }
    }

    saveTheVoucher = { shouldPrint, saveAsDraft ->
        if (isSaving) {
        } else if (selectedType == "JOURNAL") {
            isSaving = true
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
                lines = lines,
                onSuccess = {
                    isSaving = false
                    draftSuppressed = true
                    com.mavo.app.services.DraftStore.clear(context)
                    onNavigateBack()
                },
                onError = { error ->
                    isSaving = false
                    Toast.makeText(
                        context,
                        error.message ?: "Failed to save journal entry",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        } else {
            isSaving = true
            val finalId = voucherId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val finalLineItems =
                if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                    lineItems.filter { it.qty > 0.0 }
                } else {
                    lineItems.toList()
                }
            val finalAdditionalCharges =
                if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                    emptyList()
                } else {
                    additionalCharges.toList()
                }
            val partialAmountPaid = (partialAmountPaidText.toDoubleOrNull() ?: 0.0)
                .coerceIn(0.0, netAmount.value)
            val remainingCreditAmount = when {
                selectedType == "SALE" && paymentMode == "PART PAYMENT" -> (netAmount.value - partialAmountPaid).coerceAtLeast(
                    0.0
                )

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
                additionalChargesJson = InvoiceGenerator.additionalChargesToJson(
                    finalAdditionalCharges
                ),
                transporterName = transportName,
                lrNo = transportLrNo,
                vehicleNo = transportVehicle,
                transportGstin = transportGstin,
                destination = transportDestination,
                referenceNo = when (selectedType) {
                    "INCOME", "EXPENSE" -> financialCategory
                    "SALE", "PURCHASE", "RECEIPT", "PAYMENT", "SALE_RETURN", "PURCHASE_RETURN", "CREDIT_NOTE", "DEBIT_NOTE" -> saleReferenceNo
                    else -> ""
                },
                paymentMode = if (selectedType == "CONTRA") contraFrom else paymentMode,
                ewayBillNo = ewayBillNo.trim(),
                sourceVoucherId = selectedSourceVoucherId.orEmpty().ifBlank {
                    when (selectedType) {
                        "CREDIT_NOTE" -> vouchers.firstOrNull {
                            it.type == "SALE" && it.voucherNo.equals(
                                saleReferenceNo.trim(),
                                ignoreCase = true
                            )
                        }?.id.orEmpty()

                        "DEBIT_NOTE" -> vouchers.firstOrNull {
                            it.type == "PURCHASE" && it.voucherNo.equals(
                                saleReferenceNo.trim(),
                                ignoreCase = true
                            )
                        }?.id.orEmpty()

                        else -> ""
                    }
                },
                chequeNo = if (paymentMode == "CHEQUE") chequeNo else null,
                chequeDate = if (paymentMode == "CHEQUE") chequeDate else null,
                bankName = if (paymentMode == "CHEQUE") bankName else null,
                isIgst = isInterstate,
                documentType = if (selectedType == "PROFORMA") "PROFORMA" else "",
                status = when {
                    saveAsDraft -> "DRAFT"
                    selectedType in setOf(
                        "QUOTATION",
                        "DELIVERY_CHALLAN",
                        "SALES_ORDER",
                        "PURCHASE_ORDER",
                        "INQUIRY"
                    ) -> "DRAFT"

                    else -> "POSTED"
                },
                receiptImagePath = null,
                attachmentPath = savedAttachmentPath,
                bankIfsc = if (paymentMode == "BANK") bankIfsc else null,
                bankAccountHolder = if (paymentMode == "BANK") bankAccountHolder else null,
                bankNameDetail = if (selectedType == "CONTRA") contraTo else if (paymentMode == "BANK" || paymentMode == "UPI") bankNameDetail else null,
                memoNumber = if (paymentMode == "CHEQUE") memoNumber else null,
                branchName = if (paymentMode == "BANK" || paymentMode == "CHEQUE") branchName else null,
                outstandingAmount = when {
                    selectedType == "SALE" && (paymentMode == "CREDIT" || paymentMode == "PART PAYMENT") -> remainingCreditAmount
                    selectedType == "PURCHASE" && selectedParty != null -> netAmount.value
                    selectedType == "GOODS_RECEIPT_NOTE" && selectedParty != null -> netAmount.value
                    else -> 0.0
                }
            )
            val intendedAllocations =
                if (selectedType in setOf("RECEIPT", "PAYMENT") && !saveAsDraft) {
                    var remainingAllocation = netAmount.value
                    pendingInvoices.filter { invoice ->
                        val check = pendingInvoiceChecks[invoice.id]
                        check == true || (!isEditMode && check != false)
                    }.mapNotNull { invoice ->
                        val amount = loadedAllocationsByInvoice[invoice.id]
                            ?: minOf(remainingAllocation, invoice.outstandingAmount)
                        if (amount > 0.005) {
                            remainingAllocation -= amount
                            ReceiptAllocation(
                                id = UUID.randomUUID().toString(),
                                receiptId = finalId,
                                invoiceId = invoice.id,
                                allocatedAmount = amount,
                                createdAt = System.currentTimeMillis()
                            )
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }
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
                ),
                allocations = intendedAllocations,
                onSuccess = {
                    isSaving = false
                    draftSuppressed = true
                    com.mavo.app.services.DraftStore.clear(context)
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
                        if (selectedType in setOf(
                                "SALE",
                                "PURCHASE",
                                "RECEIPT",
                                "PAYMENT",
                                "PROFORMA",
                                "SALES_ORDER",
                                "PURCHASE_ORDER"
                            )
                        ) {
                            viewModel.syncSaleVoucherReferenceFields(
                                finalId,
                                saleReferenceNo,
                                saleOtherReferences
                            )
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
                },
                onError = { error ->
                    isSaving = false
                    Toast.makeText(
                        context,
                        error.message ?: "Failed to save voucher",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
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
                                        val pdfFile =
                                            InvoiceGenerator.renderBundleToPdf(context, bundle)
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
        val allowedTypeKeys = remember(profile?.businessType, profile?.sellingType) {
            profile.allowedVoucherTypes()
        }
        val saleTitle = profile.saleInvoiceTitle()
        val typeTiles = remember(searchQuery, allowedTypeKeys, saleTitle) {
            if (searchQuery.isBlank()) orderedVoucherTypeTiles(allowedTypeKeys, saleTitle)
            else {
                val q = searchQuery.lowercase().trim()
                orderedVoucherTypeTiles(allowedTypeKeys, saleTitle).filter {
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
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        "Create new entries",
                        fontSize = if (isTablet) 25.sp else 20.sp,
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
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (isTablet) 32.dp else 16.dp,
                        vertical = 8.dp
                    )
                ) {
                    SearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search voucher types...",
                        shape = RoundedCornerShape(32.dp)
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
                            fontSize = 13.sp,
                            color = AppColors.textTertiary
                        )
                    }
                } else {
                    val typePickerGridState =
                        androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                    LazyVerticalGrid(
                        state = typePickerGridState,
                        columns = GridCells.Fixed(if (isTablet) 4 else 3),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalFadeEdges(typePickerGridState),
                        contentPadding = PaddingValues(
                            start = if (isTablet) 32.dp else 16.dp,
                            end = if (isTablet) 32.dp else 16.dp,
                            top = 8.dp, bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
                    ) {
                        items(typeTiles.size) { index ->
                            val type = typeTiles[index]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTablet) 152.dp else 108.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .premiumClickable {
                                        if (selectedType != type.key) {
                                            resetDraft()
                                        }
                                        selectedType = type.key
                                        formStep = 1
                                        step = 2
                                    }
                                    .padding(
                                        vertical = if (isTablet) 16.dp else 16.dp,
                                        horizontal = 8.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    type.icon,
                                    contentDescription = type.title,
                                    tint = AppColors.textPrimary,
                                    modifier = Modifier.size(if (isTablet) 38.dp else 24.dp)
                                )
                                Spacer(modifier = Modifier.height(if (isTablet) 16.dp else 8.dp))
                                Text(
                                    type.title,
                                    fontSize = if (isTablet) 16.sp else 13.sp,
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
        if (selectedType == "BILLS_RECEIVABLE") {
            val billsReceivable by viewModel.billsReceivable.collectAsStateWithLifecycle()
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Bills Receivable", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = {
                                if (openedFromPicker) onNavigateBack() else step = 1
                            }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)) {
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
                            IconButton(onClick = {
                                if (openedFromPicker) onNavigateBack() else step = 1
                            }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)) {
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
            BackHandler {
                if (isDirty) showDiscardConfirm = true else onNavigateBack()
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Journal Entry", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = {
                                if (isDirty) showDiscardConfirm = true else onNavigateBack()
                            }) {
                                Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                            }
                        }
                    )
                },
                bottomBar = {
                    StickyBottomBar(
                        selectedType = "JOURNAL",
                        saveButtonLabel = "Update & Post",
                        isSaving = isSaving,
                        onSaveClick = { validateAndSave(false) }
                    )
                }
            ) { innerPadding ->
                val journalFormScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(journalFormScroll)
                        .verticalFadeEdges(journalFormScroll)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Voucher identity",
                        fontSize = 10.sp,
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
                        VoucherDateField(
                            dateText = dateText,
                            isDateEditing = isDateEditing,
                            onDateEditingChange = { isDateEditing = it },
                            onDateTextChange = { newText ->
                                dateText = newText
                                parseShorthandDate(newText)?.let { voucherDate = it }
                            },
                            onCommitText = {
                                val parsed = parseShorthandDate(dateText)
                                if (parsed != null) {
                                    voucherDate = parsed
                                    dateText = Utils.formatDate(parsed)
                                } else {
                                    dateText = Utils.formatDate(voucherDate)
                                }
                            },
                            onPickDateClick = {
                                showDatePicker(voucherDate.toString()) { newDate ->
                                    voucherDate = newDate
                                    dateText = Utils.formatDate(newDate)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RetailTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = "Narration",
                        modifier = Modifier.fillMaxWidth()
                    )
                    JournalLinesEditor(
                        rows = journalRows,
                        accounts = ledgerAccounts
                    )
                }
            }
        } else {
        val listState = rememberLazyListState()
            val financialYearState by viewModel.financialYear.collectAsStateWithLifecycle()
        val fyLabel = profile?.fyLabel?.takeIf { it.isNotBlank() } ?: financialYearState
        val wizardName = when (selectedType) {
            "SALE" -> "Sales"
            "PURCHASE" -> "Purchase"
            "GOODS_RECEIPT_NOTE" -> "GRN"
            "INQUIRY" -> "Inquiry RFQ"
            else -> voucherTypeLabel(selectedType, profile.saleInvoiceTitle())
        }
        val wizardTitle = when {
            formStep == 2 -> "$wizardName · Line items"
            formStep == 3 -> "$wizardName · Review"
            isEditMode -> "Editing voucher"
            else -> "New $wizardName"
        }
        val wizardSubtitle = when {
            formStep == 2 -> if (profile.isServicesBusiness()) "Add services with rate & quantity" else "Add products with rate & quantity"
            formStep == 3 -> "Tax, totals and posting"
            isEditMode -> listOfNotNull(
                voucherNo.trim().takeIf { it.isNotBlank() },
                selectedParty?.name ?: "FY $fyLabel"
            ).joinToString(" · ")

            else -> listOfNotNull(voucherNo.trim().takeIf { it.isNotBlank() }, "FY $fyLabel")
                .joinToString(" · ")
        }
            val useLandscapeTwoPane = isTabletLandscapeWindow
        val hasItemsForPost = selectedType in itemlessVoucherTypes || lineItems.isNotEmpty()
            val canPostLandscape = !isSaving && voucherNo.isNotBlank() &&
                (!needsPartyForVoucher || selectedParty != null) && hasItemsForPost
        val postHintLandscape = when {
            voucherNo.isBlank() -> "Voucher number is required to post"
            needsPartyForVoucher && selectedParty == null -> "Select a party to post"
            !hasItemsForPost -> "Add at least one item to post"
            else -> null
        }
        var formWidthDp by com.mavo.app.ui.rememberDividerWidth(
            "voucher_form_master",
            voucherConfig.screenWidthDp * 0.6f
        )
        val landscapeFormWidthDp = formWidthDp.coerceIn(
            voucherConfig.screenWidthDp * 0.4f,
            voucherConfig.screenWidthDp * 0.8f
        )

        BackHandler(enabled = !showStockReportSheet) {
            if (pagerState.currentPage > 0) {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            } else if (isDirty) {
                showDiscardConfirm = true
            } else if (openedFromPicker) {
                onNavigateBack()
            } else {
                step = 1
            }
        }

        Scaffold(
            contentWindowInsets = if (useLandscapeTwoPane) {
                androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
            } else {
                androidx.compose.foundation.layout.WindowInsets.systemBars
            },
            containerColor = Color.Transparent,
            topBar = {
                Column(modifier = Modifier) {
                    WizardHeader(
                        title = voucherTypeLabel(selectedType, profile.saleInvoiceTitle()),
                        onBack = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            } else if (isDirty) {
                                showDiscardConfirm = true
                            } else if (openedFromPicker) {
                                onNavigateBack()
                            } else step = 1
                        },
                        onClose = {
                            if (isDirty) {
                                showDiscardConfirm = true
                            } else {
                                onNavigateBack()
                            }
                        }
                    )
                    if (!useLandscapeTwoPane) {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 32.dp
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
                }
            },
            bottomBar = {
                if (useLandscapeTwoPane) {
                    Surface(
                        color = AppColors.screenBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier
                            .navigationBarsPadding()
                            .imePadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(landscapeFormWidthDp.dp)
                                        .padding(horizontal = 16.dp, vertical = 16.dp)
                                ) {
                                    if (formStep == 1) {
                                        PrimaryButton(
                                            label = "Continue",
                                            containerColor = ThemeColors.utilityBg,
                                            contentColor = ThemeColors.utilityContent,
                                            onClick = {
                                                when {
                                                    voucherNo.trim()
                                                        .isBlank() -> Toast.makeText(
                                                        context,
                                                        "Voucher number is required",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

                                                    needsPartyForVoucher && selectedParty == null -> Toast.makeText(
                                                        context,
                                                        "Select a party to continue",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

                                                    else -> coroutineScope.launch {
                                                        pagerState.animateScrollToPage(1)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(AppColors.border)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp, vertical = 16.dp)
                                ) {
                                    if (postHintLandscape != null) {
                                        Text(
                                            text = postHintLandscape,
                                            fontSize = 13.sp,
                                            color = AppColors.textSecondary,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                    }
                                    PrimaryButton(
                                        label = if (isSaving) "Saving..." else if (isEditMode) "Update" else "Post",
                                        enabled = canPostLandscape,
                                        isLoading = isSaving,
                                        onClick = { validateAndSave(false) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_voucher_button")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = AppColors.screenBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                when (formStep) {
                                    1 -> {
                                        PrimaryButton(
                                            label = "Continue",
                                            containerColor = ThemeColors.utilityBg,
                                            contentColor = ThemeColors.utilityContent,
                                            onClick = {
                                                when {
                                                    voucherNo.trim()
                                                        .isBlank() -> Toast.makeText(
                                                        context,
                                                        "Voucher number is required",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

                                                    needsPartyForVoucher && selectedParty == null -> Toast.makeText(
                                                        context,
                                                        "Select a party to continue",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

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
                                            containerColor = ThemeColors.utilityBg,
                                            contentColor = ThemeColors.utilityContent,
                                            onClick = {
                                                if (selectedType !in itemlessVoucherTypes && lineItems.isEmpty()) {
                                                    Toast.makeText(
                                                        context,
                                                        "Add at least one item",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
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
                                            label = if (isSaving) "Saving..." else if (isEditMode) "Update" else "Post",
                                            enabled = !isSaving,
                                            isLoading = isSaving,
                                            onClick = { validateAndSave(false) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("save_voucher_button")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            @Composable
            fun FormContent(showStickyBar: Boolean, forcedStep: Int? = null) {
                val activeStep = forcedStep ?: formStep
                val showDetailsStep = activeStep == 1
                val showItemsStep = activeStep == 2
                val showPaymentChargesStep = activeStep == 2
                val showReviewStep = activeStep == 3
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalFadeEdges(listState),
                        state = listState,
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (showStickyBar) 176.dp else 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "voucher_form_content") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (showDetailsStep) {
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
                                            placeholder = "e.g. INV-00143",
                                            readOnly = isEditMode,
                                            modifier = Modifier.weight(1f)
                                        )

                                        VoucherDateField(
                                            dateText = dateText,
                                            isDateEditing = isDateEditing,
                                            onDateEditingChange = { isDateEditing = it },
                                            onDateTextChange = { newText ->
                                                dateText = newText
                                                parseShorthandDate(newText)?.let { parsed ->
                                                    voucherDate = parsed
                                                    if (!isEditMode && !voucherNoTouched) {
                                                        coroutineScope.launch {
                                                            voucherNo =
                                                                viewModel.generateNextVoucherNo(
                                                                    selectedType,
                                                                    parsed
                                                                )
                                                        }
                                                    }
                                                }
                                            },
                                            onCommitText = {
                                                val parsed = parseShorthandDate(dateText)
                                                if (parsed != null) {
                                                    voucherDate = parsed
                                                    dateText = Utils.formatDate(parsed)
                                                    if (!isEditMode && !voucherNoTouched) {
                                                        coroutineScope.launch {
                                                            voucherNo =
                                                                viewModel.generateNextVoucherNo(
                                                                    selectedType,
                                                                    parsed
                                                                )
                                                        }
                                                    }
                                                } else {
                                                    dateText = Utils.formatDate(voucherDate)
                                                }
                                            },
                                            onPickDateClick = {
                                                showDatePicker(voucherDate.toString()) { newDate ->
                                                    voucherDate = newDate
                                                    dateText = Utils.formatDate(newDate)
                                                    if (!isEditMode && !voucherNoTouched) {
                                                        coroutineScope.launch {
                                                            voucherNo =
                                                                viewModel.generateNextVoucherNo(
                                                                    selectedType,
                                                                    newDate
                                                                )
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") {
                                        val sourceVoucher =
                                            vouchers.find { it.id == selectedSourceVoucherId }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    sourceInvoiceSearchQuery = ""
                                                    showReturnInvoiceSheet = true
                                                },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    "Return against which invoice?",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (sourceVoucher == null) {
                                                    Text(
                                                        "Tap to search by voucher number or party name",
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    val sourcePartyName =
                                                        parties.find { it.id == sourceVoucher.partyId }?.name.orEmpty()
                                                    Text(
                                                        sourceVoucher.voucherNo,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        "$sourcePartyName  •  ${
                                                            Utils.formatDate(
                                                                sourceVoucher.date
                                                            )
                                                        }  •  ${
                                                            Utils.formatIndianCurrency(
                                                                sourceVoucher.netAmount
                                                            )
                                                        }",
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (sourceVoucher != null) {
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        "Original Invoice Amount: ${
                                                            Utils.formatIndianCurrency(
                                                                sourceVoucher.netAmount
                                                            )
                                                        }",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        "Return Amount: ${
                                                            Utils.formatIndianCurrency(
                                                                netAmount.value
                                                            )
                                                        }",
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        "Invoice-level additional charges are not copied into return vouchers.",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 10.sp
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
                                                        TextButton(
                                                            onClick = {
                                                                coroutineScope.launch {
                                                                    restoreReturnSourceInvoice(
                                                                        sourceVoucher
                                                                    )
                                                                }
                                                            },
                                                            contentPadding = PaddingValues(0.dp)
                                                        ) {
                                                            Text("Restore Original Items")
                                                        }
                                                        Text(
                                                            "Party locked from source invoice",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        val reasonOptions = listOf(
                                            "Damaged",
                                            "Wrong Item",
                                            "Quality Issue",
                                            "Customer Rejected",
                                            "Other"
                                        )
                                        var reasonExpanded by remember(selectedType) {
                                            mutableStateOf(
                                                false
                                            )
                                        }
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = returnReason,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = {
                                                    Text(
                                                        "Reason",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                trailingIcon = {
                                                    Icon(
                                                        AppIcons.ChevronDown,
                                                        contentDescription = null,
                                                        modifier = Modifier.clickable {
                                                            reasonExpanded = true
                                                        }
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
                                                        text = {
                                                            Text(
                                                                option,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        },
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
                                        val categories =
                                            if (selectedType == "INCOME") incomeCategories else expenseCategories
                                        var categoryExpanded by remember(selectedType) {
                                            mutableStateOf(
                                                false
                                            )
                                        }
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
                                                        modifier = Modifier.clickable {
                                                            categoryExpanded = true
                                                        }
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
                                    } else if (selectedType == "CONTRA") {
                                        val contraOptions = remember(ledgerAccounts) {
                                            (listOf("Cash", "Bank") +
                                                    ledgerAccounts.filter {
                                                        it.isParty == 0 && (
                                                                it.groupName.contains(
                                                                    "cash",
                                                                    ignoreCase = true
                                                                ) ||
                                                                        it.groupName.contains(
                                                                            "bank",
                                                                            ignoreCase = true
                                                                        )
                                                                )
                                                    }.map { it.name }).distinct()
                                        }

                                        @Composable
                                        fun ContraDropdown(
                                            label: String,
                                            value: String,
                                            onPick: (String) -> Unit
                                        ) {
                                            var expanded by remember(label) { mutableStateOf(false) }
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                OutlinedTextField(
                                                    value = value,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text(label) },
                                                    trailingIcon = {
                                                        Icon(
                                                            AppIcons.ChevronDown,
                                                            contentDescription = "Choose account",
                                                            modifier = Modifier.clickable {
                                                                expanded = true
                                                            }
                                                        )
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                DropdownMenu(
                                                    expanded = expanded,
                                                    onDismissRequest = { expanded = false }
                                                ) {
                                                    contraOptions.forEach { option ->
                                                        DropdownMenuItem(
                                                            text = { Text(option) },
                                                            onClick = {
                                                                onPick(option)
                                                                expanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        ContraDropdown("Transfer from", contraFrom) {
                                            contraFrom = it
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        ContraDropdown("Transfer to", contraTo) { contraTo = it }
                                    } else if (selectedType != "JOURNAL") {
                                        val isPartyLocked =
                                            (selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && selectedSourceVoucherId != null
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    "Party/Customer",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = com.mavo.app.ui.TextDark
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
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
                                                        contentPadding = PaddingValues(
                                                            horizontal = 16.dp,
                                                            vertical = 8.dp
                                                        ),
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
                                            border = BorderStroke(
                                                1.dp,
                                                if (selectedParty == null) AppColors.border else AppColors.primary
                                            )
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
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            12.dp
                                                        )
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
                                                                fontSize = 13.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            selectedParty?.name.orEmpty(),
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = com.mavo.app.ui.TextDark
                                                        )
                                                        Text(
                                                            "Balance ${
                                                                Utils.formatIndianCurrency(
                                                                    partyBalanceMap[selectedParty?.id].orEmptyBalance()
                                                                )
                                                            }",
                                                            fontSize = 10.sp,
                                                            color = AppColors.textSecondary
                                                        )
                                                    }
                                                    if (!isPartyLocked) {
                                                        IconButton(
                                                            onClick = {
                                                                selectedParty = null
                                                                gstContextTouched = true
                                                            },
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

                                    val isPurchaseType =
                                        selectedType == "PURCHASE" || selectedType == "PURCHASE_RETURN"
                                    if (isPurchaseType) {
                                        val attachContext = LocalContext.current
                                        val attachScope = rememberCoroutineScope()
                                        val attachLauncher = rememberLauncherForActivityResult(
                                            contract = ActivityResultContracts.OpenDocument()
                                        ) { uri ->
                                            uri?.let {
                                                attachmentUri = it
                                                attachmentName =
                                                    it.lastPathSegment ?: "bill_attachment"
                                                isCopyingAttachment = true
                                                attachScope.launch {
                                                    val extension = when {
                                                        attachContext.contentResolver.getType(it)
                                                            ?.contains(
                                                                "pdf",
                                                                ignoreCase = true
                                                            ) == true -> ".pdf"

                                                        attachContext.contentResolver.getType(it)
                                                            ?.contains(
                                                                "png",
                                                                ignoreCase = true
                                                            ) == true -> ".png"

                                                        attachContext.contentResolver.getType(it)
                                                            ?.contains(
                                                                "webp",
                                                                ignoreCase = true
                                                            ) == true -> ".webp"

                                                        else -> ".jpg"
                                                    }
                                                    try {
                                                        savedAttachmentPath =
                                                            copyUriToInternalStorage(
                                                                attachContext, it,
                                                                "purchase_bill_${System.currentTimeMillis()}$extension"
                                                            )
                                                    } finally {
                                                        isCopyingAttachment = false
                                                    }
                                                }
                                            }
                                        }
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                            border = BorderStroke(1.dp, AppColors.border),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Column(Modifier.padding(16.dp)) {
                                                Text(
                                                    "Attach Supplier Bill",
                                                    color = AppColors.textPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    "Upload image or PDF to auto-read items",
                                                    color = AppColors.textTertiary,
                                                    fontSize = 10.sp
                                                )
                                                Spacer(Modifier.height(16.dp))
                                                if (!savedAttachmentPath.isNullOrBlank()) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                AppColors.primaryLight,
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .padding(16.dp)
                                                    ) {
                                                        Icon(
                                                            AppIcons.Paperclip,
                                                            null,
                                                            tint = AppColors.primaryText,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            attachmentName,
                                                            color = AppColors.primaryText,
                                                            fontSize = 13.sp,
                                                            modifier = Modifier.weight(1f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        IconButton(onClick = {
                                                            attachmentUri = null
                                                            attachmentName = ""
                                                            savedAttachmentPath = null
                                                        }) {
                                                            Icon(
                                                                AppIcons.Close,
                                                                null,
                                                                tint = AppColors.error,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(8.dp))
                                                    Button(
                                                        onClick = {
                                                            val attachmentPath = savedAttachmentPath
                                                            attachScope.launch {
                                                                isExtractingBill = true
                                                                billExtractMessage =
                                                                    "Reading bill..."
                                                                val attachmentFile =
                                                                    runCatching {
                                                                        withContext(Dispatchers.IO) {
                                                                            com.mavo.app.data.storage.EncryptedFileVault.materializeToCacheFile(
                                                                                context = context,
                                                                                pathOrToken = attachmentPath,
                                                                                cacheSubDir = "mavo-ocr-temp"
                                                                            )
                                                                        }
                                                                    }.getOrNull()
                                                                if (attachmentFile == null || !attachmentFile.exists()) {
                                                                    isExtractingBill = false
                                                                    billExtractMessage =
                                                                        "Bill attached for reference. Add items manually."
                                                                } else {
                                                                    val parsedItems = try {
                                                                        runCatching {
                                                                            withContext(Dispatchers.IO) {
                                                                                parseBillItemsFromText(
                                                                                    extractBillText(
                                                                                        attachmentFile
                                                                                    )
                                                                                )
                                                                            }
                                                                        }.getOrElse { emptyList() }
                                                                    } finally {
                                                                        runCatching {
                                                                            attachmentFile.delete()
                                                                        }
                                                                    }
                                                                    isExtractingBill = false
                                                                    if (parsedItems.isEmpty()) {
                                                                        billExtractMessage =
                                                                            "Could not read items automatically. Please add items manually."
                                                                    } else {
                                                                        parsedBillItems.clear()
                                                                        parsedBillItems.addAll(
                                                                            parsedItems
                                                                        )
                                                                        billExtractMessage = ""
                                                                        showParsedBillDialog = true
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        enabled = !isExtractingBill,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = AppColors.primary
                                                        )
                                                    ) {
                                                        if (isExtractingBill) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(
                                                                    16.dp
                                                                ),
                                                                color = Color.White,
                                                                strokeWidth = 2.dp
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                "Reading bill...",
                                                                color = Color.White
                                                            )
                                                        } else {
                                                            Text(
                                                                "Extract Items from Bill",
                                                                color = Color.White
                                                            )
                                                        }
                                                    }
                                                    if (billExtractMessage.isNotBlank()) {
                                                        Spacer(Modifier.height(8.dp))
                                                        Text(
                                                            billExtractMessage,
                                                            color = if (billExtractMessage.startsWith(
                                                                    "Could not"
                                                                ) || billExtractMessage.startsWith("Bill attached")
                                                            ) AppColors.textHint else AppColors.credit,
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                } else {
                                                    OutlinedButton(
                                                        onClick = {
                                                            attachLauncher.launch(
                                                                arrayOf(
                                                                    "image/*",
                                                                    "application/pdf"
                                                                )
                                                            )
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            AppColors.primary
                                                        )
                                                    ) {
                                                        Icon(
                                                            AppIcons.Upload,
                                                            null,
                                                            tint = AppColors.primaryText,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            "Upload Supplier Bill",
                                                            color = AppColors.primaryText
                                                        )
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
                                    val isSaleType =
                                        selectedType == "SALE" || selectedType == "SALE_RETURN"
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
                                            shape = RoundedCornerShape(16.dp)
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
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            if (globalGstEnabled) "All items: ${globalGstRate.toInt()}% GST"
                                                            else "Each item uses its own rate",
                                                            color = AppColors.textSecondary,
                                                            fontSize = 10.sp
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
                                                    Spacer(Modifier.height(16.dp))
                                                    Text(
                                                        "GST Rate for All Items",
                                                        color = AppColors.labelText,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Spacer(Modifier.height(8.dp))
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
                                                        listOf(
                                                            0.0,
                                                            5.0,
                                                            18.0,
                                                            40.0
                                                        ).forEach { rate ->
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
                                                    Spacer(Modifier.height(8.dp))
                                                    Text(
                                                        "Sets all items to ${globalGstRate.toInt()}% when on; turning off keeps current rates.",
                                                        color = AppColors.textTertiary,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val showsItemsPanel = selectedType !in itemlessVoucherTypes

                                    if (showsItemsPanel) {
                                        val isReturnType =
                                            selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    "Items",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = com.mavo.app.ui.TextDark
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (!isReturnType && selectedSourceVoucherId == null) {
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
                                                        contentPadding = PaddingValues(
                                                            horizontal = 16.dp,
                                                            vertical = 8.dp
                                                        ),
                                                        modifier = Modifier.testTag("add_item_button")
                                                    ) {
                                                        Text(
                                                            "Add Item",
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
                                                            if (!isReturnType && selectedSourceVoucherId == null) {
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
                                                            horizontalArrangement = Arrangement.spacedBy(
                                                                12.dp
                                                            )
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
                                                                    fontSize = 13.sp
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
                                                        .verticalFadeEdges(
                                                            itemScrollState,
                                                            fadeColor = AppColors.cardBg
                                                        )
                                                ) {
                                                    lineItems.forEachIndexed { index, item ->
                                                        key(item.id) {
                                                            val originalItem =
                                                                originalReturnItems[item.id]
                                                            if (index > 0) {
                                                                HorizontalDivider(
                                                                    color = AppColors.divider,
                                                                    modifier = Modifier.padding(
                                                                        horizontal = 16.dp
                                                                    )
                                                                )
                                                            }
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable(enabled = !isReturnType) {
                                                                        editingItemIndex = index
                                                                        showItemEntrySheet = true
                                                                    }
                                                                    .padding(16.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        item.productName,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.sp,
                                                                        color = com.mavo.app.ui.TextDark
                                                                    )
                                                                    if (item.hsnCode.isNotBlank()) {
                                                                        Text(
                                                                            "${if (profile.isServicesBusiness()) "SAC" else "HSN"} ${item.hsnCode}",
                                                                            fontSize = 10.sp,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                        )
                                                                    }
                                                                    Text(
                                                                        "${item.qty} ${item.unit} × ${
                                                                            Utils.formatIndianCurrency(
                                                                                item.rate
                                                                            )
                                                                        }",
                                                                        fontSize = 10.sp,
                                                                        color = AppColors.textSecondary
                                                                    )
                                                                    val godownName =
                                                                        godowns.firstOrNull { it.id == item.godownId }?.name
                                                                    if (godownName != null || item.batchNumber.isNotBlank() || item.expiryDate.isNotBlank() || item.serialNumber.isNotBlank()) {
                                                                        Text(
                                                                            listOfNotNull(
                                                                                godownName,
                                                                                item.batchNumber.takeIf { it.isNotBlank() }
                                                                                    ?.let { "Batch $it" },
                                                                                item.expiryDate.takeIf { it.isNotBlank() }
                                                                                    ?.let { "Exp $it" },
                                                                                item.serialNumber.takeIf { it.isNotBlank() }
                                                                                    ?.let { "Serial $it" }
                                                                            ).joinToString(" · "),
                                                                            fontSize = 10.sp,
                                                                            color = AppColors.textTertiary
                                                                        )
                                                                    }
                                                                    if ((selectedType == "SALE_RETURN" || selectedType == "PURCHASE_RETURN") && originalItem != null) {
                                                                        Row(
                                                                            horizontalArrangement = Arrangement.spacedBy(
                                                                                8.dp
                                                                            ),
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            Text(
                                                                                "Returnable: ${
                                                                                    Utils.formatQtyCompact(
                                                                                        originalItem.qty
                                                                                    )
                                                                                }",
                                                                                fontSize = 10.sp,
                                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                            )
                                                                            OutlinedTextField(
                                                                                value = returnQtyTexts[item.id]
                                                                                    ?: if (item.qty == 0.0) "" else Utils.formatQtyCompact(
                                                                                        item.qty
                                                                                    ),
                                                                                onValueChange = { qtyText ->
                                                                                    val filtered =
                                                                                        filterDecimalInput(
                                                                                            qtyText
                                                                                        )
                                                                                    returnQtyTexts[item.id] =
                                                                                        filtered
                                                                                    val parsedQty =
                                                                                        filtered.toDoubleOrNull()
                                                                                            ?: 0.0
                                                                                    val newQty =
                                                                                        parsedQty.coerceIn(
                                                                                            0.0,
                                                                                            originalItem.qty
                                                                                        )
                                                                                    if (parsedQty > originalItem.qty) {
                                                                                        returnQtyTexts[item.id] =
                                                                                            Utils.formatQtyCompact(
                                                                                                newQty
                                                                                            )
                                                                                    }
                                                                                    val ratio =
                                                                                        if (originalItem.qty <= 0.0) 0.0 else newQty / originalItem.qty
                                                                                    lineItems[index] =
                                                                                        item.copy(
                                                                                            qty = newQty,
                                                                                            taxableAmount = originalItem.taxableAmount * ratio,
                                                                                            cgstAmount = originalItem.cgstAmount * ratio,
                                                                                            sgstAmount = originalItem.sgstAmount * ratio,
                                                                                            igstAmount = originalItem.igstAmount * ratio,
                                                                                            totalAmount = originalItem.totalAmount * ratio
                                                                                        )
                                                                                },
                                                                                label = {
                                                                                    Text(
                                                                                        "Return Qty",
                                                                                        fontSize = 10.sp
                                                                                    )
                                                                                },
                                                                                modifier = Modifier.width(
                                                                                    120.dp
                                                                                ),
                                                                                keyboardOptions = KeyboardOptions(
                                                                                    keyboardType = KeyboardType.Decimal
                                                                                ),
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
                                                                        Utils.formatIndianCurrency(
                                                                            item.totalAmount
                                                                        ),
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.sp,
                                                                        color = com.mavo.app.ui.TextDark
                                                                    )
                                                                    if (!isReturnType) {
                                                                        IconButton(
                                                                            onClick = {
                                                                                lineItems.removeAt(
                                                                                    index
                                                                                )
                                                                            },
                                                                            modifier = Modifier.size(
                                                                                28.dp
                                                                            )
                                                                        ) {
                                                                            Icon(
                                                                                AppIcons.Delete,
                                                                                contentDescription = "Remove",
                                                                                tint = AppColors.error,
                                                                                modifier = Modifier.size(
                                                                                    20.dp
                                                                                )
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

                                        val gstRates =
                                            lineItems.map { it.gstRate }.distinct().sorted()
                                        val gstRateDisplay = when {
                                            globalGstEnabled -> "${globalGstRate.toInt()}%"
                                            gstRates.isEmpty() -> "${globalGstRate.toInt()}%"
                                            gstRates.size == 1 -> "${gstRates.first().toInt()}%"
                                            else -> "${gstRates.first().toInt()}–${
                                                gstRates.last().toInt()
                                            }%"
                                        }
                                        val gstText =
                                            if (hasGst) " | GST $gstRateDisplay" else ""
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                            border = BorderStroke(1.dp, AppColors.border)
                                        ) {
                                            Text(
                                                text = "Items ${lineItems.size} | Total ${
                                                    Utils.formatIndianCurrency(
                                                        netAmount.value
                                                    )
                                                }$gstText",
                                                modifier = Modifier.padding(16.dp),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.textPrimary
                                            )
                                        }
                                    } else {
                                        if (selectedType == "RECEIPT") {
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                                border = BorderStroke(1.dp, AppColors.border)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            "This is an advance receipt",
                                                            fontWeight = FontWeight.Bold,
                                                            color = AppColors.textPrimary
                                                        )
                                                        Text(
                                                            if (isAdvanceReceipt) "No pending invoices will be allocated." else "Pending invoices will auto-populate from this party.",
                                                            fontSize = 10.sp,
                                                            color = AppColors.textSecondary
                                                        )
                                                    }
                                                    Switch(
                                                        checked = isAdvanceReceipt,
                                                        onCheckedChange = { isAdvanceReceipt = it })
                                                }
                                            }
                                        }
                                        if ((selectedType == "RECEIPT" || selectedType == "PAYMENT") && selectedParty != null) {
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = Color(
                                                        0xFFFFFFFF
                                                    )
                                                ),
                                                border = BorderStroke(1.dp, AppColors.inputBorder)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        selectedParty?.name.orEmpty(),
                                                        fontWeight = FontWeight.Bold,
                                                        color = AppColors.textPrimary
                                                    )
                                                    Text(
                                                        "Total Outstanding: ${
                                                            Utils.formatIndianCurrency(
                                                                checkedInvoicesTotal
                                                            )
                                                        }",
                                                        color = AppColors.error,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "(${pendingInvoices.size} pending invoices)",
                                                        color = AppColors.textHint,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }

                                            pendingInvoices.forEach { invoice ->
                                                key(invoice.id) {
                                                    Card(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = CardDefaults.cardColors(
                                                            containerColor = Surface.card
                                                        ),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            AppColors.inputBorder
                                                        )
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(16.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(
                                                                12.dp
                                                            ),
                                                            verticalAlignment = Alignment.Top
                                                        ) {
                                                            Checkbox(
                                                                checked = pendingInvoiceChecks[invoice.id] != false,
                                                                onCheckedChange = { checked ->
                                                                    pendingInvoiceChecks[invoice.id] =
                                                                        checked
                                                                    setDirectAmount(
                                                                        pendingInvoices.filter { pendingInvoiceChecks[it.id] != false }
                                                                            .sumOf { it.outstandingAmount }
                                                                    )
                                                                }
                                                            )
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(
                                                                    2.dp
                                                                )
                                                            ) {
                                                                Text(
                                                                    invoice.voucherNo,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = AppColors.textPrimary
                                                                )
                                                                Text(
                                                                    "Invoice date: ${
                                                                        Utils.formatDate(
                                                                            invoice.date
                                                                        )
                                                                    }",
                                                                    fontSize = 13.sp,
                                                                    color = AppColors.textHint
                                                                )
                                                                val invoiceOutstanding =
                                                                    invoice.outstandingAmount.coerceAtLeast(
                                                                        0.0
                                                                    )
                                                                Text(
                                                                    "Original: ${
                                                                        Utils.formatIndianCurrency(
                                                                            invoice.netAmount
                                                                        )
                                                                    }",
                                                                    fontSize = 13.sp,
                                                                    color = AppColors.textSecondary
                                                                )
                                                                Text(
                                                                    "Paid so far: ${
                                                                        Utils.formatIndianCurrency(
                                                                            (invoice.netAmount - invoiceOutstanding).coerceAtLeast(
                                                                                0.0
                                                                            )
                                                                        )
                                                                    }",
                                                                    fontSize = 13.sp,
                                                                    color = AppColors.textSecondary
                                                                )
                                                                Text(
                                                                    "Remaining: ${
                                                                        Utils.formatIndianCurrency(
                                                                            invoiceOutstanding
                                                                        )
                                                                    }",
                                                                    fontSize = 13.sp,
                                                                    color = AppColors.error,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (selectedType == "JOURNAL") {
                                            JournalLinesEditor(journalRows, ledgerAccounts)
                                        }
                                        if (isLateCreditNote()) {
                                            Text(
                                                "Outside the GST credit-note reporting deadline. You may issue a commercial credit note, but do not reduce GST liability without tax-adviser review.",
                                                color = AppColors.warning,
                                                fontSize = 11.sp
                                            )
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
                                                value = directAmountText,
                                                onValueChange = { raw ->
                                                    directAmountTouched = true
                                                    val filtered = filterDecimalInput(raw)
                                                    directAmountText = filtered
                                                    val valueDouble =
                                                        filtered.toDoubleOrNull() ?: 0.0
                                                    setDirectAmount(valueDouble, updateText = false)
                                                },
                                                label = if (selectedType == "RECEIPT" && isAdvanceReceipt) "Advance Amount (₹) *" else "Amount (₹) *",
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
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(25, 50, 75, 100).forEach { percent ->
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = {
                                                            directAmountTouched = true
                                                            setDirectAmount(
                                                                checkedInvoicesTotal * percent / 100.0
                                                            )
                                                        },
                                                        label = { Text(if (percent == 100) "Full" else "$percent%") }
                                                    )
                                                }
                                            }
                                            val amountValue = netAmount.value
                                            val isFullPayment =
                                                kotlin.math.abs(amountValue - checkedInvoicesTotal) < 0.005
                                            val statusText = when {
                                                isFullPayment -> "Full payment"
                                                amountValue < checkedInvoicesTotal - 0.005 -> "Partial payment: ${
                                                    Utils.formatIndianCurrency(
                                                        checkedInvoicesTotal - amountValue
                                                    )
                                                } still due"

                                                else -> "Advance of ${
                                                    Utils.formatIndianCurrency(
                                                        amountValue - checkedInvoicesTotal
                                                    )
                                                } will be credited to your account"
                                            }
                                            val statusColor = when {
                                                isFullPayment -> AppColors.success
                                                amountValue < checkedInvoicesTotal - 0.005 -> AppColors.warning
                                                else -> AppColors.primaryText
                                            }
                                            Text(
                                                statusText,
                                                color = statusColor,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }

                                if (showDetailsStep && selectedType in setOf(
                                        "SALE",
                                        "PURCHASE",
                                        "RECEIPT",
                                        "PAYMENT"
                                    )
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                        border = BorderStroke(1.dp, AppColors.inputBorder),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Text(
                                                "References",
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.textPrimary
                                            )
                                            RetailTextField(
                                                value = saleReferenceNo,
                                                onValueChange = {
                                                    if (selectedSourceVoucherId == null) saleReferenceNo =
                                                        it
                                                },
                                                label = "Reference No. & Date",
                                                readOnly = selectedSourceVoucherId != null,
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
                                    val modes = if (selectedType == "SALE") {
                                        listOf(
                                            "CASH",
                                            "BANK",
                                            "UPI",
                                            "CHEQUE",
                                            "PART PAYMENT",
                                            "CREDIT"
                                        )
                                    } else if (selectedType in setOf(
                                            "PURCHASE", "GOODS_RECEIPT_NOTE",
                                            "SALE_RETURN", "PURCHASE_RETURN"
                                        )
                                    ) {
                                        listOf("CASH", "BANK", "UPI", "CHEQUE", "CREDIT")
                                    } else {
                                        listOf("CASH", "BANK", "UPI", "CHEQUE")
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Mode of payment",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.textSecondary
                                        )
                                        val modeChipScroll = rememberScrollState()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(modeChipScroll)
                                                .horizontalFadeEdges(modeChipScroll),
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
                                                            fontSize = 10.sp,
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

                                    if (paymentMode != "CASH") {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                                            border = BorderStroke(1.dp, AppColors.inputBorder),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                Text(
                                                    text = "Details",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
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
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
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
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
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
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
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
                                                    val paidNow =
                                                        partialAmountPaidText.toDoubleOrNull()
                                                            ?: 0.0
                                                    val remainingDue =
                                                        (netAmount.value - paidNow).coerceAtLeast(
                                                            0.0
                                                        )
                                                    RetailTextField(
                                                        value = partialAmountPaidText,
                                                        onValueChange = {
                                                            partialAmountPaidText =
                                                                filterDecimalInput(it)
                                                        },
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
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Decimal
                                                        )
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
                                                        listOf(
                                                            "CASH",
                                                            "BANK",
                                                            "UPI",
                                                            "CHEQUE"
                                                        ).forEach { mode ->
                                                            FilterChip(
                                                                selected = partialPaymentSubmode == mode,
                                                                onClick = {
                                                                    partialPaymentSubmode = mode
                                                                },
                                                                label = {
                                                                    Text(
                                                                        mode,
                                                                        fontSize = 10.sp
                                                                    )
                                                                }
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "Balance Due: ${
                                                            Utils.formatIndianCurrency(
                                                                remainingDue
                                                            )
                                                        }",
                                                        color = AppColors.debit,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                showDatePicker(creditDueDateText) { selectedMillis ->
                                                                    creditDueDateText =
                                                                        SimpleDateFormat(
                                                                            "dd-MMM-yyyy",
                                                                            Locale.ENGLISH
                                                                        ).format(Date(selectedMillis))
                                                                }
                                                            },
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = AppColors.inputBg,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            AppColors.border
                                                        )
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(
                                                                horizontal = 16.dp,
                                                                vertical = 16.dp
                                                            )
                                                        ) {
                                                            Text(
                                                                "Credit due date for remaining amount",
                                                                fontSize = 10.sp,
                                                                color = AppColors.textSecondary
                                                            )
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
                                                                    creditDueDateText =
                                                                        SimpleDateFormat(
                                                                            "dd-MMM-yyyy",
                                                                            Locale.ENGLISH
                                                                        ).format(Date(selectedMillis))
                                                                }
                                                            },
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = AppColors.inputBg,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            AppColors.border
                                                        )
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(
                                                                horizontal = 16.dp,
                                                                vertical = 16.dp
                                                            )
                                                        ) {
                                                            Text(
                                                                "Due Date",
                                                                fontSize = 10.sp,
                                                                color = AppColors.textSecondary
                                                            )
                                                            Text(
                                                                text = creditDueDateText.ifBlank { "Select optional due date" },
                                                                color = AppColors.textPrimary,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "${
                                                            Utils.formatIndianCurrency(
                                                                netAmount.value
                                                            )
                                                        } due",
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
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "Additional Charges",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            val newId = UUID.randomUUID().toString()
                                                            chargeRowIds.add(newId)
                                                            chargeAmountTexts[newId] = ""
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
                                                        Icon(
                                                            AppIcons.Add,
                                                            contentDescription = "Add charge",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }

                                                additionalCharges.forEachIndexed { index, charge ->
                                                    val rowId =
                                                        chargeRowIds.getOrElse(index) { "row-$index" }
                                                    key(rowId) {
                                                        val isOtherCharge =
                                                            charge.label.isBlank() || chargeTypes.none { it == charge.label }
                                                        val isTransportCharge =
                                                            isTransportChargeType(charge.label)
                                                        var chargeTypeExpanded by remember(rowId) {
                                                            mutableStateOf(
                                                                false
                                                            )
                                                        }
                                                        var transportExpanded by remember(rowId) {
                                                            mutableStateOf(isTransportCharge && hasTransportDetails)
                                                        }

                                                        AnimatedVisibility(
                                                            visible = rowId !in removingChargeIds,
                                                            enter = fadeIn() + expandVertically(),
                                                            exit = fadeOut() + shrinkVertically()
                                                        ) {
                                                        Card(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .animateContentSize(),
                                                            colors = CardDefaults.cardColors(
                                                                containerColor = MaterialTheme.colorScheme.surface
                                                            ),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(16.dp),
                                                                verticalArrangement = Arrangement.spacedBy(
                                                                    8.dp
                                                                )
                                                            ) {
                                                                if (!isTablet) {
                                                                    Column(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        verticalArrangement = Arrangement.spacedBy(
                                                                            8.dp
                                                                        )
                                                                    ) {
                                                                        Box(modifier = Modifier.fillMaxWidth()) {
                                                                            OutlinedTextField(
                                                                                value = if (isOtherCharge) "Other" else charge.label,
                                                                                onValueChange = {},
                                                                                readOnly = true,
                                                                                label = {
                                                                                    Text(
                                                                                        "Charge type",
                                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                                    )
                                                                                },
                                                                                modifier = Modifier.fillMaxWidth(),
                                                                                trailingIcon = {
                                                                                    Icon(
                                                                                        AppIcons.ChevronDown,
                                                                                        contentDescription = null,
                                                                                        modifier = Modifier.clickable {
                                                                                            chargeTypeExpanded =
                                                                                                true
                                                                                        }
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
                                                                                onDismissRequest = {
                                                                                    chargeTypeExpanded =
                                                                                        false
                                                                                },
                                                                                modifier = Modifier.background(
                                                                                    MaterialTheme.colorScheme.surface
                                                                                )
                                                                            ) {
                                                                                chargeTypes.forEach { type ->
                                                                                    DropdownMenuItem(
                                                                                        text = {
                                                                                            Text(
                                                                                                type,
                                                                                                color = MaterialTheme.colorScheme.onSurface
                                                                                            )
                                                                                        },
                                                                                        onClick = {
                                                                                            additionalCharges[index] =
                                                                                                charge.copy(
                                                                                                    label = if (type == "Other") "" else type
                                                                                                )
                                                                                            transportExpanded =
                                                                                                isTransportChargeType(
                                                                                                    type
                                                                                                )
                                                                                            chargeTypeExpanded =
                                                                                                false
                                                                                        },
                                                                                        colors = MenuDefaults.itemColors(
                                                                                            textColor = MaterialTheme.colorScheme.onSurface
                                                                                        )
                                                                                    )
                                                                                }
                                                                            }
                                                                        }

                                                                        if (isOtherCharge) {
                                                                            OutlinedTextField(
                                                                                value = charge.label,
                                                                                onValueChange = {
                                                                                    additionalCharges[index] =
                                                                                        charge.copy(
                                                                                            label = it
                                                                                        )
                                                                                },
                                                                                label = {
                                                                                    Text(
                                                                                        "Label",
                                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                                    )
                                                                                },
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
                                                                            horizontalArrangement = Arrangement.spacedBy(
                                                                                8.dp
                                                                            ),
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            OutlinedTextField(
                                                                                value = chargeAmountTexts[rowId]
                                                                                    ?: if (charge.amount == 0.0) "" else charge.amount.toString(),
                                                                                onValueChange = { raw ->
                                                                                    val filtered =
                                                                                        filterDecimalInput(
                                                                                            raw
                                                                                        )
                                                                                    chargeAmountTexts[rowId] =
                                                                                        filtered
                                                                                    additionalCharges[index] =
                                                                                        charge.copy(
                                                                                            amount = filtered.toDoubleOrNull()
                                                                                                ?: 0.0
                                                                                        )
                                                                                },
                                                                                label = {
                                                                                    Text(
                                                                                        "Amount",
                                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                                    )
                                                                                },
                                                                                modifier = Modifier.weight(
                                                                                    1f
                                                                                ),
                                                                                prefix = {
                                                                                    Text(
                                                                                        "Rs",
                                                                                        color = MaterialTheme.colorScheme.onSurface
                                                                                    )
                                                                                },
                                                                                keyboardOptions = KeyboardOptions(
                                                                                    keyboardType = KeyboardType.Decimal,
                                                                                    imeAction = ImeAction.Next
                                                                                ),
                                                                                colors = OutlinedTextFieldDefaults.colors(
                                                                                    focusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    unfocusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    focusedTextColor = AppColors.textPrimary,
                                                                                    unfocusedTextColor = AppColors.textPrimary
                                                                                )
                                                                            )

                                                                            IconButton(onClick = {
                                                                                val removedId =
                                                                                    chargeRowIds.getOrElse(
                                                                                        index
                                                                                    ) { "row-$index" }
                                                                                removingChargeIds =
                                                                                    removingChargeIds + removedId
                                                                                coroutineScope.launch {
                                                                                    delay(230)
                                                                                    val removeIndex =
                                                                                        chargeRowIds.indexOf(
                                                                                            removedId
                                                                                        )
                                                                                    if (removeIndex >= 0) {
                                                                                        additionalCharges.removeAt(
                                                                                            removeIndex
                                                                                        )
                                                                                        chargeRowIds.removeAt(
                                                                                            removeIndex
                                                                                        )
                                                                                        chargeAmountTexts.remove(
                                                                                            removedId
                                                                                        )
                                                                                    }
                                                                                    removingChargeIds =
                                                                                        removingChargeIds - removedId
                                                                                }
                                                                            }) {
                                                                                Icon(
                                                                                    AppIcons.Delete,
                                                                                    contentDescription = "Delete charge",
                                                                                    tint = AppColors.error
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                } else {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.spacedBy(
                                                                            8.dp
                                                                        ),
                                                                        verticalAlignment = Alignment.Top
                                                                    ) {
                                                                        Box(
                                                                            modifier = Modifier.weight(
                                                                                1.2f
                                                                            )
                                                                        ) {
                                                                            OutlinedTextField(
                                                                                value = if (isOtherCharge) "Other" else charge.label,
                                                                                onValueChange = {},
                                                                                readOnly = true,
                                                                                label = {
                                                                                    Text(
                                                                                        "Charge type",
                                                                                        color = AppColors.textSecondary
                                                                                    )
                                                                                },
                                                                                modifier = Modifier.fillMaxWidth(),
                                                                                trailingIcon = {
                                                                                    Icon(
                                                                                        AppIcons.ChevronDown,
                                                                                        contentDescription = null,
                                                                                        modifier = Modifier.clickable {
                                                                                            chargeTypeExpanded =
                                                                                                true
                                                                                        }
                                                                                    )
                                                                                },
                                                                                colors = OutlinedTextFieldDefaults.colors(
                                                                                    focusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    unfocusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    focusedTextColor = AppColors.textPrimary,
                                                                                    unfocusedTextColor = AppColors.textPrimary
                                                                                )
                                                                            )
                                                                            DropdownMenu(
                                                                                expanded = chargeTypeExpanded,
                                                                                onDismissRequest = {
                                                                                    chargeTypeExpanded =
                                                                                        false
                                                                                },
                                                                                modifier = Modifier.background(
                                                                                    Surface.card
                                                                                )
                                                                            ) {
                                                                                chargeTypes.forEach { type ->
                                                                                    DropdownMenuItem(
                                                                                        text = {
                                                                                            Text(
                                                                                                type,
                                                                                                color = AppColors.textPrimary
                                                                                            )
                                                                                        },
                                                                                        onClick = {
                                                                                            additionalCharges[index] =
                                                                                                charge.copy(
                                                                                                    label = if (type == "Other") "" else type
                                                                                                )
                                                                                            transportExpanded =
                                                                                                isTransportChargeType(
                                                                                                    type
                                                                                                )
                                                                                            chargeTypeExpanded =
                                                                                                false
                                                                                        },
                                                                                        colors = MenuDefaults.itemColors(
                                                                                            textColor = AppColors.textPrimary
                                                                                        )
                                                                                    )
                                                                                }
                                                                            }
                                                                        }

                                                                        if (isOtherCharge) {
                                                                            OutlinedTextField(
                                                                                value = charge.label,
                                                                                onValueChange = {
                                                                                    additionalCharges[index] =
                                                                                        charge.copy(
                                                                                            label = it
                                                                                        )
                                                                                },
                                                                                label = {
                                                                                    Text(
                                                                                        "Label",
                                                                                        color = AppColors.textSecondary
                                                                                    )
                                                                                },
                                                                                modifier = Modifier.weight(
                                                                                    1f
                                                                                ),
                                                                                colors = OutlinedTextFieldDefaults.colors(
                                                                                    focusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    unfocusedContainerColor = Color(
                                                                                        0xFFFFFFFF
                                                                                    ),
                                                                                    focusedTextColor = AppColors.textPrimary,
                                                                                    unfocusedTextColor = AppColors.textPrimary
                                                                                )
                                                                            )
                                                                        }

                                                                        OutlinedTextField(
                                                                            value = chargeAmountTexts[rowId]
                                                                                ?: if (charge.amount == 0.0) "" else charge.amount.toString(),
                                                                            onValueChange = { raw ->
                                                                                val filtered =
                                                                                    filterDecimalInput(
                                                                                        raw
                                                                                    )
                                                                                chargeAmountTexts[rowId] =
                                                                                    filtered
                                                                                additionalCharges[index] =
                                                                                    charge.copy(
                                                                                        amount = filtered.toDoubleOrNull()
                                                                                            ?: 0.0
                                                                                    )
                                                                            },
                                                                            label = {
                                                                                Text(
                                                                                    "Amount",
                                                                                    color = AppColors.textSecondary
                                                                                )
                                                                            },
                                                                            modifier = Modifier.weight(
                                                                                0.9f
                                                                            ),
                                                                            prefix = {
                                                                                Text(
                                                                                    "Rs",
                                                                                    color = AppColors.textPrimary
                                                                                )
                                                                            },
                                                                            keyboardOptions = KeyboardOptions(
                                                                                keyboardType = KeyboardType.Decimal,
                                                                                imeAction = ImeAction.Next
                                                                            ),
                                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                                focusedContainerColor = Color(
                                                                                    0xFFFFFFFF
                                                                                ),
                                                                                unfocusedContainerColor = Color(
                                                                                    0xFFFFFFFF
                                                                                ),
                                                                                focusedTextColor = AppColors.textPrimary,
                                                                                unfocusedTextColor = AppColors.textPrimary
                                                                            )
                                                                        )

                                                                        IconButton(onClick = {
                                                                            val removedId =
                                                                                chargeRowIds.getOrElse(
                                                                                    index
                                                                                ) { "row-$index" }
                                                                            removingChargeIds =
                                                                                removingChargeIds + removedId
                                                                            coroutineScope.launch {
                                                                                delay(230)
                                                                                val removeIndex =
                                                                                    chargeRowIds.indexOf(
                                                                                        removedId
                                                                                    )
                                                                                if (removeIndex >= 0) {
                                                                                    additionalCharges.removeAt(
                                                                                        removeIndex
                                                                                    )
                                                                                    chargeRowIds.removeAt(
                                                                                        removeIndex
                                                                                    )
                                                                                    chargeAmountTexts.remove(
                                                                                        removedId
                                                                                    )
                                                                                }
                                                                                removingChargeIds =
                                                                                    removingChargeIds - removedId
                                                                            }
                                                                        }) {
                                                                            Icon(
                                                                                AppIcons.Delete,
                                                                                contentDescription = "Delete charge",
                                                                                tint = AppColors.error
                                                                            )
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
                                                                        TextButton(onClick = {
                                                                            transportExpanded =
                                                                                !transportExpanded
                                                                        }) {
                                                                            Text(
                                                                                if (transportExpanded) "Hide" else "Add Details",
                                                                                color = AppColors.textSecondary
                                                                            )
                                                                        }
                                                                    }

                                                                    if (transportExpanded) {
                                                                        TransportDetailsSection(
                                                                            isTablet = isTablet,
                                                                            amount = charge.amount,
                                                                            transportName = transportName,
                                                                            onTransportNameChange = {
                                                                                transportName = it
                                                                            },
                                                                            transportVehicle = transportVehicle,
                                                                            onTransportVehicleChange = {
                                                                                transportVehicle =
                                                                                    it.uppercase()
                                                                            },
                                                                            transportLrNo = transportLrNo,
                                                                            onTransportLrNoChange = {
                                                                                transportLrNo = it
                                                                            },
                                                                            transportGstin = transportGstin,
                                                                            onTransportGstinChange = {
                                                                                transportGstin =
                                                                                    it.uppercase()
                                                                            },
                                                                            transportDestination = transportDestination,
                                                                            onTransportDestinationChange = {
                                                                                transportDestination =
                                                                                    it
                                                                            },
                                                                            ewayBillNo = ewayBillNo,
                                                                            onEwayBillNoChange = {
                                                                                ewayBillNo =
                                                                                    it.filter(Char::isDigit)
                                                                                        .take(12)
                                                                            }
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
                                        parsedBillItems.filter { it.included }
                                            .forEach { parsedItem ->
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
                            isSaving = isSaving,
                            onSaveDraft = if (selectedType != "PROFORMA") {
                                { saveTheVoucher(false, true) }
                            } else null,
                            saveButtonLabel = if (selectedType in setOf(
                                    "QUOTATION",
                                    "DELIVERY_CHALLAN",
                                    "SALES_ORDER",
                                    "PURCHASE_ORDER",
                                    "INQUIRY",
                                    "PROFORMA"
                                )
                            ) {
                                if (isEditMode) "Update" else "Save"
                            } else {
                                if (isEditMode) "Update & Post" else "Save & Post"
                            },
                            onSaveClick = { shouldPrint -> validateAndSave(shouldPrint) }
                        )
                    }
                }
            }

            if (useLandscapeTwoPane) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppColors.screenBg)
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    val minFormWidthDp = voucherConfig.screenWidthDp * 0.4f
                    val maxFormWidthDp = voucherConfig.screenWidthDp * 0.8f
                    val clampedFormWidthDp = formWidthDp.coerceIn(minFormWidthDp, maxFormWidthDp)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .width(clampedFormWidthDp.dp)
                                .fillMaxHeight()
                        ) {
                            LabeledStepProgress(
                                step = if (!isEditMode && canPostLandscape) 3 else formStep,
                                total = 3,
                                stepLabels = listOf("Details", "Items", "Review"),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Box(modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()) {
                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = false
                                ) { page ->
                                    if (page < 2) {
                                        FormContent(showStickyBar = false, forcedStep = page + 1)
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight()
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            com.mavo.app.ui.saveDividerWidth(
                                                context,
                                                "voucher_form_master",
                                                formWidthDp
                                            )
                                        }
                                    ) { change, drag ->
                                        change.consume()
                                        formWidthDp = (formWidthDp + drag).coerceIn(
                                            minFormWidthDp,
                                            maxFormWidthDp
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(AppColors.border)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val reviewPaneScroll = rememberScrollState()
                            Text(
                                text = "Review",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AppColors.textPrimary,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(reviewPaneScroll)
                                    .verticalFadeEdges(reviewPaneScroll)
                                    .padding(16.dp)
                            ) {
                                VoucherTicketPreview(
                                    profile = profile, party = selectedParty,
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
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppColors.screenBg)
                        .padding(innerPadding)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false
                    ) { page ->
                        Box(
                            modifier = Modifier.graphicsLayer {
                                val offset =
                                    ((page - pagerState.currentPage) + pagerState.currentPageOffsetFraction).coerceIn(
                                        -1f,
                                        1f
                                    )
                                alpha = 1f - kotlin.math.abs(offset) * 0.35f
                                val scale = 1f - kotlin.math.abs(offset) * 0.03f
                                scaleX = scale
                                scaleY = scale
                            }
                        ) {
                            FormContent(showStickyBar = false, forcedStep = page + 1)
                        }
                    }
                }
            }
        }
        }
    }

    if (showUpiPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showUpiPaymentDialog = false },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = AppColors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "UPI Payment (Manual Confirmation)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Collect payment on your UPI app or terminal, then tap Confirm Payment Received below.",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "AMOUNT DUE: ${Utils.formatIndianCurrency(netAmount.value)}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.primaryText
                    )
                    val upiId = profile?.upiId?.ifBlank { null }
                        ?: "${profile?.accountNo?.ifBlank { "98700" } ?: "98700"}@${
                            profile?.bankName?.lowercase()?.filter { it.isLetter() }
                                ?.ifBlank { "upi" } ?: "upi"
                        }"
                    Text(
                        text = "UPI ID: $upiId",
                        fontSize = 13.sp,
                        color = AppColors.textTertiary
                    )
                    Text(
                        text = "Business: ${profile?.businessName?.ifBlank { "Mavo" } ?: "Mavo"}",
                        fontSize = 13.sp,
                        color = AppColors.textTertiary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        showUpiPaymentDialog = false
                        saveTheVoucher(true, false)
                    }
                ) {
                    Text(
                        "Confirm Payment Received",
                        color = AppColors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpiPaymentDialog = false }) {
                    Text("Cancel", color = AppColors.error)
                }
            }
        )
    }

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
                        savedInvoiceError =
                            if (html == null) "Invoice preview unavailable." else null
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
                onNavigateBack()
            },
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
                    Text(
                        "Transaction Saved Successfully",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.textPrimary
                    )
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
                                        configureInvoiceWebView(this)
                                        webViewClient = RestrictedInvoiceWebViewClient()
                                    }
                                },
                                update = { webView ->
                                    if (webView.tag != invoiceHtml) {
                                        webView.tag = invoiceHtml
                                        webView.loadDataWithBaseURL(
                                            "file:///",
                                            invoiceHtml,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                },
                                onRelease = { webView ->
                                    webView.stopLoading()
                                    webView.destroy()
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
                                    Toast.makeText(
                                        context,
                                        "Saved invoice not found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onNavigateBack()
                                    return@launch
                                }
                                runCatching {
                                    val bundle = viewModel.getInvoiceRenderBundle(savedVoucherId)
                                        ?: error("Failed to load latest invoice data")
                                    val pdfFile =
                                        InvoiceGenerator.renderBundleToPdf(context, bundle)
                                    pendingSaveAsPdfFile = pdfFile
                                    navigateBackAfterPdfSave = true
                                    saveInvoicePdfLauncher.launch(bundle.exportFileName)
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        it.message ?: "Failed to save PDF",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    navigateBackAfterPdfSave = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                    ) {
                        Icon(
                            imageVector = AppIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save PDF As", color = Color.White)
                    }
                    Button(
                        onClick = {
                            showPrintReceiptDialog = false
                            coroutineScope.launch {
                                val savedVoucherId = printedVoucherId
                                if (savedVoucherId.isNullOrBlank()) {
                                    Toast.makeText(
                                        context,
                                        "Saved invoice not found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onNavigateBack()
                                    return@launch
                                }
                                runCatching {
                                    val bundle = viewModel.getInvoiceRenderBundle(savedVoucherId)
                                        ?: error("Failed to load latest invoice data")
                                    val pdfFile =
                                        InvoiceGenerator.renderBundleToPdf(context, bundle)
                                    com.mavo.app.services.shareInvoicePdfToWhatsApp(
                                        context,
                                        pdfFile
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        it.message ?: "Failed to share PDF",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                onNavigateBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.success)
                    ) {
                        Icon(
                            imageVector = AppIcons.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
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
                    fontSize = 13.sp,
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    resetDraft()
                    if (!isEditMode && step == 2 && pagerState.currentPage == 0 && !openedFromPicker) {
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
                Text(
                    "Current Stock Levels",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                StockReportScreen(products = products)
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
            sheetMaxWidth = if (isTablet) 800.dp else BottomSheetDefaults.SheetMaxWidth,
            onDismissRequest = { showPartyPickerSheet = false },
            containerColor = AppColors.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Add Customer/Party",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )

                val partyListState = rememberLazyListState()
                val partyScrollable by remember {
                    derivedStateOf {
                        partyListState.canScrollForward || partyListState.canScrollBackward
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                    elevation = CardDefaults.cardElevation(0.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Surface.sectionHeaderBg)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 8.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customer",
                                color = AppColors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Balance",
                                color = AppColors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }
                        HorizontalDivider(color = AppColors.divider)

                        LazyColumn(
                            state = partyListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 342.dp)
                                .verticalFadeEdges(partyListState, fadeColor = AppColors.cardBg),
                            contentPadding = PaddingValues(
                                end = if (partyScrollable) 16.dp else 0.dp
                            )
                        ) {
                            if (filteredParties.isEmpty()) {
                                item(key = "__placeholder__") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No parties found",
                                        color = AppColors.textTertiary,
                                        fontSize = 13.sp
                                    )
                                }
                                }
                            } else {
                                itemsIndexed(
                                    items = filteredParties,
                                    key = { _, party -> party.id }
                                ) { index, party ->
                                    val partyBalance = partyBalanceMap[party.id].orEmptyBalance()
                                    Column {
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
                                                gstContextTouched = true
                                                showPartyPickerSheet = false
                                            }
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 24.dp,
                                                bottom = 24.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = party.name,
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = Utils.formatIndianCurrency(partyBalance),
                                            color = AppColors.textPrimary,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .clickable {
                                selectedParty = null
                                gstContextTouched = true
                                showPartyPickerSheet = false
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.cardBg,
                        border = BorderStroke(1.dp, AppColors.inputBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cash / Bank (Walk-in)",
                                color = AppColors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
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
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            AppIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Create new",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = partySearchQuery,
                    onValueChange = { partySearchQuery = it },
                    placeholder = {
                        Text(
                            "Search customer name or phone",
                            color = AppColors.textTertiary
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(32.dp),
                    leadingIcon = {
                        Icon(
                            AppIcons.Search,
                            contentDescription = null,
                            tint = AppColors.textTertiary
                        )
                    },
                    colors = mavoInputColors()
                )
            }
        }
    }

    if (showReturnInvoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReturnInvoiceSheet = false },
            containerColor = Surface.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = sourceInvoiceSearchQuery,
                    onValueChange = { sourceInvoiceSearchQuery = it },
                    placeholder = {
                        Text(
                            "Search by voucher number or party name",
                            color = AppColors.textHint
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            AppIcons.Search,
                            contentDescription = null,
                            tint = AppColors.textHint
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Surface.card,
                        unfocusedContainerColor = Surface.card,
                        focusedTextColor = AppColors.textPrimary,
                        unfocusedTextColor = AppColors.textPrimary
                    )
                )
                val returnInvoicesListState = rememberLazyListState()
                val returnListBlocker = rememberBoundedListScrollBlocker(returnInvoicesListState)
                val returnScrollable by remember {
                    derivedStateOf {
                        returnInvoicesListState.canScrollForward ||
                                returnInvoicesListState.canScrollBackward
                    }
                }
                LazyColumn(
                    state = returnInvoicesListState,
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .nestedScroll(returnListBlocker)
                        .padding(end = if (returnScrollable) 12.dp else 0.dp)
                        .verticalFadeEdges(returnInvoicesListState, fadeColor = Surface.card),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(returnSourceInvoices, key = { it.id }) { invoice ->
                        val partyName = partyNameById[invoice.partyId].orEmpty()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    coroutineScope.launch {
                                        restoreReturnSourceInvoice(invoice)
                                        showReturnInvoiceSheet = false
                                    }
                                },
                            shape = ShapeTokens.input,
                            color = Surface.card,
                            border = BorderStroke(
                                com.mavo.app.ui.DimensionTokens.borderThin,
                                AppColors.inputBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    invoice.voucherNo,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                                Text(partyName, fontSize = 13.sp, color = AppColors.textHint)
                                Text(
                                    "${Utils.formatDate(invoice.date)}  •  ${
                                        Utils.formatIndianCurrency(
                                            invoice.netAmount
                                        )
                                    }",
                                    fontSize = 13.sp,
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
            godowns = godowns,
            isService = profile?.sellingType.equals("Services", ignoreCase = true),
            previousFyAggregateTurnover = profile?.previousFyAggregateTurnover ?: 0.0,
            maxSourceQty = editingItemIndex?.let { index ->
                lineItems.getOrNull(index)?.sourceItemId?.let(conversionQtyLimits::get)
            },
            onDismiss = {
                showItemEntrySheet = false
                editingItemIndex = null
            },
            onSave = { item ->
                val idx = editingItemIndex
                if (idx != null && idx < lineItems.size) {
                    lineItems[idx] = item
                } else {
                    lineItems.add(item)
                }
                editingItemIndex = null
            },
            onCreateProduct = {
                showItemEntrySheet = false
                editingItemIndex = null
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
            }
        )
    }
}
