package com.mavo.app.services

import android.content.Context
import java.io.File
import java.io.FileOutputStream

/**
 * Crash-safe persistence for an unsaved (new) voucher form.
 *
 * A process kill (OOM, swipe-away, crash) loses Compose `remember` state, so
 * the only durable copy is one written to disk BEFORE the kill. Writes are
 * atomic: payload goes to a `.tmp` sibling, is fsynced, then renamed over the
 * live file — a kill mid-write leaves either the old complete draft or the
 * new complete draft, never a torn one. Single draft slot: the app has one
 * voucher form at a time.
 */
object DraftStore {
    private const val DIR = "drafts"
    private const val FILE = "new_voucher.json"

    private fun liveFile(context: Context): File =
        File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }.let { File(it, FILE) }

    fun write(context: Context, payload: String) {
        val dir = File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }
        val tmp = File(dir, "$FILE.tmp")
        val live = File(dir, FILE)
        FileOutputStream(tmp).use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (!tmp.renameTo(live)) {
            // rename can fail across some filesystems; fall back to copy+fsync.
            tmp.copyTo(live, overwrite = true)
            tmp.delete()
            FileOutputStream(live, true).use { it.fd.sync() }
        }
    }

    fun read(context: Context): String? =
        liveFile(context).takeIf { it.isFile && it.length() in 1..MAX_BYTES }
            ?.let { runCatching { it.readText(Charsets.UTF_8) }.getOrNull() }

    fun clear(context: Context) {
        runCatching {
            File(File(context.filesDir, DIR), FILE).delete()
            File(File(context.filesDir, DIR), "$FILE.tmp").delete()
        }
    }

    private const val MAX_BYTES = 512 * 1024L
}
