@file:Suppress("DEPRECATION")

package com.mavo.app.ui.screens

import com.mavo.app.ui.theme.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.data.filterHsnInput
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.InterFontFamily
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import com.mavo.app.ui.theme.TextDark
import com.mavo.app.ui.theme.TextGray
import com.mavo.app.ui.theme.TextHint
import com.mavo.app.ui.theme.darkDropdownItemColors
import com.mavo.app.ui.theme.mavoInputColors
import java.util.UUID

private val GST_OPTIONS = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

@OptIn(ExperimentalMaterial3Api::class)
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

    var productName by remember { mutableStateOf(existingItem?.productName ?: "") }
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
        mutableStateOf(existingItem?.let { if (it.discount == 0.0) "" else it.discount.toString() } ?: "")
    }
    val discountType = "PERCENT"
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
    val discAmount = subtotal * discount / 100.0
    val taxable = (subtotal - discAmount).coerceAtLeast(0.0)
    val gstAmount = if (hasGst) taxable * gstRate / 100.0 else 0.0
    val itemTotal = taxable + gstAmount

    fun applyProductSelection(prod: Product) {
        Snapshot.withMutableSnapshot {
            productId = prod.id
            productName = prod.name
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

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (isEditing) "Edit Item" else "Add Item",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            // FIELD 1 — Product name header with "Create new" button on the right side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Item / Product Name", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { onCreateProduct(productName) },
                    shape = ShapeTokens.pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.utilityBg,
                        contentColor = ThemeColors.utilityContent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "+ Create new",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }

            // Dropdown list shown ABOVE the text field when expanded, with dividers
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showProductDropdown && filteredProducts.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
                        elevation = CardDefaults.cardElevation(4.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp)
                        ) {
                            filteredProducts.forEachIndexed { index, prod ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = AppColors.divider,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            applyProductSelection(prod)
                                            showProductDropdown = false
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, color = TextDark, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(
                                            "HSN: ${prod.hsnCode} | Rate: ₹${prod.saleRate}",
                                            color = TextGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = productName,
                    onValueChange = {
                        productName = it
                        productId = ""
                        showProductDropdown = true
                        nameError = false
                    },
                    placeholder = { Text("Search or type product name", color = TextHint) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) showProductDropdown = true },
                    colors = fieldColors,
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            AppIcons.ChevronDown,
                            null,
                            tint = TextGray,
                            modifier = Modifier.clickable { showProductDropdown = !showProductDropdown }
                        )
                    }
                )
            }
            if (nameError) Text("Product name is required", color = AppColors.error, fontSize = 11.sp)

            // FIELD 2 — HSN
            Text("HSN/SAC Code", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = hsnCode,
                onValueChange = { hsnCode = filterHsnInput(it) },
                placeholder = { Text("Numbers only", color = TextHint) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                singleLine = true
            )

            // 2x2 Format for Quantity, Unit, Rate, Discount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quantity
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Quantity", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    DecimalInputField(
                        value = qtyText,
                        onValueChange = { qtyText = it; qtyError = false },
                        label = "",
                        isError = qtyError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (qtyError) Text("Qty > 0 required", color = AppColors.error, fontSize = 10.sp)
                }

                // Unit (blank initially, updates automatically when product selected, no dropdown)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Unit", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        placeholder = { Text("e.g. PCS", color = TextHint) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors,
                        singleLine = true,
                        textStyle = TextStyle(color = AppColors.textPrimary, fontFamily = InterFontFamily, fontSize = 15.sp, fontFeatureSettings = "tnum")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Rate
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Rate (₹)", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    DecimalInputField(
                        value = rateText,
                        onValueChange = { rateText = it; rateError = false },
                        label = "",
                        isError = rateError,
                        prefix = { Text("₹", color = TextDark) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (rateError) Text("Rate > 0 required", color = AppColors.error, fontSize = 10.sp)
                }

                // Discount (%)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Discount (%)", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    DecimalInputField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = "",
                        placeholder = { Text("%", color = TextHint) },
                        suffix = { Text("%", color = TextDark) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // GST Rate
            if (hasGst) {
                Text("GST Rate", color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gstExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            colors = fieldColors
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
                border = androidx.compose.foundation.BorderStroke(1.dp, Surface.cardBorder)
            ) {
                Column(Modifier.padding(16.dp)) {
                    CalcLine("Net Item total", Utils.formatIndianCurrency(itemTotal), bold = true)
                }
            }

            // Bottom Add button only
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
                modifier = Modifier.fillMaxWidth(),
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
            fontSize = if (bold) 14.sp else 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            value,
            color = TextDark,
            fontSize = if (bold) 14.sp else 12.sp,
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
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null
) {
    var displayValue by remember { mutableStateOf(value) }
    var hadFocus by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (!hadFocus) displayValue = value
    }

    OutlinedTextField(
        value = displayValue,
        onValueChange = { newVal ->
            val filtered = filterDecimalInput(newVal)
            displayValue = filtered
            onValueChange(filtered)
        },
        label = if (label.isNotBlank()) ({ Text(label, color = TextGray, fontSize = 12.sp) }) else null,
        placeholder = placeholder,
        modifier = modifier.onFocusChanged { focus ->
            if (focus.isFocused) {
                hadFocus = true
                if (displayValue == "0" || displayValue == "0.0" || displayValue == "0.00") {
                    displayValue = ""
                    onValueChange("")
                }
            } else {
                hadFocus = false
                if (displayValue.isBlank()) {
                    displayValue = "0"
                    onValueChange("0")
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        isError = isError,
        prefix = prefix,
        suffix = suffix,
        colors = mavoInputColors(),
        textStyle = TextStyle(color = AppColors.textPrimary, fontFamily = InterFontFamily, fontSize = 15.sp, fontFeatureSettings = "tnum")
    )
}
