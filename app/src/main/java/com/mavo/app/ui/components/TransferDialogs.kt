package com.mavo.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import com.mavo.app.services.CsvTransferManager
import com.mavo.app.services.ExportTarget
import com.mavo.app.services.TransferFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.mavo.app.ui.theme.AppColors
import com.mavo.app.ui.theme.AppIcons
import java.util.Locale

@Composable
fun ExportFormatDialog(
    title: String,
    subtitle: String = "",
    onDismiss: () -> Unit,
    onChoose: (TransferFormat) -> Unit
) {
    var selected by remember { mutableStateOf(TransferFormat.EXCEL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (subtitle.isNotBlank()) {
                    Text(subtitle)
                    Spacer(Modifier.height(8.dp))
                }
                TransferFormat.values().forEach { format ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = selected == format, onClick = { selected = format })
                        Text(
                            when (format) {
                                TransferFormat.CSV -> "CSV (.csv)"
                                TransferFormat.EXCEL -> "Excel (.xlsx)"
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onChoose(selected) }) { Text("Continue") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TransferProgressDialog(label: String, processed: Int, total: Int) {
    AlertDialog(
        onDismissRequest = { /* wait for the transfer to finish */ },
        title = { Text("Please wait…") },
        text = {
            Column {
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { (processed.toFloat() / total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("$label\n$processed of $total records")
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(label)
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}

private data class PendingTableExport(
    val baseName: String,
    val sheetName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val target: ExportTarget,
    val format: TransferFormat,
    val token: Int
)

/**
 * One-shot table exporter for single-register screens (vouchers, stock, ...):
 * shows the CSV/Excel choice, then a progress dialog while the file is written.
 * Returns a trigger lambda: (baseName, sheetName, headers, rows, target) -> Unit.
 */
@Composable
fun rememberTableExporter(
    context: Context,
    target: ExportTarget = ExportTarget.Exports,
    onDone: () -> Unit = {}
): (baseName: String, sheetName: String, headers: List<String>, rows: List<List<String>>) -> Unit {
    var pending by remember { mutableStateOf<PendingTableExport?>(null) }
    var awaitingFormat by remember { mutableStateOf<PendingTableExport?>(null) }
    var progress by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var tokenCounter by remember { mutableStateOf(0) }
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(pending) {
        val job = pending ?: return@LaunchedEffect
        progress = Triple("Preparing ${job.format.label} export", 0, 0)
        try {
            val result = withContext(Dispatchers.IO) {
                CsvTransferManager.exportTable(
                    context = context,
                    baseName = job.baseName,
                    sheetName = job.sheetName,
                    headers = job.headers,
                    rows = job.rows,
                    format = job.format,
                    target = job.target
                ) { processed, total, label ->
                    if (processed % 50 == 0 || processed == total) progress = Triple(label, processed, total)
                }
            }
            progress = null
            Toast.makeText(context, "Saved to ${result.locationLabel}", Toast.LENGTH_LONG).show()
            currentOnDone()
        } catch (e: Exception) {
            progress = null
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
        pending = null
    }

    awaitingFormat?.let { job ->
        ExportFormatDialog(
            title = "Export ${job.sheetName.lowercase()}",
            onDismiss = { awaitingFormat = null },
            onChoose = { format ->
                awaitingFormat = null
                pending = job.copy(format = format)
            }
        )
    }
    progress?.let { (label, processed, total) -> TransferProgressDialog(label, processed, total) }

    return remember {
        { baseName: String, sheetName: String, headers: List<String>, rows: List<List<String>> ->
            tokenCounter++
            awaitingFormat = PendingTableExport(
                baseName = baseName, sheetName = sheetName, headers = headers, rows = rows,
                target = target, format = TransferFormat.EXCEL, token = tokenCounter
            )
        }
    }
}

@Composable
fun ImportSummaryDialog(summary: CsvTransferManager.ImportSummary, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import complete") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Imported: ${summary.importedCount}")
                if (summary.mergedCount > 0) Text("Merged with existing: ${summary.mergedCount}")
                if (summary.skippedCount > 0) Text("Skipped (duplicate/invalid): ${summary.skippedCount}")
                if (summary.detail.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(summary.detail)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

private const val HOLD_TO_DELETE_MS = 4000

/**
 * Red "delete all business data" card for Data Management. First tap opens the
 * warning; after that the button must be held for 4 seconds, with the red fill
 * and countdown showing the remaining time. Nothing is deleted on a short tap.
 */
@Composable
fun DeleteAllDataCard(
    onExport: () -> Unit,
    onDelete: suspend () -> Unit,
    modifier: Modifier = Modifier
) {
    var armed by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var showWarning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(done) {
        if (done) {
            delay(3500)
            done = false
            armed = false
        }
    }

    ZbCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Warning,
                contentDescription = null,
                tint = AppColors.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Danger zone",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Deletes every voucher, item, party, product, ledger entry, bill, expense and income in all financial years. Business profile and settings stay.",
            fontSize = 13.sp,
            color = AppColors.textSecondary
        )
        Spacer(Modifier.height(14.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!done) {
                HoldToDeleteButton(
                    armed = armed,
                    deleting = deleting,
                    onTap = { showWarning = true },
                    onIdleTimeout = { if (!deleting) armed = false },
                    onHoldComplete = {
                        scope.launch {
                            deleting = true
                            val ok = runCatching { onDelete() }.isSuccess
                            deleting = false
                            if (ok) {
                                armed = false
                                done = true
                            }
                        }
                    }
                )
            }
            DeletedSuccessBanner(done)
        }
    }

    if (showWarning) {
        AlertDialog(
            onDismissRequest = { showWarning = false },
            icon = { Icon(AppIcons.Warning, contentDescription = null, tint = AppColors.error) },
            title = { Text("Delete all app data?") },
            text = {
                Column {
                    Text(
                        "Back up or export your data first. This permanently deletes every voucher, party, product, " +
                            "ledger entry, bill, expense and income in all financial years. Business profile and app " +
                            "settings stay. This cannot be undone."
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Button(
                            onClick = {
                                showWarning = false
                                onExport()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16181D),
                                contentColor = Color.White
                            )
                        ) { Text("Export my data first") }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWarning = false
                        armed = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.error,
                        contentColor = Color.White
                    )
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showWarning = false }) {
                    Text("Cancel", color = AppColors.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun DeletedSuccessBanner(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = spring(dampingRatio = 0.55f)
        ) + fadeIn(),
        exit = fadeOut()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AppColors.successBg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(16.dp))
            Icon(
                imageVector = AppIcons.CheckCircle,
                contentDescription = null,
                tint = AppColors.success,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "All app data deleted successfully",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.success
            )
        }
    }
}

@Composable
private fun HoldToDeleteButton(
    armed: Boolean,
    deleting: Boolean,
    onTap: () -> Unit,
    onIdleTimeout: () -> Unit,
    onHoldComplete: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentOnHoldComplete by rememberUpdatedState(onHoldComplete)
    val currentOnIdleTimeout by rememberUpdatedState(onIdleTimeout)
    val remaining = (1f - progress.value) * (HOLD_TO_DELETE_MS / 1000f)

    // A failed delete leaves the button armed; clear the fill so it can be held again.
    LaunchedEffect(armed, deleting) {
        if (!armed || deleting) progress.snapTo(0f)
    }

    // No interaction for 2.5s: go back to the plain "Delete app data" state.
    val isHolding = progress.value > 0f
    LaunchedEffect(armed, deleting, isHolding) {
        if (armed && !deleting && !isHolding) {
            delay(2500)
            currentOnIdleTimeout()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (armed && !deleting) AppColors.errorBg else AppColors.error)
            .then(
                if (armed && !deleting) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                if (progress.value >= 1f) return@detectTapGestures
                                var fired = false
                                val job = scope.launch {
                                    progress.animateTo(
                                        1f,
                                        animationSpec = tween(HOLD_TO_DELETE_MS, easing = LinearEasing)
                                    )
                                    if (!fired) {
                                        fired = true
                                        currentOnHoldComplete()
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                                if (progress.value >= 1f && !fired) {
                                    fired = true
                                    currentOnHoldComplete()
                                }
                                if (progress.value < 1f) {
                                    scope.launch { progress.snapTo(0f) }
                                }
                            }
                        )
                    }
                } else {
                    Modifier.clickable(enabled = !deleting) { onTap() }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (armed && !deleting && progress.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.value)
                    .background(AppColors.error)
                    .align(Alignment.CenterStart)
            )
        }
        Text(
            text = when {
                deleting -> "Deleting…"
                !armed -> "Delete app data"
                progress.value > 0f -> "Keep holding… ${"%.1f".format(Locale.US, remaining)}s"
                else -> "Press and hold for 4 seconds to delete data"
            },
            color = if (armed && !deleting) {
                if (progress.value > 0.5f) Color.White else AppColors.error
            } else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}
