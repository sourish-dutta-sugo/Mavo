package com.mavo.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mavo.app.services.AppNotification
import com.mavo.app.services.NotificationStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clearStore() {
        context.getSharedPreferences("mavo_notifications", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun readAndSeenKeysSurviveStoreReloadAndMarkAllDoesNotLosePreviousReads() {
        NotificationStore.markRead(context, "alert-a")
        NotificationStore.markAllRead(context, listOf("alert-b"))
        NotificationStore.markSeen(context, "alert-a")

        assertEquals(setOf("alert-a", "alert-b"), NotificationStore.readKeys(context))
        assertTrue(NotificationStore.isSeen(context, "alert-a"))
        assertFalse(NotificationStore.isSeen(context, "alert-b"))
    }

    @Test
    fun reminderInboxIsPersistedDeduplicatedAndBounded() {
        repeat(21) { index ->
            NotificationStore.addReminder(
                context,
                AppNotification("reminder-$index", "Title $index", "Body", "DASHBOARD")
            )
        }
        NotificationStore.addReminder(
            context,
            AppNotification("reminder-20", "Updated", "Body", "DASHBOARD")
        )

        val inbox = NotificationStore.reminders(context)
        assertEquals(20, inbox.size)
        assertEquals("reminder-20", inbox.last().key)
        assertEquals("Updated", inbox.last().title)
        assertFalse(inbox.any { it.key == "reminder-0" })
    }
}
