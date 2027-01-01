package com.mavo.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.animation.ValueAnimator
import android.location.Geocoder
import android.location.Location
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.mavo.app.R
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.Utils
import com.mavo.app.data.isBusinessKindPairIncomplete
import com.mavo.app.services.CsvTransferManager
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.IfscVerifyEffect
import com.mavo.app.ui.ImportSummaryDialog
import com.mavo.app.ui.LocalAppTheme
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.PinAutoFillEffect
import com.mavo.app.ui.PremiumFadeSpec
import com.mavo.app.ui.PremiumSpringSpec
import com.mavo.app.ui.StateDropdownMenu
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.TransferProgressDialog
import com.mavo.app.ui.WizardScaffold
import com.mavo.app.ui.normalizeIfsc
import com.mavo.app.ui.rememberPremiumMotionPrefs
import com.mavo.app.ui.wizardScreenTransition
import com.mavo.app.ui.staggeredEntrance
import com.mavo.app.ui.parseGstinInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.Serializable
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

@Composable
fun SplashScreen(
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = PremiumSpringSpec
    )

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = PremiumFadeSpec
    )

    LaunchedEffect(Unit) {
        visible = true
        snapshotFlow { alpha }.first { it >= 0.999f }
        onTimeout()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
        ) {
            Image(
                painter = painterResource(
                    if (LocalAppTheme.current.isDark) R.drawable.ic_mavo_logo_on_dark
                    else R.drawable.ic_mavo_logo
                ),
                contentDescription = null,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Mavo",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                letterSpacing = (-0.5).sp
            )
        }
    }
}

@Composable
fun FirstRunFlow(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    var stepIndex by rememberSaveable { mutableStateOf(0) }
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(SetupDraft()) }
    // Per-wizard-run flag (plain remember, never restored): the location sheet
    // is offered once per run when the location fields are blank. Hoisting it
    // here stops Step 1↔2 back-and-forth re-showing it, while a fresh run
    // (first install, or relaunch after the app data was wiped) always can.
    var locationSheetAsked by remember { mutableStateOf(false) }

    fun goTo(index: Int) {
        stepIndex = index.coerceIn(0, 3)
    }

    BackHandler(enabled = stepIndex > 0) { goTo(stepIndex - 1) }

    val motionPrefs = rememberPremiumMotionPrefs()
    AnimatedContent(
        targetState = stepIndex,
        transitionSpec = {
            wizardScreenTransition(motionPrefs, forward = targetState > initialState)
                .using(SizeTransform(clip = false))
        },
        label = "firstRunFlow"
    ) { index ->
    when (index) {
        0 -> OnboardingNotesScreen(
            onContinue = { goTo(1) },
            modifier = modifier
        )

        1 -> SetupBasicScreen(
            draft = draft,
            updateDraft = { transform -> draft = transform(draft) },
            onBack = { goTo(0) },
            onNext = { goTo(2) }
        )

        2 -> SetupLocationScreen(
            viewModel = viewModel,
            draft = draft,
            updateDraft = { transform -> draft = transform(draft) },
            onBack = { goTo(1) },
            onNext = { goTo(3) },
            locationSheetAsked = locationSheetAsked,
            onLocationSheetAsked = { locationSheetAsked = true }
        )

        else -> SetupTaxBankScreen(
            viewModel = viewModel,
            draft = draft,
            updateDraft = { transform -> draft = transform(draft) },
            onBack = { goTo(2) },
            onFinish = { loadSampleData, onDone, onError ->
                val resolvedState = resolveIndianStateInfo(draft.state)
                val normalizedDraft = if (resolvedState != null) {
                    draft.copy(state = resolvedState.first, stateCode = resolvedState.second)
                } else draft
                viewModel.saveProfile(
                    profile = normalizedDraft.toProfile(),
                    onSuccess = {
                        if (loadSampleData) viewModel.loadSampleData()
                        onDone()
                    },
                    onError = { err -> onError(err) }
                )
            }
        )
    }
    }
}

@Composable
private fun OnboardingNotesScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var agreementsAccepted by rememberSaveable { mutableStateOf(false) }
    var readingDoc by rememberSaveable { mutableStateOf<String?>(null) }

    val allAccepted = agreementsAccepted

    if (readingDoc != null) {
        AlertDialog(
            onDismissRequest = { readingDoc = null },
            shape = RoundedCornerShape(16.dp),
            containerColor = AppColors.cardBg,
            title = {
                Text(
                    text = if (readingDoc == "terms") "Terms & Conditions" else "Privacy Policy",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Text(
                    text = if (readingDoc == "terms") LegalTexts.TERMS else LegalTexts.PRIVACY,
                    color = AppColors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { readingDoc = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.error)
                ) {
                    Text("Close", color = Color.White)
                }
            }
        )
    }

    // Keywords split from the previous onboarding copy; they loop forever
    // on the slot-machine wheel instead of sitting on swipeable pages.
    val words = listOf(
        "Single Ledger",
        "Post Vouchers",
        "Print Invoices",
        "GST Ready",
        "Offline-First",
        "Party Ledgers",
        "PDF Export",
        "Sales",
        "Purchase",
        "Receipts",
        "Payments",
        "Journals"
    )
    val symbols = listOf(
        "\u20B9", "%", "+", "\u2713", "\u2022", "%",
        "\u20B9", "+", "\u2713", "%", "\u2022", "\u20B9"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
    ) {
        // Nothing-style dotted matrix behind everything. Dots fade out at
        // the top and bottom edges so the pattern dissolves into screenBg
        // exactly where the wheel's own gradient fades take over.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 24.dp.toPx()
            val radius = 1.3.dp.toPx()
            val dotColor = AppColors.textPrimary
            var y = spacing / 2f
            while (y < size.height) {
                val fadeBand = size.height * 0.18f
                val edgeFade = minOf(y / fadeBand, (size.height - y) / fadeBand, 1f)
                    .coerceIn(0f, 1f)
                var x = spacing / 2f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor.copy(alpha = 0.16f * edgeFade),
                        radius = radius,
                        center = Offset(x, y)
                    )
                    x += spacing
                }
                y += spacing
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(
                        if (LocalAppTheme.current.isDark) R.drawable.ic_mavo_logo_on_dark
                        else R.drawable.ic_mavo_logo
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mavo",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    letterSpacing = (-0.5).sp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlotWheel(
                        items = symbols,
                        movingDown = false,
                        itemHeight = 64.dp,
                        fontSize = 25.sp,
                        millisPerItem = 1600,
                        modifier = Modifier
                            .width(52.dp)
                            .fillMaxHeight()
                            .clearAndSetSemantics { }
                    )
                    SlotWheel(
                        items = words,
                        movingDown = true,
                        itemHeight = 92.dp,
                        fontSize = 34.sp,
                        millisPerItem = 1600,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                contentDescription =
                                    "Mavo - " + words.joinToString(", ")
                            }
                    )
                    SlotWheel(
                        items = symbols,
                        movingDown = false,
                        itemHeight = 64.dp,
                        fontSize = 25.sp,
                        millisPerItem = 1600,
                        modifier = Modifier
                            .width(52.dp)
                            .fillMaxHeight()
                            .clearAndSetSemantics { }
                    )
                }

                // Edge fades: items melt into the background top and bottom.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(AppColors.screenBg, Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, AppColors.screenBg)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = agreementsAccepted,
                    onCheckedChange = { agreementsAccepted = it },
                    modifier = Modifier.graphicsLayer { scaleX = 1.12f; scaleY = 1.12f },
                    colors = CheckboxDefaults.colors(
                        checkedColor = AppColors.textPrimary,
                        checkmarkColor = Color.White,
                        uncheckedColor = AppColors.textSecondary
                    )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "I accept ",
                        fontSize = 15.sp,
                        color = AppColors.textPrimary
                    )
                    Text(
                        text = "Terms & Conditions",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.clickable { readingDoc = "terms" }
                    )
                    Text(
                        text = " & ",
                        fontSize = 15.sp,
                        color = AppColors.textPrimary
                    )
                    Text(
                        text = "Privacy Policy",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.clickable { readingDoc = "privacy" }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val continueBg by animateColorAsState(
                    targetValue = if (allAccepted) AppColors.gold else AppColors.border,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "continueBg"
                )
                val continueFg by animateColorAsState(
                    targetValue = if (allAccepted) AppColors.textOnPrimary else AppColors.textSecondary,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "continueFg"
                )
                Card(
                    onClick = onContinue,
                    enabled = allAccepted,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = continueBg),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Continue",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = continueFg,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * Infinite Rolodex/slot-machine wheel. The item list is rendered in several
 * height-covering copies and
 * translated by one list height, then snapped back — seamless because the
 * second copy is identical. Each item's alpha/scale/colour follows its
 * distance from the centre, so it swells to full prominence mid-wheel and
 * melts away at the edges. Never stops, never lands on a page.
 */
@Composable
private fun SlotWheel(
    items: List<String>,
    movingDown: Boolean,
    itemHeight: Dp,
    fontSize: TextUnit,
    millisPerItem: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val totalPx = itemHeightPx * items.size
    // ponytail: reduced-motion (animator scale 0) freezes the wheel centred
    // on a middle item instead of adding a settings plumbing layer.
    val reducedMotion = remember { ValueAnimator.getDurationScale() == 0f }
    val progress = remember { Animatable(0f) }
    var started by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.TopStart
    ) {
        val containerHeightPx = with(density) { maxHeight.toPx() }

        // The wheel must look like it has always been running: on the very
        // first frame an item is already exactly centred and the loop is
        // already mid-cycle, so there is no visible start (or end) point.
        // Left/right wheels share items, height and speed, so this same
        // start translation keeps them perfectly in sync with each other.
        val midIndex = items.size / 2
        val rawStart = containerHeightPx / 2f -
            (midIndex * itemHeightPx + itemHeightPx / 2f)
        val startMod = ((rawStart % totalPx) + totalPx) % totalPx
        val computedStart = if (startMod == 0f) 0f else startMod - totalPx
        // Freeze the start offset at the first real height: window insets
        // are still settling during the first frames, and recomputing this
        // (or relaunching the animation below) on every height change made
        // the wheels visibly stick/shift for a few hundred ms at startup,
        // then run perfectly smooth once layout settled.
        val startTranslation = remember(containerHeightPx > 0f) { computedStart }
        val startProgress = if (movingDown) {
            (startTranslation + totalPx) / totalPx
        } else {
            -startTranslation / totalPx
        }

        LaunchedEffect(totalPx, movingDown, reducedMotion) {
            if (reducedMotion) return@LaunchedEffect
            if (!started) {
                progress.snapTo(startProgress.coerceIn(0f, 1f))
                started = true
            }
            while (true) {
                val fullMillis = items.size * millisPerItem
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = ((1f - progress.value) * fullMillis)
                            .toInt().coerceAtLeast(1),
                        easing = LinearEasing
                    )
                )
                progress.snapTo(0f)
            }
        }

        val translationY = when {
            reducedMotion || !started -> startTranslation
            movingDown -> -totalPx + progress.value * totalPx
            else -> -progress.value * totalPx
        }

        // Copies enough to cover any screen height at every translation, so
        // there is never a visible end to the loop — and no extra copy beyond
        // that minimum, to keep the first layout (all items measured before
        // the first frame) as cheap as possible: excess measured-but-clipped
        // items are what made the first few frames hitch at startup.
        val copies = (((containerHeightPx / totalPx).toInt() +
            if (containerHeightPx % totalPx > 0f) 1 else 0) + 1).coerceAtLeast(2)

        // Items are placed by absolute offset, NOT in a Column: a column
        // inside this height-capped box either collapses items past the
        // first screenful to 0dp (the blank-centre bug), or — if measured
        // unbounded — gets centred by the box and every visible item's
        // fade maths is then wrong (wheels rendered at ~10% alpha,
        // effectively invisible). Offsetting each item by the same
        // translationY used for its prominence keeps layout and maths
        // identical by construction.
        repeat(copies) { copy ->
            items.forEachIndexed { index, item ->
                val itemTopPx =
                    (copy * items.size + index) * itemHeightPx + translationY
                val itemCentrePx = itemTopPx + itemHeightPx / 2f
                val distanceNorm = ((itemCentrePx - containerHeightPx / 2f).let {
                    if (it < 0f) -it else it
                } / (containerHeightPx / 2f)).coerceIn(0f, 1f)
                val prominence = 1f - distanceNorm
                val scale = 0.6f + 0.4f * prominence

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, itemTopPx.roundToInt()) }
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = lerp(AppColors.border, AppColors.textPrimary, prominence),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            alpha = 0.1f + 0.9f * prominence
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                }
            }
        }
    }
}

data class SetupDraft(
    val businessName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val altPhone: String = "",
    val email: String = "",
    val address: String = "",
    val businessType: String = "",
    val sellingType: String = "",
    val pin: String = "",
    val city: String = "",
    val state: String = "",
    val stateCode: String = "",
    val gstEnabled: Boolean = false,
    val gstin: String = "",
    val pan: String = "",
    val bankName: String = "",
    val accountNo: String = "",
    val ifsc: String = "",
    val bankBranch: String = ""
) : Serializable {
    fun toProfile() = BusinessProfile(
        businessName = businessName,
        ownerName = ownerName,
        address = address,
        city = city,
        state = state,
        pin = pin,
        phone = phone,
        altPhone = altPhone,
        email = email,
        gstin = gstin,
        pan = pan,
        stateCode = stateCode,
        businessType = businessType,
        sellingType = sellingType,
        bankName = bankName,
        accountNo = accountNo,
        ifsc = ifsc,
        branchName = bankBranch
    )
}

val DraftSaver = listSaver<SetupDraft, Any>(
    save = { listOf(it) },
    restore = { it[0] as SetupDraft }
)

typealias DraftUpdate = (transform: (SetupDraft) -> SetupDraft) -> Unit

internal val BUSINESS_TYPES = listOf("Manufacturer", "Wholesaler", "Retailer")
internal val SELLING_TYPES = listOf("Products", "Services")

@Composable
private fun AdaptivePair(
    isTablet: Boolean,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    if (isTablet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) { first() }
            Box(modifier = Modifier.weight(1f)) { second() }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            first()
            second()
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.labelText
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                val isSelected = selected == option
                SegmentedButton(
                    selected = isSelected,
                    // Optional groups: tapping the selected option clears it,
                    // so "neither picked" stays reachable after a tap.
                    onClick = { onSelect(if (isSelected) "" else option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    border = BorderStroke(1.dp, AppColors.border),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ThemeColors.chipSelectedBg,
                        activeContentColor = ThemeColors.chipSelectedContent,
                        inactiveContainerColor = AppColors.cardBg,
                        inactiveContentColor = AppColors.textSecondary,
                        disabledActiveContainerColor = ThemeColors.chipSelectedBg,
                        disabledActiveContentColor = ThemeColors.chipSelectedContent,
                        disabledInactiveContainerColor = AppColors.cardBg,
                        disabledInactiveContentColor = AppColors.textSecondary
                    ),
                    label = {
                        Text(
                            option,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SetupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

/** Red line under a required field after a failed Continue: Enter "PIN Code" properly to continue. */
@Composable
private fun RequiredFieldError(label: String, tail: String) {
    Text(
        text = buildAnnotatedString {
            append("Enter ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("\"$label\"") }
            append(" $tail.")
        },
        color = AppColors.error,
        fontSize = 12.sp
    )
}


@Composable
fun SetupBasicScreen(
    draft: SetupDraft,
    updateDraft: DraftUpdate,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var showAltPhone by rememberSaveable { mutableStateOf(draft.altPhone.isNotBlank()) }
    var showEmail by rememberSaveable { mutableStateOf(draft.email.isNotBlank()) }
    val phoneValid = draft.phone.isBlank() || Utils.isValidPhone(draft.phone)
    val altPhoneValid = draft.altPhone.isBlank() || Utils.isValidPhone(draft.altPhone)
    val emailValid = draft.email.isBlank() || Utils.isValidEmail(draft.email)
    val kindPairIncomplete = isBusinessKindPairIncomplete(draft.businessType, draft.sellingType)
    val basicHint = if (kindPairIncomplete) {
        "Pick the other option too — or leave both blank"
    } else {
        null
    }
    // Continue is always tappable; a press with a missing required field
    // marks that field (see businessError) and focuses it instead of disabling.
    var attemptedBusiness by remember { mutableStateOf(false) }
    var attemptedPhone by remember { mutableStateOf(false) }
    var attemptedAltPhone by remember { mutableStateOf(false) }
    var attemptedEmail by remember { mutableStateOf(false) }
    val businessError = attemptedBusiness && draft.businessName.isBlank()
    val phoneError = attemptedPhone && !phoneValid
    val altPhoneError = attemptedAltPhone && !altPhoneValid
    val emailError = attemptedEmail && !emailValid
    val focusManager = LocalFocusManager.current
    val businessFocus = remember { FocusRequester() }
    val ownerFocus = remember { FocusRequester() }
    val phoneFocus = remember { FocusRequester() }
    val altPhoneFocus = remember { FocusRequester() }
    val emailFocus = remember { FocusRequester() }

    WizardScaffold(
        title = "Basic details",
        stepProgress = 1,
        onBack = onBack,
        onNext = {
            when {
                draft.businessName.isBlank() -> {
                    attemptedBusiness = true
                    businessFocus.requestFocus()
                }
                !phoneValid -> {
                    attemptedPhone = true
                    phoneFocus.requestFocus()
                }
                !altPhoneValid -> {
                    attemptedAltPhone = true
                    altPhoneFocus.requestFocus()
                }
                !emailValid -> {
                    attemptedEmail = true
                    emailFocus.requestFocus()
                }
                kindPairIncomplete -> Unit // footer hint already says what's wrong
                else -> onNext()
            }
        },
        nextEnabled = true,
        hint = basicHint
    ) {
        SetupCard {
            MavoTextField(
                value = draft.businessName,
                onValueChange = { updateDraft { d -> d.copy(businessName = it) } },
                label = "Business Name",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { ownerFocus.requestFocus() }),
                isError = businessError,
                supportingText = if (businessError) {
                    { RequiredFieldError("Business Name", "to continue") }
                } else null,
                modifier = Modifier.testTag("setup_business_name").staggeredEntrance(140)
                    .focusRequester(businessFocus)
            )
            MavoTextField(
                value = draft.ownerName,
                onValueChange = { updateDraft { d -> d.copy(ownerName = it) } },
                label = "Owner / Signatory Name",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { phoneFocus.requestFocus() }),
                modifier = Modifier.staggeredEntrance(200).focusRequester(ownerFocus)
            )
            MavoTextField(
                value = draft.phone,
                onValueChange = { input ->
                    updateDraft { d -> d.copy(phone = input.filter(Char::isDigit).take(15)) }
                },
                label = "Phone Number",
                prefix = {
                    Text(
                        text = "+91 ",
                        fontSize = 16.sp,
                        color = if (phoneError) AppColors.error else AppColors.textPrimary
                    )
                },
                isError = phoneError,
                supportingText = if (phoneError) {
                    { RequiredFieldError("Phone Number", "properly to continue") }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = {
                    when {
                        showAltPhone || draft.altPhone.isNotBlank() -> altPhoneFocus.requestFocus()
                        showEmail || draft.email.isNotBlank() -> emailFocus.requestFocus()
                        else -> focusManager.clearFocus()
                    }
                }),
                modifier = Modifier.staggeredEntrance(260).focusRequester(phoneFocus)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (showAltPhone || draft.altPhone.isNotBlank()) {
                MavoTextField(
                    value = draft.altPhone,
                    onValueChange = { input ->
                        updateDraft { d -> d.copy(altPhone = input.filter(Char::isDigit).take(15)) }
                    },
                    label = "Alternate Phone Number",
                    prefix = {
                        Text(
                            text = "+91 ",
                            fontSize = 16.sp,
                            color = if (altPhoneError) AppColors.error else AppColors.textPrimary
                        )
                    },
                    isError = altPhoneError,
                    supportingText = if (altPhoneError) {
                        { RequiredFieldError("Alternate Phone Number", "properly to continue") }
                    } else null,
                    modifier = Modifier.staggeredEntrance(320).focusRequester(altPhoneFocus),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = {
                        if (showEmail || draft.email.isNotBlank()) {
                            emailFocus.requestFocus()
                        } else {
                            focusManager.clearFocus()
                        }
                    }),
                    trailingIcon = {
                        IconButton(onClick = {
                            showAltPhone = false
                            updateDraft { d -> d.copy(altPhone = "") }
                        }) {
                            Icon(
                                imageVector = AppIcons.Remove,
                                contentDescription = "Remove Alternate Phone",
                                tint = AppColors.textSecondary
                            )
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(320)
                        .clickable { showAltPhone = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add Alternate Phone Number",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            if (showEmail || draft.email.isNotBlank()) {
                MavoTextField(
                    value = draft.email,
                    onValueChange = { updateDraft { d -> d.copy(email = it) } },
                    label = "Email Address",
                    isError = emailError,
                    supportingText = if (emailError) {
                        { RequiredFieldError("Email Address", "properly to continue") }
                    } else null,
                    modifier = Modifier.staggeredEntrance(380).focusRequester(emailFocus),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    trailingIcon = {
                        IconButton(onClick = {
                            showEmail = false
                            updateDraft { d -> d.copy(email = "") }
                        }) {
                            Icon(
                                imageVector = AppIcons.Remove,
                                contentDescription = "Remove Email",
                                tint = AppColors.textSecondary
                            )
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(380)
                        .clickable { showEmail = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add Email Address",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().staggeredEntrance(440)) {
            ChoiceRow(
                label = "Type of Business",
                options = BUSINESS_TYPES,
                selected = draft.businessType,
                onSelect = { updateDraft { d -> d.copy(businessType = it) } }
            )
            }
            Box(modifier = Modifier.fillMaxWidth().staggeredEntrance(500)) {
            ChoiceRow(
                label = "What do you sell?",
                options = SELLING_TYPES,
                selected = draft.sellingType,
                onSelect = { updateDraft { d -> d.copy(sellingType = it) } }
            )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupLocationScreen(
    viewModel: AppViewModel,
    draft: SetupDraft,
    updateDraft: DraftUpdate,
    onBack: () -> Unit,
    onNext: () -> Unit,
    locationSheetAsked: Boolean,
    onLocationSheetAsked: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isTablet = com.mavo.app.ui.LocalUseTabletScreens.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    var stateSuggestionsDismissed by remember { mutableStateOf(false) }
    val addressFocus = remember { FocusRequester() }
    val pinFocus = remember { FocusRequester() }
    val cityFocus = remember { FocusRequester() }
    val stateFocus = remember { FocusRequester() }
    var attemptedAddress by remember { mutableStateOf(false) }
    var attemptedPin by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    // Plain remember (never saveable-restored): a restored "already asked" or
    // mid-flow phase from a previous run/process is what used to suppress the
    // sheet after a data wipe + relaunch. The per-run flag itself is hoisted
    // to FirstRunFlow (locationSheetAsked); here we only derive "wanted" from
    // the current draft + that flag, on every entry to this step.
    var showLocationPopup by remember {
        mutableStateOf(
            !locationSheetAsked &&
                draft.pin.isBlank() && draft.city.isBlank() &&
                draft.address.isBlank() && draft.state.isBlank()
        )
    }
    // The sheet only rises once the step's entrance animation has settled, so
    // the user sees the screen assemble first and the sheet second.
    var locationSheetVisible by remember { mutableStateOf(false) }
    val locationSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locationMotionPrefs = rememberPremiumMotionPrefs()
    LaunchedEffect(showLocationPopup) {
        if (showLocationPopup && !locationSheetVisible) {
            delay(
                when {
                    !locationMotionPrefs.animationsEnabled || !locationMotionPrefs.immersive -> 0L
                    locationMotionPrefs.reducedMotion -> 450L
                    else -> 950L
                }
            )
            onLocationSheetAsked()
            locationSheetVisible = true
        }
    }
    fun dismissLocationSheet(animated: Boolean = true) {
        showLocationPopup = false
        if (animated) {
            coroutineScope.launch {
                runCatching { locationSheetState.hide() }
                locationSheetVisible = false
            }
        } else {
            locationSheetVisible = false
        }
    }
    // Manual entry path: sheet drops, then Address takes focus (keyboard opens)
    // so the user types straight away instead of tapping the field first.
    fun dismissToManualEntry() {
        dismissLocationSheet(animated = false)
        coroutineScope.launch {
            delay(350)
            addressFocus.requestFocus()
        }
    }
    val pinValid = Utils.isValidPin(draft.pin)
    val resolvedState = remember(draft.state) { resolveIndianStateInfo(draft.state) }
    val addressError = attemptedAddress && draft.address.isBlank()
    val pinError = attemptedPin && !pinValid
    val locationHint = if (attemptedSubmit && resolvedState == null) {
        "Select a valid Indian state"
    } else {
        null
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        // The sheet already slid away before this request was launched (see
        // allowLocation below); granting only fills the fields behind it.
        if (granted) {
            coroutineScope.launch {
                val detected = detectGstStateInfoFromLocation(context)
                if (detected != null) {
                    updateDraft { d ->
                        d.copy(
                            pin = detected.pin.ifBlank { d.pin },
                            city = detected.city.ifBlank { d.city },
                            state = detected.state.ifBlank { d.state },
                            stateCode = detected.stateCode.ifBlank { d.stateCode }
                        )
                    }
                }
                // PIN/city/state are filled (or still blank if no fix yet);
                // Address never auto-fills, so land straight in it, keyboard up.
                addressFocus.requestFocus()
            }
        }
    }

    // Two taps total, nothing in between: Allow Location drops the sheet
    // first, and only once it has fully slid away does Android's own
    // permission prompt appear over the plain screen.
    fun allowLocation() {
        showLocationPopup = false
        coroutineScope.launch {
            runCatching { locationSheetState.hide() }
            locationSheetVisible = false
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    PinAutoFillEffect(
        pin = draft.pin,
        debounceMs = 300L,
        viewModel = viewModel,
        onResolved = { result ->
            updateDraft { d ->
                d.copy(
                    city = result.city,
                    state = result.state,
                    stateCode = result.stateCode
                )
            }
        }
    )

    if (locationSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { dismissToManualEntry() },
            sheetState = locationSheetState,
            containerColor = AppColors.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(AppColors.gold.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Location,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Location Access",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Allow location access to collect your real location, or enter manually?",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { allowLocation() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Allow Location", color = Color.White)
                    }
                    TextButton(onClick = { dismissToManualEntry() }) {
                        Text("Enter Manually", color = AppColors.textPrimary)
                    }
                }
            }
        }
    }

    val stateSuggestions = remember(draft.state) {
        if (draft.state.isBlank() || Utils.INDIAN_STATES.any {
                it.first.equals(
                    draft.state,
                    ignoreCase = true
                )
            }) {
            emptyList()
        } else {
            Utils.INDIAN_STATES.filter { it.first.contains(draft.state, ignoreCase = true) }.take(5)
        }
    }

    WizardScaffold(
        title = "Where you are",
        stepProgress = 2,
        onBack = onBack,
        onNext = {
            when {
                draft.address.isBlank() -> {
                    attemptedAddress = true
                    addressFocus.requestFocus()
                }
                !pinValid -> {
                    attemptedPin = true
                    pinFocus.requestFocus()
                }
                resolvedState == null -> {
                    attemptedSubmit = true
                    stateFocus.requestFocus()
                }
                else -> {
                    if (draft.state != resolvedState.first || draft.stateCode != resolvedState.second) {
                        updateDraft { d ->
                            d.copy(
                                state = resolvedState.first,
                                stateCode = resolvedState.second
                            )
                        }
                    }
                    onNext()
                }
            }
        },
        nextEnabled = true,
        hint = locationHint
    ) {
        SetupCard {
            MavoTextField(
                value = draft.address,
                onValueChange = { updateDraft { d -> d.copy(address = it) } },
                label = "Address (Street / Area)",
                singleLine = false,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { pinFocus.requestFocus() }),
                isError = addressError,
                supportingText = if (addressError) {
                    { RequiredFieldError("Address", "to continue") }
                } else null,
                modifier = Modifier.staggeredEntrance(140).focusRequester(addressFocus)
            )
            Box(modifier = Modifier.fillMaxWidth().staggeredEntrance(200)) {
            AdaptivePair(
                isTablet = isTablet,
                first = {
                    MavoTextField(
                        value = draft.pin,
                        onValueChange = { input ->
                            val clean = input.filter { it.isDigit() }
                            if (clean.length <= 6) updateDraft { d -> d.copy(pin = clean) }
                        },
                        label = "PIN Code (6-digit)",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { cityFocus.requestFocus() }),
                        isError = pinError,
                        supportingText = if (pinError) {
                            { RequiredFieldError("PIN Code", "properly to continue") }
                        } else null,
                        modifier = Modifier.focusRequester(pinFocus)
                    )
                },
                second = {
                    MavoTextField(
                        value = draft.city,
                        onValueChange = { updateDraft { d -> d.copy(city = it) } },
                        label = "City / District",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { stateFocus.requestFocus() }),
                        modifier = Modifier.focusRequester(cityFocus)
                    )
                }
            )
            }

            Column(modifier = Modifier.fillMaxWidth().staggeredEntrance(260)) {
                MavoTextField(
                    value = draft.state,
                    onValueChange = { input ->
                        stateSuggestionsDismissed = false
                        updateDraft { d ->
                            val matched = resolveIndianStateInfo(input)
                            d.copy(state = input, stateCode = matched?.second ?: "")
                        }
                    },
                    label = "State",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.focusRequester(stateFocus),
                    trailingIcon = {
                        Icon(
                            imageVector = AppIcons.ChevronDown,
                            contentDescription = "Browse States",
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { dropdownExpanded = true }
                        )
                    }
                )
                if (!stateSuggestionsDismissed && stateSuggestions.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.cardBg,
                        border = BorderStroke(1.dp, AppColors.border),
                        shadowElevation = 4.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "State suggestions",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textSecondary
                                )
                                Text(
                                    "Dismiss",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.textPrimary,
                                    modifier = Modifier.clickable {
                                        stateSuggestionsDismissed = true
                                    }
                                )
                            }
                            HorizontalDivider(color = AppColors.divider)
                            stateSuggestions.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            updateDraft { d ->
                                                d.copy(
                                                    state = suggestion.first,
                                                    stateCode = suggestion.second
                                                )
                                            }
                                            stateSuggestionsDismissed = true
                                            focusManager.clearFocus()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        suggestion.first,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        suggestion.second,
                                        fontSize = 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                StateDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    onStateSelected = { pair ->
                        updateDraft { d -> d.copy(state = pair.first, stateCode = pair.second) }
                        stateSuggestionsDismissed = true
                        dropdownExpanded = false
                        focusManager.clearFocus()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth().staggeredEntrance(320),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Registered under GST",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary
                    )
                    Text(
                        text = "Adds the GST state code, GSTIN and PAN fields to the next step.",
                        fontSize = 13.sp,
                        color = AppColors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = draft.gstEnabled,
                    onCheckedChange = { checked -> updateDraft { d -> d.copy(gstEnabled = checked) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = AppColors.primary)
                )
            }

            if (draft.gstEnabled) {
                MavoTextField(
                    value = draft.stateCode,
                    onValueChange = {},
                    label = "GST State Code",
                    modifier = Modifier.staggeredEntrance(380),
                    readOnly = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
            }
        }
    }
}

@Composable
fun SetupTaxBankScreen(
    viewModel: AppViewModel,
    draft: SetupDraft,
    updateDraft: DraftUpdate,
    onBack: () -> Unit,
    onFinish: (loadSampleData: Boolean, onDone: () -> Unit, onError: (Throwable) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var isGstinLoading by remember { mutableStateOf(false) }
    val gstinValid = remember(draft.gstin) {
        draft.gstin.takeIf { it.length == 15 }?.let { Utils.isValidGstin(it) }
    }
    val panValid = remember(draft.pan) {
        draft.pan.isBlank() || Utils.isValidPan(draft.pan)
    }
    val ifscValid = remember(draft.ifsc) {
        draft.ifsc.isBlank() || Utils.isValidIfsc(draft.ifsc)
    }
    var isIfscLoading by remember { mutableStateOf(false) }
    var ifscMessage by remember { mutableStateOf("") }
    var askForSampleData by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var showAccountNo by rememberSaveable { mutableStateOf(draft.accountNo.isNotBlank()) }
    var showIfsc by rememberSaveable { mutableStateOf(draft.ifsc.isNotBlank()) }
    var showBankBranch by rememberSaveable { mutableStateOf(draft.bankBranch.isNotBlank()) }
    var showPan by rememberSaveable { mutableStateOf(draft.pan.isNotBlank()) }

    val finishScope = rememberCoroutineScope()
    fun finishWith(loadSampleData: Boolean) {
        if (isSaving) return
        isSaving = true
        askForSampleData = false
        onFinish(
            loadSampleData,
            { isSaving = false },
            { err ->
                isSaving = false
                android.widget.Toast.makeText(
                    context,
                    err.message ?: "Failed to save profile",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    var importProgress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var importSummary by remember { mutableStateOf<CsvTransferManager.ImportSummary?>(null) }
    var importing by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            finishWith(false)
        } else {
            importing = true
            finishScope.launch {
                importProgress = Triple("Reading file", 0, 0)
                try {
                    val summary = CsvTransferManager.importFile(
                        context, uri, viewModel.financialYear.value
                    ) { processed, total, label ->
                        finishScope.launch(Dispatchers.Main) {
                            if (importProgress != null) importProgress =
                                Triple(label, processed, total)
                        }
                    }
                    importProgress = null
                    importing = false
                    importSummary = summary
                } catch (e: Exception) {
                    importProgress = null
                    importing = false
                    android.widget.Toast.makeText(
                        context,
                        "Import failed: ${e.message ?: "could not read file"}",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    finishWith(false)
                }
            }
        }
    }

    importProgress?.let { (label, processed, total) ->
        TransferProgressDialog(label, processed, total, title = "Importing file")
    }
    importSummary?.let { summary ->
        ImportSummaryDialog(summary, onDismiss = {
            importSummary = null
            finishWith(false)
        })
    }

    val canFinish =
        (!draft.gstEnabled || (draft.gstin.length == 15 && gstinValid == true)) && panValid && ifscValid
    WizardScaffold(
        title = "Tax & bank",
        stepProgress = 3,
        onBack = onBack,
        onNext = { if (!isSaving && !importing) askForSampleData = true },
        nextLabel = if (isSaving) "Saving..." else "Finish Setup",
        nextEnabled = canFinish && !isSaving && !importing,
        hint = when {
            !ifscValid -> "Enter a valid 11-character IFSC code"
            !panValid -> "Enter a valid 10-character PAN"
            !draft.gstEnabled -> null
            draft.gstin.isBlank() -> "Required to continue: GSTIN"
            draft.gstin.length != 15 || gstinValid != true -> "Enter a valid 15-character GSTIN"
            else -> null
        }
    ) {
        SetupCard {
            MavoTextField(
                value = draft.bankName,
                onValueChange = { updateDraft { d -> d.copy(bankName = it) } },
                label = "Bank Name",
                modifier = Modifier.staggeredEntrance(140),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            if (showAccountNo || draft.accountNo.isNotBlank()) {
                MavoTextField(
                    value = draft.accountNo,
                    onValueChange = { input ->
                        updateDraft { d ->
                            d.copy(
                                accountNo = input.filter(
                                    Char::isDigit
                                )
                            )
                        }
                    },
                    label = "Account Number",
                    modifier = Modifier.staggeredEntrance(200),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    trailingIcon = {
                        IconButton(onClick = {
                            showAccountNo = false
                            updateDraft { d -> d.copy(accountNo = "") }
                        }) {
                            Icon(
                                imageVector = AppIcons.Remove,
                                contentDescription = "Remove Account Number",
                                tint = AppColors.textSecondary
                            )
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(200)
                        .clickable { showAccountNo = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add Account Number",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            if (showIfsc || draft.ifsc.isNotBlank()) {
                MavoTextField(
                    value = draft.ifsc,
                    onValueChange = { input ->
                        val ifsc = normalizeIfsc(input)
                        if (ifsc.length <= 11) {
                            updateDraft { d -> d.copy(ifsc = ifsc) }
                            ifscMessage = ""
                        }
                    },
                    label = "IFSC Code",
                    modifier = Modifier.staggeredEntrance(260),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isIfscLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            IconButton(onClick = {
                                showIfsc = false
                                updateDraft { d -> d.copy(ifsc = "", bankBranch = "") }
                                ifscMessage = ""
                            }) {
                                Icon(
                                    imageVector = AppIcons.Remove,
                                    contentDescription = "Remove IFSC",
                                    tint = AppColors.textSecondary
                                )
                            }
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(260)
                        .clickable { showIfsc = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add IFSC Code",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }

            IfscVerifyEffect(
                viewModel = viewModel,
                ifsc = draft.ifsc,
                onStart = { isIfscLoading = true },
                onFinish = { isIfscLoading = false },
                onResolved = { bank, branch, message ->
                    updateDraft { d -> d.copy(bankName = bank, bankBranch = branch) }
                    ifscMessage = message
                }
            )

            if (ifscMessage.isNotBlank()) {
                Text(text = ifscMessage, color = AppColors.textPrimary, fontSize = 13.sp)
            }

            if (showBankBranch || draft.bankBranch.isNotBlank()) {
                MavoTextField(
                    value = draft.bankBranch,
                    onValueChange = { updateDraft { d -> d.copy(bankBranch = it) } },
                    label = "Bank Branch",
                    modifier = Modifier.staggeredEntrance(320),
                    keyboardOptions = KeyboardOptions(imeAction = if (draft.gstEnabled) ImeAction.Next else ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = {
                            showBankBranch = false
                            updateDraft { d -> d.copy(bankBranch = "") }
                        }) {
                            Icon(
                                imageVector = AppIcons.Remove,
                                contentDescription = "Remove Bank Branch",
                                tint = AppColors.textSecondary
                            )
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(320)
                        .clickable { showBankBranch = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = AppColors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add Bank Branch",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.textPrimary
                    )
                }
            }
        }

        if (draft.gstEnabled) {
            Spacer(modifier = Modifier.height(16.dp))
            SetupCard {
                MavoTextField(
                    value = draft.gstin,
                    onValueChange = { input ->
                        val result = parseGstinInput(input, draft.pan, draft.state, draft.stateCode)
                        updateDraft { d ->
                            var next = d.copy(gstin = result.gstin)
                            if (result.valid == true) {
                                next = next.copy(pan = result.pan)
                                result.stateName?.let {
                                    next = next.copy(state = it, stateCode = result.stateCode)
                                }
                            }
                            next
                        }
                        if (result.gstin.length == 15 && result.valid == true) {
                            isGstinLoading = true
                            viewModel.fetchGstinDetails(result.gstin) { trade, legal ->
                                isGstinLoading = false
                                val detectedName = trade ?: legal
                                if (!detectedName.isNullOrBlank()) {
                                    updateDraft { d ->
                                        if (d.businessName.isBlank()) d.copy(
                                            businessName = detectedName
                                        ) else d
                                    }
                                }
                            }
                        } else {
                            isGstinLoading = false
                        }
                    },
                    label = "GSTIN",
                    modifier = Modifier.staggeredEntrance(380),
                    isError = gstinValid == false,
                    supportingText = if (gstinValid == false) {
                        {
                            Text(
                                "Invalid GSTIN format or checksum",
                                color = AppColors.error,
                                fontSize = 13.sp
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    trailingIcon = {
                        if (isGstinLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                )

                if (showPan || draft.pan.isNotBlank()) {
                    MavoTextField(
                        value = draft.pan,
                        onValueChange = { input -> updateDraft { d -> d.copy(pan = input.uppercase()) } },
                        label = "PAN",
                        modifier = Modifier.staggeredEntrance(440),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        trailingIcon = {
                            IconButton(onClick = {
                                showPan = false
                                updateDraft { d -> d.copy(pan = "") }
                            }) {
                                Icon(
                                    imageVector = AppIcons.Remove,
                                    contentDescription = "Remove PAN",
                                    tint = AppColors.textSecondary
                                )
                            }
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(440)
                            .clickable { showPan = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Add,
                            contentDescription = null,
                            tint = AppColors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add PAN",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.textPrimary
                        )
                    }
                }
            }
        }
        if (!draft.gstEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(380)
                    .padding(top = 40.dp, bottom = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Warning,
                        contentDescription = "Caution",
                        tint = AppColors.error,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Tax details are not shown because GST was not enabled on the previous screen.",
                        fontSize = 13.sp,
                        color = AppColors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }

    if (askForSampleData) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) askForSampleData = false },
            containerColor = AppColors.cardBg,
            titleContentColor = AppColors.textPrimary,
            textContentColor = AppColors.textSecondary,
            title = {
                Text(
                    "Namaste, Welcome!",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Welcome to Mavo. Your business books, vouchers, parties, stock and GST reports in one place.",
                        color = AppColors.textSecondary,
                        fontSize = 14.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "•  Start fresh with a new dashboard.",
                            color = AppColors.textSecondary,
                            fontSize = 14.sp
                        )
                        Text(
                            "•  Import your own data from a CSV or Excel file.",
                            color = AppColors.textSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            askForSampleData = false
                            importLauncher.launch(CsvTransferManager.importMimeTypes)
                        },
                        modifier = Modifier.width(104.dp),
                        border = BorderStroke(1.5.dp, AppColors.textPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AppColors.textPrimary
                        )
                    ) {
                        Text(
                            "Import",
                            color = AppColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        enabled = !isSaving,
                        onClick = { finishWith(false) },
                        modifier = Modifier.width(156.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Start clean", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {}
        )
    }
}

enum class RequiredBusinessField(val label: String) {
    BusinessName("Business Name"),
    Address("Address"),
    PinCode("PIN Code")
}

enum class SetupStep {
    Onboarding1, Onboarding2, Terms, Permission, Basic, Location, TaxBank
}

fun missingFieldsFor(
    step: SetupStep,
    businessName: String,
    address: String,
    pinCode: String
): List<RequiredBusinessField> = when (step) {
    SetupStep.Basic -> buildList {
        if (businessName.isBlank()) add(RequiredBusinessField.BusinessName)
    }

    SetupStep.Location -> buildList {
        if (address.isBlank()) add(RequiredBusinessField.Address)
        if (pinCode.isBlank()) add(RequiredBusinessField.PinCode)
    }

    else -> emptyList()
}

fun resolveIndianStateInfo(rawValue: String): Pair<String, String>? {
    val normalized = normalizeStateKey(rawValue)
    if (normalized.isBlank()) return null

    val stateMap = linkedMapOf<String, Pair<String, String>>()
    Utils.INDIAN_STATES.forEach { (name, code) ->
        stateMap[normalizeStateKey(name)] = name to code
    }

    val aliases = mapOf(
        "jammu and kashmir" to ("Jammu & Kashmir" to "01"),
        "nct of delhi" to ("Delhi" to "07"),
        "new delhi" to ("Delhi" to "07"),
        "orissa" to ("Odisha" to "21"),
        "pondicherry" to ("Puducherry" to "34"),
        "andaman and nicobar" to ("Andaman & Nicobar Islands" to "35"),
        "andaman nicobar islands" to ("Andaman & Nicobar Islands" to "35"),
        "dadra and nagar haveli" to ("Dadra & Nagar Haveli" to "26"),
        "daman and diu" to ("Daman & Diu" to "25"),
        "dadra and nagar haveli and daman and diu" to ("Dadra & Nagar Haveli" to "26"),
        "andhra pradesh new" to ("Andhra Pradesh" to "37"),
        "uttaranchal" to ("Uttarakhand" to "05"),
        "lucknow" to ("Uttar Pradesh" to "09"),
        "kolkata" to ("West Bengal" to "19"),
        "calcutta" to ("West Bengal" to "19"),
        "mumbai" to ("Maharashtra" to "27"),
        "bombay" to ("Maharashtra" to "27"),
        "bengaluru" to ("Karnataka" to "29"),
        "bangalore" to ("Karnataka" to "29"),
        "chennai" to ("Tamil Nadu" to "33")
    )

    return stateMap[normalized]
        ?: aliases[normalized]
        ?: stateMap.entries.firstOrNull { normalized.contains(it.key) || it.key.contains(normalized) }?.value
}

private fun normalizeStateKey(value: String): String = value
    .trim()
    .lowercase(Locale.ENGLISH)
    .replace("&", " and ")
    .replace(Regex("[^a-z0-9 ]"), " ")
    .replace(Regex("\\s+"), " ")

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@android.annotation.SuppressLint("MissingPermission")
private suspend fun getLastKnownLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    return suspendCancellableCoroutine { continuation ->
        runCatching {
            LocationServices.getFusedLocationProviderClient(context)
                .lastLocation
                .addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resume(null) }
        }.onFailure {
            continuation.resume(null)
        }
    }
}

data class DetectedLocation(
    val state: String,
    val stateCode: String,
    val pin: String,
    val city: String
)

private suspend fun reverseGeocodeStateInfo(
    context: Context,
    latitude: Double,
    longitude: Double
): DetectedLocation? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
        @Suppress("DEPRECATION")
        val addresses = Geocoder(context, Locale("en", "IN"))
            .getFromLocation(latitude, longitude, 5)
            .orEmpty()

        addresses.firstNotNullOfOrNull { address ->
            val stateInfo = sequenceOf(
                address.adminArea,
                address.subAdminArea,
                address.locality,
                address.subLocality
            )
                .mapNotNull { candidate -> candidate?.takeIf { it.isNotBlank() } }
                .mapNotNull(::resolveIndianStateInfo)
                .firstOrNull() ?: return@firstNotNullOfOrNull null
            DetectedLocation(
                state = stateInfo.first,
                stateCode = stateInfo.second,
                pin = address.postalCode?.trim().orEmpty()
                    .takeIf { it.length == 6 && it.all { c -> c.isDigit() } } ?: "",
                city = address.locality?.trim().orEmpty()
            )
        }
    }.getOrNull()
}

suspend fun detectGstStateInfoFromLocation(context: Context): DetectedLocation? {
    val location = getLastKnownLocation(context) ?: return null
    return reverseGeocodeStateInfo(context, location.latitude, location.longitude)
}

object LegalTexts {
    const val TERMS =
        "Effective Date: December 2026\n\n" +
                "1. Acceptance of Terms\n" +
                "By downloading, installing, or using Mavo (\"the App\"), you agree to these Terms & Conditions. If you do not agree, do not use the App.\n\n" +
                "2. Nature of the App\n" +
                "Mavo is a local-first business billing, inventory, party, and accounting utility designed for Indian sellers. Mavo does not operate a hosted cloud database or user-account server for your business records.\n\n" +
                "3. Not Tax, Accounting, or Legal Advice\n" +
                "Calculations, GST summaries, HSN/SAC entries, ledgers, and invoice templates generated by Mavo are provided solely as software tools. Mavo is not a Chartered Accountant, tax advisor, or legal service. You are solely responsible for verifying the accuracy of your invoices, GST rates, tax filings, and compliance with applicable Indian laws (including the CGST/SGST/IGST Acts and record-keeping requirements).\n\n" +
                "4. Your Data, Security & Backups\n" +
                "Your business records are stored locally on your device. You are responsible for maintaining device security (screen lock, OS updates, trusted devices) and keeping regular backups. Password-encrypted backups (.zip.enc) require your password to restore — lost passwords cannot be recovered by Mavo.\n\n" +
                "5. Optional Third-Party Lookups\n" +
                "When you choose to verify a PIN code, IFSC code, or GSTIN, Mavo sends only that identifier to third-party public lookup services over HTTPS. Availability and accuracy of third-party services are outside Mavo's control.\n\n" +
                "6. Acceptable Use & Intellectual Property\n" +
                "All rights in Mavo's software, branding, and design belong to its developer. You may not reverse-engineer, copy, redistribute, or use the App for unlawful purposes.\n\n" +
                "7. Disclaimer of Warranties & Limitation of Liability\n" +
                "Mavo is provided \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind, express or implied. To the maximum extent permitted by applicable law, the developer shall not be liable for any direct, indirect, incidental, or consequential loss, including data loss, business interruption, tax penalties, or accounting discrepancies arising from use of the App.\n\n" +
                "8. Data Deletion & Uninstall\n" +
                "You may permanently delete all local business data at any time from Settings → Data Management → Delete all data. Uninstalling the App removes app-private local data (files you manually exported to Downloads or shared remain under your control).\n\n" +
                "9. Updates & Governing Law\n" +
                "These terms may be updated as the App evolves; continued use after an update indicates acceptance. These terms are governed by the laws of India."

    const val PRIVACY =
        "Effective Date: December 2026\n\n" +
                "1. Local-First Data Storage\n" +
                "Mavo stores your business profile, parties, products, invoices/vouchers, expenses, incomes, ledgers, and attachments locally on your device in an on-device SQLite database (Mavo.db). Mavo does not upload your business records to any Mavo-operated server, and does not require a cloud account or login.\n\n" +
                "2. Android Auto-Backup & Transfers\n" +
                "To reduce accidental exposure of financial records, Android auto-backup is disabled (allowBackup=false) and app databases, preferences, and crash logs are excluded from cloud backups and device-to-device transfers.\n\n" +
                "3. Backups & Exports You Control\n" +
                "• Database backups (.zip): Contain your local database and attachments. If you set an optional password, the backup is encrypted using AES-256-GCM (.zip.enc). Without a password, the backup is unencrypted.\n" +
                "• Exports (PDF, CSV, Excel .xlsx): Plain files saved to your Downloads/Mavo folder or shared via Android's share sheet (e.g., WhatsApp, email, print) only when you tap Export, Save, Print, or Share. Once exported or shared, those files are outside Mavo's control.\n\n" +
                "4. Permissions & How They Are Used\n" +
                "• Internet (INTERNET): Used only for optional PIN code, IFSC, and GSTIN lookups described below.\n" +
                "• Location (ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION): Optional and requested only during setup if you choose to auto-detect your state and PIN code using your device's Geocoder. Location coordinates are not stored or sent to any Mavo server.\n" +
                "• Legacy Storage (WRITE_EXTERNAL_STORAGE, Android 9 and below only): Used solely to save exported files to Downloads/Mavo on older Android versions.\n\n" +
                "5. Optional Online Lookups (Third-Party Services)\n" +
                "When you enter a valid PIN code, IFSC code, or GSTIN for auto-fill, Mavo sends only that code over HTTPS to the corresponding public lookup service:\n" +
                "• PIN Code → api.postalpincode.in\n" +
                "• IFSC Code → ifsc.razorpay.com\n" +
                "• GSTIN → api.copreco.com\n" +
                "No invoice data, customer lists, balances, or business documents are ever sent.\n\n" +
                "6. On-Device Processing (ML Kit)\n" +
                "Receipt/text recognition features use Google ML Kit text recognition on-device.\n\n" +
                "7. Crash Logs & Diagnostics\n" +
                "If the App crashes, technical stack traces (without uploading automatically) are saved locally in app-private storage (up to the 10 most recent logs). They are never uploaded.\n\n" +
                "8. No Ads, Analytics, or Data Selling\n" +
                "Mavo contains no advertising SDKs, no behavioral analytics, no third-party trackers, and does not sell or rent your data.\n\n" +
                "9. Your Rights & Data Deletion\n" +
                "You have full control over your data on your device. You can export your records or permanently erase all business data anytime via Settings → Data Management → Delete all data, or by uninstalling the App.\n\n" +
                "10. Contact & Policy Reference\n" +
                "For privacy questions or security reports, contact the developer privately via GitHub (https://github.com/sourish-dutta-sugo)."
}
