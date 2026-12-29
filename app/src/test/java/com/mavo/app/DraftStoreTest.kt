package com.mavo.app

import androidx.test.core.app.ApplicationProvider
import com.mavo.app.services.DraftStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DraftStoreTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun writeReadOverwriteAndClear() {
        val dir = File(context.filesDir, "drafts")
        try {
            assertNull(DraftStore.read(context))

            DraftStore.write(context, "{\"a\":1}")
            assertEquals("{\"a\":1}", DraftStore.read(context))

            // Overwrite replaces atomically; no .tmp left behind.
            DraftStore.write(context, "{\"a\":222222}")
            assertEquals("{\"a\":222222}", DraftStore.read(context))
            assertEquals(listOf("new_voucher.json"), dir.list()?.toList())

            DraftStore.clear(context)
            assertNull(DraftStore.read(context))
        } finally {
            dir.deleteRecursively()
        }
    }
}
