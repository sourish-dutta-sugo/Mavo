package com.mavo.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.ElevationTokens
import com.mavo.app.ui.LayoutTokens
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.NumericFontFamily
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.m3SpringPress
import com.mavo.app.ui.premiumClickable
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3WindowSizeClassApi::class
)
@Composable
fun BillingScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val productsReadState by viewModel.productsUiState.collectAsStateWithLifecycle()
    val partiesReadState by viewModel.partiesUiState.collectAsStateWithLifecycle()
    val products = productsReadState.valueOrEmpty()
    val parties = partiesReadState.valueOrEmpty()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val cart = remember { mutableStateListOf<VoucherItem>() }
    var selectedUnitFilter by remember { mutableStateOf("ALL") }
    var walkInCustomer by remember { mutableStateOf(true) }
    var selectedPartyId by remember { mutableStateOf<String?>(null) }
    var paymentMode by remember { mutableStateOf("CASH") }
    var search by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    // Use the app-provided (real) window size class.
    val widthSizeClass = LocalAppWindowSizeClass.current

    val filteredProducts = remember(products, selectedUnitFilter, search) {
        products.filter {
            (selectedUnitFilter == "ALL" || it.unit == selectedUnitFilter) &&
                    it.name.contains(search, true)
        }
    }
    val rawTotal = cart.sumOf { it.totalAmount }
    val total = Math.round(rawTotal).toDouble()
    val roundOff = total - rawTotal
    val billingIsIgst = remember(profile, parties, selectedPartyId) {
        val party = parties.find { it.id == selectedPartyId }
        isInterstateSupply(party, profile)
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = theme.accentPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    AppIcons.Bolt,
                                    contentDescription = null,
                                    tint = theme.accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                "Express Counter Billing",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = theme.textPrimary
                            )
                            Text(
                                "Material 3 POS Terminal",
                                fontSize = 10.sp,
                                color = theme.textTertiary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.m3SpringPress()
                    ) {
                        Icon(
                            AppIcons.Back,
                            contentDescription = "Back",
                            tint = theme.textPrimary
                        )
                    }
                },
                actions = {
                    if (cart.isNotEmpty()) {
                        AssistChip(
                            onClick = { cart.clear() },
                            label = {
                                Text(
                                    "Clear Cart (${cart.sumOf { it.qty.toInt() }})",
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    AppIcons.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = theme.backgroundTertiary,
                                labelColor = theme.textSecondary
                            ),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .m3SpringPress()
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = theme.backgroundSecondary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Customer Type & Party Selection Section
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = theme.backgroundSecondary),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = ElevationTokens.card),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.User,
                                contentDescription = null,
                                tint = theme.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                if (walkInCustomer) "Walk-in Customer" else "Select Customer / Party",
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary,
                                fontSize = 13.sp
                            )
                        }
                        Switch(
                            checked = walkInCustomer,
                            onCheckedChange = {
                                walkInCustomer = it
                                if (it) selectedPartyId = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = theme.accentPrimary,
                                uncheckedBorderColor = theme.textTertiary
                            )
                        )
                    }

                    if (!walkInCustomer) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            UiLoadStateNotice(partiesReadState, viewModel::retryFailedReads)
                            if (partiesReadState.blocksContent()) {
                                Spacer(modifier = Modifier.height(8.dp))
                            } else if (parties.isEmpty()) {
                                Text(
                                    "No customers available.",
                                    color = theme.textTertiary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    parties.filter { it.type == "CUSTOMER" || it.type == "BOTH" }
                                        .take(8).forEach { party ->
                                        val isSelected = selectedPartyId == party.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedPartyId = if (isSelected) null else party.id
                                            },
                                            label = { Text(party.name, fontSize = 13.sp) },
                                            leadingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        AppIcons.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = theme.accentPrimary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                containerColor = theme.backgroundTertiary,
                                                labelColor = theme.textPrimary
                                            ),
                                            modifier = Modifier.m3SpringPress()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Products Grid vs Cart Summary
            ResponsivePaneLayout(
                widthSizeClass = widthSizeClass,
                modifier = Modifier.weight(1f),
                productContent = {
                    // Product Selection Column
                    val productPickerScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(productPickerScroll)
                            .verticalFadeEdges(productPickerScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = {
                                Text(
                                    "Search items...",
                                    color = theme.textTertiary,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    AppIcons.Search,
                                    contentDescription = null,
                                    tint = theme.accentPrimary
                                )
                            },
                            trailingIcon = if (search.isNotEmpty()) {
                                {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(
                                            AppIcons.Clear,
                                            contentDescription = "Clear",
                                            tint = theme.textTertiary
                                        )
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accentPrimary,
                                unfocusedBorderColor = theme.backgroundTertiary,
                                focusedContainerColor = theme.backgroundSecondary,
                                unfocusedContainerColor = theme.backgroundSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Unit Filter Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("ALL" to "All")
                                .plus(products.map { it.unit }.distinct().take(3).map { it to it })
                                .forEach { (value, label) ->
                                    val isSelected = selectedUnitFilter == value
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedUnitFilter = value },
                                        label = { Text(label, fontSize = 10.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = theme.accentPrimary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            containerColor = theme.backgroundSecondary,
                                            labelColor = theme.textSecondary
                                        ),
                                        modifier = Modifier.m3SpringPress()
                                    )
                                }
                        }

                        UiLoadStateNotice(productsReadState, viewModel::retryFailedReads)
                        if (productsReadState.blocksContent()) {
                            Spacer(modifier = Modifier.height(32.dp))
                        } else if (filteredProducts.isEmpty()) {
                            Text(
                                if (products.isEmpty()) "No products available." else "No matching products.",
                                color = theme.textTertiary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            // Products list
                            filteredProducts.forEach { product ->
                                ElevatedCard(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.elevatedCardColors(containerColor = theme.backgroundSecondary),
                                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .premiumClickable {
                                            val existing =
                                                cart.indexOfFirst { it.productId == product.id }
                                            if (existing >= 0) {
                                                val current = cart[existing]
                                                cart[existing] = current.copy(qty = current.qty + 1)
                                                    .withBillingTax(billingIsIgst)
                                            } else {
                                                cart.add(product.toBillingItem(billingIsIgst))
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(16.dp)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                product.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = theme.textPrimary
                                            )
                                            Text(
                                                "Stock: ${product.currentStock} ${product.unit}",
                                                fontSize = 10.sp,
                                                color = theme.textTertiary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                Utils.formatIndianCurrency(product.saleRate),
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NumericFontFamily,
                                                fontSize = 13.sp,
                                                color = theme.accentPrimary
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = theme.accentPrimary.copy(alpha = 0.1f),
                                                modifier = Modifier.padding(top = 8.dp)
                                            ) {
                                                Icon(
                                                    AppIcons.Add,
                                                    contentDescription = "Add",
                                                    tint = theme.accentPrimary,
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                cartContent = {

                    // Cart & Payment Column
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    AppIcons.ShoppingCart,
                                    contentDescription = null,
                                    tint = theme.accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Current Cart",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = theme.textPrimary
                                )
                            }
                            if (cart.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = theme.accentPrimary,
                                ) {
                                    Text(
                                        "${cart.sumOf { it.qty.toInt() }} items",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 8.dp
                                        )
                                    )
                                }
                            }
                        }

                        // Cart Items List
                        val cartListState = rememberLazyListState()
                        LazyColumn(
                            state = cartListState,
                            modifier = Modifier
                                .weight(1f)
                                .verticalFadeEdges(cartListState),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(cart, key = { it.id }) { item ->
                                OutlinedCard(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.outlinedCardColors(containerColor = theme.backgroundSecondary),
                                    modifier = Modifier.fillMaxWidth()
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
                                                item.productName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = theme.textPrimary
                                            )
                                            Text(
                                                "${item.qty.toInt()} x ${
                                                    Utils.formatIndianCurrency(
                                                        item.rate
                                                    )
                                                }",
                                                fontSize = 10.sp,
                                                fontFamily = NumericFontFamily,
                                                color = theme.textSecondary
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val newQty = item.qty - 1
                                                    if (newQty <= 0.0) {
                                                        cart.remove(item)
                                                    } else {
                                                        val index =
                                                            cart.indexOfFirst { it.id == item.id }
                                                        cart[index] = item.copy(qty = newQty)
                                                            .withBillingTax(billingIsIgst)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .m3SpringPress()
                                            ) {
                                                Icon(
                                                    AppIcons.Remove,
                                                    contentDescription = "Reduce",
                                                    tint = theme.accentPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            Text(
                                                Utils.formatIndianCurrency(item.totalAmount),
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NumericFontFamily,
                                                fontSize = 13.sp,
                                                color = theme.textPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )

                                            IconButton(
                                                onClick = {
                                                    val index =
                                                        cart.indexOfFirst { it.id == item.id }
                                                    val newQty = item.qty + 1
                                                    cart[index] = item.copy(qty = newQty)
                                                        .withBillingTax(billingIsIgst)
                                                },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .m3SpringPress()
                                            ) {
                                                Icon(
                                                    AppIcons.Add,
                                                    contentDescription = "Increase",
                                                    tint = theme.accentPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Payment Mode Selector
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "CASH" to "Cash",
                                "UPI" to "UPI QR",
                                "CARD" to "Bank/Card"
                            ).forEach { (mode, label) ->
                                val isSelected =
                                    paymentMode == (if (mode == "CARD") "BANK" else mode)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        paymentMode = if (mode == "CARD") "BANK" else mode
                                    },
                                    label = {
                                        Text(
                                            label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                AppIcons.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = theme.accentPrimary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = theme.backgroundSecondary,
                                        labelColor = theme.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .m3SpringPress()
                                )
                            }
                        }

                        // Total Amount Display
                        ElevatedCard(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = theme.accentLight
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = ElevationTokens.card),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "NET PAYABLE TOTAL",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.accentPrimary
                                    )
                                    Text(
                                        "Incl. GST Taxes",
                                        fontSize = 10.sp,
                                        color = theme.textTertiary
                                    )
                                }
                                Text(
                                    Utils.formatIndianCurrency(total),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NumericFontFamily,
                                    color = theme.accentPrimary
                                )
                            }
                        }

                        // Final Submit Button
                        Button(
                            enabled = !isSaving,
                            onClick = {
                                if (isSaving) return@Button
                                if (cart.isEmpty()) {
                                    Toast.makeText(
                                        viewModel.getApplication(),
                                        "Please add items to cart",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    isSaving = true
                                    val now = System.currentTimeMillis()
                                    coroutineScope.launch {
                                        val voucherNo = runCatching {
                                            viewModel.generateNextVoucherNo("SALE", now)
                                        }.getOrElse { error ->
                                            isSaving = false
                                            Toast.makeText(
                                                viewModel.getApplication(),
                                                error.message
                                                    ?: "Failed to generate voucher number",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@launch
                                        }
                                        val finalItems =
                                            cart.map { it.withBillingTax(billingIsIgst) }
                                        val itemsRawTotal = finalItems.sumOf { it.totalAmount }
                                        val roundedNet = Math.round(itemsRawTotal).toDouble()
                                        viewModel.saveVoucher(
                                            voucher = Voucher(
                                                id = UUID.randomUUID().toString(),
                                                voucherNo = voucherNo,
                                                type = "SALE",
                                                date = now,
                                                partyId = selectedPartyId,
                                                narration = "Counter POS sale",
                                                taxableAmount = finalItems.sumOf { it.taxableAmount },
                                                cgst = finalItems.sumOf { it.cgstAmount },
                                                sgst = finalItems.sumOf { it.sgstAmount },
                                                igst = finalItems.sumOf { it.igstAmount },
                                                roundOff = roundedNet - itemsRawTotal,
                                                netAmount = roundedNet,
                                                paymentMode = paymentMode,
                                                chequeNo = null,
                                                chequeDate = null,
                                                bankName = null,
                                                isIgst = billingIsIgst,
                                                status = "POSTED"
                                            ),
                                            items = finalItems,
                                            partyName = parties.find { it.id == selectedPartyId }?.name,
                                            onSuccess = {
                                                isSaving = false
                                                cart.clear()
                                                Toast.makeText(
                                                    viewModel.getApplication(),
                                                    "Counter sale invoice saved",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            onError = { err ->
                                                isSaving = false
                                                Toast.makeText(
                                                    viewModel.getApplication(),
                                                    err.message ?: "Failed to save counter bill",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.accentPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .m3SpringPress()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        AppIcons.PointOfSale,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    if (isSaving) "Saving..." else "GENERATE BILL",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            )
        }
    }

}

internal fun VoucherItem.withBillingTax(isIgst: Boolean): VoucherItem {
    val taxable = qty * rate
    val gst = taxable * gstRate / 100.0
    return copy(
        taxableAmount = taxable,
        cgstAmount = if (isIgst) 0.0 else gst / 2.0,
        sgstAmount = if (isIgst) 0.0 else gst / 2.0,
        igstAmount = if (isIgst) gst else 0.0,
        totalAmount = taxable + gst
    )
}

private fun Product.toBillingItem(isIgst: Boolean = false): VoucherItem = VoucherItem(
    id = UUID.randomUUID().toString(),
    voucherId = "",
    productId = id,
    productName = name,
    hsnCode = hsnCode,
    qty = 1.0,
    unit = unit,
    rate = saleRate,
    discount = 0.0,
    discountType = "AMOUNT",
    taxableAmount = saleRate,
    gstRate = gstRate,
    cgstAmount = 0.0,
    sgstAmount = 0.0,
    igstAmount = 0.0,
    totalAmount = saleRate
).withBillingTax(isIgst)

internal fun usesSplitPane(widthSizeClass: WindowWidthSizeClass): Boolean =
    widthSizeClass == WindowWidthSizeClass.Expanded

@Composable
internal fun ResponsivePaneLayout(
    widthSizeClass: WindowWidthSizeClass,
    modifier: Modifier = Modifier,
    productContent: @Composable () -> Unit,
    cartContent: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            productContent()
            cartContent()
        }
    ) { measurables, constraints ->
        val isExpanded = usesSplitPane(widthSizeClass)
        val gap = if (isExpanded) LayoutTokens.paneGap else LayoutTokens.compactPaneGap
        val safeGap = gap.roundToPx().coerceAtMost(constraints.maxWidth)

        if (isExpanded) {
            val paneWidth = ((constraints.maxWidth - safeGap) / 2).coerceAtLeast(0)
            val paneConstraints = constraints.copy(
                minWidth = 0,
                maxWidth = paneWidth,
                minHeight = 0
            )
            val placeables = measurables.map { it.measure(paneConstraints) }
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(constraints.maxWidth, height) {
                placeables[0].placeRelative(0, 0)
                placeables[1].placeRelative(paneWidth + safeGap, 0)
            }
        } else {
            val paneHeight = ((constraints.maxHeight - safeGap) / 2).coerceAtLeast(0)
            val paneConstraints = constraints.copy(
                minWidth = 0,
                minHeight = 0,
                maxHeight = paneHeight
            )
            val placeables = measurables.map { it.measure(paneConstraints) }
            val width = placeables.maxOfOrNull { it.width } ?: 0
            layout(width, paneHeight * 2 + safeGap) {
                placeables[0].placeRelative(0, 0)
                placeables[1].placeRelative(0, paneHeight + safeGap)
            }
        }
    }
}
