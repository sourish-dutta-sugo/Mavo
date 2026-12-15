package com.mavo.app.ui.screens

import com.mavo.app.ui.theme.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavo.app.data.Utils
import com.mavo.app.ui.animation.pressScale
import com.mavo.app.ui.components.SecondaryButton
import com.mavo.app.ui.components.ZbCard
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.ThemeColors
import com.mavo.app.ui.theme.Semantic
import com.mavo.app.ui.theme.ShapeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteConfirmSheet(
    visible: Boolean,
    title: String,
    body: String,
    stats: List<Pair<String, String>>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        containerColor = AppColors.cardBg
    ) {
        // Scrollable so Cancel/Delete stay reachable in phone landscape,
        // where the sheet content is taller than the short window.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Semantic.errorBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Delete,
                    contentDescription = null,
                    tint = Semantic.error,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                fontSize = 14.sp,
                color = AppColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            ZbCard(modifier = Modifier.fillMaxWidth()) {
                stats.forEachIndexed { index, (label, value) ->
                    DeleteStatRow(label = label, value = value)
                    if (index != stats.lastIndex) {
                        HorizontalDivider(color = AppColors.border)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryButton(label = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                val deleteInteractionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).height(56.dp).pressScale(interactionSource = deleteInteractionSource),
                    interactionSource = deleteInteractionSource,
                    shape = ShapeTokens.pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeColors.deleteBg,
                        contentColor = Semantic.error
                    )
                ) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun VoucherDeleteSheet(
    visible: Boolean,
    count: Int,
    totalValue: Double,
    ledgerEntryCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this voucher?" else "Delete $count vouchers?",
        body = "This will permanently remove the selected vouchers and reverse their ledger postings. This action cannot be undone.",
        stats = listOf(
            "Vouchers" to count.toString(),
            "Ledger entries reversed" to ledgerEntryCount.toString(),
            "Total value" to Utils.formatIndianCurrency(totalValue)
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun PartyDeleteSheet(
    visible: Boolean,
    count: Int,
    totalOutstanding: Double,
    ledgerEntryCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this party?" else "Delete $count parties?",
        body = "This will permanently remove the selected parties and their ledger history. This action cannot be undone.",
        stats = listOf(
            "Parties" to count.toString(),
            "Ledger entries removed" to ledgerEntryCount.toString(),
            "Total outstanding" to Utils.formatIndianCurrency(kotlin.math.abs(totalOutstanding))
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun ProductDeleteSheet(
    visible: Boolean,
    count: Int,
    stockUnits: Double,
    stockValue: Double,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DeleteConfirmSheet(
        visible = visible,
        title = if (count == 1) "Delete this product?" else "Delete $count products?",
        body = "This will permanently remove the selected products from your catalog. This action cannot be undone.",
        stats = listOf(
            "Products" to count.toString(),
            "Stock units removed" to (if (stockUnits % 1.0 == 0.0) stockUnits.toLong().toString() else stockUnits.toString()),
            "Stock value removed" to Utils.formatIndianCurrency(stockValue)
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun DeleteStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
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
