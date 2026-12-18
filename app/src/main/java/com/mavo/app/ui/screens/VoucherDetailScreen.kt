package com.mavo.app.ui.screens

import com.mavo.app.ui.theme.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Utils
import com.mavo.app.ui.AppViewModel
import com.mavo.app.ui.LocalUseTabletScreens
import com.mavo.app.ui.components.CircleIconButton
import com.mavo.app.ui.components.EmptyState
import com.mavo.app.ui.components.ScreenBorder
import com.mavo.app.ui.components.ZbCard
import androidx.compose.foundation.BorderStroke
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.mavo.app.services.InvoiceGenerator
import com.mavo.app.services.printInvoice
import com.mavo.app.services.shareInvoicePdf
import com.mavo.app.ui.screens.common.voucherTypeLabel
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.Badge
import com.mavo.app.ui.theme.ShapeTokens
import com.mavo.app.ui.theme.Surface
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Share and Print render the PDF and act on it directly; PDF opens the
// invoice preview (Save As / zoom / convert actions live there).
@Composable
fun VoucherDetailScreen(
    viewModel: AppViewModel,
    voucherId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenInvoice: () -> Unit
) {
    val vouchers by viewModel.vouchers.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
    val items by viewModel.getItemsForVoucher(voucherId).collectAsState(initial = emptyList())
    var showDeleteSheet by remember { mutableStateOf(false) }
    var headerVisible by remember { mutableStateOf(!com.mavo.app.ui.animation.MotionSettings.immersive) }
    LaunchedEffect(Unit) { headerVisible = true }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun runPdfDocumentAction(action: (InvoiceGenerator.InvoiceRenderBundle, java.io.File) -> Unit) {
        scope.launch {
            val bundle = viewModel.getInvoiceRenderBundle(voucherId)
            if (bundle == null) {
                Toast.makeText(context, "Failed to load invoice data", Toast.LENGTH_LONG).show()
                return@launch
            }
            runCatching {
                val pdfFile = InvoiceGenerator.renderBundleToPdf(context, bundle)
                action(bundle, pdfFile)
            }.onFailure {
                Toast.makeText(context, it.message ?: "Invoice action failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    val voucher = vouchers.firstOrNull { it.id == voucherId }

    if (voucher == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            DetailHeader(title = "", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = AppIcons.ClipboardText,
                    title = "Voucher not found",
                    message = "It may have been deleted."
                )
            }
        }
        return
    }

    val party = voucher.partyId?.let { pid -> parties.firstOrNull { it.id == pid } }

    Scaffold(
        modifier = Modifier,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            DetailHeader(
                title = voucherTypeLabel(voucher.type),
                onBack = onBack
            )
        },
        bottomBar = {
            Column(modifier = Modifier.background(AppColors.cardBg)) {
                HorizontalDivider(color = AppColors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailAction(icon = AppIcons.Edit, label = "Edit", onClick = onEdit, modifier = Modifier.weight(1f))
                    DetailAction(icon = AppIcons.Share, label = "Share", onClick = { runPdfDocumentAction { _, pdfFile -> shareInvoicePdf(context, pdfFile) } }, modifier = Modifier.weight(1f))
                    DetailAction(icon = AppIcons.FilePdf, label = "PDF", onClick = onOpenInvoice, modifier = Modifier.weight(1f))
                    DetailAction(icon = AppIcons.Print, label = "Print", onClick = { runPdfDocumentAction { bundle, pdfFile -> printInvoice(context, pdfFile, bundle.document.invoiceNumber) } }, modifier = Modifier.weight(1f))
                    DetailAction(icon = AppIcons.Delete, label = "Delete", onClick = { showDeleteSheet = true }, modifier = Modifier.weight(1f), accent = true)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Ticket preview (same as the create-flow Review ticket) with
            // the extra details carried inside it, below the tear line.
            Spacer(modifier = Modifier.height(16.dp))
            val extraDetails = buildList {
                add("Status" to if (voucher.status == "DRAFT") "Draft" else "Posted")
                party?.gstin?.takeIf { it.isNotBlank() }?.let { add("Party GSTIN" to it) }
                val partyAddress = listOfNotNull(
                    party?.address?.takeIf { it.isNotBlank() },
                    party?.city?.takeIf { it.isNotBlank() },
                    party?.state?.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                if (partyAddress.isNotBlank()) add("Party Address" to partyAddress)
                profile?.gstin?.takeIf { it.isNotBlank() }?.let { add("Business GSTIN" to it) }
                if (voucher.paymentMode.isNotBlank()) add("Payment Mode" to voucher.paymentMode)
                if (voucher.roundOff != 0.0) {
                    add("Round Off" to Utils.formatIndianCurrency(voucher.roundOff))
                }
                if (voucher.transporterName.isNotBlank()) add("Transporter" to voucher.transporterName)
                if (voucher.vehicleNo.isNotBlank()) add("Vehicle No." to voucher.vehicleNo)
                if (voucher.lrNo.isNotBlank()) add("LR No." to voucher.lrNo)
                if (voucher.destination.isNotBlank()) add("Destination" to voucher.destination)
                if (voucher.transportGstin.isNotBlank()) add("Transporter GSTIN" to voucher.transportGstin)
            }
            VoucherTicketPreview(
                profile = profile,
                party = party,
                voucherNo = voucher.voucherNo,
                voucherDate = voucher.date,
                lineItems = items,
                additionalCharges = InvoiceGenerator.parseAdditionalCharges(voucher.additionalChargesJson),
                taxableAmount = voucher.taxableAmount,
                cgst = voucher.cgst,
                sgst = voucher.sgst,
                igst = voucher.igst,
                netAmount = voucher.netAmount,
                selectedType = voucher.type,
                narration = voucher.narration.orEmpty(),
                extraDetails = extraDetails
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    VoucherDeleteSheet(
        visible = showDeleteSheet,
        count = 1,
        totalValue = voucher.netAmount,
        ledgerEntryCount = ledgerEntries.count { it.voucherId == voucher.id },
        onConfirm = {
            viewModel.deleteVoucher(voucher.id)
            onBack()
        },
        onDismiss = { showDeleteSheet = false }
    )
}

@Composable
private fun DetailHeader(
    title: String,
    onBack: () -> Unit
) {
    // Same chrome as the Vouchers/Parties headers: no strip background
    // (only the back button carries its own circle background), and a
    // heading-sized title optically centered in the row.
    val isTablet = LocalUseTabletScreens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        CircleIconButton(
            icon = AppIcons.Back,
            contentDescription = "Back",
            onClick = onBack,
            size = if (isTablet) 56 else 48
        )
        Text(
            text = title,
            fontSize = if (isTablet) 24.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun StatusPill(status: String) {
    val isDraft = status == "DRAFT"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isDraft) Badge.partialBg else Badge.paidBg)
            .border(1.dp, Surface.cardBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (isDraft) "Draft" else "Posted",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDraft) Badge.partialText else Badge.paidText
        )
    }
}

@Composable
private fun DetailAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface.sectionHeaderBg)
                .border(1.dp, Surface.cardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) AppColors.error else AppColors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (accent) AppColors.error else AppColors.textSecondary
        )
    }
}

@Composable
private fun DetailTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = AppColors.textSecondary)
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.textPrimary
        )
    }
}

private fun qtyLabel(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

private fun fullDate(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(timestamp))
