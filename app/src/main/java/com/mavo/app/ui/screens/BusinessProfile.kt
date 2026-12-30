package com.mavo.app.ui.screens

import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DEFAULT_TERMS_AND_CONDITIONS
import com.mavo.app.data.Party
import com.mavo.app.data.Utils
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.data.copyUriToInternalStorage
import com.mavo.app.data.isBusinessKindPairIncomplete
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.RestrictedInvoiceWebViewClient
import com.mavo.app.services.configureInvoiceWebView
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppProgressBar
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.CircleIconButton
import com.mavo.app.ui.MavoTextField
import com.mavo.app.ui.PinAutoFillEffect
import com.mavo.app.ui.ShapeTokens
import com.mavo.app.ui.StateDropdownMenu
import com.mavo.app.ui.Surface
import com.mavo.app.ui.ThemeColors
import com.mavo.app.ui.verticalFadeEdges
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selected: String,
    enabled: Boolean,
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
                SegmentedButton(
                    selected = selected == option,
                    onClick = { if (enabled) onSelect(if (selected == option) "" else option) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    border = BorderStroke(1.dp, Surface.borderLight),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ThemeColors.chipSelectedBg,
                        activeContentColor = ThemeColors.chipSelectedContent,
                        inactiveContainerColor = Surface.card,
                        inactiveContentColor = AppColors.textSecondary,
                        disabledActiveContainerColor = ThemeColors.chipSelectedBg,
                        disabledActiveContentColor = ThemeColors.chipSelectedContent,
                        disabledInactiveContainerColor = Surface.card,
                        disabledInactiveContentColor = AppColors.textSecondary
                    ),
                    label = {
                        Text(
                            option,
                            fontSize = 13.sp,
                            fontWeight = if (selected == option) FontWeight.SemiBold else FontWeight.Medium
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BusinessProfileSettingsSection(
    viewModel: AppViewModel,
    profile: BusinessProfile?,
    isDesktop: Boolean,
    onBackToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val profileScope = rememberCoroutineScope()
    val formScroll = rememberScrollState()

    val resolvedProfile = profile ?: BusinessProfile(
        businessName = "",
        ownerName = "",
        address = "",
        city = "",
        state = "West Bengal",
        stateCode = "19",
        pin = "",
        phone = "",
        email = "",
        gstin = "",
        pan = "",
        bankName = "",
        accountNo = "",
        ifsc = "",
        logoPath = null,
        signaturePath = null
    )

    val profileKey = profile?.id ?: "empty"
    var isEditing by remember(profileKey) { mutableStateOf(false) }
    var isSaving by remember(profileKey) { mutableStateOf(false) }

    var businessName by remember(profileKey) { mutableStateOf(resolvedProfile.businessName) }
    var ownerName by remember(profileKey) { mutableStateOf(resolvedProfile.ownerName) }
    var phone by remember(profileKey) { mutableStateOf(resolvedProfile.phone) }
    var altPhone by remember(profileKey) { mutableStateOf(resolvedProfile.altPhone) }
    var showAltPhone by remember(profileKey) { mutableStateOf(resolvedProfile.altPhone.isNotBlank()) }
    var email by remember(profileKey) { mutableStateOf(resolvedProfile.email) }
    var showEmail by remember(profileKey) { mutableStateOf(resolvedProfile.email.isNotBlank()) }
    var businessType by remember(profileKey) { mutableStateOf(resolvedProfile.businessType) }
    var sellingType by remember(profileKey) { mutableStateOf(resolvedProfile.sellingType) }

    var address by remember(profileKey) { mutableStateOf(resolvedProfile.address) }
    var pinCode by remember(profileKey) { mutableStateOf(resolvedProfile.pin) }
    var city by remember(profileKey) { mutableStateOf(resolvedProfile.city) }
    var selectedStateInfo by remember(profileKey) {
        mutableStateOf(
            resolveIndianStateInfo(resolvedProfile.state)
                ?: ("" to "")
        )
    }
    var stateDropdownExpanded by remember { mutableStateOf(false) }
    var stateSuggestionsDismissed by remember(profileKey) { mutableStateOf(false) }
    var logoPath by remember(profileKey) { mutableStateOf(resolvedProfile.logoPath) }
    var uploadedSignaturePath by remember(profileKey) { mutableStateOf(resolvedProfile.signaturePath) }
    var termsAndConditions by remember(profileKey) {
        mutableStateOf(resolvedProfile.termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS })
    }
    var showUnsavedChangesDialog by remember { mutableStateOf(false) }
    var showInvoicePreviewDialog by remember { mutableStateOf(false) }

    fun saveProfile(navigateBackOnSuccess: Boolean) {
        if (isSaving) return
        val trimmedName = businessName.trim()
        val trimmedAddress = address.trim()
        val trimmedPin = pinCode.trim()
        val trimmedPhone = phone.trim()
        val trimmedAltPhone = altPhone.trim()
        val trimmedEmail = email.trim()
        val resolvedState = resolveIndianStateInfo(selectedStateInfo.first)
        val errMsg = when {
            trimmedName.isBlank() -> "Business Name is required"
            trimmedAddress.isBlank() -> "Address is required"
            !Utils.isValidPin(trimmedPin) -> "Enter a valid 6-digit PIN Code"
            trimmedPhone.isNotBlank() && !Utils.isValidPhone(trimmedPhone) -> "Enter a valid Phone Number"
            trimmedAltPhone.isNotBlank() && !Utils.isValidPhone(trimmedAltPhone) -> "Enter a valid Alternate Phone Number"
            trimmedEmail.isNotBlank() && !Utils.isValidEmail(trimmedEmail) -> "Enter a valid Email Address"
            resolvedState == null -> "Select a valid Indian State"
            isBusinessKindPairIncomplete(businessType, sellingType) ->
                "Pick Type of Business and What do you sell — or leave both blank"
            else -> null
        }
        if (errMsg != null) {
            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
            return
        }
        val statePair = resolvedState!!
        isSaving = true
        val nextProfile = resolvedProfile.copy(
            businessName = trimmedName,
            ownerName = ownerName.trim(),
            address = trimmedAddress,
            city = city.trim(),
            pin = trimmedPin,
            state = statePair.first,
            stateCode = statePair.second,
            phone = trimmedPhone,
            altPhone = trimmedAltPhone,
            email = trimmedEmail,
            businessType = businessType,
            sellingType = sellingType,
            logoPath = logoPath,
            signaturePath = uploadedSignaturePath,
            termsAndConditions = termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS }
        )
        viewModel.updateProfile(
            profile = nextProfile,
            onSuccess = {
                isSaving = false
                isEditing = false
                Toast.makeText(
                    context,
                    if (navigateBackOnSuccess) "Business Profile successfully saved" else "Business Profile successfully updated",
                    Toast.LENGTH_SHORT
                ).show()
                if (navigateBackOnSuccess) onBackToMenu()
            },
            onError = { err ->
                isSaving = false
                Toast.makeText(
                    context,
                    err.message ?: "Failed to save Business Profile",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    if (showInvoicePreviewDialog) {
        InvoicePreviewScreen(
            profile = resolvedProfile,
            businessName = businessName,
            ownerName = ownerName,
            address = address,
            city = city,
            pin = pinCode,
            state = selectedStateInfo.first,
            stateCode = selectedStateInfo.second,
            phone = phone,
            email = email,
            logoPath = logoPath,
            signaturePath = uploadedSignaturePath,
            terms = termsAndConditions,
            onDismiss = { showInvoicePreviewDialog = false }
        )
    }

    BackHandler(enabled = isEditing) {
        showUnsavedChangesDialog = true
    }

    if (showUnsavedChangesDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedChangesDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = AppColors.cardBg,
            title = {
                Text(
                    "Unsaved Changes",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Text(
                    "You have unsaved edits. Do you want to save or discard your changes?",
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        showUnsavedChangesDialog = false
                        saveProfile(navigateBackOnSuccess = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text(if (isSaving) "Saving..." else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUnsavedChangesDialog = false
                        isEditing = false
                        onBackToMenu()
                    }
                ) {
                    Text("Discard", color = AppColors.error)
                }
            }
        )
    }

    val businessNameFocusRequester = remember { FocusRequester() }

    PinAutoFillEffect(
        pin = if (isEditing) pinCode else "",
        viewModel = viewModel,
        onInvalid = {},
        onStart = {},
        onResolved = { result ->
            city = result.city
            resolveIndianStateInfo(result.state)?.let { selectedStateInfo = it }
        },
        onFailed = {}
    )

    var pendingCropUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingCropIsLogo by remember { mutableStateOf(true) }

    fun processPickedFile(uri: android.net.Uri, isLogo: Boolean) {
        val mimeType = context.contentResolver.getType(uri) ?: ""
        val isPdf = mimeType.contains("pdf", ignoreCase = true) || uri.path?.endsWith(
            ".pdf",
            ignoreCase = true
        ) == true
        val isTextOrVideo = mimeType.contains("text", ignoreCase = true) || mimeType.contains(
            "video",
            ignoreCase = true
        )

        if (isTextOrVideo) {
            Toast.makeText(context, "Text and video files are not supported", Toast.LENGTH_SHORT)
                .show()
            return
        }

        if (isPdf) {
            profileScope.launch {
                val prefix = if (isLogo) "business_logo_" else "business_signature_"
                val path = withContext(Dispatchers.IO) {
                    copyUriToInternalStorage(
                        context,
                        uri,
                        "${prefix}${System.currentTimeMillis()}.pdf"
                    )
                }
                path?.let {
                    if (isLogo) logoPath = it else uploadedSignaturePath = it
                    Toast.makeText(
                        context,
                        "${if (isLogo) "Logo" else "Signature"} PDF attached (Auto layout applied)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            pendingCropIsLogo = isLogo
            pendingCropUri = uri
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && isEditing) {
            processPickedFile(uri, isLogo = true)
        }
    }

    val signaturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && isEditing) {
            processPickedFile(uri, isLogo = false)
        }
    }

    if (pendingCropUri != null) {
        ImageCropDialog(
            uri = pendingCropUri!!,
            isLogo = pendingCropIsLogo,
            onDismiss = { pendingCropUri = null },
            onCropComplete = { savedPath: String ->
                if (pendingCropIsLogo) {
                    logoPath = savedPath
                    Toast.makeText(context, "Logo updated", Toast.LENGTH_SHORT).show()
                } else {
                    uploadedSignaturePath = savedPath
                    Toast.makeText(context, "Signature updated", Toast.LENGTH_SHORT).show()
                }
                pendingCropUri = null
            }
        )
    }

    val stateSuggestions = remember(selectedStateInfo.first) {
        if (selectedStateInfo.first.isBlank() || Utils.INDIAN_STATES.any {
                it.first.equals(
                    selectedStateInfo.first,
                    ignoreCase = true
                )
            }) {
            emptyList()
        } else {
            Utils.INDIAN_STATES.filter {
                it.first.contains(
                    selectedStateInfo.first,
                    ignoreCase = true
                )
            }.take(5)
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
            if (!isDesktop) {
                CircleIconButton(
                    icon = AppIcons.Back,
                    contentDescription = "Back",
                    onClick = {
                        if (isEditing) {
                            showUnsavedChangesDialog = true
                        } else {
                            onBackToMenu()
                        }
                    }
                )
                Spacer(modifier = Modifier.width(16.dp))
            } else {
                Spacer(modifier = Modifier.width(16.dp))
            }
            Text(
                text = "Business Profile",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            CircleIconButton(
                icon = if (isEditing) AppIcons.Close else AppIcons.Edit,
                contentDescription = if (isEditing) "Cancel" else "Edit",
                onClick = {
                    if (isEditing) {
                        showUnsavedChangesDialog = true
                    } else {
                        isEditing = true
                        profileScope.launch {
                            formScroll.animateScrollTo(0)
                            businessNameFocusRequester.requestFocus()
                            keyboardController?.show()
                        }
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(formScroll)
                .verticalFadeEdges(formScroll, topFadeHeight = 48.dp, bottomFadeHeight = 48.dp)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Basic Details",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        SetupCard {
                            MavoTextField(
                                value = businessName,
                                onValueChange = { if (isEditing) businessName = it },
                                label = "Business Name",
                                readOnly = !isEditing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(businessNameFocusRequester)
                                    .testTag("edit_bname"),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            MavoTextField(
                                value = ownerName,
                                onValueChange = { if (isEditing) ownerName = it },
                                label = "Owner / Signatory Name",
                                readOnly = !isEditing,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            MavoTextField(
                                value = phone,
                                onValueChange = { input ->
                                    if (isEditing) {
                                        phone = input.filter(Char::isDigit).take(15)
                                    }
                                },
                                label = "Phone Number",
                                readOnly = !isEditing,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                )
                            )

                            if (showAltPhone || altPhone.isNotBlank()) {
                                MavoTextField(
                                    value = altPhone,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            altPhone = input.filter(Char::isDigit).take(15)
                                        }
                                    },
                                    label = "Alternate Phone Number",
                                    readOnly = !isEditing,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Next
                                    ),
                                    trailingIcon = {
                                        if (isEditing) {
                                            IconButton(onClick = {
                                                showAltPhone = false
                                                altPhone = ""
                                            }) {
                                                Icon(
                                                    imageVector = AppIcons.Remove,
                                                    contentDescription = "Remove Alternate Phone",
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
                                        .clickable(enabled = isEditing) { showAltPhone = true }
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

                            if (showEmail || email.isNotBlank()) {
                                MavoTextField(
                                    value = email,
                                    onValueChange = { if (isEditing) email = it },
                                    label = "Email Address",
                                    readOnly = !isEditing,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    trailingIcon = {
                                        if (isEditing) {
                                            IconButton(onClick = {
                                                showEmail = false
                                                email = ""
                                            }) {
                                                Icon(
                                                    imageVector = AppIcons.Remove,
                                                    contentDescription = "Remove Email",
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
                                        .clickable(enabled = isEditing) { showEmail = true }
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

                            ChoiceRow(
                                label = "Type of Business",
                                options = BUSINESS_TYPES,
                                selected = businessType,
                                enabled = isEditing,
                                onSelect = { businessType = it }
                            )
                            ChoiceRow(
                                label = "What do you sell?",
                                options = SELLING_TYPES,
                                selected = sellingType,
                                enabled = isEditing,
                                onSelect = { sellingType = it }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Location & State",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        SetupCard {
                            MavoTextField(
                                value = address,
                                onValueChange = { if (isEditing) address = it },
                                label = "Address (Street / Area)",
                                readOnly = !isEditing,
                                singleLine = false,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                MavoTextField(
                                    value = pinCode,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            val clean = input.filter { it.isDigit() }
                                            if (clean.length <= 6) pinCode = clean
                                        }
                                    },
                                    label = "PIN Code (6-digit)",
                                    readOnly = !isEditing,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    )
                                )
                                MavoTextField(
                                    value = city,
                                    onValueChange = { if (isEditing) city = it },
                                    label = "City / District",
                                    readOnly = !isEditing,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                MavoTextField(
                                    value = selectedStateInfo.first,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            stateSuggestionsDismissed = false
                                            val matched = resolveIndianStateInfo(input)
                                            selectedStateInfo = input to (matched?.second ?: "")
                                        }
                                    },
                                    label = "State",
                                    placeholder = "Select state",
                                    readOnly = !isEditing,
                                    singleLine = true,
                                    trailingIcon = {
                                        Icon(
                                            imageVector = AppIcons.ChevronDown,
                                            contentDescription = "Browse States",
                                            modifier = Modifier
                                                .clickable(enabled = isEditing) {
                                                    stateDropdownExpanded = true
                                                }
                                                .padding(16.dp)
                                                .size(24.dp)
                                        )
                                    }
                                )
                                if (!stateSuggestionsDismissed && stateSuggestions.isNotEmpty() && isEditing) {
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
                                                    color = AppColors.primaryText,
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
                                                            selectedStateInfo = suggestion
                                                            stateSuggestionsDismissed = true
                                                            focusManager.clearFocus()
                                                        }
                                                        .padding(
                                                            horizontal = 16.dp,
                                                            vertical = 8.dp
                                                        ),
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
                                    expanded = stateDropdownExpanded,
                                    onDismissRequest = { stateDropdownExpanded = false },
                                    onStateSelected = { pair ->
                                        if (isEditing) {
                                            selectedStateInfo = pair
                                            stateSuggestionsDismissed = true
                                            stateDropdownExpanded = false
                                            focusManager.clearFocus()
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Business Logo & Signature",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        SetupCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Business Logo",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.textPrimary
                                        )
                                        Text(
                                            text = "Appears on invoice header",
                                            fontSize = 10.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (isEditing) {
                                        Button(
                                            onClick = {
                                                logoPickerLauncher.launch(
                                                    arrayOf(
                                                        "image/*",
                                                        "application/pdf"
                                                    )
                                                )
                                            },
                                            shape = ShapeTokens.pillShape,
                                            contentPadding = PaddingValues(
                                                horizontal = 16.dp,
                                                vertical = 8.dp
                                            ),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ThemeColors.utilityBg,
                                                contentColor = ThemeColors.utilityContent
                                            )
                                        ) {
                                            Text(
                                                "Select Logo",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                val logoExists = !logoPath.isNullOrBlank() &&
                                        com.mavo.app.data.storage.EncryptedFileVault.exists(
                                            context,
                                            logoPath
                                        )
                                val logoName =
                                    com.mavo.app.data.storage.EncryptedFileVault.displayName(
                                        logoPath
                                    )
                                val logoExt = logoName.substringAfterLast('.', "")
                                if (logoExists) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        if (logoExt.equals("pdf", ignoreCase = true)) {
                                            Surface(
                                                color = AppColors.textPrimary.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.FilePdf,
                                                        contentDescription = "PDF Document",
                                                        tint = AppColors.textPrimary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = logoName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = AppColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "PDF Document • Auto layout",
                                                    fontSize = 10.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        } else {
                                            var logoModel by remember(logoPath) {
                                                mutableStateOf<Any?>(null)
                                            }
                                            LaunchedEffect(logoPath) {
                                                logoModel = withContext(Dispatchers.IO) {
                                                    if (com.mavo.app.data.storage.EncryptedFileVault.isVaultToken(
                                                            logoPath
                                                        )
                                                    ) {
                                                        com.mavo.app.data.storage.EncryptedFileVault.readBytes(
                                                            context,
                                                            logoPath
                                                        )
                                                    } else {
                                                        logoPath?.let { java.io.File(it) }
                                                    }
                                                }
                                            }
                                            AsyncImage(
                                                model = logoModel,
                                                contentDescription = "Logo Preview",
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.screenBg),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = logoName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = AppColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Image format",
                                                    fontSize = 10.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        }
                                        if (isEditing) {
                                            IconButton(onClick = { logoPath = null }) {
                                                Icon(
                                                    imageVector = AppIcons.Remove,
                                                    contentDescription = "Remove Logo",
                                                    tint = AppColors.error
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No logo selected",
                                        fontSize = 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Authorised Signature",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.textPrimary
                                        )
                                        Text(
                                            text = "Appears on invoice footer",
                                            fontSize = 10.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (isEditing) {
                                        Button(
                                            onClick = {
                                                signaturePickerLauncher.launch(
                                                    arrayOf(
                                                        "image/*",
                                                        "application/pdf"
                                                    )
                                                )
                                            },
                                            shape = ShapeTokens.pillShape,
                                            contentPadding = PaddingValues(
                                                horizontal = 16.dp,
                                                vertical = 8.dp
                                            ),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ThemeColors.utilityBg,
                                                contentColor = ThemeColors.utilityContent
                                            )
                                        ) {
                                            Text(
                                                "Select Signature",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                val sigExists = !uploadedSignaturePath.isNullOrBlank() &&
                                        com.mavo.app.data.storage.EncryptedFileVault.exists(
                                            context,
                                            uploadedSignaturePath
                                        )
                                val sigName =
                                    com.mavo.app.data.storage.EncryptedFileVault.displayName(
                                        uploadedSignaturePath
                                    )
                                val sigExt = sigName.substringAfterLast('.', "")
                                if (sigExists) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        if (sigExt.equals("pdf", ignoreCase = true)) {
                                            Surface(
                                                color = AppColors.textPrimary.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.FilePdf,
                                                        contentDescription = "PDF Document",
                                                        tint = AppColors.textPrimary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sigName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = AppColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "PDF Document • Auto layout",
                                                    fontSize = 10.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        } else {
                                            var sigModel by remember(uploadedSignaturePath) {
                                                mutableStateOf<Any?>(null)
                                            }
                                            LaunchedEffect(uploadedSignaturePath) {
                                                sigModel = withContext(Dispatchers.IO) {
                                                    if (com.mavo.app.data.storage.EncryptedFileVault.isVaultToken(
                                                            uploadedSignaturePath
                                                        )
                                                    ) {
                                                        com.mavo.app.data.storage.EncryptedFileVault.readBytes(
                                                            context,
                                                            uploadedSignaturePath
                                                        )
                                                    } else {
                                                        uploadedSignaturePath?.let { java.io.File(it) }
                                                    }
                                                }
                                            }
                                            AsyncImage(
                                                model = sigModel,
                                                contentDescription = "Signature Preview",
                                                modifier = Modifier
                                                    .height(56.dp)
                                                    .widthIn(max = 120.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.screenBg),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sigName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = AppColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Image format",
                                                    fontSize = 10.sp,
                                                    color = AppColors.textSecondary
                                                )
                                            }
                                        }
                                        if (isEditing) {
                                            IconButton(onClick = { uploadedSignaturePath = null }) {
                                                Icon(
                                                    imageVector = AppIcons.Remove,
                                                    contentDescription = "Remove Signature",
                                                    tint = AppColors.error
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No signature selected",
                                        fontSize = 13.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Terms & Conditions",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        SetupCard {
                            MavoTextField(
                                value = termsAndConditions,
                                onValueChange = { if (isEditing) termsAndConditions = it },
                                label = "Terms & Conditions / Declaration",
                                placeholder = "Default terms printed on every invoice",
                                readOnly = !isEditing,
                                singleLine = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sales Invoice Preview",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "View live Sales Invoice with current logo, signature & terms",
                                    fontSize = 10.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                            Button(
                                onClick = { showInvoicePreviewDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThemeColors.utilityBg,
                                    contentColor = ThemeColors.utilityContent
                                ),
                                shape = ShapeTokens.pillShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Preview", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    onClick = { if (!isSaving) saveProfile(navigateBackOnSuccess = false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_profile_button"),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(0.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.primary)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSaving) "Saving..." else "Save",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textOnPrimary
                        )
                    }
                }
            }
        }
    }
}

private enum class CropShape(val label: String, val aspectRatio: Float) {
    CIRCLE("Circle", 1f),
    SQUARE("Square", 1f),
    RECTANGLE("Rectangle", 2.5f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageCropDialog(
    uri: android.net.Uri,
    isLogo: Boolean,
    onDismiss: () -> Unit,
    onCropComplete: (String) -> Unit
) {
    val context = LocalContext.current
    val cropScope = rememberCoroutineScope()
    var selectedShape by remember { mutableStateOf(if (isLogo) CropShape.CIRCLE else CropShape.RECTANGLE) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(true) }

    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    var containerSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    LaunchedEffect(uri, selectedShape) {
        scale = 1f
        offset = Offset.Zero
    }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            try {
                val boundsOpts =
                    android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = 1600
                var sampleSize = 1
                while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                    sampleSize *= 2
                }
                val decodeOpts =
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.media.ExifInterface(stream).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: android.media.ExifInterface.ORIENTATION_NORMAL
                bitmap = decoded?.let { bmp ->
                    val matrix = android.graphics.Matrix()
                    when (orientation) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                        android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(
                            -1f,
                            1f
                        )

                        android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(
                            1f,
                            -1f
                        )
                    }
                    if (!matrix.isIdentity) {
                        android.graphics.Bitmap.createBitmap(
                            bmp,
                            0,
                            0,
                            bmp.width,
                            bmp.height,
                            matrix,
                            true
                        )
                    } else bmp
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isProcessing = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crop ${if (isLogo) "Logo" else "Authorised Signature"}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = AppIcons.Remove,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        AppProgressBar(progress = null, label = "Processing logo", size = 72.dp)
                    } else if (bitmap != null) {
                        val bmp = bitmap!!
                        val isCircular = selectedShape == CropShape.CIRCLE

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .aspectRatio(selectedShape.aspectRatio)
                                .onSizeChanged { size ->
                                    containerSize = androidx.compose.ui.geometry.Size(
                                        size.width.toFloat(),
                                        size.height.toFloat()
                                    )
                                }
                                .clip(
                                    if (isCircular) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(
                                        16.dp
                                    )
                                )
                                .background(Color.DarkGray)
                                .border(
                                    2.dp,
                                    AppColors.primary,
                                    if (isCircular) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(
                                        16.dp
                                    )
                                )
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(0.5f, 5f)
                                        offset += pan
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = bmp,
                                contentDescription = "Interactive Crop Preview",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    ),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        Text("Unable to load image", color = Color.White, fontSize = 13.sp)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CropShape.values().forEach { shape ->
                            FilterChip(
                                selected = selectedShape == shape,
                                onClick = { selectedShape = shape },
                                label = { Text(shape.label, fontSize = 13.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Text("Reset", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }

                        Button(
                            onClick = {
                                val original = bitmap
                                if (original != null && containerSize.width > 0f && containerSize.height > 0f) {
                                    isProcessing = true
                                    cropScope.launch {
                                        val destPath = withContext(Dispatchers.IO) {
                                            val cropped = cropBitmapWithShape(
                                                src = original,
                                                shape = selectedShape,
                                                scale = scale,
                                                offset = offset,
                                                containerW = containerSize.width,
                                                containerH = containerSize.height,
                                                outWidth = if (isLogo) 768 else 512
                                            )
                                            val prefix =
                                                if (isLogo) "business_logo_" else "business_signature_"
                                            val isApiR =
                                                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R
                                            val (format, quality, ext) = if (isLogo) {
                                                val webpFormat = if (isApiR) {
                                                    android.graphics.Bitmap.CompressFormat.WEBP_LOSSY
                                                } else {
                                                    @Suppress("DEPRECATION")
                                                    android.graphics.Bitmap.CompressFormat.WEBP
                                                }
                                                Triple(webpFormat, 85, "webp")
                                            } else if (isApiR) {
                                                Triple(
                                                    android.graphics.Bitmap.CompressFormat.WEBP_LOSSLESS,
                                                    100,
                                                    "webp"
                                                )
                                            } else {
                                                Triple(
                                                    android.graphics.Bitmap.CompressFormat.PNG,
                                                    100,
                                                    "png"
                                                )
                                            }
                                            val fileName =
                                                "${prefix}${System.currentTimeMillis()}.$ext"
                                            val dir = java.io.File(context.filesDir, "Mavo")
                                            dir.mkdirs()
                                            val destFile = java.io.File(dir, fileName)
                                            java.io.FileOutputStream(destFile).use { out ->
                                                cropped.compress(format, quality, out)
                                            }
                                            destFile.absolutePath
                                        }
                                        onCropComplete(destPath)
                                    }
                                } else {
                                    onDismiss()
                                }
                            },
                            enabled = !isProcessing && bitmap != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                        ) {
                            Text("Crop & Save", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun cropBitmapWithShape(
    src: android.graphics.Bitmap,
    shape: CropShape,
    scale: Float,
    offset: Offset,
    containerW: Float,
    containerH: Float,
    outWidth: Int = 768
): android.graphics.Bitmap {
    val targetRatio = shape.aspectRatio
    val outHeight = (outWidth / targetRatio).toInt()

    val output = android.graphics.Bitmap.createBitmap(
        outWidth,
        outHeight,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(output)
    canvas.drawColor(android.graphics.Color.TRANSPARENT)

    if (shape == CropShape.CIRCLE) {
        val path = android.graphics.Path().apply {
            addCircle(
                outWidth / 2f,
                outHeight / 2f,
                Math.min(outWidth, outHeight) / 2f,
                android.graphics.Path.Direction.CW
            )
        }
        canvas.clipPath(path)
    }

    val srcWidth = src.width.toFloat()
    val srcHeight = src.height.toFloat()
    val srcRatio = srcWidth / srcHeight

    val fitWidth: Float
    val fitHeight: Float
    if (srcRatio > targetRatio) {
        fitWidth = containerW
        fitHeight = containerW / srcRatio
    } else {
        fitHeight = containerH
        fitWidth = containerH * srcRatio
    }

    val matrix = android.graphics.Matrix()
    val cx = containerW / 2f
    val cy = containerH / 2f

    val scaleX = fitWidth / srcWidth
    val scaleY = fitHeight / srcHeight

    matrix.postScale(scaleX, scaleY)
    matrix.postTranslate((containerW - fitWidth) / 2f, (containerH - fitHeight) / 2f)
    matrix.postScale(scale, scale, cx, cy)
    matrix.postTranslate(offset.x, offset.y)

    val outScaleX = outWidth / containerW
    val outScaleY = outHeight / containerH
    matrix.postScale(outScaleX, outScaleY)

    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        isFilterBitmap = true
        isDither = true
    }

    canvas.drawBitmap(src, matrix, paint)
    return output
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoicePreviewScreen(
    profile: BusinessProfile,
    businessName: String,
    ownerName: String,
    address: String,
    city: String,
    pin: String,
    state: String,
    stateCode: String,
    phone: String,
    email: String,
    logoPath: String?,
    signaturePath: String?,
    terms: String,
    onDismiss: () -> Unit
) {
    val previewBusiness = profile.copy(
        businessName = businessName.ifBlank { "My Business" },
        ownerName = ownerName,
        address = address,
        city = city,
        pin = pin,
        state = state,
        stateCode = stateCode,
        phone = phone,
        email = email,
        logoPath = logoPath,
        signaturePath = signaturePath,
        termsAndConditions = terms.ifBlank { DEFAULT_TERMS_AND_CONDITIONS }
    )

    val sampleVoucher = Voucher(
        id = "preview-sale-1",
        voucherNo = "INV-2025-001",
        type = "SALE",
        date = System.currentTimeMillis(),
        partyId = "party-1",
        narration = "Sample Invoice",
        taxableAmount = 5000.0,
        cgst = 250.0,
        sgst = 250.0,
        igst = 0.0,
        roundOff = 0.0,
        netAmount = 5500.0,
        paymentMode = "CASH",
        chequeNo = null,
        chequeDate = null,
        bankName = null,
        isIgst = false,
        status = "FINAL"
    )

    val sampleItems = listOf(
        VoucherItem(
            id = "item-1",
            voucherId = "preview-sale-1",
            productId = "prod-1",
            productName = "Sample Product / Service A",
            hsnCode = "8517",
            qty = 2.0,
            unit = "Nos",
            rate = 2000.0,
            discount = 0.0,
            discountType = "AMOUNT",
            taxableAmount = 4000.0,
            gstRate = 5.0,
            cgstAmount = 100.0,
            sgstAmount = 100.0,
            igstAmount = 0.0,
            totalAmount = 4200.0
        ),
        VoucherItem(
            id = "item-2",
            voucherId = "preview-sale-1",
            productId = "prod-2",
            productName = "Sample Product / Service B",
            hsnCode = "8471",
            qty = 1.0,
            unit = "Nos",
            rate = 1000.0,
            discount = 0.0,
            discountType = "AMOUNT",
            taxableAmount = 1000.0,
            gstRate = 18.0,
            cgstAmount = 90.0,
            sgstAmount = 90.0,
            igstAmount = 0.0,
            totalAmount = 1180.0
        )
    )

    val sampleParty = Party(
        id = "party-1",
        name = "Sample Customer Ltd.",
        type = "CUSTOMER",
        phone = "9876543210",
        email = "customer@example.com",
        address = "123 Market Street, City",
        city = "City",
        state = state,
        stateCode = stateCode,
        pin = "700001",
        gstin = "19AAAAA0000A1Z5",
        pan = "ABCDE1234F",
        openingBalance = 0.0,
        balanceType = "DR"
    )

    val html = remember(previewBusiness, sampleVoucher, sampleItems, sampleParty) {
        InvoiceGenerator.buildInvoiceHtml(
            voucher = sampleVoucher,
            items = sampleItems,
            business = previewBusiness,
            party = sampleParty,
            additionalCharges = emptyList()
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                TopAppBar(
                    title = {
                        Text(
                            "Sales Invoice Preview",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = AppIcons.Back, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.LightGray)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                configureInvoiceWebView(this)
                                webViewClient = RestrictedInvoiceWebViewClient()
                            }
                        },
                        update = { webView ->
                            if (webView.tag != html) {
                                webView.tag = html
                                webView.loadDataWithBaseURL(
                                    "file:///",
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        onRelease = { webView ->
                            webView.stopLoading()
                            webView.destroy()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAndTaxSettingsSection(
    viewModel: AppViewModel,
    profile: BusinessProfile?,
    isDesktop: Boolean = false,
    onBackToMenu: () -> Unit
) {
    val context = LocalContext.current
    val resolvedProfile = profile ?: BusinessProfile(
        businessName = "",
        ownerName = "",
        address = "",
        city = "",
        state = "",
        pin = "",
        phone = "",
        email = "",
        gstin = "",
        pan = "",
        stateCode = "",
        bankName = "",
        accountNo = "",
        ifsc = ""
    )

    val bankKey = profile?.id ?: "empty"
    var bankName by remember(
        bankKey,
        resolvedProfile.bankName
    ) { mutableStateOf(resolvedProfile.bankName) }
    var accountNo by remember(
        bankKey,
        resolvedProfile.accountNo
    ) { mutableStateOf(resolvedProfile.accountNo) }
    var ifsc by remember(bankKey, resolvedProfile.ifsc) { mutableStateOf(resolvedProfile.ifsc) }
    var branchName by remember(
        bankKey,
        resolvedProfile.branchName
    ) { mutableStateOf(resolvedProfile.branchName) }
    var upiId by remember(bankKey, resolvedProfile.upiId) { mutableStateOf(resolvedProfile.upiId) }
    var gstin by remember(bankKey, resolvedProfile.gstin) { mutableStateOf(resolvedProfile.gstin) }
    var pan by remember(bankKey, resolvedProfile.pan) { mutableStateOf(resolvedProfile.pan) }
    var compositionScheme by remember(bankKey, resolvedProfile.compositionScheme) {
        mutableStateOf(resolvedProfile.compositionScheme)
    }
    var previousFyTurnoverText by remember(bankKey, resolvedProfile.previousFyAggregateTurnover) {
        mutableStateOf(
            resolvedProfile.previousFyAggregateTurnover.takeIf { it > 0.0 }?.toString().orEmpty()
        )
    }
    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showUnsavedBankDialog by remember { mutableStateOf(false) }
    var bankExpanded by remember(bankKey) { mutableStateOf(true) }
    var taxExpanded by remember(bankKey, resolvedProfile.gstin, resolvedProfile.pan) {
        mutableStateOf(resolvedProfile.gstin.isNotBlank() || resolvedProfile.pan.isNotBlank())
    }
    var showBranch by remember(bankKey, resolvedProfile.branchName) {
        mutableStateOf(resolvedProfile.branchName.isNotBlank())
    }
    var showUpi by remember(bankKey, resolvedProfile.upiId) {
        mutableStateOf(resolvedProfile.upiId.isNotBlank())
    }

    val hasDirtyBankChanges = isEditing && (
            bankName != resolvedProfile.bankName ||
                    accountNo != resolvedProfile.accountNo ||
                    ifsc != resolvedProfile.ifsc ||
                    branchName != resolvedProfile.branchName ||
                    upiId != resolvedProfile.upiId ||
                    gstin != resolvedProfile.gstin ||
                    pan != resolvedProfile.pan ||
                    compositionScheme != resolvedProfile.compositionScheme ||
                    (previousFyTurnoverText.toDoubleOrNull()
                        ?: 0.0) != resolvedProfile.previousFyAggregateTurnover
            )

    fun saveBankTax(navigateBackOnSuccess: Boolean) {
        if (isSaving) return
        val cleanIfsc = ifsc.trim().uppercase()
        val cleanGstin = gstin.trim().uppercase()
        val cleanPan = pan.trim().uppercase()
        val turnover =
            if (previousFyTurnoverText.isBlank()) 0.0 else previousFyTurnoverText.toDoubleOrNull()
        val errMsg = when {
            turnover == null || turnover < 0.0 -> "Enter a valid non-negative previous-year turnover"
            cleanIfsc.isNotBlank() && !Utils.isValidIfsc(cleanIfsc) -> "Enter a valid 11-character IFSC code"
            cleanGstin.isNotBlank() && !Utils.isValidGstin(cleanGstin) -> "Enter a valid 15-character GSTIN"
            cleanPan.isNotBlank() && !Utils.isValidPan(cleanPan) -> "Enter a valid 10-character PAN"
            else -> null
        }
        if (errMsg != null) {
            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
            return
        }
        isSaving = true
        val updated = resolvedProfile.copy(
            bankName = bankName.trim(),
            accountNo = accountNo.trim(),
            ifsc = cleanIfsc,
            branchName = branchName.trim(),
            upiId = upiId.trim(),
            gstin = cleanGstin,
            pan = cleanPan,
            compositionScheme = compositionScheme && cleanGstin.isNotBlank(),
            previousFyAggregateTurnover = turnover ?: 0.0
        )
        viewModel.updateProfile(
            profile = updated,
            onSuccess = {
                isSaving = false
                isEditing = false
                Toast.makeText(context, "Bank & Tax details updated", Toast.LENGTH_SHORT).show()
                if (navigateBackOnSuccess) onBackToMenu()
            },
            onError = { err ->
                isSaving = false
                Toast.makeText(
                    context,
                    err.message ?: "Failed to update Bank & Tax details",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    BackHandler(enabled = hasDirtyBankChanges) {
        showUnsavedBankDialog = true
    }

    if (showUnsavedBankDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedBankDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = AppColors.cardBg,
            title = {
                Text(
                    "Unsaved Changes",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary
                )
            },
            text = {
                Text(
                    "You have unsaved Bank & Tax edits. Save or discard?",
                    color = AppColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        showUnsavedBankDialog = false
                        saveBankTax(navigateBackOnSuccess = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) { Text(if (isSaving) "Saving..." else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUnsavedBankDialog = false
                    isEditing = false
                    onBackToMenu()
                }) { Text("Discard", color = AppColors.error) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.screenBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isDesktop) {
                CircleIconButton(
                    icon = AppIcons.Back,
                    contentDescription = "Back",
                    onClick = {
                        if (hasDirtyBankChanges) showUnsavedBankDialog = true else onBackToMenu()
                    }
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Bank & Tax Details",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            CircleIconButton(
                icon = if (isEditing) AppIcons.Close else AppIcons.Edit,
                contentDescription = if (isEditing) "Cancel" else "Edit",
                onClick = {
                    if (isEditing && hasDirtyBankChanges) showUnsavedBankDialog = true
                    else isEditing = !isEditing
                }
            )
        }

        val profileFormScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(profileFormScroll)
                .verticalFadeEdges(
                    profileFormScroll,
                    topFadeHeight = 48.dp,
                    bottomFadeHeight = 48.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SetupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bank Details",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { bankExpanded = !bankExpanded }) {
                        Icon(
                            imageVector = if (bankExpanded) AppIcons.Remove else AppIcons.Add,
                            contentDescription = if (bankExpanded) "Collapse Bank Details" else "Expand Bank Details",
                            tint = AppColors.textPrimary
                        )
                    }
                }
                if (bankExpanded) {
                    MavoTextField(
                        value = bankName,
                        onValueChange = { if (isEditing) bankName = it },
                        label = "Bank Name",
                        readOnly = !isEditing
                    )
                    MavoTextField(
                        value = accountNo,
                        onValueChange = { if (isEditing) accountNo = it },
                        label = "Account Number",
                        readOnly = !isEditing
                    )
                    MavoTextField(
                        value = ifsc,
                        onValueChange = { if (isEditing) ifsc = it },
                        label = "IFSC Code",
                        readOnly = !isEditing
                    )
                    if (showBranch || branchName.isNotBlank()) {
                        MavoTextField(
                            value = branchName,
                            onValueChange = { if (isEditing) branchName = it },
                            label = "Branch Name",
                            readOnly = !isEditing
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isEditing) { showBranch = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.Add,
                                contentDescription = null,
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Add Branch Name",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                        }
                    }
                    if (showUpi || upiId.isNotBlank()) {
                        MavoTextField(
                            value = upiId,
                            onValueChange = { if (isEditing) upiId = it },
                            label = "UPI ID",
                            readOnly = !isEditing
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isEditing) { showUpi = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.Add,
                                contentDescription = null,
                                tint = AppColors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Add UPI ID",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.textPrimary
                            )
                        }
                    }
                }
            }

            SetupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Tax Details",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { taxExpanded = !taxExpanded }) {
                        Icon(
                            imageVector = if (taxExpanded) AppIcons.Remove else AppIcons.Add,
                            contentDescription = if (taxExpanded) "Collapse Tax Details" else "Expand Tax Details",
                            tint = AppColors.textPrimary
                        )
                    }
                }
                if (taxExpanded) {
                    MavoTextField(
                        value = gstin,
                        onValueChange = { if (isEditing) gstin = it },
                        label = "GSTIN",
                        readOnly = !isEditing
                    )
                    MavoTextField(
                        value = pan,
                        onValueChange = { if (isEditing) pan = it },
                        label = "PAN",
                        readOnly = !isEditing
                    )
                    MavoTextField(
                        value = previousFyTurnoverText,
                        onValueChange = { input ->
                            if (isEditing) previousFyTurnoverText =
                                input.filter { it.isDigit() || it == '.' }
                        },
                        label = "Previous FY aggregate turnover (₹)",
                        readOnly = !isEditing,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        supportingText = {
                            Text(
                                "Used for HSN digits: 4 minimum up to ₹5 crore; 6 minimum above.",
                                fontSize = 10.sp
                            )
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Composition scheme",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            Text(
                                "Issues Bill of Supply instead of Tax Invoice; GST is not shown separately.",
                                fontSize = 13.sp,
                                color = AppColors.textSecondary
                            )
                        }
                        Switch(
                            checked = compositionScheme,
                            onCheckedChange = { if (isEditing) compositionScheme = it },
                            enabled = isEditing,
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.primary)
                        )
                    }
                }
            }

            if (isEditing) {
                Button(
                    enabled = !isSaving,
                    onClick = { saveBankTax(navigateBackOnSuccess = false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text(if (isSaving) "Saving..." else "Save Changes")
                }
            }
        }
    }
}
