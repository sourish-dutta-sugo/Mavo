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
import kotlinx.coroutines.withContext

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
