package com.mavo.app.services

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures uncaught exceptions into app-private `filesDir/crash_logs/`
 * so offline users can export diagnostics when reporting support issues.
 */
object CrashLogger {
    private const val CRASH_DIR = "crash_logs"
    private const val MAX_LOG_FILES = 10

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching { writeCrashLog(appContext, thread, throwable) }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    internal fun logDir(context: Context): File =
        File(context.filesDir, CRASH_DIR).apply { if (!exists()) mkdirs() }

    fun listLogs(context: Context): List<File> =
        logDir(context).listFiles { f -> f.isFile && f.extension == "txt" }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    private fun writeCrashLog(context: Context, thread: Thread, throwable: Throwable) {
        val dir = logDir(context)
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "crash_${ts}.txt")
        val stackTrace = StringWriter().also { sw ->
            PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
        }.toString()
        val content = buildString {
            appendLine("Timestamp: ${Date()}")
            appendLine("Thread: ${thread.name}")
            appendLine("Exception: ${throwable::class.java.name}: ${throwable.message}")
            appendLine()
            append(stackTrace)
        }
        // Atomic: a second crash during this write must not leave a torn log.
        val tmp = File(dir, "${file.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(file)) tmp.copyTo(file, overwrite = true).also { tmp.delete() }
        val files = listLogs(context)
        if (files.size > MAX_LOG_FILES) {
            files.drop(MAX_LOG_FILES).forEach { it.delete() }
        }
    }

    fun shareLatestLog(context: Context): Boolean {
        val latest = listLogs(context).firstOrNull() ?: return false
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", latest)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Mavo crash log (${latest.name})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export crash log"))
        return true
    }
}
