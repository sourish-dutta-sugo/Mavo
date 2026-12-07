package com.mavo.app.ui.screens

import com.mavo.app.ui.screens.common.*

import com.mavo.app.ui.theme.AppIcons
import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.onSizeChanged
import coil.compose.AsyncImage
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DEFAULT_TERMS_AND_CONDITIONS
import com.mavo.app.data.Utils
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.ZbField
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.TextDark
import com.mavo.app.utils.copyUriToInternalStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BUSINESS_TYPES = listOf("Manufacturer", "Wholesaler", "Retailer")
private val SELLING_TYPES = listOf("Products", "Services")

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
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.labelText
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = selected == option,
                    onClick = { if (enabled) onSelect(option) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = { Text(option, fontSize = 13.sp) }
                )
            }
        }
    }
}

@Composable
private fun SetupCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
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

    var isEditing by remember { mutableStateOf(false) }

    var businessName by remember { mutableStateOf(resolvedProfile.businessName) }
    var ownerName by remember { mutableStateOf(resolvedProfile.ownerName) }
    var phone by remember { mutableStateOf(resolvedProfile.phone) }
    var altPhone by remember { mutableStateOf(resolvedProfile.altPhone) }
    var showAltPhone by remember { mutableStateOf(resolvedProfile.altPhone.isNotBlank()) }
    var email by remember { mutableStateOf(resolvedProfile.email) }
    var showEmail by remember { mutableStateOf(resolvedProfile.email.isNotBlank()) }
    var businessType by remember { mutableStateOf(resolvedProfile.businessType) }
    var sellingType by remember { mutableStateOf(resolvedProfile.sellingType) }

    var address by remember { mutableStateOf(resolvedProfile.address) }
    var pinCode by remember { mutableStateOf(resolvedProfile.pin) }
    var city by remember { mutableStateOf(resolvedProfile.city) }
    var selectedStateInfo by remember {
        mutableStateOf(
            Utils.INDIAN_STATES.find { it.first == resolvedProfile.state }
                ?: Utils.INDIAN_STATES[18]
        )
    }
    var stateDropdownExpanded by remember { mutableStateOf(false) }
    var logoPath by remember { mutableStateOf(resolvedProfile.logoPath) }
    var uploadedSignaturePath by remember { mutableStateOf(resolvedProfile.signaturePath) }
    var termsAndConditions by remember {
        mutableStateOf(resolvedProfile.termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS })
    }
    var locationDetectionMessage by remember { mutableStateOf("") }
    var isLocationDetecting by remember { mutableStateOf(false) }
    var locationPopup by remember { mutableStateOf(false) }
    var showUnsavedChangesDialog by remember { mutableStateOf(false) }
    var showInvoicePreviewDialog by remember { mutableStateOf(false) }

    if (showInvoicePreviewDialog) {
        InvoicePreviewDialog(
            businessName = businessName,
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
            shape = RoundedCornerShape(12.dp),
            containerColor = AppColors.cardBg,
            title = { Text("Unsaved Changes", fontWeight = FontWeight.Bold, color = AppColors.textPrimary) },
            text = { Text("You have unsaved edits. Do you want to save or discard your changes?", color = AppColors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedChangesDialog = false
                        if (businessName.isBlank()) {
                            Toast.makeText(context, "Business Name is required", Toast.LENGTH_SHORT).show()
                        } else if (address.isBlank()) {
                            Toast.makeText(context, "Address is required", Toast.LENGTH_SHORT).show()
                        } else if (pinCode.isBlank()) {
                            Toast.makeText(context, "PIN Code is required", Toast.LENGTH_SHORT).show()
                        } else {
                            val nextProfile = resolvedProfile.copy(
                                businessName = businessName,
                                ownerName = ownerName,
                                address = address,
                                city = city,
                                pin = pinCode,
                                state = selectedStateInfo.first,
                                stateCode = selectedStateInfo.second,
                                phone = phone,
                                altPhone = altPhone,
                                email = email,
                                businessType = businessType,
                                sellingType = sellingType,
                                logoPath = logoPath,
                                signaturePath = uploadedSignaturePath,
                                termsAndConditions = termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS }
                            )
                            viewModel.updateProfile(nextProfile) {
                                isEditing = false
                                Toast.makeText(context, "Business Profile successfully saved", Toast.LENGTH_SHORT).show()
                                onBackToMenu()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text("Save")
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

    suspend fun runLocationDetection() {
        isLocationDetecting = true
        val detectedState = detectGstStateInfoFromLocation(context)
        if (detectedState != null) {
            selectedStateInfo = detectedState.state to detectedState.stateCode
            locationDetectionMessage = "GST state code auto-detected via location."
        } else {
            locationDetectionMessage = ""
        }
        isLocationDetecting = false
    }

    val singleLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            profileScope.launch { runLocationDetection() }
        }
    }

    PinAutoFillEffect(
        pin = pinCode,
        onInvalid = {},
        onStart = {},
        onResolved = { result ->
            city = result.city
            resolveIndianStateInfo(result.state)?.let { selectedStateInfo = it }
        },
        onFailed = {}
    )

    if (locationPopup) {
        AlertDialog(
            onDismissRequest = { locationPopup = false },
            shape = RoundedCornerShape(12.dp),
            containerColor = AppColors.cardBg,
            title = { Text("Location Access", fontWeight = FontWeight.Bold, color = AppColors.textPrimary) },
            text = { Text("Allow location access to collect your real location, or enter manually?", color = AppColors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        locationPopup = false
                        singleLocationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text("Allow Location")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    locationPopup = false
                }) {
                    Text("Enter Manually", color = AppColors.primary)
                }
            }
        )
    }

    var pendingCropUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingCropIsLogo by remember { mutableStateOf(true) }

    fun processPickedFile(uri: android.net.Uri, isLogo: Boolean) {
        val mimeType = context.contentResolver.getType(uri) ?: ""
        val isPdf = mimeType.contains("pdf", ignoreCase = true) || uri.path?.endsWith(".pdf", ignoreCase = true) == true
        val isTextOrVideo = mimeType.contains("text", ignoreCase = true) || mimeType.contains("video", ignoreCase = true)

        if (isTextOrVideo) {
            Toast.makeText(context, "Text and video files are not supported", Toast.LENGTH_SHORT).show()
            return
        }

        if (isPdf) {
            profileScope.launch {
                val prefix = if (isLogo) "business_logo_" else "business_signature_"
                val path = withContext(Dispatchers.IO) {
                    copyUriToInternalStorage(context, uri, "${prefix}${System.currentTimeMillis()}.pdf")
                }
                path?.let {
                    if (isLogo) logoPath = it else uploadedSignaturePath = it
                    Toast.makeText(context, "${if (isLogo) "Logo" else "Signature"} PDF attached (Auto layout applied)", Toast.LENGTH_SHORT).show()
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
        if (selectedStateInfo.first.isBlank() || Utils.INDIAN_STATES.any { it.first.equals(selectedStateInfo.first, ignoreCase = true) }) {
            emptyList()
        } else {
            Utils.INDIAN_STATES.filter { it.first.contains(selectedStateInfo.first, ignoreCase = true) }.take(5)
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
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = "Business Profile",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            CircleIconButton(
                icon = AppIcons.Edit,
                contentDescription = "Edit",
                onClick = {
                    isEditing = true
                    profileScope.launch {
                        formScroll.animateScrollTo(0)
                        businessNameFocusRequester.requestFocus()
                        keyboardController?.show()
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(formScroll)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Section 1: Basic Details Card with Heading Outside
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Basic Details",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        SetupCard {
                            ZbField(
                                value = businessName,
                                onValueChange = { if (isEditing) businessName = it },
                                label = "Business Name *",
                                readOnly = !isEditing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(businessNameFocusRequester)
                                    .testTag("edit_bname"),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            ZbField(
                                value = ownerName,
                                onValueChange = { if (isEditing) ownerName = it },
                                label = "Owner / Signatory Name",
                                readOnly = !isEditing,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            ZbField(
                                value = phone,
                                onValueChange = { input ->
                                    if (isEditing) {
                                        phone = input.filter(Char::isDigit).take(15)
                                    }
                                },
                                label = "Phone Number",
                                readOnly = !isEditing,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
                            )

                            if (showAltPhone || altPhone.isNotBlank()) {
                                ZbField(
                                    value = altPhone,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            altPhone = input.filter(Char::isDigit).take(15)
                                        }
                                    },
                                    label = "Alternate Phone Number",
                                    readOnly = !isEditing,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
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
                                        .clickable {
                                            isEditing = true
                                            showAltPhone = true
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Add,
                                        contentDescription = null,
                                        tint = AppColors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add Alternate Phone Number",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppColors.primary
                                    )
                                }
                            }

                            if (showEmail || email.isNotBlank()) {
                                ZbField(
                                    value = email,
                                    onValueChange = { if (isEditing) email = it },
                                    label = "Email Address",
                                    readOnly = !isEditing,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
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
                                        .clickable {
                                            isEditing = true
                                            showEmail = true
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Add,
                                        contentDescription = null,
                                        tint = AppColors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add Email Address",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppColors.primary
                                    )
                                }
                            }

                            HorizontalDivider(color = AppColors.divider)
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

                    // Section 2: Location & State Card with Heading Outside
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Location & State",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        SetupCard {
                            ZbField(
                                value = address,
                                onValueChange = { if (isEditing) address = it },
                                label = "Address (Street / Area) *",
                                readOnly = !isEditing,
                                singleLine = false,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ZbField(
                                    value = pinCode,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            val clean = input.filter { it.isDigit() }
                                            if (clean.length <= 6) pinCode = clean
                                        }
                                    },
                                    label = "PIN Code (6-digit) *",
                                    readOnly = !isEditing,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                                )
                                ZbField(
                                    value = city,
                                    onValueChange = { if (isEditing) city = it },
                                    label = "City / District",
                                    readOnly = !isEditing,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                ZbField(
                                    value = selectedStateInfo.first,
                                    onValueChange = { input ->
                                        if (isEditing) {
                                            val matched = resolveIndianStateInfo(input)
                                            selectedStateInfo = input to (matched?.second ?: selectedStateInfo.second)
                                        }
                                    },
                                    label = "State",
                                    readOnly = !isEditing,
                                    singleLine = true,
                                    trailingIcon = {
                                        Icon(
                                            imageVector = AppIcons.ChevronDown,
                                            contentDescription = "Browse States",
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable(enabled = isEditing) { stateDropdownExpanded = true }
                                        )
                                    }
                                )
                                if (stateSuggestions.isNotEmpty() && isEditing) {
                                    DropdownMenu(
                                        expanded = true,
                                        onDismissRequest = {},
                                        properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                                        modifier = Modifier.fillMaxWidth(0.92f)
                                    ) {
                                        stateSuggestions.forEach { suggestion ->
                                            DropdownMenuItem(
                                                text = { Text(suggestion.first, color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    selectedStateInfo = suggestion
                                                    focusManager.clearFocus()
                                                }
                                            )
                                        }
                                    }
                                }
                                StateDropdownMenu(
                                    expanded = stateDropdownExpanded,
                                    onDismissRequest = { stateDropdownExpanded = false },
                                    onStateSelected = { pair ->
                                        if (isEditing) {
                                            selectedStateInfo = pair
                                            stateDropdownExpanded = false
                                            locationDetectionMessage = ""
                                            focusManager.clearFocus()
                                        }
                                    }
                                )
                            }

                            if (isEditing) {
                                OutlinedButton(
                                    onClick = {
                                        val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                        if (hasFine || hasCoarse) {
                                            profileScope.launch { runLocationDetection() }
                                        } else {
                                            locationPopup = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isLocationDetecting) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Detect via Location", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (locationDetectionMessage.isNotBlank()) {
                                Text(
                                    text = locationDetectionMessage,
                                    color = AppColors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    // Section 3: Merged Card for Business Logo & Authorised Signature
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Business Logo & Signature",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            TextButton(
                                onClick = { showInvoicePreviewDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Preview in Invoice", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.primary)
                            }
                        }
                        SetupCard {
                            // Business Logo
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Business Logo",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.textPrimary
                                        )
                                        Text(
                                            text = "Appears on invoice header",
                                            fontSize = 11.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (isEditing) {
                                        Button(
                                            onClick = {
                                                logoPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                                        ) {
                                            Text("Select Logo", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppColors.textOnPrimary)
                                        }
                                    }
                                }

                                val logoFile = logoPath?.let { java.io.File(it) }
                                if (logoFile != null && logoFile.exists()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (logoFile.extension.equals("pdf", ignoreCase = true)) {
                                            Surface(
                                                color = AppColors.primary.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.FilePdf,
                                                        contentDescription = "PDF Document",
                                                        tint = AppColors.primary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = logoFile.name,
                                                    fontSize = 12.sp,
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
                                            AsyncImage(
                                                model = logoFile,
                                                contentDescription = "Logo Preview",
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AppColors.screenBg),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = logoFile.name,
                                                    fontSize = 12.sp,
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
                                        fontSize = 12.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }

                            HorizontalDivider(color = AppColors.divider, modifier = Modifier.padding(vertical = 4.dp))

                            // Authorised Signature
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Authorised Signature",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.textPrimary
                                        )
                                        Text(
                                            text = "Appears on invoice footer",
                                            fontSize = 11.sp,
                                            color = AppColors.textSecondary
                                        )
                                    }
                                    if (isEditing) {
                                        Button(
                                            onClick = {
                                                signaturePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                                        ) {
                                            Text("Select Signature", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppColors.textOnPrimary)
                                        }
                                    }
                                }

                                val sigFile = uploadedSignaturePath?.let { java.io.File(it) }
                                if (sigFile != null && sigFile.exists()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (sigFile.extension.equals("pdf", ignoreCase = true)) {
                                            Surface(
                                                color = AppColors.primary.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.FilePdf,
                                                        contentDescription = "PDF Document",
                                                        tint = AppColors.primary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sigFile.name,
                                                    fontSize = 12.sp,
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
                                            AsyncImage(
                                                model = sigFile,
                                                contentDescription = "Signature Preview",
                                                modifier = Modifier
                                                    .height(56.dp)
                                                    .widthIn(max = 120.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AppColors.screenBg),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sigFile.name,
                                                    fontSize = 12.sp,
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
                                        fontSize = 12.sp,
                                        color = AppColors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Section 4: Merged Card for Terms & Conditions
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Terms & Conditions",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.textPrimary
                            )
                            TextButton(
                                onClick = { showInvoicePreviewDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Preview in Invoice", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.primary)
                            }
                        }
                        SetupCard {
                            ZbField(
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

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Save Card Button
            if (isEditing) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    onClick = {
                        if (businessName.isBlank()) {
                            Toast.makeText(context, "Business Name is required", Toast.LENGTH_SHORT).show()
                        } else if (address.isBlank()) {
                            Toast.makeText(context, "Address is required", Toast.LENGTH_SHORT).show()
                        } else if (pinCode.isBlank()) {
                            Toast.makeText(context, "PIN Code is required", Toast.LENGTH_SHORT).show()
                        } else {
                            val nextProfile = resolvedProfile.copy(
                                businessName = businessName,
                                ownerName = ownerName,
                                address = address,
                                city = city,
                                pin = pinCode,
                                state = selectedStateInfo.first,
                                stateCode = selectedStateInfo.second,
                                phone = phone,
                                altPhone = altPhone,
                                email = email,
                                businessType = businessType,
                                sellingType = sellingType,
                                logoPath = logoPath,
                                signaturePath = uploadedSignaturePath,
                                termsAndConditions = termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS }
                            )
                            viewModel.updateProfile(nextProfile) {
                                isEditing = false
                                Toast.makeText(context, "Business Profile successfully updated", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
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
                            text = "Save",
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
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isProcessing = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crop ${if (isLogo) "Logo" else "Authorised Signature"}",
                        color = Color.White,
                        fontSize = 18.sp,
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

                // Center Workspace
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(color = AppColors.primary)
                    } else if (bitmap != null) {
                        val bmp = bitmap!!
                        val isCircular = selectedShape == CropShape.CIRCLE

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .aspectRatio(selectedShape.aspectRatio)
                                .onSizeChanged { size ->
                                    containerSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
                                }
                                .clip(if (isCircular) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(16.dp))
                                .background(Color.DarkGray)
                                .border(2.dp, AppColors.primary, if (isCircular) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(16.dp))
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
                        Text("Unable to load image", color = Color.White, fontSize = 14.sp)
                    }
                }

                // Bottom Controls: Shape Selection & Actions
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
                                label = { Text(shape.label, fontSize = 12.sp) }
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
                            Text("Reset", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }

                        Button(
                            onClick = {
                                val original = bitmap
                                if (original != null && containerSize.width > 0f && containerSize.height > 0f) {
                                    isProcessing = true
                                    val targetScope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO)
                                    targetScope.launch {
                                        val cropped = cropBitmapWithShape(
                                            src = original,
                                            shape = selectedShape,
                                            scale = scale,
                                            offset = offset,
                                            containerW = containerSize.width,
                                            containerH = containerSize.height
                                        )
                                        val prefix = if (isLogo) "business_logo_" else "business_signature_"
                                        val fileName = "${prefix}${System.currentTimeMillis()}.png"
                                        val dir = java.io.File(context.filesDir, "Mavo")
                                        dir.mkdirs()
                                        val destFile = java.io.File(dir, fileName)
                                        java.io.FileOutputStream(destFile).use { out ->
                                            cropped.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                                        }
                                        withContext(Dispatchers.Main) {
                                            onCropComplete(destFile.absolutePath)
                                        }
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
                            Text("Crop & Save", fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
    containerH: Float
): android.graphics.Bitmap {
    val targetRatio = shape.aspectRatio
    val outWidth = 1024
    val outHeight = (1024 / targetRatio).toInt()

    val output = android.graphics.Bitmap.createBitmap(outWidth, outHeight, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)
    canvas.drawColor(android.graphics.Color.TRANSPARENT)

    if (shape == CropShape.CIRCLE) {
        val path = android.graphics.Path().apply {
            addCircle(outWidth / 2f, outHeight / 2f, Math.min(outWidth, outHeight) / 2f, android.graphics.Path.Direction.CW)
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
private fun InvoicePreviewDialog(
    businessName: String,
    logoPath: String?,
    signaturePath: String?,
    terms: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = AppColors.cardBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Invoice Preview",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AppColors.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = AppIcons.Remove, contentDescription = "Close", tint = AppColors.textSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Previewing how Logo, Signature & Terms will appear inside invoices:",
                    fontSize = 12.sp,
                    color = AppColors.textSecondary
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AppColors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header with Logo
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = businessName.ifBlank { "My Business Name" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = "TAX INVOICE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.primary
                                )
                            }
                            val logoFile = logoPath?.let { java.io.File(it) }
                            if (logoFile != null && logoFile.exists()) {
                                AsyncImage(
                                    model = logoFile,
                                    contentDescription = "Logo Preview",
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppColors.screenBg),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppColors.screenBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Logo", fontSize = 10.sp, color = AppColors.textSecondary)
                                }
                            }
                        }

                        HorizontalDivider(color = AppColors.divider)

                        Text(
                            text = "• Item 1 (Qty 1) - ₹1,000\n• Item 2 (Qty 2) - ₹3,000",
                            fontSize = 12.sp,
                            color = AppColors.textSecondary
                        )

                        HorizontalDivider(color = AppColors.divider)

                        // Footer with Terms & Signature
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Terms & Conditions:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.textPrimary
                                )
                                Text(
                                    text = terms.ifBlank { DEFAULT_TERMS_AND_CONDITIONS },
                                    fontSize = 10.sp,
                                    color = AppColors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val sigFile = signaturePath?.let { java.io.File(it) }
                                if (sigFile != null && sigFile.exists()) {
                                    AsyncImage(
                                        model = sigFile,
                                        contentDescription = "Signature Preview",
                                        modifier = Modifier
                                            .height(40.dp)
                                            .widthIn(max = 90.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .width(70.dp)
                                            .height(30.dp)
                                            .background(AppColors.screenBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Sign", fontSize = 9.sp, color = AppColors.textSecondary)
                                    }
                                }
                                Text(
                                    text = "Authorised Signatory",
                                    fontSize = 9.sp,
                                    color = AppColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
            ) {
                Text("Done")
            }
        }
    )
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

    var bankName by remember(resolvedProfile.bankName) { mutableStateOf(resolvedProfile.bankName) }
    var accountNo by remember(resolvedProfile.accountNo) { mutableStateOf(resolvedProfile.accountNo) }
    var ifsc by remember(resolvedProfile.ifsc) { mutableStateOf(resolvedProfile.ifsc) }
    var branchName by remember(resolvedProfile.branchName) { mutableStateOf(resolvedProfile.branchName) }
    var upiId by remember(resolvedProfile.upiId) { mutableStateOf(resolvedProfile.upiId) }
    var gstin by remember(resolvedProfile.gstin) { mutableStateOf(resolvedProfile.gstin) }
    var pan by remember(resolvedProfile.pan) { mutableStateOf(resolvedProfile.pan) }
    var isEditing by remember { mutableStateOf(false) }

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
                    onClick = onBackToMenu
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
                icon = AppIcons.Edit,
                contentDescription = "Edit",
                onClick = { isEditing = !isEditing }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SetupCard {
                Text("Bank Details", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AppColors.primary)
                Spacer(modifier = Modifier.height(8.dp))
                ZbField(value = bankName, onValueChange = { if (isEditing) bankName = it }, label = "Bank Name", readOnly = !isEditing)
                ZbField(value = accountNo, onValueChange = { if (isEditing) accountNo = it }, label = "Account Number", readOnly = !isEditing)
                ZbField(value = ifsc, onValueChange = { if (isEditing) ifsc = it }, label = "IFSC Code", readOnly = !isEditing)
                ZbField(value = branchName, onValueChange = { if (isEditing) branchName = it }, label = "Branch Name", readOnly = !isEditing)
                ZbField(value = upiId, onValueChange = { if (isEditing) upiId = it }, label = "UPI ID", readOnly = !isEditing)
            }

            SetupCard {
                Text("Tax Details", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AppColors.primary)
                Spacer(modifier = Modifier.height(8.dp))
                ZbField(value = gstin, onValueChange = { if (isEditing) gstin = it }, label = "GSTIN", readOnly = !isEditing)
                ZbField(value = pan, onValueChange = { if (isEditing) pan = it }, label = "PAN", readOnly = !isEditing)
            }

            if (isEditing) {
                Button(
                    onClick = {
                        val updated = resolvedProfile.copy(
                            bankName = bankName,
                            accountNo = accountNo,
                            ifsc = ifsc,
                            branchName = branchName,
                            upiId = upiId,
                            gstin = gstin,
                            pan = pan
                        )
                        viewModel.updateProfile(updated) {
                            isEditing = false
                            Toast.makeText(context, "Bank & Tax details updated", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                ) {
                    Text("Save Changes")
                }
            }
        }
    }
}
