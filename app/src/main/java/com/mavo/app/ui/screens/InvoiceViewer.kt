package com.mavo.app.ui.screens

import android.content.Intent
import android.content.res.Configuration
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mavo.app.data.saleInvoiceTitle
import com.mavo.app.services.ExportStorageManager
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.RestrictedInvoiceWebViewClient
import com.mavo.app.services.configureInvoiceWebView
import com.mavo.app.services.printInvoice
import com.mavo.app.services.shareInvoicePdf
import com.mavo.app.ui.AppColors
import com.mavo.app.ui.AppIcons
import com.mavo.app.ui.AppProgressBar
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    viewModel: AppViewModel,
    voucherId: String,
    onNavigateBack: () -> Unit,
    onEditVoucher: (String) -> Unit,
    onCreateSaleFromVoucher: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    InvoiceScreenContent(
        viewModel = viewModel,
        voucherId = voucherId,
        onNavigateBack = onNavigateBack,
        onEditVoucher = onEditVoucher,
        onCreateSaleFromVoucher = onCreateSaleFromVoucher,
        modifier = modifier,
        isTablet = LocalUseTabletScreens.current
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreenContent(
    viewModel: AppViewModel,
    voucherId: String,
    onNavigateBack: () -> Unit,
    onEditVoucher: (String) -> Unit,
    onCreateSaleFromVoucher: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var renderBundle by remember { mutableStateOf<InvoiceGenerator.InvoiceRenderBundle?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingSaveAsFile by remember { mutableStateOf<java.io.File?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val sourceFile = pendingSaveAsFile
        pendingSaveAsFile = null
        if (uri == null || sourceFile == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                ExportStorageManager.writeFileToUri(context, sourceFile, uri)
                val action = snackbarHostState.showSnackbar(
                    message = "Invoice saved successfully",
                    actionLabel = "Open"
                )
                if (action == SnackbarResult.ActionPerformed) {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            }.onFailure {
                Toast.makeText(context, it.message ?: "Failed to save invoice", Toast.LENGTH_LONG)
                    .show()
            }
        }
    }

    fun refreshBundle() {
        scope.launch {
            isWorking = true
            loadError = null
            runCatching {
                viewModel.getInvoiceRenderBundle(voucherId)
            }.onSuccess { bundle ->
                renderBundle = bundle
                if (bundle == null) {
                    loadError = "Voucher or business profile not found."
                }
            }.onFailure { error ->
                loadError = error.message ?: "Failed to render invoice."
            }
            isWorking = false
        }
    }

    LaunchedEffect(voucherId) {
        refreshBundle()
    }

    fun runPdfAction(action: suspend (InvoiceGenerator.InvoiceRenderBundle, java.io.File) -> Unit) {
        scope.launch {
            isWorking = true
            val freshBundle =
                runCatching { viewModel.getInvoiceRenderBundle(voucherId) }.getOrNull()
            if (freshBundle == null) {
                isWorking = false
                Toast.makeText(context, "Failed to load latest invoice data", Toast.LENGTH_SHORT)
                    .show()
                return@launch
            }
            renderBundle = freshBundle
            runCatching {
                val pdfFile = InvoiceGenerator.renderBundleToPdf(context, freshBundle)
                action(freshBundle, pdfFile)
            }.onFailure {
                Toast.makeText(context, it.message ?: "Invoice action failed", Toast.LENGTH_LONG)
                    .show()
            }
            isWorking = false
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            renderBundle?.document?.displayTitle ?: "Document Viewer",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            renderBundle?.document?.invoiceNumber ?: "",
                            fontSize = if (isTablet) 13.sp else 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            AppIcons.Back,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { webViewRef?.zoomOut() }) {
                        Icon(
                            AppIcons.Remove,
                            contentDescription = "Zoom Out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { webViewRef?.zoomIn() }) {
                        Icon(
                            AppIcons.Add,
                            contentDescription = "Zoom In",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        val bundle = renderBundle
        if (bundle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isWorking) {
                    AppProgressBar(progress = null, label = "Loading invoice")
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = loadError ?: "Unable to load invoice.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { refreshBundle() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isTablet) 16.dp else 8.dp,
                            vertical = if (isTablet) 16.dp else 8.dp
                        ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(if (isTablet) 16.dp else 16.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                configureInvoiceWebView(this)
                                webViewClient = RestrictedInvoiceWebViewClient()
                                webViewRef = this
                            }
                        },
                        update = { webView ->
                            webViewRef = webView
                            if (webView.tag != bundle.html) {
                                webView.tag = bundle.html
                                webView.loadDataWithBaseURL(
                                    "file:///",
                                    bundle.html,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        onRelease = { webView ->
                            webView.stopLoading()
                            webView.destroy()
                            if (webViewRef === webView) webViewRef = null
                        }
                    )
                }

                if (isWorking) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AppProgressBar(progress = null, label = "Loading invoice")
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(
                                horizontal = if (isTablet) (if (isLandscape) 32.dp else 16.dp) else 16.dp,
                                vertical = if (isTablet) 16.dp else 16.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InvoiceActionButton(
                            isTablet = isTablet,
                            icon = AppIcons.Share,
                            label = "Share",
                            enabled = !isWorking,
                            onClick = {
                                runPdfAction { _, pdfFile -> shareInvoicePdf(context, pdfFile) }
                            }
                        )
                        InvoiceActionButton(
                            isTablet = isTablet,
                            icon = AppIcons.Download,
                            label = "Save As",
                            tint = AppColors.primaryText,
                            enabled = !isWorking,
                            onClick = {
                                runPdfAction { _, pdfFile ->
                                    pendingSaveAsFile = pdfFile
                                    savePdfLauncher.launch(bundle.exportFileName)
                                }
                            }
                        )
                        InvoiceActionButton(
                            isTablet = isTablet,
                            icon = AppIcons.Print,
                            label = "Print",
                            enabled = !isWorking,
                            onClick = {
                                runPdfAction { bundle, pdfFile ->
                                    printInvoice(context, pdfFile, bundle.document.invoiceNumber)
                                }
                            }
                        )
                        InvoiceActionButton(
                            isTablet = isTablet,
                            icon = AppIcons.Edit,
                            label = "Edit",
                            enabled = !isWorking,
                            onClick = { onEditVoucher(voucherId) }
                        )
                        InvoiceActionButton(
                            isTablet = isTablet,
                            icon = AppIcons.Close,
                            label = "Close",
                            enabled = !isWorking,
                            onClick = onNavigateBack
                        )
                    }
                }
                if (bundle.document.voucher.type in setOf(
                        "QUOTATION",
                        "DELIVERY_CHALLAN",
                        "SALES_ORDER",
                        "PROFORMA",
                        "PURCHASE_ORDER",
                        "GOODS_RECEIPT_NOTE"
                    )
                ) {
                    Button(
                        onClick = { onCreateSaleFromVoucher(voucherId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isTablet) 16.dp else 16.dp,
                                vertical = if (isTablet) 8.dp else 8.dp
                            )
                            .height(if (isTablet) 52.dp else 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
                    ) {
                        val convertLabel = when (bundle.document.voucher.type) {
                            "QUOTATION" -> "Convert to Invoice"
                            "DELIVERY_CHALLAN" -> "Convert Challan to Invoice"
                            "SALES_ORDER" -> "Convert to Invoice"
                            "PROFORMA" -> "Convert to ${bundle.document.business.saleInvoiceTitle()}"
                            "PURCHASE_ORDER" -> "Convert to Purchase"
                            "GOODS_RECEIPT_NOTE" -> "Convert to Purchase"
                            else -> "Convert"
                        }
                        Text(
                            convertLabel,
                            color = AppColors.textOnPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isTablet) 16.sp else MaterialTheme.typography.labelLarge.fontSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = AppColors.textSecondary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (isTablet) 80.dp else 64.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = if (isTablet) 8.dp else 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else AppColors.textTertiary,
            modifier = Modifier.size(if (isTablet) 28.dp else 24.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = if (isTablet) 13.sp else 10.sp,
            color = if (enabled) tint else AppColors.textTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
