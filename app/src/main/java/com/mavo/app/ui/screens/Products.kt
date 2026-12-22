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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuBoxScope.menuAnchor
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.HsnLookup
import com.mavo.app.data.HsnResult
import com.mavo.app.data.Product
import com.mavo.app.data.Utils
import com.mavo.app.data.filterDecimalInput
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.BrandColors
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.EmptyState
import com.mavo.app.ui.HeaderCreateButton
import com.mavo.app.ui.InterFontFamily
import com.mavo.app.ui.LocalAppWindowSizeClass
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.PrimaryButton
import com.mavo.app.ui.ProductDeleteSheet
import com.mavo.app.ui.ScreenBorder
import com.mavo.app.ui.SearchField
import com.mavo.app.ui.SecondaryButton
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.UiLoadStateNotice
import com.mavo.app.ui.UniversalSelectionController
import com.mavo.app.ui.UniversalSelectionIndicator
import com.mavo.app.ui.UniversalSelectionTopAppBar
import com.mavo.app.ui.WizardHeader
import com.mavo.app.ui.WizardTitle
import com.mavo.app.ui.ZbCard
import com.mavo.app.ui.ZbField
import com.mavo.app.ui.blocksContent
import com.mavo.app.ui.dashboardMaxWidthDp
import com.mavo.app.ui.mavoInputColors
import com.mavo.app.ui.premiumCombinedClickable
import com.mavo.app.ui.premiumFabEntrance
import com.mavo.app.ui.pressScale
import com.mavo.app.ui.valueOrEmpty
import com.mavo.app.ui.verticalFadeEdges
import com.mavo.app.ui.verticalListScrollbar
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed

/**
 * Dispatcher router for ProductsScreen.
 * Delegates to [ProductsScreenContent] with `isTablet` based on device window size.
 */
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

private val KNOWN_GST_SLABS =
    setOf(0.0, 0.1, 0.25, 1.0, 1.5, 3.0, 5.0, 6.0, 7.5, 12.0, 14.0, 18.0, 28.0)

private fun formatEditableNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString()
    else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

private data class ProductNameSuggestion(val unit: String, val hsn: String)

// Keyword -> default Unit/HSN for common Indian products, incl. romanised
// regional names (chal/chawal/rice, atta, cheeni, tel...). Specific items
// come first; fuzzy tiers below catch misspellings (basmeti, bsmt...).
// Only Unit + HSN are ever suggested — never prices, tax, or stock.
private val PRODUCT_SUGGESTIONS: List<Pair<List<String>, ProductNameSuggestion>> = listOf(
    listOf("basmati") to ProductNameSuggestion("KG", "1006"),
    // Rice: EN rice; HI/UR chawal; BN chaal/chal; MR tandul; TA arisi;
    // TE biyyam; ML ari; KN akki; GU chokha; PA chawal; OR chaula; AS chaul/saul
    listOf(
        "rice", "chawal", "chaawal", "chaval", "chaul", "chaal", "chal", "charl", "chala",
        "arisi", "biyyam", "tandul", "tandula", "akki", "chokha", "chaula", "saul", "ari"
    ) to ProductNameSuggestion("KG", "1006"),
    // Wheat/atta: HI gehu/gehun/atta; BN gom; MR gahu/peeth; TA godhumai/maavu;
    // TE godhuma/pindi; ML godhumpu/maavu; KN godhi/hittu; GU ghaun/lot;
    // PA kanaka; OR gaham; AS gom
    listOf(
        "atta", "aata", "wheat", "gehu", "gehun", "gom", "gahu", "godhumai", "godhuma", "godhumpu",
        "godhi", "ghaun", "kanaka", "gaham", "maavu", "pindi", "hittu", "peeth", "lot"
    ) to ProductNameSuggestion("KG", "1101"),
    listOf("maida", "flour") to ProductNameSuggestion("KG", "1101"),
    listOf("besan", "senagapindi") to ProductNameSuggestion("KG", "1106"),
    listOf("suji", "sooji", "rava", "rave", "semolina") to ProductNameSuggestion("KG", "1103"),
    // Poha: HI/MR poha; TA/ML aval; TE atukulu; KN avalakki; GU pauva;
    // BN/PA chira; OR chuda; AS sira
    listOf("poha", "aval", "atukulu", "avalakki", "pauva", "chira", "chuda", "sira") to
            ProductNameSuggestion("KG", "1104"),
    // Maize: HI makka/bhutta; TA/ML cholam; TE makkajonna; GU makai; PA makki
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
    // Bajra: HI bajra; MR bajri; TA kambu; TE sajjalu; KN sajje; GU bajro/bajri
    listOf("bajra", "bajri", "bajro", "kambu", "sajjalu", "sajje") to
            ProductNameSuggestion("KG", "1008"),
    // Sugar: HI shakkar/cheeni; BN/AS sini/chini; MR sakhar; TA seeni/sarkarai;
    // TE chakkera; ML panchasara; KN sakkare; GU khand/sakar; PA chini
    listOf(
        "sugar", "cheeni", "chini", "sakkar", "shakkar", "sarkarai", "sakhar", "seeni",
        "chakkera", "panchasara", "sakkare", "khand", "sakar", "sini"
    ) to ProductNameSuggestion("KG", "1701"),
    // Jaggery: HI gud; BN/AS gur; MR gul; TA vellam; TE bellam; ML sharkara;
    // KN bella; GU gol; OR guda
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
    // Salt: HI namak/noon; BN lobon; MR meeth; TA/TE/ML/KN uppu;
    // GU meethu; PA loon; OR luna; AS nimokh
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
    // Dal: HI/BN dal; TA paruppu; TE pappu; ML parippu; KN bele; OR dali; AS dail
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
    // Turmeric: HI haldi; BN holud; MR halad; TA/ML manjal; TE pasupu;
    // KN arishina; GU haldar; OR haladi; AS halodhi
    listOf(
        "turmeric", "haldi", "manjal", "holud", "halad", "pasupu", "arishina", "haldar",
        "haladi", "halodhi"
    ) to ProductNameSuggestion("KG", "0910"),
    // Chilli: HI/MR mirchi; BN lonka; TA milagai/molagai; TE karam;
    // ML mulaku; KN menasinkai; GU marcha; AS jola
    listOf(
        "chilli", "chili", "mirchi", "molagai", "milagai", "lonka", "lanka", "karam",
        "mulaku", "menasinkai", "marcha", "jola"
    ) to ProductNameSuggestion("KG", "0904"),
    // Black pepper: HI kali mirch; BN golmorich; MR mire; TA milagu;
    // TE miriyalu; ML kurumulaku; KN menasu; GU mari; OR golamoricha; AS jaluk
    listOf(
        "pepper", "milagu", "miriyalu", "golmorich", "mire", "kurumulaku", "menasu", "mari",
        "golamoricha", "jaluk"
    ) to ProductNameSuggestion("KG", "0904"),
    // Tea: HI chai; BN cha/chaa; MR/KN chaha; TA teaneer; ML/OR/GU/PA cha; UR chaye
    listOf("tea", "chai", "chaye", "chaha", "cha", "chaa", "teaneer", "tey") to
            ProductNameSuggestion("KG", "0902"),
    // Coffee: TA/TE/ML/KN kaapi; BN kopi
    listOf("coffee", "kaapi", "kaphi", "kopi") to ProductNameSuggestion("KG", "0901"),
    // Milk: HI doodh; BN dudh; TA paal; TE/ML paalu; KN haalu; OR khira; AS gakhir
    listOf("milk", "doodh", "dudh", "paal", "paalu", "dudhu", "haalu", "khira", "gakhir") to
            ProductNameSuggestion("LTR", "0401"),
    // Curd: HI/MR/GU/PA/OR dahi; BN/AS doi; TA/ML thayir; TE perugu; KN mosaru
    listOf("curd", "yogurt", "dahi", "thayir", "mosaru", "doi", "perugu") to
            ProductNameSuggestion("KG", "0403"),
    // Ghee: HI ghi; MR tup; TA/ML nei/neyy; TE neyyi; KN tuppa; OR ghia
    listOf("ghee", "ghi", "nei", "neyy", "neii", "neyyi", "tup", "tuppa", "ghia") to
            ProductNameSuggestion("LTR", "0405"),
    listOf("paneer", "panir") to ProductNameSuggestion("KG", "0406"),
    listOf("sunflower", "surajmukhi") to ProductNameSuggestion("LTR", "1512"),
    // Mustard: HI sarso; BN sorisha; TA kadugu; TE avalu; ML kaduku;
    // KN sasive; GU rai; OR soru... (sorisha shared)
    listOf("mustard", "sorisha", "sarso", "sarson", "kadugu", "avalu", "kaduku", "sasive", "rai") to
            ProductNameSuggestion("LTR", "1514"),
    // Oil: HI/BN/MR/GU/PA/AS tel; TA ennai; TE nune; ML enna; KN enne; OR tela
    listOf("oil", "tel", "ennay", "ennai", "tailam", "nune", "enna", "enne", "tela") to
            ProductNameSuggestion("LTR", "1512"),
    // Groundnut: HI moongphali; BN chinabadam; MR shengdana; TA verkadalai;
    // TE verusenaga/palli; KN kadale; GU magphali/singdana
    listOf(
        "groundnut", "peanut", "moongphali", "nelakadalai", "nilakkadalai", "nilakadalai",
        "chinabadam", "shengdana", "verkadalai", "verusenaga", "palli", "kadale", "magphali",
        "singdana"
    ) to ProductNameSuggestion("KG", "1202"),
    // Cashew: HI/MR kaju; BN kajubadam; TA mundhiri; TE jeedipappu; ML kashuvandi
    listOf("cashew", "kaju", "kajubadam", "mundhiri", "jeedipappu", "kashuvandi") to
            ProductNameSuggestion("KG", "0801"),
    listOf("almond", "badam", "badami") to ProductNameSuggestion("KG", "0802"),
    // Potato: HI/BN/PA/OR/AS alu/aalu; MR batata; TA urulai; TE bangaladumpa;
    // ML urulakizhangu; GU bataka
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
    // Onion: HI pyaz; BN peaj/piyaj; MR kanda; TA vengayam; TE ullipaya;
    // ML savala; KN eerulli; GU dungli; OR piaja
    listOf(
        "onion", "pyaz", "peaj", "piyaj", "piaja", "vengayam", "kanda", "ullipaya", "savala",
        "eerulli", "dungli"
    ) to ProductNameSuggestion("KG", "0703"),
    // Tomato: HI/MR/GU tamatar; TA/ML thakkali; TE/OR tamata; BN tometo; AS bilahi
    listOf("tomato", "tometo", "tamatar", "thakkali", "tamata", "bilahi") to
            ProductNameSuggestion("KG", "0702"),
    // Banana: HI/GU/PA kela; BN kola; MR kele; TA vaazhai; TE arati;
    // ML vaazha/pazham; KN bale; OR kadali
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
    // Apple: HI/PA seb; BN/AS apel; GU safarjan
    listOf("apple", "apel", "seb", "safarjan") to ProductNameSuggestion("KG", "0808"),
    // Mango: HI/BN/AS aam; MR aamba; TA/ML maampazham/mambazham; TE mamidi;
    // GU keri; PA/OR amba
    listOf("mango", "aam", "aamba", "amba", "mamidi", "maampazham", "mambazham", "keri") to
            ProductNameSuggestion("KG", "0804"),
    // Egg: HI/PA/OR anda; BN/AS dim/koni; MR ande; TA muttai; TE gudlu;
    // ML mutta; KN motte; GU inda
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
    // Chicken: HI/BN/GU/PA murgi; MR kombdi; TA/ML kozhi; TE kodi; KN koli;
    // OR kukuda; AS kukura
    listOf("chicken", "murgi", "kozhi", "kombdi", "kodi", "koli", "kukuda", "kukura") to
            ProductNameSuggestion("KG", "0207"),
    // Fish: BN mach; MR maasa; TA/ML meen; TE chepa; KN meenu; GU maachli;
    // PA machli; OR macha; AS maas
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
    // Honey: HI shahad; BN modhu; MR madha; TA/ML then; TE tene; KN jenu
    listOf("honey", "shahad", "madhu", "madha", "then", "tene", "jenu") to
            ProductNameSuggestion("KG", "0409"),
    // Soap: HI/PA/ML sabun; BN/AS saban/sabon; MR saban; TA saippu;
    // TE/KN sabbu; GU sabu; OR sabuna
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
    // Notebook: BN/AS khata/bahi; MR vahi
    listOf("notebook", "register", "khata", "bahi", "vahi") to ProductNameSuggestion("PCS", "4802"),
    // Pen: HI/TE/PA kalam; BN/AS kolom; OR kalama; TA pena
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

/** Lower tier = better match; null = no match. Tiers: exact, prefix,
 *  same consonant skeleton, edit distance 1, keyword skeleton inside token. */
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
    // Edit-distance 1 on the raw word (short words included, e.g.
    // char->chal), or on skeletons only when both are long enough that a
    // 1-edit collision is unlikely (label vs lobon must not match).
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
    // Also try the whole name squashed together ("bwas mti" -> "bwasmti").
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
    serialEnabled = serialEnabled
)

fun Product.isLowStockAlertTriggered(): Boolean =
    enableStockAlert && currentStock <= lowStockThreshold

/**
 * Unified Android screen view for Products (phone and tablet).
 * Adapts grid layout, touch target sizes, and type scale based on [isTablet].
 */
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

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase(Locale.US) }
    val filteredProducts = remember(products, normalizedQuery) {
        products.filter { product ->
            val haystack =
                "${product.name} ${product.hsnCode} ${product.barcodeValue}".lowercase(Locale.US)
            normalizedQuery.isEmpty() || haystack.contains(normalizedQuery)
        }
    }

    // Restore the pre-search scroll place when the query is cleared, so
    // closing search leaves the user where they were in the list/grid.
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

    val lowStockCount = remember(products) {
        products.count { it.currentStock <= 0.0 || it.isLowStockAlertTriggered() }
    }

    BackHandler(enabled = sheetMode != null) {
        sheetMode = null
        editingProductId = null
    }
    BackHandler(enabled = selectedProduct != null) {
        selectedProduct = null
    }

    if (sheetMode != null) {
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
                            horizontal = if (isTablet) 24.dp else 36.dp,
                            vertical = if (isTablet) 16.dp else 12.dp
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
                        text = if (isTablet) "Manage Products" else "Products",
                        fontSize = if (isTablet) 24.sp else 20.sp,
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
                val fabInteractionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 76.dp else 56.dp)
                        .premiumFabEntrance()
                        .pressScale(interactionSource = fabInteractionSource)
                        .clip(RoundedCornerShape(20.dp))
                        .background(BrandColors.mangoPunch)
                        .border(
                            1.dp,
                            BrandColors.aubergineInk.copy(alpha = 0.12f),
                            RoundedCornerShape(20.dp)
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
                        contentDescription = "Add Product",
                        tint = BrandColors.aubergineInk,
                        modifier = Modifier.size(if (isTablet) 36.dp else 26.dp)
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
                    .padding(horizontal = if (isTablet) 48.dp else 20.dp, vertical = 12.dp)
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
                    placeholder = "Search products",
                    shape = RoundedCornerShape(28.dp),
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
                        top = if (isTablet) 20.dp else 0.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 20.dp else 12.dp)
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
                                AppColors.warning.copy(alpha = 0.5f),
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
                            "No products configured yet.",
                            color = AppColors.textSecondary,
                            fontSize = 14.sp
                        )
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
                            val visibleProductIds = filteredProducts.map { it.id }
                            UniversalSelectionIndicator(
                                isSelected = selectionController.isAllSelected(visibleProductIds)
                            )
                            Text(
                                text = if (selectionController.isAllSelected(visibleProductIds)) "Deselect all" else "Select all",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                        }
                    }

                    if (useTwoColGrid) {
                        LazyVerticalGrid(
                            state = productsGridState,
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                                Box(modifier = Modifier.animateItem()) {
                                    ProductRow(
                                        product = product,
                                        isSelected = selectionController.isSelected(product.id),
                                        selectionActive = selectionController.isSelectionActive,
                                        isTablet = isTablet,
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
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ProductRow(
    product: Product,
    isSelected: Boolean,
    selectionActive: Boolean,
    isTablet: Boolean,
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
                onLongClick = onLongPress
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                        fontSize = if (isTablet) 18.sp else 15.sp,
                        color = AppColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "HSN: ${product.hsnCode.ifBlank { "N/A" }} | Unit: ${product.stockUnit.ifBlank { product.unit }}",
                        fontSize = if (isTablet) 14.sp else 12.sp,
                        color = AppColors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(statusColor, RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "$statusText • $stock ${product.stockUnit.ifBlank { product.unit }}",
                            fontSize = if (isTablet) 14.sp else 12.sp,
                            color = AppColors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Sale",
                            fontSize = 11.sp,
                            color = AppColors.textTertiary
                        )
                        Text(
                            text = Utils.formatIndianCurrency(product.saleRate),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isTablet) 16.sp else 14.sp,
                            color = AppColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Purchase",
                            fontSize = 11.sp,
                            color = AppColors.textTertiary
                        )
                        Text(
                            text = Utils.formatIndianCurrency(product.purchaseRate),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isTablet) 16.sp else 14.sp,
                            color = AppColors.textPrimary
                        )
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
    // Tax rate only applies to GST-registered businesses (GSTIN saved).
    val productProfile by viewModel.profile.collectAsState()
    val showGstField = productProfile?.gstin?.isNotBlank() == true
    var editorState by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.toEditorState() ?: ProductEditorState())
    }
    // Last values we auto-filled from the name; a manually typed/differing
    // Unit or HSN is never overwritten, and prices/tax/stock are untouched.
    var lastAutoUnit by remember(existingProduct?.id) { mutableStateOf<String?>(null) }
    var lastAutoHsn by remember(existingProduct?.id) { mutableStateOf<String?>(null) }

    fun applyNameSuggestions(newName: String) {
        val suggestion = suggestProductDefaults(newName)
        val current = editorState
        if (suggestion == null) {
            // Name no longer matches anything (e.g. deleted): drop any
            // values we auto-filled so unit/HSN don't outlive the name.
            val clearedUnit = if (lastAutoUnit != null && current.unit == lastAutoUnit) {
                lastAutoUnit = null
                ""
            } else {
                current.unit
            }
            val clearedHsn = if (lastAutoHsn != null && current.hsnCode == lastAutoHsn) {
                lastAutoHsn = null
                ""
            } else {
                current.hsnCode
            }
            editorState = current.copy(name = newName, unit = clearedUnit, hsnCode = clearedHsn)
            return
        }
        val newUnit = if (current.unit.isBlank() || current.unit == lastAutoUnit) {
            suggestion.unit
        } else {
            current.unit
        }
        val newHsn = if (current.hsnCode.isBlank() || current.hsnCode == lastAutoHsn) {
            suggestion.hsn
        } else {
            current.hsnCode
        }
        if (newUnit != current.unit) lastAutoUnit = newUnit
        if (newHsn != current.hsnCode) lastAutoHsn = newHsn
        editorState = current.copy(name = newName, unit = newUnit, hsnCode = newHsn)
    }
    var showError by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showUnitCard by remember { mutableStateOf(false) }
    val unitScrollState = rememberScrollState()
    val unitScrollable by remember {
        derivedStateOf { unitScrollState.maxValue > 0 }
    }
    // Claim scroll the unit list itself cannot use (incl. overscroll at
    // either end) so the page behind the card never moves while the user
    // is scrolling inside the card; touches outside still scroll the page.
    val unitScrollBlocker = remember(unitScrollState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val canConsume = if (available.y > 0f) {
                    unitScrollState.canScrollBackward
                } else {
                    unitScrollState.canScrollForward
                }
                return if (canConsume) Offset.Zero else available
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = available
        }
    }
    var gstExpanded by remember { mutableStateOf(false) }
    var showHsnDialog by remember { mutableStateOf(false) }

    val unitFocusRequester = remember { FocusRequester() }
    val gstFocusRequester = remember { FocusRequester() }
    var isCoreDetailsExpanded by remember { mutableStateOf(true) }
    var isAdditionalDetailsExpanded by remember { mutableStateOf(false) }
    // Code -> full name, shown on the left/right of the unit picker card.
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

    val onSave: () -> Unit = save@{
        if (isSaving) return@save
        val saleRate = editorState.saleRate.trim().toDoubleOrNull()
        val purchaseRate = editorState.purchaseRate.trim().toDoubleOrNull()
        val gstRateParsed = editorState.gstRate.trim().toDoubleOrNull()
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
                "Product name, sale price and purchase price are required."

            saleRate < 0.0 || purchaseRate < 0.0 ->
                "Prices cannot be negative."

            gstRateParsed == null || gstRateParsed !in KNOWN_GST_SLABS ->
                "Enter a valid GST slab (${
                    KNOWN_GST_SLABS.sorted().joinToString(", ") { formatEditableNumber(it) }
                }%)."

            openingStockParsed == null || openingStockParsed < 0.0 ->
                "Opening stock must be a valid non-negative number."

            currentStockParsed == null || currentStockParsed < 0.0 ->
                "Current stock must be a valid non-negative number."

            lowStockParsed == null || lowStockParsed < 0.0 ->
                "Low stock threshold must be a valid non-negative number."

            conversionParsed == null || conversionParsed < 1.0 ->
                "Conversion factor must be at least 1."

            editorState.expiryEnabled && editorState.expiryDate.isBlank() ->
                "Enter an expiry date, or turn expiry off."

            editorState.expiryEnabled && editorState.expiryDate.isNotBlank() && expiryMillis == null ->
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
            val unitText = editorState.unit.trim().ifBlank { "PCS" }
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
                    openingStock = resolvedOpening,
                    currentStock = resolvedCurrent,
                    enableStockAlert = editorState.enableStockAlert,
                    lowStockThreshold = lowStockParsed!!,
                    stockUnit = unitText,
                    secondaryUnit = editorState.secondaryUnit.trim(),
                    conversionFactor = conversionParsed!!,
                    batchEnabled = editorState.batchEnabled,
                    batchNumber = if (editorState.batchEnabled) editorState.batchNumber.trim() else "",
                    expiryEnabled = editorState.expiryEnabled,
                    expiryDate = formattedExpiry,
                    serialEnabled = editorState.serialEnabled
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                text = if (mode == ProductSheetMode.EDIT) "Edit Product" else "New Product",
                fontSize = if (isTablet) 24.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            CircleIconButton(
                icon = AppIcons.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                size = if (isTablet) 56 else 48
            )
        }
        HorizontalDivider(color = ScreenBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .verticalFadeEdges(scrollState, bottomFadeHeight = 48.dp)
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
                        onValueChange = {
                            applyNameSuggestions(it)
                            if (it.isNotBlank()) showError = false
                        },
                        label = "Product name",
                        placeholder = "e.g. Basmati Rice 5kg"
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        ZbField(
                            value = editorState.unit,
                            onValueChange = {
                                editorState = editorState.copy(unit = it.uppercase())
                                showUnitCard = true
                            },
                            label = "Unit",
                            placeholder = "e.g. PCS",
                            modifier = Modifier.fillMaxWidth(),
                            fieldModifier = Modifier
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

                        // Unit picker below the field (never above it):
                        // darker grey card, no shadow, permanent header,
                        // full unit name left / code right.
                        val filteredUnits = unitOptions.filter { (code, fullName) ->
                            code.contains(editorState.unit, ignoreCase = true) ||
                                    fullName.contains(editorState.unit, ignoreCase = true)
                        }
                        if (showUnitCard && filteredUnits.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Surface.sectionHeaderBg
                                ),
                                elevation = CardDefaults.cardElevation(0.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppColors.border)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(AppColors.border)
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp + if (unitScrollable) 12.dp else 0.dp,
                                                top = 10.dp,
                                                bottom = 10.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Unit Name",
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "Code",
                                            color = AppColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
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
                                            .verticalListScrollbar(unitScrollState)
                                            .padding(vertical = 4.dp)
                                    ) {
                                        filteredUnits.forEachIndexed { index, (code, fullName) ->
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
                                                        editorState =
                                                            editorState.copy(unit = code)
                                                        showUnitCard = false
                                                    }
                                                    .padding(
                                                        start = 16.dp,
                                                        end = 16.dp +
                                                                if (unitScrollable) 12.dp else 0.dp,
                                                        top = 10.dp,
                                                        bottom = 10.dp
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ZbField(
                            value = editorState.hsnCode,
                            onValueChange = {
                                editorState =
                                    editorState.copy(hsnCode = it.filter { c -> c.isDigit() }
                                        .take(8))
                            },
                            label = "HSN code",
                            modifier = Modifier.weight(1f),
                            trailingIcon = {
                                IconButton(onClick = { showHsnDialog = true }) {
                                    Icon(AppIcons.Search, contentDescription = "Search HSN")
                                }
                            }
                        )
                        if (showGstField) {
                        ExposedDropdownMenuBox(
                            expanded = gstExpanded,
                            onExpandedChange = { gstExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            val fillMaxWidth = Modifier
                                .fillMaxWidth()
                            ZbField(
                                value = editorState.gstRate,
                                onValueChange = {
                                    editorState = editorState.copy(gstRate = filterDecimalInput(it))
                                    gstExpanded = true
                                },
                                label = "Tax rate (%)",
                                modifier = fillMaxWidth
                                    .menuAnchor(fillMaxWidth.type, enabled)
                                    .focusRequester(gstFocusRequester),
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = gstExpanded)
                                }
                            )
                            val filteredGst = gstRates.filter { rate ->
                                rate.contains(
                                    editorState.gstRate,
                                    ignoreCase = true
                                )
                            }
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
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DecimalField(
                            value = editorState.saleRate,
                            onValueChange = { editorState = editorState.copy(saleRate = it) },
                            label = "Sale price",
                            modifier = Modifier.weight(1f)
                        )
                        DecimalField(
                            value = editorState.purchaseRate,
                            onValueChange = { editorState = editorState.copy(purchaseRate = it) },
                            label = "Purchase price",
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
                            onValueChange = {
                                editorState = editorState.copy(lowStockThreshold = it)
                            },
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = editorState.secondaryUnit,
                            onValueChange = {
                                editorState = editorState.copy(secondaryUnit = it.uppercase())
                            },
                            label = { Text("Secondary Unit") },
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
                    label = when {
                        isSaving -> "Saving..."
                        mode == ProductSheetMode.EDIT -> "Update Product"
                        else -> "Save Product"
                    },
                    onClick = onSave,
                    enabled = !isSaving,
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
            // Header band: deeper grey whether collapsed or expanded, so
            // it reads as its own section above the normal-colour body.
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
                            .clip(RoundedCornerShape(10.dp))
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
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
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
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AppColors.textPrimary,
        unfocusedTextColor = AppColors.textPrimary,
        focusedBorderColor = AppColors.primary,
        unfocusedBorderColor = Surface.inputBorder
    )

    if (showHsn) {
        Text(
            modifier = modifier,
            text = "HSN/SAC Code (optional)",
            color = AppColors.labelText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        OutlinedTextField(
            value = hsnCode,
            onValueChange = { onHsnChange(it.filter { c -> c.isDigit() }.take(8)) },
            placeholder = { Text("4 to 8 digit HSN code", color = AppColors.inputPlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            supportingText = {
                Text(
                    "Optional. Required for GST invoices above Rs 5 Lakhs",
                    fontSize = 11.sp,
                    color = AppColors.textTertiary
                )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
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
        Spacer(Modifier.height(12.dp))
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
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "For medicines, FMCG, food items",
                color = AppColors.textTertiary,
                fontSize = 11.sp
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
        OutlinedTextField(
            value = batchNumber,
            onValueChange = onBatchNumberChange,
            label = { Text("Batch Number") },
            placeholder = { Text("e.g. BTH2025001", color = AppColors.inputPlaceholder) },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )
    }

    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Expiry Date",
                color = AppColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text("For perishables, medicines", color = AppColors.textTertiary, fontSize = 11.sp)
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
        OutlinedTextField(
            value = expiryDate,
            onValueChange = onExpiryDateChange,
            label = { Text("Expiry Date") },
            placeholder = { Text("DD-MM-YYYY", color = AppColors.inputPlaceholder) },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )
    }

    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Serial Number Tracking",
                color = AppColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text("For electronics, appliances", color = AppColors.textTertiary, fontSize = 11.sp)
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

// ponytail: no per-row GST % — HsnLookup has no tax data; upgrade path: add taxRate to HsnResult.
@Composable
fun HsnSearchDialog(
    onDismiss: () -> Unit,
    onSelect: (HsnResult) -> Unit,
    initialQuery: String = "",
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf(initialQuery.trim()) }
    val results = remember(query) { HsnLookup.search(query) }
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
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Search HSN / SAC",
                        fontSize = 18.sp,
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
                            text = if (query.isBlank()) "Type a keyword to search HSN codes." else "No HSN results found.",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 14.sp,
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
                                        .clip(RoundedCornerShape(12.dp))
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
                                            fontSize = 17.sp,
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
    // ponytail: "Reorder" / "Create purchase order" both open an empty Purchase voucher — no line-item prefill;
    // upgrade path: extend VoucherPrefillRequest with productIds.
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                AppColors.warning.copy(alpha = 0.3f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            fontSize = 15.sp,
                            color = AppColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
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
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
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
                            Spacer(modifier = Modifier.width(12.dp))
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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
