package com.mavo.app.ui.screens.tablet

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.mavo.app.ui.theme.AppIcons
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.SearchField
import com.mavo.app.ui.components.HeaderCreateButton
import com.mavo.app.ui.theme.BrandColors
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.mavo.app.ui.screens.BarcodeScannerDialog
import com.mavo.app.ui.screens.HsnSearchDialog
import com.mavo.app.ui.screens.ProductOptionalFields

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.UiLoadState
import com.mavo.app.ui.components.UiLoadStateNotice
import com.mavo.app.ui.components.blocksContent
import com.mavo.app.ui.components.valueOrEmpty
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.animation.premiumCombinedClickable
import com.mavo.app.ui.screens.ProductDeleteSheet
import com.mavo.app.ui.animation.premiumFabEntrance
import com.mavo.app.ui.animation.pressScale
import com.mavo.app.ui.components.PrimaryButton
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.SecondaryButton
import com.mavo.app.ui.components.WizardHeader
import com.mavo.app.ui.components.WizardTitle
import com.mavo.app.ui.components.ZbField
import com.mavo.app.ui.selection.UniversalSelectionController
import com.mavo.app.ui.selection.UniversalSelectionTopAppBar
import com.mavo.app.ui.selection.UniversalSelectionIndicator
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Ink
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.InterFontFamily
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import com.mavo.app.ui.theme.mavoInputColors
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

import com.mavo.app.ui.screens.common.ProductSheetMode

private data class ProductEditorState(
    val id: String? = null,
    val name: String = "",
    val hsnCode: String = "",
    val unit: String = "",
    val saleRate: String = "",
    val purchaseRate: String = "",
    val gstRate: String = "18",
    val openingStock: String = "0",
    val currentStock: String = "0",
    val lowStockThreshold: String = "5",
    val enableStockAlert: Boolean = false,
    val secondaryUnit: String = "",
    val conversionFactor: String = "1",
    val batchEnabled: Boolean = false,
    val batchNumber: String = "",
    val expiryEnabled: Boolean = false,
    val expiryDate: String = "",
    val serialEnabled: Boolean = false
)

private fun Product.toEditorState() = ProductEditorState(
    id = id,
    name = name,
    hsnCode = hsnCode,
    unit = unit,
    saleRate = saleRate.toString(),
    purchaseRate = purchaseRate.toString(),
    gstRate = gstRate.toInt().toString(),
    openingStock = openingStock.toString(),
    currentStock = currentStock.toString(),
    lowStockThreshold = lowStockThreshold.toString(),
    enableStockAlert = enableStockAlert,
    secondaryUnit = secondaryUnit,
    conversionFactor = conversionFactor.toString(),
    batchEnabled = batchEnabled,
    batchNumber = batchNumber,
    expiryEnabled = expiryEnabled,
    expiryDate = expiryDate,
    serialEnabled = serialEnabled
)

fun Product.isLowStockAlertTriggered(): Boolean =
    enableStockAlert && currentStock <= lowStockThreshold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletProductsScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLowStock: () -> Unit
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    val productsConfig = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscapeWindow = productsConfig.screenWidthDp > productsConfig.screenHeightDp
    val productsReadState by viewModel.productsUiState.collectAsState()
    val products = productsReadState.valueOrEmpty()
    var searchQuery by remember { mutableStateOf("") }
    val productsListState = rememberLazyListState()
    val productsGridState = rememberLazyGridState()
    var savedScrollIndex by remember { mutableStateOf(0) }
    var savedScrollOffset by remember { mutableStateOf(0) }
    var savedScrollProductId by remember { mutableStateOf<String?>(null) }
    var hasSavedScroll by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf<ProductSheetMode?>(null) }
    var editingProductId by remember { mutableStateOf<String?>(null) }
    val openCreateProduct by viewModel.openCreateProduct.collectAsState()
    LaunchedEffect(openCreateProduct) {
        if (openCreateProduct) {
            sheetMode = ProductSheetMode.ADD
            viewModel.setOpenCreateProduct(false)
        }
    }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var actionProduct by remember { mutableStateOf<Product?>(null) }
    val selectionController = remember { UniversalSelectionController() }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var deleteConfirmProductIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase(Locale.US) }
    val filteredProducts = remember(products, normalizedQuery) {
        products.filter { product ->
            val haystack = "${product.name} ${product.hsnCode} ${product.barcodeValue}".lowercase(Locale.US)
            normalizedQuery.isEmpty() || haystack.contains(normalizedQuery)
        }
    }

    // Restore the pre-search scroll place when the query is cleared, so
    // closing search leaves the user where they were in the list/grid.
    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty() && hasSavedScroll && filteredProducts.isNotEmpty()) {
            hasSavedScroll = false
            // Restore by product ID: a grid row index is not a list index
            // after rotation switches the layout.
            val byIdIndex = filteredProducts.indexOfFirst { it.id == savedScrollProductId }
            val targetIndex = if (byIdIndex >= 0) byIdIndex
                else savedScrollIndex.coerceAtMost(filteredProducts.lastIndex)
            if (isLandscapeWindow) {
                productsGridState.scrollToItem(targetIndex, savedScrollOffset)
            } else {
                productsListState.scrollToItem(targetIndex, savedScrollOffset)
            }
        }
    }

    val lowStockCount = remember(filteredProducts) {
        filteredProducts.count { it.currentStock <= 0.0 || it.isLowStockAlertTriggered() }
    }

    BackHandler(enabled = sheetMode != null) {
        sheetMode = null
        editingProductId = null
    }
    BackHandler(enabled = selectedProduct != null) {
        selectedProduct = null
    }

    if (sheetMode != null) {
        ProductEditorScreen(
            viewModel = viewModel,
            mode = sheetMode ?: ProductSheetMode.ADD,
            existingProduct = products.find { it.id == editingProductId },
            onDismiss = {
                sheetMode = null
                editingProductId = null
            }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.screenBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (selectionController.isSelectionActive) {
                UniversalSelectionTopAppBar(
                    controller = selectionController,
                    visibleItemCount = filteredProducts.size,
                    onClose = { selectionController.exitSelection() },
                    onSelectAll = { selectionController.toggleSelectAll(filteredProducts.map { it.id }) },
                    onDelete = {
                        deleteConfirmProductIds = selectionController.selectedIdsSnapshot().toList()
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack,
                        size = 56
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Manage Products",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (isLandscapeWindow) {
                        HeaderCreateButton(
                            onClick = {
                                editingProductId = null
                                sheetMode = ProductSheetMode.ADD
                            },
                            contentDescription = "Add Product",
                            testTag = "add_product_fab"
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            // Same lime squircle create button as Vouchers/Parties (shell
            // FAB metrics); landscape uses the header-line button instead.
            if (!isLandscapeWindow) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .premiumFabEntrance()
                        .pressScale()
                        .clip(RoundedCornerShape(20.dp))
                        .background(BrandColors.mangoPunch)
                        .border(1.dp, BrandColors.aubergineInk.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .clickable {
                            editingProductId = null
                            sheetMode = ProductSheetMode.ADD
                        }
                        .testTag("add_product_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AppIcons.Add,
                        contentDescription = "Add Product",
                        tint = BrandColors.aubergineInk,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        },
        bottomBar = {
            // Samsung-style bottom search bar: thumb-reachable, rides above
            // the keyboard, same field on phone and tablet.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.screenBg)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(horizontal = 48.dp, vertical = 12.dp)
            ) {
                SearchField(
                    value = searchQuery,
                    onValueChange = { newQuery ->
                        if (searchQuery.isEmpty() && newQuery.isNotEmpty()) {
                            if (isLandscapeWindow) {
                                savedScrollIndex = productsGridState.firstVisibleItemIndex
                                savedScrollOffset = productsGridState.firstVisibleItemScrollOffset
                            } else {
                                savedScrollIndex = productsListState.firstVisibleItemIndex
                                savedScrollOffset = productsListState.firstVisibleItemScrollOffset
                            }
                            savedScrollProductId = filteredProducts.getOrNull(savedScrollIndex)?.id
                            hasSavedScroll = true
                        }
                        searchQuery = newQuery
                    },
                    placeholder = "Search products",
                    shape = RoundedCornerShape(28.dp),
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    AppIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier.size(20.dp).testTag("product_search_clear")
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("product_search_bar")
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .widthIn(max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .background(AppColors.screenBg)
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            UiLoadStateNotice(
                state = productsReadState,
                onRetry = viewModel::retryFailedReads
            )

            if (lowStockCount > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppColors.warning.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable { onNavigateToLowStock() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.warningBg)
                ) {
                    Text(
                        text = "$lowStockCount product(s) need stock attention. Tap to review.",
                        modifier = Modifier.padding(16.dp),
                        color = AppColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (productsReadState.blocksContent()) {
                Spacer(modifier = Modifier.weight(1f))
            } else if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No products configured yet.", color = AppColors.textSecondary, fontSize = 14.sp)
                }
            } else {
                if (selectionController.isSelectionActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectionController.toggleSelectAll(filteredProducts.map { it.id }) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UniversalSelectionIndicator(
                            isSelected = selectionController.isAllSelected(filteredProducts.size)
                        )
                        Text(
                            text = if (selectionController.isAllSelected(filteredProducts.size)) "Deselect all" else "Select all",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.textPrimary
                        )
                    }
                }
                // Landscape: two product cards per row (the wide screen is
                // used sideways); portrait stays one card per row.
                if (isLandscapeWindow) {
                    LazyVerticalGrid(
                        state = productsGridState,
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        gridItemsIndexed(items = filteredProducts, key = { _, product -> product.id }) { index, product ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                            ProductRow(
                                product = product,
                                isSelected = selectionController.isSelected(product.id),
                                selectionActive = selectionController.isSelectionActive,
                                onOpenDetail = { if (selectionController.isSelectionActive) selectionController.toggleSelection(product.id) else selectedProduct = product },
                                onEdit = {
                                    editingProductId = product.id
                                    sheetMode = ProductSheetMode.EDIT
                                },
                                onDelete = { actionProduct = product },
                                onMore = { actionProduct = product },
                                onLongPress = { selectionController.enterSelection(product.id) }
                            )
                            // Vertical divider centred in the 14dp gap
                            // between the two landscape columns.
                            if (index % 2 == 0 && index + 1 < filteredProducts.size) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .offset(x = 7.dp)
                                        .height(76.dp)
                                        .width(1.5.dp)
                                        .background(AppColors.divider)
                                )
                            }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = productsListState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 112.dp)
                    ) {
                        items(items = filteredProducts, key = { it.id }) { product ->
                            Box(modifier = Modifier.animateItem()) {
                            ProductRow(
                                product = product,
                                isSelected = selectionController.isSelected(product.id),
                                selectionActive = selectionController.isSelectionActive,
                                onOpenDetail = { if (selectionController.isSelectionActive) selectionController.toggleSelection(product.id) else selectedProduct = product },
                                onEdit = {
                                    editingProductId = product.id
                                    sheetMode = ProductSheetMode.EDIT
                                },
                                onDelete = { actionProduct = product },
                                onMore = { actionProduct = product },
                                onLongPress = { selectionController.enterSelection(product.id) }
                            )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            title = { Text(product.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HSN: ${product.hsnCode.ifBlank { "N/A" }}")
                    Text("Unit: ${product.unit}")
                    Text("Sale Rate: ${Utils.formatIndianCurrency(product.saleRate)}")
                    Text("Purchase Rate: ${Utils.formatIndianCurrency(product.purchaseRate)}")
                    Text("GST: ${product.gstRate}%")
                    Text("Opening Stock: ${product.openingStock}")
                    Text("Current Stock: ${product.currentStock}")
                    if (product.enableStockAlert) {
                        Text("Low stock alert below ${product.lowStockThreshold}")
                    } else {
                        Text("Low stock alert disabled")
                    }
                    if (product.barcodeValue.isNotBlank()) {
                        Text("Barcode: ${product.barcodeValue}")
                    }
                    if (product.secondaryUnit.isNotBlank()) {
                        Text("Secondary Unit: ${product.secondaryUnit} (${product.conversionFactor} ${product.unit})")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedProduct = null
                        editingProductId = product.id
                        sheetMode = ProductSheetMode.EDIT
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.deleteBg,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    shape = ShapeTokens.pillShape,
                    modifier = Modifier.pressScale()
                ) {
                    Text("Edit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedProduct = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppColors.error)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (deleteConfirmProductIds.isNotEmpty()) {
        val deleteCount = deleteConfirmProductIds.size
        val selectedProducts = filteredProducts.filter { it.id in deleteConfirmProductIds }
        ProductDeleteSheet(
            visible = true,
            count = deleteCount,
            stockUnits = selectedProducts.sumOf { it.currentStock },
            stockValue = selectedProducts.sumOf { it.currentStock * it.purchaseRate },
            onConfirm = {
                deleteConfirmProductIds.forEach { id -> viewModel.deleteProduct(id) }
                selectionController.exitSelection()
                deleteConfirmProductIds = emptyList()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(if (deleteCount == 1) "Product deleted." else "$deleteCount products deleted.")
                }
            },
            onDismiss = { deleteConfirmProductIds = emptyList() }
        )
    }

    actionProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { actionProduct = null },
            title = { Text(product.name) },
            text = { Text("Choose an action for this product.") },
            confirmButton = {
                Button(
                    onClick = {
                        actionProduct = null
                        editingProductId = product.id
                        sheetMode = ProductSheetMode.EDIT
                    },
                    modifier = Modifier.pressScale()
                ) {
                    Text("Edit")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.deleteProduct(product.id)
                            actionProduct = null
                        }
                    ) {
                        Text("Delete", color = AppColors.error)
                    }
                    TextButton(onClick = { actionProduct = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ProductRow(
    product: Product,
    isSelected: Boolean,
    selectionActive: Boolean,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMore: () -> Unit,
    onLongPress: () -> Unit
) {
    val stock = product.currentStock
    val threshold = product.lowStockThreshold
    val isOut = stock <= 0.0
    val isLow = stock <= threshold || product.isLowStockAlertTriggered()
    val statusText = if (isOut) "Out of Stock" else if (isLow) "Low Stock" else "In Stock"
    val dotColor = if (isOut) AppColors.error else if (isLow) AppColors.warning else AppColors.success

    Card(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .then(
                Modifier.border(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) AppColors.primary else Surface.cardBorder,
                    shape = ShapeTokens.card
                )
            )
            .premiumCombinedClickable(
                onClick = onOpenDetail,
                onLongClick = onLongPress
            ),
        shape = ShapeTokens.card,
        colors = CardDefaults.cardColors(containerColor = if (isSelected) AppColors.primary.copy(alpha = 0.06f) else AppColors.cardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left part (60%)
            Row(
                modifier = Modifier
                    .weight(0.6f)
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectionActive) {
                    UniversalSelectionIndicator(isSelected = isSelected)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "HSN: ${product.hsnCode.ifBlank { "N/A" }} | Unit: ${product.stockUnit.ifBlank { product.unit }}",
                        fontSize = 14.sp,
                        color = AppColors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$statusText • $stock ${product.stockUnit.ifBlank { product.unit }}",
                            fontSize = 14.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
            }

            // Vertical divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(76.dp)
                    .background(AppColors.divider)
            )

            // Right part (40%)
            Row(
                modifier = Modifier
                    .weight(0.4f)
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Sales Rate",
                        fontSize = 10.sp,
                        color = AppColors.textTertiary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = Utils.formatIndianCurrency(product.saleRate),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Purchase Rate",
                        fontSize = 10.sp,
                        color = AppColors.textTertiary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = Utils.formatIndianCurrency(product.purchaseRate),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.textPrimary
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        AppIcons.Edit,
                        contentDescription = "Edit Product",
                        tint = AppColors.textSecondary
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ProductEditorScreen(
    viewModel: AppViewModel,
    mode: ProductSheetMode,
    existingProduct: Product?,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var editorState by remember(existingProduct, mode) {
        mutableStateOf(existingProduct?.toEditorState() ?: ProductEditorState())
    }
    var showError by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    var gstExpanded by remember { mutableStateOf(false) }
    var showHsnDialog by remember { mutableStateOf(false) }

    val unitFocusRequester = remember { FocusRequester() }
    val gstFocusRequester = remember { FocusRequester() }
    var isCoreDetailsExpanded by remember { mutableStateOf(true) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }

    val units = listOf("PCS", "KG", "GM", "MG", "LTR", "ML", "BOX", "BAG", "NOS", "MTR")
    val gstRates = listOf("0", "5", "12", "18", "28")
    val scrollState = rememberScrollState()

    if (showHsnDialog) {
        HsnSearchDialog(
            onDismiss = { showHsnDialog = false },
            onSelect = { result ->
                editorState = editorState.copy(hsnCode = result.hsnCode)
                showHsnDialog = false
            },
            initialQuery = editorState.name
        )
    }

    val onSave: () -> Unit = {
        val saleRate = editorState.saleRate.toDoubleOrNull()
        val purchaseRate = editorState.purchaseRate.toDoubleOrNull()
        val gstRate = editorState.gstRate.toDoubleOrNull() ?: 18.0
        val openingStock = editorState.openingStock.toDoubleOrNull() ?: 0.0
        val currentStock = editorState.currentStock.toDoubleOrNull() ?: openingStock
        val lowStockThreshold = editorState.lowStockThreshold.toDoubleOrNull() ?: 5.0
        val conversionFactor = editorState.conversionFactor.toDoubleOrNull() ?: 1.0
        if (editorState.name.isBlank() || saleRate == null || purchaseRate == null) {
            showError = true
            Toast.makeText(context, "Product name, sale price and purchase price are required", Toast.LENGTH_SHORT).show()
            isCoreDetailsExpanded = true
        } else {
            viewModel.saveProduct(
                Product(
                    id = editorState.id ?: UUID.randomUUID().toString(),
                    name = editorState.name.trim(),
                    hsnCode = editorState.hsnCode,
                    unit = editorState.unit.trim().ifBlank { "PCS" },
                    saleRate = saleRate,
                    purchaseRate = purchaseRate,
                    gstRate = gstRate,
                    openingStock = openingStock,
                    currentStock = currentStock,
                    enableStockAlert = editorState.enableStockAlert,
                    lowStockThreshold = lowStockThreshold,
                    stockUnit = editorState.unit.trim().ifBlank { "PCS" },
                    barcodeValue = "",
                    secondaryUnit = editorState.secondaryUnit,
                    conversionFactor = conversionFactor,
                    batchEnabled = editorState.batchEnabled,
                    batchNumber = if (editorState.batchEnabled) editorState.batchNumber.trim() else "",
                    expiryEnabled = editorState.expiryEnabled,
                    expiryDate = if (editorState.expiryEnabled) editorState.expiryDate.trim() else "",
                    serialEnabled = editorState.serialEnabled
                )
            ) {
                onDismiss()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onDismiss,
                size = 56
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = if (mode == ProductSheetMode.EDIT) "Edit Product" else "New Product",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            CircleIconButton(
                icon = AppIcons.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                size = 56
            )
        }
        HorizontalDivider(color = ScreenBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Group 1: Product Information
            CollapsibleSectionCard(
                title = "Product Information",
                subtitle = "Core details, pricing & stock",
                icon = AppIcons.Business,
                isExpanded = isCoreDetailsExpanded,
                onToggle = { isCoreDetailsExpanded = !isCoreDetailsExpanded }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZbField(
                        value = editorState.name,
                        onValueChange = { editorState = editorState.copy(name = it); if (it.isNotBlank()) showError = false },
                        label = "Product name *",
                        placeholder = "e.g. Basmati Rice 5kg"
                    )

                    ExposedDropdownMenuBox(
                        expanded = unitDropdownExpanded,
                        onExpandedChange = { unitDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ZbField(
                            value = editorState.unit,
                            onValueChange = {
                                editorState = editorState.copy(unit = it.uppercase())
                                unitDropdownExpanded = true
                            },
                            label = "Unit",
                            placeholder = "e.g. PCS",
                            modifier = Modifier.fillMaxWidth().menuAnchor().focusRequester(unitFocusRequester),
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded)
                            }
                        )
                        val filteredUnits = units.filter { it.contains(editorState.unit, ignoreCase = true) }
                        if (filteredUnits.isNotEmpty()) {
                            ExposedDropdownMenu(
                                expanded = unitDropdownExpanded,
                                onDismissRequest = { unitDropdownExpanded = false }
                            ) {
                                filteredUnits.forEach { unitOpt ->
                                    DropdownMenuItem(
                                        text = { Text(unitOpt) },
                                        onClick = {
                                            editorState = editorState.copy(unit = unitOpt)
                                            unitDropdownExpanded = false
                                            unitFocusRequester.requestFocus()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ZbField(
                            value = editorState.hsnCode,
                            onValueChange = { editorState = editorState.copy(hsnCode = it.filter { c -> c.isDigit() }.take(8)) },
                            label = "HSN code",
                            modifier = Modifier.weight(1f),
                            trailingIcon = {
                                IconButton(onClick = { showHsnDialog = true }) {
                                    Icon(AppIcons.Search, contentDescription = "Search HSN")
                                }
                            }
                        )
                        ExposedDropdownMenuBox(
                            expanded = gstExpanded,
                            onExpandedChange = { gstExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            ZbField(
                                value = editorState.gstRate,
                                onValueChange = {
                                    editorState = editorState.copy(gstRate = filterDecimalInput(it))
                                    gstExpanded = true
                                },
                                label = "Tax rate (%)",
                                modifier = Modifier.fillMaxWidth().menuAnchor().focusRequester(gstFocusRequester),
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = gstExpanded)
                                }
                            )
                            val filteredGst = gstRates.filter { rate -> rate.contains(editorState.gstRate, ignoreCase = true) }
                            if (filteredGst.isNotEmpty()) {
                                ExposedDropdownMenu(
                                    expanded = gstExpanded,
                                    onDismissRequest = { gstExpanded = false }
                                ) {
                                    filteredGst.forEach { rate ->
                                        DropdownMenuItem(
                                            text = { Text("$rate%") },
                                            onClick = {
                                                editorState = editorState.copy(gstRate = rate)
                                                gstExpanded = false
                                                gstFocusRequester.requestFocus()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        DecimalField(
                            value = editorState.saleRate,
                            onValueChange = { editorState = editorState.copy(saleRate = it) },
                            label = "Sale price *",
                            modifier = Modifier.weight(1f)
                        )
                        DecimalField(
                            value = editorState.purchaseRate,
                            onValueChange = { editorState = editorState.copy(purchaseRate = it) },
                            label = "Purchase price *",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    DecimalField(
                        value = editorState.openingStock,
                        onValueChange = { editorState = editorState.copy(openingStock = it) },
                        label = "Opening stock",
                        modifier = Modifier.fillMaxWidth()
                    )

                    DecimalField(
                        value = editorState.currentStock,
                        onValueChange = { editorState = editorState.copy(currentStock = it) },
                        label = "Current stock",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low stock alert", fontWeight = FontWeight.Medium)
                            Text(
                                if (editorState.enableStockAlert) "Alert enabled when stock reaches threshold"
                                else "Toggle on to set low stock warning threshold",
                                fontSize = 12.sp,
                                color = AppColors.textSecondary
                            )
                        }
                        Switch(
                            checked = editorState.enableStockAlert,
                            onCheckedChange = {
                                editorState = editorState.copy(enableStockAlert = it)
                            }
                        )
                    }

                    if (editorState.enableStockAlert) {
                        Spacer(modifier = Modifier.height(4.dp))
                        DecimalField(
                            value = editorState.lowStockThreshold,
                            onValueChange = { editorState = editorState.copy(lowStockThreshold = it) },
                            label = "Low stock units threshold",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Group 2: Additional Details
            CollapsibleSectionCard(
                title = "Additional Details",
                subtitle = "Secondary unit, batch, expiry & serial",
                icon = AppIcons.Settings,
                isExpanded = isAdditionalDetailsExpanded,
                onToggle = { isAdditionalDetailsExpanded = !isAdditionalDetailsExpanded }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editorState.secondaryUnit,
                            onValueChange = { editorState = editorState.copy(secondaryUnit = it.uppercase()) },
                            label = { Text("Secondary Unit") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        DecimalField(
                            value = editorState.conversionFactor,
                            onValueChange = { editorState = editorState.copy(conversionFactor = it) },
                            label = "Conversion factor",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ProductOptionalFields(
                        showHsn = false,
                        hsnCode = editorState.hsnCode,
                        onHsnChange = { editorState = editorState.copy(hsnCode = it) },
                        onFindHsn = { showHsnDialog = true },
                        batchEnabled = editorState.batchEnabled,
                        onBatchEnabledChange = { editorState = editorState.copy(batchEnabled = it) },
                        batchNumber = editorState.batchNumber,
                        onBatchNumberChange = { editorState = editorState.copy(batchNumber = it) },
                        expiryEnabled = editorState.expiryEnabled,
                        onExpiryEnabledChange = { editorState = editorState.copy(expiryEnabled = it) },
                        expiryDate = editorState.expiryDate,
                        onExpiryDateChange = { editorState = editorState.copy(expiryDate = it) },
                        serialEnabled = editorState.serialEnabled,
                        onSerialEnabledChange = { editorState = editorState.copy(serialEnabled = it) }
                    )
                }
            }

            if (showError) {
                Text(
                    "Please fill required product name, sale price and purchase price before saving.",
                    color = AppColors.error,
                    fontSize = 12.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.cardBg)
                .imePadding()
        ) {
            HorizontalDivider(color = ScreenBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                PrimaryButton(
                    label = if (mode == ProductSheetMode.EDIT) "Update Product" else "Save Product",
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().testTag("save_product_button")
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Surface.sectionHeaderBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = AppColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
                Text(
                    text = if (isExpanded) "−" else "+",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.labelText
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(filterDecimalInput(it)) },
            modifier = Modifier.fillMaxWidth().onFocusChanged { state ->
                if (state.isFocused && (value == "0" || value == "0.0")) {
                    onValueChange("")
                } else if (!state.isFocused && value.isBlank()) {
                    onValueChange("0")
                }
            },
            singleLine = true,
            textStyle = TextStyle(
                color = AppColors.inputText,
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum"
            ),
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = mavoInputColors()
        )
    }
}
