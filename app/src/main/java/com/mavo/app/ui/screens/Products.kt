package com.mavo.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavo.app.data.HsnLookup
import com.mavo.app.data.HsnResult
import com.mavo.app.data.Product
import com.mavo.app.data.SacLookup
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.data.isServicesBusiness
import com.mavo.app.data.isValidCodeDigits
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.BrandColors
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.EmptyState
import com.mavo.app.ui.HeaderCreateButton
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.MorphOrigins
import com.mavo.app.ui.PrimaryButton
import com.mavo.app.ui.ProductDeleteSheet
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.SecondaryButton
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.TransferProgressDialog
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.UniversalSelectionIndicator
import com.mavo.app.ui.UniversalSelectionTopAppBar
import com.mavo.app.ui.WizardHeader
import com.mavo.app.ui.WizardTitle
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.captureMorphOrigin
import com.mavo.app.ui.createMorphEnter
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.premiumCombinedClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.rememberBoundedListScrollBlocker
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLowStock: () -> Unit,
    initialProductId: String? = null,
    onInitialProductConsumed: () -> Unit = {}
) {
    ProductsScreenContent(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        onNavigateToLowStock = onNavigateToLowStock,
        isTablet = LocalUseTabletScreens.current,
        initialProductId = initialProductId,
        onInitialProductConsumed = onInitialProductConsumed
    )
}

@Composable
fun ProductEditorScreen(
    viewModel: AppViewModel,
    mode: ProductSheetMode,
    existingProduct: Product?,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    ProductEditorScreenContent(
        viewModel = viewModel,
        mode = mode,
        existingProduct = existingProduct,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current,
        onDismiss = onDismiss
    )
}

private data class ProductEditorState(
    val id: String? = null,
    val name: String = "",
    val hsnCode: String = "",
    val unit: String = "",
    val saleRate: String = "",
    val purchaseRate: String = "",
    val gstRate: String = "",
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
    val serialEnabled: Boolean = false,
    val godownId: String = ""
)

// GST 2.0 (56th Council, w.e.f. 22 Sep 2025): 0/5/18/40, plus 1.5/3 for
// precious metals. Legacy rates stay accepted on save so pre-2025 products
// can still be edited without a forced change.
private val KNOWN_GST_SLABS = setOf(0.0, 1.5, 3.0, 5.0, 18.0, 40.0)
private val LEGACY_GST_SLABS = setOf(0.1, 0.25, 1.0, 6.0, 7.5, 12.0, 14.0, 28.0)

private fun formatEditableNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString()
    else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

private data class ProductNameSuggestion(val unit: String, val hsn: String)

private val PRODUCT_SUGGESTIONS: List<Pair<List<String>, ProductNameSuggestion>> = listOf(
    listOf("basmati") to ProductNameSuggestion("KG", "1006"),
    listOf(
        "rice", "chawal", "chaawal", "chaval", "chaul", "chaal", "chal", "charl", "chala",
        "arisi", "biyyam", "tandul", "tandula", "akki", "chokha", "chaula", "saul", "ari"
    ) to ProductNameSuggestion("KG", "1006"),
    listOf(
        "atta", "aata", "wheat", "gehu", "gehun", "gom", "gahu", "godhumai", "godhuma", "godhumpu",
        "godhi", "ghaun", "kanaka", "gaham", "maavu", "pindi", "hittu", "peeth", "lot"
    ) to ProductNameSuggestion("KG", "1101"),
    listOf("maida", "flour") to ProductNameSuggestion("KG", "1101"),
    listOf("besan", "senagapindi") to ProductNameSuggestion("KG", "1106"),
    listOf("suji", "sooji", "rava", "rave", "semolina") to ProductNameSuggestion("KG", "1103"),
    listOf("poha", "aval", "atukulu", "avalakki", "pauva", "chira", "chuda", "sira") to
            ProductNameSuggestion("KG", "1104"),
    listOf(
        "maize",
        "corn",
        "makka",
        "makkai",
        "bhutta",
        "cholam",
        "makkajonna",
        "makai",
        "makki"
    ) to
            ProductNameSuggestion("KG", "1005"),
    listOf("ragi", "nachni", "kezhvaragu", "ragulu") to ProductNameSuggestion("KG", "1007"),
    listOf("bajra", "bajri", "bajro", "kambu", "sajjalu", "sajje") to
            ProductNameSuggestion("KG", "1008"),
    listOf(
        "sugar", "cheeni", "chini", "sakkar", "shakkar", "sarkarai", "sakhar", "seeni",
        "chakkera", "panchasara", "sakkare", "khand", "sakar", "sini"
    ) to ProductNameSuggestion("KG", "1701"),
    listOf(
        "jaggery",
        "gur",
        "gud",
        "vellam",
        "gul",
        "bellam",
        "sharkara",
        "bella",
        "gol",
        "guda"
    ) to
            ProductNameSuggestion("KG", "1701"),
    listOf(
        "salt",
        "namak",
        "nimak",
        "uppu",
        "lun",
        "noon",
        "lobon",
        "meeth",
        "meethu",
        "loon",
        "luna",
        "nimokh"
    ) to
            ProductNameSuggestion("KG", "2501"),
    listOf(
        "dal",
        "daal",
        "lentil",
        "lentils",
        "pulses",
        "paruppu",
        "pappu",
        "parippu",
        "bele",
        "dali",
        "dail"
    ) to
            ProductNameSuggestion("KG", "0713"),
    listOf(
        "turmeric", "haldi", "manjal", "holud", "halad", "pasupu", "arishina", "haldar",
        "haladi", "halodhi"
    ) to ProductNameSuggestion("KG", "0910"),
    listOf(
        "chilli", "chili", "mirchi", "molagai", "milagai", "lonka", "lanka", "karam",
        "mulaku", "menasinkai", "marcha", "jola"
    ) to ProductNameSuggestion("KG", "0904"),
    listOf(
        "pepper", "milagu", "miriyalu", "golmorich", "mire", "kurumulaku", "menasu", "mari",
        "golamoricha", "jaluk"
    ) to ProductNameSuggestion("KG", "0904"),
    listOf("tea", "chai", "chaye", "chaha", "cha", "chaa", "teaneer", "tey") to
            ProductNameSuggestion("KG", "0902"),
    listOf("coffee", "kaapi", "kaphi", "kopi") to ProductNameSuggestion("KG", "0901"),
    listOf("milk", "doodh", "dudh", "paal", "paalu", "dudhu", "haalu", "khira", "gakhir") to
            ProductNameSuggestion("LTR", "0401"),
    listOf("curd", "yogurt", "dahi", "thayir", "mosaru", "doi", "perugu") to
            ProductNameSuggestion("KG", "0403"),
    listOf("ghee", "ghi", "nei", "neyy", "neii", "neyyi", "tup", "tuppa", "ghia") to
            ProductNameSuggestion("LTR", "0405"),
    listOf("paneer", "panir") to ProductNameSuggestion("KG", "0406"),
    listOf("sunflower", "surajmukhi") to ProductNameSuggestion("LTR", "1512"),
    listOf("mustard", "sorisha", "sarso", "sarson", "kadugu", "avalu", "kaduku", "sasive", "rai") to
            ProductNameSuggestion("LTR", "1514"),
    listOf(
        "groundnut", "peanut", "moongphali", "nelakadalai", "nilakkadalai", "nilakadalai",
        "chinabadam", "shengdana", "verkadalai", "verusenaga", "palli", "kadale", "magphali",
        "singdana"
    ) to ProductNameSuggestion("KG", "1202"),
    listOf("cashew", "kaju", "kajubadam", "mundhiri", "jeedipappu", "kashuvandi") to
            ProductNameSuggestion("KG", "0801"),
    listOf("almond", "badam", "badami") to ProductNameSuggestion("KG", "0802"),
    listOf(
        "potato",
        "aloo",
        "alu",
        "aalu",
        "urulai",
        "batata",
        "bataka",
        "bangaladumpa",
        "urulakizhangu"
    ) to ProductNameSuggestion("KG", "0701"),
    listOf(
        "onion", "pyaz", "peaj", "piyaj", "piaja", "vengayam", "kanda", "ullipaya", "savala",
        "eerulli", "dungli"
    ) to ProductNameSuggestion("KG", "0703"),
    listOf("tomato", "tometo", "tamatar", "thakkali", "tamata", "bilahi") to
            ProductNameSuggestion("KG", "0702"),
    listOf(
        "banana",
        "kela",
        "kele",
        "kola",
        "vazhai",
        "vaazhai",
        "arati",
        "vaazha",
        "pazham",
        "bale",
        "kadali"
    ) to
            ProductNameSuggestion("DOZ", "0803"),
    listOf("apple", "apel", "seb", "safarjan") to ProductNameSuggestion("KG", "0808"),
    listOf("mango", "aam", "aamba", "amba", "mamidi", "maampazham", "mambazham", "keri") to
            ProductNameSuggestion("KG", "0804"),
    listOf(
        "egg",
        "eggs",
        "anda",
        "ande",
        "muttai",
        "mutta",
        "motte",
        "gudlu",
        "inda",
        "dim",
        "koni"
    ) to
            ProductNameSuggestion("PCS", "0407"),
    listOf("chicken", "murgi", "kozhi", "kombdi", "kodi", "koli", "kukuda", "kukura") to
            ProductNameSuggestion("KG", "0207"),
    listOf(
        "fish",
        "mach",
        "machh",
        "machli",
        "macha",
        "maasa",
        "maas",
        "meen",
        "meenu",
        "chepa",
        "maachli"
    ) to
            ProductNameSuggestion("KG", "0302"),
    listOf("honey", "shahad", "madhu", "madha", "then", "tene", "jenu") to
            ProductNameSuggestion("KG", "0409"),
    listOf("soap", "sabun", "saban", "sabon", "sabuna", "sabu", "sabbu", "saippu") to
            ProductNameSuggestion("PCS", "3401"),
    listOf("detergent", "surf", "wheel", "tide", "ariel") to ProductNameSuggestion("KG", "3402"),
    listOf("shampoo") to ProductNameSuggestion("PCS", "3305"),
    listOf("toothpaste") to ProductNameSuggestion("PCS", "3306"),
    listOf("biscuit", "biscuits", "biskut", "cookie", "cookies") to ProductNameSuggestion(
        "PKT",
        "1905"
    ),
    listOf("bread", "bun", "pav") to ProductNameSuggestion("PCS", "1905"),
    listOf("chocolate", "choco") to ProductNameSuggestion("PCS", "1806"),
    listOf("cement") to ProductNameSuggestion("BAG", "2523"),
    listOf("notebook", "register", "khata", "bahi", "vahi") to ProductNameSuggestion("PCS", "4820"),
    listOf("pen", "ballpen", "kalam", "kolom", "kalama", "pena") to ProductNameSuggestion(
        "PCS",
        "9608"
    )
)

private fun consonantSkeleton(value: String): String =
    value.filter { it.isLetterOrDigit() && it !in "aeiou" }

private fun isSubsequence(needle: String, haystack: String): Boolean {
    var index = 0
    for (ch in haystack) {
        if (index < needle.length && needle[index] == ch) index++
    }
    return index == needle.length
}

private fun levenshtein(a: String, b: String): Int {
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var previous = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val current = IntArray(b.length + 1)
        current[0] = i
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            current[j] = minOf(
                previous[j] + 1,
                current[j - 1] + 1,
                previous[j - 1] + cost
            )
        }
        previous = current
    }
    return previous[b.length]
}

private fun keywordMatchTier(token: String, keyword: String): Int? {
    if (token == keyword) return 0
    if (token.length >= 3 && kotlin.math.abs(token.length - keyword.length) <= 2 &&
        (token.startsWith(keyword) || keyword.startsWith(token))
    ) {
        return 1
    }
    val tokenSkeleton = consonantSkeleton(token)
    val keywordSkeleton = consonantSkeleton(keyword)
    if (tokenSkeleton.length >= 2 && tokenSkeleton == keywordSkeleton) return 2
    if ((token.length >= 4 && levenshtein(token, keyword) <= 1) ||
        (keywordSkeleton.length >= 4 && tokenSkeleton.length >= 4 &&
                levenshtein(tokenSkeleton, keywordSkeleton) <= 1)
    ) {
        return 3
    }
    if (keywordSkeleton.length >= 4 && tokenSkeleton.length >= keywordSkeleton.length &&
        isSubsequence(keywordSkeleton, tokenSkeleton)
    ) {
        return 4
    }
    return null
}

private fun suggestProductDefaults(rawName: String): ProductNameSuggestion? {
    val tokens = rawName.lowercase()
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length >= 2 }
    if (tokens.isEmpty()) return null
    val candidates = tokens + tokens.joinToString("")
    var bestTier = Int.MAX_VALUE
    var best: ProductNameSuggestion? = null
    for ((keywords, suggestion) in PRODUCT_SUGGESTIONS) {
        var entryTier = Int.MAX_VALUE
        for (token in candidates) {
            for (keyword in keywords) {
                val tier = keywordMatchTier(token, keyword)
                if (tier != null && tier < entryTier) entryTier = tier
            }
        }
        if (entryTier < bestTier) {
            bestTier = entryTier
            best = suggestion
            if (bestTier == 0) break
        }
    }
    return best
}

private fun Product.toEditorState() = ProductEditorState(
    id = id,
    name = name,
    hsnCode = hsnCode,
    unit = unit,
    saleRate = formatEditableNumber(saleRate),
    purchaseRate = formatEditableNumber(purchaseRate),
    gstRate = formatEditableNumber(gstRate),
    openingStock = formatEditableNumber(openingStock),
    currentStock = formatEditableNumber(currentStock),
    lowStockThreshold = formatEditableNumber(lowStockThreshold),
    enableStockAlert = enableStockAlert,
    secondaryUnit = secondaryUnit,
    conversionFactor = formatEditableNumber(conversionFactor),
    batchEnabled = batchEnabled,
    batchNumber = batchNumber,
    expiryEnabled = expiryEnabled,
    expiryDate = expiryDate,
    serialEnabled = serialEnabled,
    godownId = godownId
)

fun Product.isLowStockAlertTriggered(): Boolean =
    enableStockAlert && currentStock <= lowStockThreshold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreenContent(
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLowStock: () -> Unit,
    isTablet: Boolean = false,
    initialProductId: String? = null,
    onInitialProductConsumed: () -> Unit = {}
) {
    val windowSizeClass = LocalAppWindowSizeClass.current
    val productsConfig = LocalConfiguration.current
    val isLandscapeWindow = productsConfig.screenWidthDp > productsConfig.screenHeightDp
    val useTwoColGrid = isTablet && isLandscapeWindow

    val productsReadState by viewModel.productsUiState.collectAsStateWithLifecycle()
    val products = productsReadState.valueOrEmpty()
    val itemProfile by viewModel.profile.collectAsStateWithLifecycle()
    val isServiceItem = itemProfile.isServicesBusiness()
    val itemLabel = if (isServiceItem) "Service" else "Product"
    val itemsLabel = if (isServiceItem) "Services" else "Products"
    var searchQuery by remember { mutableStateOf("") }
    val productsListState = rememberLazyListState()
    val productsGridState = rememberLazyGridState()
    var savedScrollIndex by remember { mutableStateOf(0) }
    var savedScrollOffset by remember { mutableStateOf(0) }
    var savedScrollProductId by remember { mutableStateOf<String?>(null) }
    var hasSavedScroll by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf<ProductSheetMode?>(null) }
    var editingProductId by remember { mutableStateOf<String?>(null) }
    val openCreateProduct by viewModel.openCreateProduct.collectAsStateWithLifecycle()
    LaunchedEffect(openCreateProduct) {
        if (openCreateProduct) {
            sheetMode = ProductSheetMode.ADD
            viewModel.setOpenCreateProduct(false)
        }
    }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    LaunchedEffect(initialProductId, products) {
        val targetId = initialProductId ?: return@LaunchedEffect
        val match = products.find { it.id == targetId } ?: return@LaunchedEffect
        selectedProduct = match
        onInitialProductConsumed()
    }
    val selectionController = remember { UniversalSelectionController() }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var deleteConfirmProductIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var bulkDeleteProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase(Locale.US) }
    val filteredProducts = remember(products, normalizedQuery) {
        products.filter { product ->
            val haystack =
                "${product.name} ${product.hsnCode} ${product.barcodeValue}".lowercase(Locale.US)
            normalizedQuery.isEmpty() || haystack.contains(normalizedQuery)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty() && hasSavedScroll && filteredProducts.isNotEmpty()) {
            hasSavedScroll = false
            val byIdIndex = filteredProducts.indexOfFirst { it.id == savedScrollProductId }
            val targetIndex = if (byIdIndex >= 0) byIdIndex
            else savedScrollIndex.coerceAtMost(filteredProducts.lastIndex)
            if (useTwoColGrid) {
                productsGridState.scrollToItem(targetIndex, savedScrollOffset)
            } else {
                productsListState.scrollToItem(targetIndex, savedScrollOffset)
            }
        }
    }

    val lowStockCount = remember(products, isServiceItem) {
        if (isServiceItem) 0 else products.count { it.currentStock <= 0.0 || it.isLowStockAlertTriggered() }
    }

    BackHandler(enabled = sheetMode != null) {
        sheetMode = null
        editingProductId = null
    }
    BackHandler(enabled = selectedProduct != null) {
        selectedProduct = null
    }

    if (sheetMode != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .createMorphEnter(
                    if (sheetMode == ProductSheetMode.ADD) MorphOrigins.createFab else null
                )
        ) {
            ProductEditorScreenContent(
                viewModel = viewModel,
                mode = sheetMode ?: ProductSheetMode.ADD,
                existingProduct = products.find { it.id == editingProductId },
                isTablet = isTablet,
                onDismiss = {
                    sheetMode = null
                    editingProductId = null
                }
            )
        }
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
                        .padding(
                            horizontal = if (isTablet) 24.dp else 32.dp,
                            vertical = if (isTablet) 16.dp else 16.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = AppIcons.Back,
                        contentDescription = "Back",
                        onClick = onNavigateBack,
                        size = if (isTablet) 56 else 48
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = if (isTablet) "Manage $itemsLabel" else itemsLabel,
                        fontSize = if (isTablet) 25.sp else 20.sp,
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
                            contentDescription = "Add $itemLabel",
                            testTag = "add_product_fab"
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isLandscapeWindow) {
                val fabInteractionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 76.dp else 56.dp)
                        .captureMorphOrigin { MorphOrigins.createFab = it }
                        .premiumFabEntrance()
                        .pressScale(interactionSource = fabInteractionSource)
                        .clip(RoundedCornerShape(24.dp))
                        .background(BrandColors.mangoPunch)
                        .border(
                            1.dp,
                            BrandColors.aubergineInk.copy(alpha = 0.12f),
                            RoundedCornerShape(24.dp)
                        )
                        .clickable(interactionSource = fabInteractionSource, indication = null) {
                            editingProductId = null
                            sheetMode = ProductSheetMode.ADD
                        }
                        .testTag("add_product_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AppIcons.Add,
                        contentDescription = "Add $itemLabel",
                        tint = BrandColors.aubergineInk,
                        modifier = Modifier.size(if (isTablet) 36.dp else 26.dp)
                    )
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.screenBg)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(horizontal = if (isTablet) 48.dp else 16.dp, vertical = 16.dp)
            ) {
                SearchField(
                    value = searchQuery,
                    onValueChange = { newQuery ->
                        if (searchQuery.isEmpty() && newQuery.isNotEmpty()) {
                            if (useTwoColGrid) {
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
                    placeholder = "Search $itemsLabel",
                    shape = RoundedCornerShape(32.dp),
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    AppIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = AppColors.textSecondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .testTag("product_search_clear")
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_bar")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = windowSizeClass.dashboardMaxWidthDp()?.dp ?: Dp.Unspecified)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .background(AppColors.screenBg)
                    .padding(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = if (isTablet) 16.dp else 0.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 16.dp)
            ) {
                UiLoadStateNotice(
                    state = productsReadState,
                    onRetry = viewModel::retryFailedReads
                )

                if (lowStockCount > 0) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                AppColors.warning,
                                RoundedCornerShape(16.dp)
                            )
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
                        Text(
                            "No $itemsLabel configured yet.",
                            color = AppColors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    if (selectionController.isSelectionActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectionController.toggleSelectAll(filteredProducts.map { it.id }) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val visibleProductIds = filteredProducts.map { it.id }
                            UniversalSelectionIndicator(
                                isSelected = selectionController.isAllSelected(visibleProductIds)
                            )
                            Text(
                                text = if (selectionController.isAllSelected(visibleProductIds)) "Deselect all" else "Select all",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                        }
                    }

                    if (useTwoColGrid) {
                        LazyVerticalGrid(
                            state = productsGridState,
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalFadeEdges(productsGridState),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            gridItemsIndexed(
                                items = filteredProducts,
                                key = { _, product -> product.id }) { index, product ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    ProductRow(
                                        product = product,
                                        isSelected = selectionController.isSelected(product.id),
                                        selectionActive = selectionController.isSelectionActive,
                                        isTablet = true,
                                        isServiceItem = isServiceItem,
                                        onOpenDetail = {
                                            if (selectionController.isSelectionActive) {
                                                selectionController.toggleSelection(product.id)
                                            } else {
                                                selectedProduct = product
                                            }
                                        },
                                        onEdit = {
                                            editingProductId = product.id
                                            sheetMode = ProductSheetMode.EDIT
                                        },
                                        onLongPress = { selectionController.enterSelection(product.id) }
                                    )
                                    if (index % 2 == 0 && index + 1 < filteredProducts.size) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .offset(x = 8.dp)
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
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalFadeEdges(productsListState),
                            contentPadding = PaddingValues(
                                bottom = when {
                                    isTablet -> 112.dp
                                    isLandscapeWindow -> 24.dp
                                    else -> 96.dp
                                }
                            )
                        ) {
                            items(items = filteredProducts, key = { it.id }) { product ->
                                Box {
                                    ProductRow(
                                        product = product,
                                        isSelected = selectionController.isSelected(product.id),
                                        selectionActive = selectionController.isSelectionActive,
                                        isTablet = isTablet,
                                        isServiceItem = isServiceItem,
                                        onOpenDetail = {
                                            if (selectionController.isSelectionActive) {
                                                selectionController.toggleSelection(product.id)
                                            } else {
                                                selectedProduct = product
                                            }
                                        },
                                        onEdit = {
                                            editingProductId = product.id
                                            sheetMode = ProductSheetMode.EDIT
                                        },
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
                        if (isServiceItem) {
                            Text("SAC: ${product.hsnCode.ifBlank { "N/A" }}")
                            Text("Sale Rate: ${Utils.formatIndianCurrency(product.saleRate)}")
                            Text("GST: ${product.gstRate}%")
                        } else {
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
                    }
                },
                confirmButton = {
                    val editInteractionSource =
                        remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Button(
                        onClick = {
                            selectedProduct = null
                            editingProductId = product.id
                            sheetMode = ProductSheetMode.EDIT
                        },
                        interactionSource = editInteractionSource,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThemeColors.deleteBg,
                            contentColor = Color.White
                        ),
                        shape = ShapeTokens.pillShape,
                        modifier = Modifier.pressScale(interactionSource = editInteractionSource)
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
            val selectedProducts = products.filter { it.id in deleteConfirmProductIds }
            ProductDeleteSheet(
                visible = true,
                count = deleteCount,
                stockUnits = selectedProducts.sumOf { it.currentStock },
                stockValue = selectedProducts.sumOf { it.currentStock * it.purchaseRate },
                onConfirm = {
                    val idsToDelete = deleteConfirmProductIds
                    selectionController.exitSelection()
                    deleteConfirmProductIds = emptyList()
                    coroutineScope.launch {
                        var failures = 0
                        var firstError: String? = null
                        if (deleteCount > 1) bulkDeleteProgress = 0 to deleteCount
                        var doneCount = 0
                        idsToDelete.forEach { id ->
                            viewModel.deleteProductAndAwait(id).onFailure { error ->
                                failures++
                                if (firstError == null) firstError = error.message
                            }
                            doneCount++
                            if (deleteCount > 1) bulkDeleteProgress = doneCount to deleteCount
                        }
                        bulkDeleteProgress = null
                        snackbarHostState.showSnackbar(
                            when {
                                failures == 0 && deleteCount == 1 -> "Product deleted."
                                failures == 0 -> "$deleteCount products deleted."
                                else -> "Could not delete $failures product(s)" +
                                        (firstError?.let { ": $it" } ?: "")
                            },
                            duration = if (failures > 0) SnackbarDuration.Long else SnackbarDuration.Short
                        )
                    }
                },
                onDismiss = { deleteConfirmProductIds = emptyList() }
            )
        }
    }

    bulkDeleteProgress?.let { (done, total) ->
        if (total > 1) {
            TransferProgressDialog(
                label = "Deleting products…",
                processed = done,
                total = total,
                title = "Deleting products"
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
    isTablet: Boolean,
    isServiceItem: Boolean = false,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onLongPress: () -> Unit
) {
    val stock = if (product.currentStock % 1.0 == 0.0) {
        product.currentStock.toInt().toString()
    } else {
        product.currentStock.toString()
    }
    val statusColor = when {
        product.currentStock <= 0.0 -> AppColors.error
        product.isLowStockAlertTriggered() -> AppColors.warning
        else -> AppColors.success
    }
    val statusText = when {
        product.currentStock <= 0.0 -> "Out of Stock"
        product.isLowStockAlertTriggered() -> "Low Stock"
        else -> "In Stock"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .premiumCombinedClickable(
                onClick = onOpenDetail,
                onLongClick = onLongPress,
                shape = RoundedCornerShape(16.dp),
                animatePress = false
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) AppColors.primary else AppColors.border.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (selectionActive) {
                UniversalSelectionIndicator(isSelected = isSelected)
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTablet) 16.sp else 16.sp,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isServiceItem) {
                            "SAC: ${product.hsnCode.ifBlank { "N/A" }}"
                        } else {
                            "HSN: ${product.hsnCode.ifBlank { "N/A" }} | Unit: ${product.stockUnit.ifBlank { product.unit }}"
                        },
                        fontSize = if (isTablet) 13.sp else 13.sp,
                        color = AppColors.textSecondary
                    )
                    if (!isServiceItem) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(statusColor, RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "$statusText • $stock ${product.stockUnit.ifBlank { product.unit }}",
                                fontSize = if (isTablet) 13.sp else 13.sp,
                                color = AppColors.textSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Sale",
                            fontSize = 10.sp,
                            color = AppColors.textTertiary
                        )
                        Text(
                            text = Utils.formatIndianCurrency(product.saleRate),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isTablet) 16.sp else 13.sp,
                            color = AppColors.textPrimary
                        )
                        if (!isServiceItem) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Purchase",
                                fontSize = 10.sp,
                                color = AppColors.textTertiary
                            )
                            Text(
                                text = Utils.formatIndianCurrency(product.purchaseRate),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isTablet) 16.sp else 13.sp,
                                color = AppColors.textPrimary
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = AppIcons.Edit,
                            contentDescription = "Edit ${product.name}",
                            tint = AppColors.textTertiary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorScreenContent(
    viewModel: AppViewModel,
    mode: ProductSheetMode,
    existingProduct: Product?,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val productProfile by viewModel.profile.collectAsStateWithLifecycle()
    val godowns by viewModel.godowns.collectAsStateWithLifecycle()
    var newGodownName by remember { mutableStateOf("") }
    var newGodownMakeDefault by remember { mutableStateOf(false) }
    var showAddGodownDialog by remember { mutableStateOf(false) }
    val isServiceItem = productProfile.isServicesBusiness()
    val itemLabel = if (isServiceItem) "Service" else "Product"
    val showGstField = productProfile?.gstin?.isNotBlank() == true
    var editorState by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.toEditorState() ?: ProductEditorState())
    }
    var lastAutoUnit by remember(existingProduct?.id) { mutableStateOf<String?>(null) }
    var lastAutoHsn by remember(existingProduct?.id) { mutableStateOf<String?>(null) }

    fun applyNameSuggestions(newName: String) {
        val suggestion = suggestProductDefaults(newName)
        val current = editorState
        val suggestedHsn = if (isServiceItem) {
            SacLookup.search(newName).firstOrNull()?.hsnCode
        } else {
            suggestion?.hsn ?: HsnLookup.search(newName).firstOrNull()?.hsnCode
        }
        val newHsn = when {
            suggestedHsn != null && (current.hsnCode.isBlank() || current.hsnCode == lastAutoHsn) -> suggestedHsn
            suggestedHsn == null && current.hsnCode == lastAutoHsn -> ""
            else -> current.hsnCode
        }
        if (newHsn != current.hsnCode) lastAutoHsn = newHsn.takeIf { it.isNotBlank() }
        val clearedUnit =
            if (suggestion == null && lastAutoUnit != null && current.unit == lastAutoUnit) {
                lastAutoUnit = null
                ""
            } else {
                current.unit
            }
        val newUnit = if (suggestion != null &&
            (current.unit.isBlank() || current.unit == lastAutoUnit)
        ) suggestion.unit else clearedUnit
        if (newUnit != current.unit) lastAutoUnit = newUnit.takeIf { it.isNotBlank() }
        editorState = current.copy(
            name = newName,
            unit = newUnit,
            hsnCode = newHsn
        )
    }
    var showError by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showUnitCard by remember { mutableStateOf(false) }
    val unitScrollState = rememberScrollState()
    val unitScrollable by remember {
        derivedStateOf { unitScrollState.maxValue > 0 }
    }
    val unitScrollBlocker = rememberBoundedListScrollBlocker(unitScrollState)
    var gstExpanded by remember { mutableStateOf(false) }
    var godownExpanded by remember { mutableStateOf(false) }
    var showHsnDialog by remember { mutableStateOf(false) }

    val unitFocusRequester = remember { FocusRequester() }
    val gstFocusRequester = remember { FocusRequester() }
    var isCoreDetailsExpanded by remember { mutableStateOf(true) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }
    val unitOptions = listOf(
        "PCS" to "Pieces",
        "KG" to "Kilograms",
        "G" to "Grams",
        "LTR" to "Litres",
        "ML" to "Millilitres",
        "MTR" to "Metres",
        "BOX" to "Box",
        "PKT" to "Packets",
        "DOZ" to "Dozen",
        "BAG" to "Bag",
        "SET" to "Set",
        "NOS" to "Numbers",
        "BOTTLE" to "Bottle",
        "STRIP" to "Strip",
        "ROLL" to "Roll",
        "PAIR" to "Pair",
        "CARTON" to "Carton"
    )
    val gstRates = KNOWN_GST_SLABS.sorted().map { formatEditableNumber(it) }
    val scrollState = rememberScrollState()

    if (showAddGodownDialog) {
        AlertDialog(
            onDismissRequest = { showAddGodownDialog = false },
            containerColor = AppColors.cardBg,
            title = { Text("Add godown / warehouse", color = AppColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MavoTextField(
                        value = newGodownName,
                        onValueChange = { newGodownName = it },
                        label = "Godown name",
                        placeholder = if (godowns.isEmpty()) "Main Godown" else "e.g. Warehouse 2"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { newGodownMakeDefault = !newGodownMakeDefault }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = newGodownMakeDefault,
                            onCheckedChange = { newGodownMakeDefault = it }
                        )
                        Text(
                            "Make this the default godown / warehouse",
                            fontSize = 13.sp,
                            color = AppColors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newGodownName.trim().ifBlank { "Main Godown" }
                        val godown = com.mavo.app.data.Godown(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            isDefault = newGodownMakeDefault || godowns.isEmpty()
                        )
                        viewModel.saveGodown(godown)
                        editorState = editorState.copy(godownId = godown.id)
                        newGodownName = ""
                        newGodownMakeDefault = false
                        showAddGodownDialog = false
                        godownExpanded = true
                    },
                    shape = ShapeTokens.pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.utilityBg,
                        contentColor = ThemeColors.utilityContent
                    )
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGodownDialog = false }) {
                    Text("Cancel", color = AppColors.textPrimary)
                }
            }
        )
    }

    if (showHsnDialog) {
        HsnSearchDialog(
            onDismiss = { showHsnDialog = false },
            onSelect = { result ->
                editorState = editorState.copy(hsnCode = result.hsnCode)
                showHsnDialog = false
            },
            initialQuery = editorState.name,
            isSac = isServiceItem
        )
    }

    val onSave: () -> Unit = save@{
        if (isSaving) return@save
        val saleRate = editorState.saleRate.trim().toDoubleOrNull()
        // Services have no purchase price or stock; stored as 0.
        val purchaseRate =
            if (isServiceItem) 0.0 else editorState.purchaseRate.trim().toDoubleOrNull()
        // Tax button is products-only. Services keep any existing rate untouched.
        // Non-GST businesses may leave tax blank (= 0); GST businesses must pick a slab.
        val gstRateParsed = when {
            isServiceItem -> existingProduct?.gstRate ?: 0.0
            editorState.gstRate.isBlank() -> if (showGstField) null else 0.0
            else -> editorState.gstRate.trim().toDoubleOrNull()
        }
        val openingStockParsed =
            if (editorState.openingStock.isBlank()) 0.0 else editorState.openingStock.trim()
                .toDoubleOrNull()
        val currentStockParsed =
            if (editorState.currentStock.isBlank()) 0.0 else editorState.currentStock.trim()
                .toDoubleOrNull()
        val lowStockParsed =
            if (editorState.lowStockThreshold.isBlank()) 5.0 else editorState.lowStockThreshold.trim()
                .toDoubleOrNull()
        val conversionParsed =
            if (editorState.conversionFactor.isBlank()) 1.0 else editorState.conversionFactor.trim()
                .toDoubleOrNull()
        val expiryMillis = if (editorState.expiryEnabled) {
            val rawExpiry = editorState.expiryDate.trim()
            if (rawExpiry.isBlank()) null else Utils.parseShorthandDate(rawExpiry)
        } else 0L

        val errorMsg = when {
            editorState.name.isBlank() || saleRate == null || purchaseRate == null ->
                if (isServiceItem) "Service name and sale price are required."
                else "Product name, sale price and purchase price are required."

            saleRate < 0.0 || purchaseRate < 0.0 ->
                "Prices cannot be negative."

            editorState.hsnCode.isNotBlank() && !isValidCodeDigits(
                editorState.hsnCode,
                isServiceItem,
                productProfile?.previousFyAggregateTurnover ?: 0.0
            ) -> if (isServiceItem) "SAC code must be exactly 6 digits."
            else if ((productProfile?.previousFyAggregateTurnover ?: 0.0) > 50_000_000.0)
                "HSN code must be 6 or 8 digits when previous-year turnover exceeds ₹5 crore."
            else "HSN code must be 4, 6 or 8 digits."

            gstRateParsed == null || (gstRateParsed !in KNOWN_GST_SLABS && gstRateParsed !in LEGACY_GST_SLABS) ->
                "Enter a valid GST slab (${
                    KNOWN_GST_SLABS.sorted().joinToString(", ") { formatEditableNumber(it) }
                }%)."

            !isServiceItem && (openingStockParsed == null || openingStockParsed < 0.0) ->
                "Opening stock must be a valid non-negative number."

            !isServiceItem && (currentStockParsed == null || currentStockParsed < 0.0) ->
                "Current stock must be a valid non-negative number."

            !isServiceItem && (lowStockParsed == null || lowStockParsed < 0.0) ->
                "Low stock threshold must be a valid non-negative number."

            !isServiceItem && (conversionParsed == null || conversionParsed < 1.0) ->
                "Conversion factor must be at least 1."

            !isServiceItem && editorState.expiryEnabled && editorState.expiryDate.isBlank() ->
                "Enter an expiry date, or turn expiry off."

            !isServiceItem && editorState.expiryEnabled && editorState.expiryDate.isNotBlank() && expiryMillis == null ->
                "Enter a valid expiry date (DD-MM-YYYY or DD/MM/YYYY)."

            else -> null
        }

        if (errorMsg != null) {
            showError = true
            validationMessage = errorMsg
            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            isCoreDetailsExpanded = true
            isAdditionalDetailsExpanded = true
        } else {
            val unitText = if (isServiceItem) "" else editorState.unit.trim().ifBlank { "PCS" }
            val resolvedOpening = openingStockParsed!!
            val resolvedCurrent =
                if (mode == ProductSheetMode.ADD && editorState.currentStock.trim() == "0" && resolvedOpening > 0.0) {
                    resolvedOpening
                } else {
                    currentStockParsed!!
                }
            val formattedExpiry =
                if (editorState.expiryEnabled && editorState.expiryDate.isNotBlank() && expiryMillis != null) {
                    Utils.formatDate(expiryMillis)
                } else {
                    ""
                }
            val baseProduct = existingProduct ?: Product(
                id = editorState.id ?: UUID.randomUUID().toString(),
                name = editorState.name.trim(),
                hsnCode = editorState.hsnCode,
                unit = unitText,
                saleRate = saleRate!!,
                purchaseRate = purchaseRate!!,
                gstRate = 0.0,
                openingStock = 0.0
            )
            isSaving = true
            validationMessage = null
            viewModel.saveProduct(
                product = baseProduct.copy(
                    name = editorState.name.trim(),
                    hsnCode = editorState.hsnCode.trim(),
                    unit = unitText,
                    saleRate = saleRate!!,
                    purchaseRate = purchaseRate!!,
                    gstRate = gstRateParsed!!,
                    openingStock = if (isServiceItem) 0.0 else resolvedOpening,
                    currentStock = if (isServiceItem) 0.0 else resolvedCurrent,
                    enableStockAlert = !isServiceItem && editorState.enableStockAlert,
                    lowStockThreshold = lowStockParsed ?: 5.0,
                    stockUnit = unitText,
                    secondaryUnit = if (isServiceItem) "" else editorState.secondaryUnit.trim(),
                    conversionFactor = conversionParsed ?: 1.0,
                    batchEnabled = !isServiceItem && editorState.batchEnabled,
                    batchNumber = if (!isServiceItem && editorState.batchEnabled) editorState.batchNumber.trim() else "",
                    expiryEnabled = !isServiceItem && editorState.expiryEnabled,
                    expiryDate = if (isServiceItem) "" else formattedExpiry,
                    serialEnabled = !isServiceItem && editorState.serialEnabled,
                    godownId = if (isServiceItem) "" else editorState.godownId.ifBlank {
                        godowns.firstOrNull { it.isDefault }?.id.orEmpty()
                    }
                ),
                onSuccess = {
                    isSaving = false
                    onDismiss()
                },
                onError = { err ->
                    isSaving = false
                    val msg = err.message ?: "Failed to save product"
                    validationMessage = msg
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            )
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = AppIcons.Back,
                contentDescription = "Back",
                onClick = onDismiss,
                size = if (isTablet) 56 else 48
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = if (mode == ProductSheetMode.EDIT) "Edit $itemLabel" else "New $itemLabel",
                fontSize = if (isTablet) 25.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
        }
        HorizontalDivider(color = ScreenBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .verticalFadeEdges(scrollState, topFadeHeight = 48.dp, bottomFadeHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isServiceItem) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    MavoTextField(
                        value = editorState.name,
                        onValueChange = {
                            applyNameSuggestions(it)
                            if (it.isNotBlank()) showError = false
                        },
                        label = "Service name",
                        placeholder = "e.g. Consultancy, Installation"
                    )
                    MavoTextField(
                        value = editorState.hsnCode,
                        onValueChange = {
                            editorState =
                                editorState.copy(hsnCode = it.filter { c -> c.isDigit() }
                                    .take(8))
                        },
                        label = "SAC code",
                        trailingIcon = {
                            IconButton(onClick = { showHsnDialog = true }) {
                                Icon(
                                    AppIcons.Search,
                                    contentDescription = "Search SAC"
                                )
                            }
                        }
                    )
                    DecimalField(
                        value = editorState.saleRate,
                        onValueChange = { editorState = editorState.copy(saleRate = it) },
                        label = "Sale price",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else CollapsibleSectionCard(
                title = "Product Information",
                subtitle = "Core details, pricing & stock",
                icon = AppIcons.Business,
                isExpanded = isCoreDetailsExpanded,
                onToggle = { isCoreDetailsExpanded = !isCoreDetailsExpanded }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    MavoTextField(
                        value = editorState.name,
                        onValueChange = {
                            applyNameSuggestions(it)
                            if (it.isNotBlank()) showError = false
                        },
                        label = "Product name",
                        placeholder = "e.g. Basmati Rice 5kg"
                    )

                    if (!isServiceItem) Column(modifier = Modifier.fillMaxWidth()) {
                        MavoTextField(
                            value = editorState.unit,
                            onValueChange = {
                                editorState = editorState.copy(unit = it.uppercase())
                                showUnitCard = true
                            },
                            label = "Unit",
                            placeholder = "e.g. PCS",
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(unitFocusRequester)
                                .onFocusChanged { showUnitCard = it.isFocused },
                            trailingIcon = {
                                Icon(
                                    AppIcons.ChevronDown,
                                    contentDescription = null,
                                    tint = AppColors.textTertiary,
                                    modifier = Modifier.clickable {
                                        showUnitCard = !showUnitCard
                                    }
                                )
                            }
                        )

                        val filteredUnits = unitOptions.filter { (code, fullName) ->
                            code.contains(editorState.unit, ignoreCase = true) ||
                                    fullName.contains(editorState.unit, ignoreCase = true)
                        }
                        if (showUnitCard && filteredUnits.isNotEmpty()) {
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
                                                end = 16.dp + if (unitScrollable) 16.dp else 0.dp,
                                                top = 8.dp,
                                                bottom = 8.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Unit Name",
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            "Code",
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    HorizontalDivider(color = AppColors.divider)

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 180.dp)
                                            .nestedScroll(unitScrollBlocker)
                                            .verticalScroll(unitScrollState)
                                            .verticalFadeEdges(
                                                unitScrollState,
                                                fadeColor = AppColors.cardBg
                                            )
                                            .padding(vertical = 8.dp)
                                    ) {
                                        filteredUnits.forEachIndexed { index, (code, fullName) ->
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
                                                        editorState =
                                                            editorState.copy(unit = code)
                                                        showUnitCard = false
                                                    }
                                                    .padding(
                                                        start = 16.dp,
                                                        end = 16.dp +
                                                                if (unitScrollable) 12.dp else 0.dp,
                                                        top = 8.dp,
                                                        bottom = 8.dp
                                                    ),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    fullName,
                                                    color = AppColors.textPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    code,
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

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MavoTextField(
                                value = editorState.hsnCode,
                                onValueChange = {
                                    editorState =
                                        editorState.copy(hsnCode = it.filter { c -> c.isDigit() }
                                            .take(8))
                                },
                                label = if (isServiceItem) "SAC code" else "HSN code",
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    IconButton(onClick = { showHsnDialog = true }) {
                                        Icon(
                                            AppIcons.Search,
                                            contentDescription = if (isServiceItem) "Search SAC" else "Search HSN"
                                        )
                                    }
                                }
                            )
                            if (!isServiceItem) {
                                MavoTextField(
                                    value = editorState.gstRate,
                                    onValueChange = {
                                        editorState =
                                            editorState.copy(gstRate = filterDecimalInput(it))
                                        gstExpanded = true
                                    },
                                    label = "Tax rate (%)",
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(gstFocusRequester)
                                        .onFocusChanged { if (it.isFocused) gstExpanded = true },
                                    trailingIcon = {
                                        Icon(
                                            AppIcons.ChevronDown,
                                            contentDescription = "Choose tax rate",
                                            modifier = Modifier.clickable {
                                                gstExpanded = !gstExpanded
                                            }
                                        )
                                    }
                                )
                            }
                        }

                        if (!isServiceItem && gstExpanded) {
                            val filteredGst = gstRates.filter { rate ->
                                rate.contains(editorState.gstRate, ignoreCase = true)
                            }
                            if (filteredGst.isNotEmpty()) {
                                val taxScroll = rememberScrollState()
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = Surface.sectionHeaderBg),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, AppColors.border)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(AppColors.border)
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Tax Rate",
                                                color = AppColors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                "%",
                                                color = AppColors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 180.dp)
                                                .verticalScroll(taxScroll)
                                                .verticalFadeEdges(taxScroll)
                                        ) {
                                            filteredGst.forEachIndexed { index, rate ->
                                                if (index > 0) HorizontalDivider(color = AppColors.divider)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            editorState =
                                                                editorState.copy(gstRate = rate)
                                                            gstExpanded = false
                                                            gstFocusRequester.requestFocus()
                                                        }
                                                        .padding(
                                                            horizontal = 16.dp,
                                                            vertical = 12.dp
                                                        ),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "$rate%",
                                                        color = AppColors.textPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (editorState.gstRate == rate) {
                                                        Icon(
                                                            AppIcons.Check,
                                                            contentDescription = "Selected",
                                                            tint = AppColors.primaryText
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DecimalField(
                            value = editorState.saleRate,
                            onValueChange = { editorState = editorState.copy(saleRate = it) },
                            label = "Sale price",
                            modifier = Modifier.weight(1f)
                        )
                        if (!isServiceItem) DecimalField(
                            value = editorState.purchaseRate,
                            onValueChange = { editorState = editorState.copy(purchaseRate = it) },
                            label = "Purchase price",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isServiceItem) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val selectedGodown =
                                godowns.firstOrNull { it.id == editorState.godownId }
                                    ?: godowns.firstOrNull { it.isDefault }
                                    ?: godowns.firstOrNull()
                            val selectedGodownName = selectedGodown?.let {
                                if (it.isDefault) "${it.name} · Main / Default" else it.name
                            } ?: "Main / Default"
                            MavoTextField(
                                value = selectedGodownName,
                                onValueChange = {},
                                label = "Godown / Warehouse",
                                readOnly = true,
                                trailingIcon = {
                                    Icon(
                                        AppIcons.ChevronDown,
                                        contentDescription = "Choose godown",
                                        modifier = Modifier.clickable {
                                            godownExpanded = !godownExpanded
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { godownExpanded = !godownExpanded }
                            )
                            if (godownExpanded) {
                                val godownScroll = rememberScrollState()
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = Surface.sectionHeaderBg),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, AppColors.border)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 180.dp)
                                                .verticalScroll(godownScroll)
                                                .verticalFadeEdges(godownScroll)
                                        ) {
                                            godowns.forEachIndexed { index, godown ->
                                                if (index > 0) HorizontalDivider(color = AppColors.divider)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            editorState =
                                                                editorState.copy(godownId = godown.id)
                                                            godownExpanded = false
                                                        }
                                                        .padding(
                                                            horizontal = 16.dp,
                                                            vertical = 12.dp
                                                        ),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        godown.name + if (godown.isDefault) " · Main / Default" else "",
                                                        color = AppColors.textPrimary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    if (godown.id == selectedGodown?.id) {
                                                        Icon(
                                                            AppIcons.Check,
                                                            contentDescription = "Selected",
                                                            tint = AppColors.primaryText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = AppColors.divider)
                                        TextButton(
                                            onClick = {
                                                newGodownMakeDefault = godowns.isEmpty()
                                                showAddGodownDialog = true
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Add godown / warehouse") }
                                    }
                                }
                            }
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
                    }

                    if (!isServiceItem) Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low stock alert", fontWeight = FontWeight.Medium)
                            Text(
                                if (editorState.enableStockAlert) "Alert enabled when stock reaches threshold"
                                else "Toggle on to set low stock warning threshold",
                                fontSize = 13.sp,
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

                    if (!isServiceItem && editorState.enableStockAlert) {
                        Spacer(modifier = Modifier.height(8.dp))
                        DecimalField(
                            value = editorState.lowStockThreshold,
                            onValueChange = {
                                editorState = editorState.copy(lowStockThreshold = it)
                            },
                            label = "Low stock units threshold",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (!isServiceItem) CollapsibleSectionCard(
                title = "Additional Details",
                subtitle = "Secondary unit, batch, expiry & serial",
                icon = AppIcons.Settings,
                isExpanded = isAdditionalDetailsExpanded,
                onToggle = { isAdditionalDetailsExpanded = !isAdditionalDetailsExpanded }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MavoTextField(
                            value = editorState.secondaryUnit,
                            onValueChange = {
                                editorState = editorState.copy(secondaryUnit = it.uppercase())
                            },
                            label = "Secondary Unit",
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        DecimalField(
                            value = editorState.conversionFactor,
                            onValueChange = {
                                editorState = editorState.copy(conversionFactor = it)
                            },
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
                        onBatchEnabledChange = {
                            editorState = editorState.copy(batchEnabled = it)
                        },
                        batchNumber = editorState.batchNumber,
                        onBatchNumberChange = { editorState = editorState.copy(batchNumber = it) },
                        expiryEnabled = editorState.expiryEnabled,
                        onExpiryEnabledChange = {
                            editorState = editorState.copy(expiryEnabled = it)
                        },
                        expiryDate = editorState.expiryDate,
                        onExpiryDateChange = { editorState = editorState.copy(expiryDate = it) },
                        serialEnabled = editorState.serialEnabled,
                        onSerialEnabledChange = {
                            editorState = editorState.copy(serialEnabled = it)
                        }
                    )
                }
            }

            if (showError || validationMessage != null) {
                Text(
                    validationMessage
                        ?: "Please fill required product name, sale price and purchase price before saving.",
                    color = AppColors.error,
                    fontSize = 13.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                PrimaryButton(
                    label = when {
                        isSaving -> "Saving..."
                        mode == ProductSheetMode.EDIT -> "Update $itemLabel"
                        else -> "Save $itemLabel"
                    },
                    onClick = onSave,
                    enabled = !isSaving,
                    isLoading = isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_product_button")
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardBg),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, AppColors.border.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        AppColors.border,
                        if (isExpanded) {
                            RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        } else {
                            RoundedCornerShape(16.dp)
                        }
                    )
                    .clip(
                        if (isExpanded) {
                            RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        } else {
                            RoundedCornerShape(16.dp)
                        }
                    )
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.cardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = AppColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
                Text(
                    text = if (isExpanded) "−" else "+",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (isExpanded) {
                Column(modifier = Modifier.padding(16.dp)) {
                    content()
                }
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
    MavoTextField(
        value = value,
        onValueChange = { onValueChange(filterDecimalInput(it)) },
        label = label,
        modifier = modifier.onFocusChanged { state ->
            if (state.isFocused && (value == "0" || value == "0.0")) {
                onValueChange("")
            } else if (!state.isFocused && value.isBlank()) {
                onValueChange("0")
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
fun ProductOptionalFields(
    hsnCode: String,
    onHsnChange: (String) -> Unit,
    onFindHsn: () -> Unit,
    batchEnabled: Boolean,
    onBatchEnabledChange: (Boolean) -> Unit,
    batchNumber: String,
    onBatchNumberChange: (String) -> Unit,
    expiryEnabled: Boolean,
    onExpiryEnabledChange: (Boolean) -> Unit,
    expiryDate: String = "",
    onExpiryDateChange: (String) -> Unit = {},
    serialEnabled: Boolean = false,
    onSerialEnabledChange: (Boolean) -> Unit = {},
    showHsn: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (showHsn) {
        MavoTextField(
            value = hsnCode,
            onValueChange = { onHsnChange(it.filter { c -> c.isDigit() }.take(8)) },
            label = "HSN/SAC Code (optional)",
            placeholder = "4 to 8 digit HSN code",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            supportingText = {
                Text(
                    "Optional. Required for GST invoices above Rs 5 Lakhs",
                    fontSize = 10.sp,
                    color = AppColors.textTertiary
                )
            },
            modifier = modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = onFindHsn) {
                Text("Find HSN")
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Batch Number",
                color = AppColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "For medicines, FMCG, food items",
                color = AppColors.textTertiary,
                fontSize = 10.sp
            )
        }
        Switch(
            checked = batchEnabled,
            onCheckedChange = onBatchEnabledChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.textOnPrimary,
                checkedTrackColor = AppColors.primary
            )
        )
    }
    if (batchEnabled) {
        Spacer(Modifier.height(8.dp))
        MavoTextField(
            value = batchNumber,
            onValueChange = onBatchNumberChange,
            label = "Batch Number",
            placeholder = "e.g. BTH2025001",
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Expiry Date",
                color = AppColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text("For perishables, medicines", color = AppColors.textTertiary, fontSize = 10.sp)
        }
        Switch(
            checked = expiryEnabled,
            onCheckedChange = onExpiryEnabledChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.textOnPrimary,
                checkedTrackColor = AppColors.primary
            )
        )
    }
    if (expiryEnabled) {
        Spacer(Modifier.height(8.dp))
        MavoTextField(
            value = expiryDate,
            onValueChange = onExpiryDateChange,
            label = "Expiry Date",
            placeholder = "DD-MM-YYYY",
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Serial Number Tracking",
                color = AppColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text("For electronics, appliances", color = AppColors.textTertiary, fontSize = 10.sp)
        }
        Switch(
            checked = serialEnabled,
            onCheckedChange = onSerialEnabledChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.textOnPrimary,
                checkedTrackColor = AppColors.primary
            )
        )
    }
}

@Composable
fun HsnSearchDialog(
    onDismiss: () -> Unit,
    onSelect: (HsnResult) -> Unit,
    initialQuery: String = "",
    modifier: Modifier = Modifier,
    isSac: Boolean = false
) {
    var query by remember { mutableStateOf(initialQuery.trim()) }
    val results =
        remember(query, isSac) { if (isSac) SacLookup.search(query) else HsnLookup.search(query) }
    var selected by remember(results) { mutableStateOf(results.firstOrNull()) }
    val selectedResult = selected

    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        confirmButton = {},
        containerColor = MaterialTheme.colorScheme.surface,
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Tag,
                        contentDescription = null,
                        tint = AppColors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = if (isSac) "Search SAC" else "Search HSN / SAC",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    CircleIconButton(
                        icon = AppIcons.Close,
                        contentDescription = "Close",
                        onClick = onDismiss,
                        size = 36
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search by keyword or code"
                )
                Spacer(modifier = Modifier.height(16.dp))
                ZbCard(contentPadding = 0) {
                    if (results.isEmpty()) {
                        Text(
                            text = if (query.isBlank()) "Type a keyword to search ${if (isSac) "SAC" else "HSN"} codes." else "No ${if (isSac) "SAC" else "HSN"} results found.",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp,
                            color = AppColors.textSecondary
                        )
                    } else {
                        val hsnResultsScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .verticalScroll(hsnResultsScroll)
                                .verticalFadeEdges(hsnResultsScroll)
                        ) {
                            results.forEachIndexed { index, result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (result == selectedResult) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                AppColors.cardBg
                                            }
                                        )
                                        .clickable { selected = result }
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = result.hsnCode,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.textPrimary
                                        )
                                        Text(
                                            text = result.description,
                                            fontSize = 13.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (result == selectedResult) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = "Selected",
                                            tint = AppColors.primaryText
                                        )
                                    }
                                }
                                if (index < results.lastIndex) {
                                    HorizontalDivider(color = ScreenBorder)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryButton(
                    label = selectedResult?.let { "Use ${it.hsnCode} · ${it.description}" }
                        ?: "Select a code",
                    onClick = { selectedResult?.let(onSelect) },
                    enabled = selectedResult != null
                )
            }
        }
    )
}

enum class ProductSheetMode { ADD, EDIT }

@Composable
fun LowStockScreen(
    products: List<Product>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onReorder: () -> Unit
) {
    val items = remember(products) {
        products
            .filter { it.currentStock <= 0.0 || it.isLowStockAlertTriggered() }
            .sortedBy { it.currentStock }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
    ) {
        WizardHeader(
            stepLabel = "Inventory alerts",
            onBack = onBack
        )

        val lowStockListState = rememberLazyListState()
        LazyColumn(
            state = lowStockListState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
                .verticalFadeEdges(lowStockListState),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item(key = "low_stock_header") {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(AppColors.warningBg)
                            .border(
                                1.dp,
                                AppColors.warning,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = null,
                            tint = AppColors.kpiWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${items.size} items need attention",
                            fontSize = 16.sp,
                            color = AppColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    WizardTitle(
                        text = "Low & Out of Stock",
                        subtitle = "Reorder before your next dispatch cycle."
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = ScreenBorder)
                }
            }

            if (items.isEmpty()) {
                item(key = "low_stock_empty") {
                    EmptyState(
                        icon = AppIcons.Items,
                        title = "Stock looks healthy",
                        message = "No products are low or out of stock right now."
                    )
                }
            } else {
                items(items, key = { it.id }) { product ->
                    ZbCard(contentPadding = 14) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (product.currentStock <= 0.0) AppColors.errorBg else AppColors.warningBg
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Items,
                                    contentDescription = null,
                                    tint = if (product.currentStock <= 0.0) AppColors.error else AppColors.kpiWarning
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Stock ${Utils.formatQtyCompact(product.currentStock)} · Reorder at ${
                                        Utils.formatQtyCompact(
                                            product.lowStockThreshold
                                        )
                                    }",
                                    fontSize = 13.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AppColors.primaryLight)
                                    .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                                    .clickable(onClick = onReorder)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Reorder",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.primaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.cardBg)) {
            HorizontalDivider(color = ScreenBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SecondaryButton(
                    label = "Dismiss",
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    label = "Create purchase order",
                    onClick = onReorder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
