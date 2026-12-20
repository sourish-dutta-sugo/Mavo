package com.mavo.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke test: the app must launch into its own process window.
 * Kept deliberately shallow: full UI flows need Compose semantics
 * (testTags) rather than UiAutomator text/resource lookups, and this
 * test is not run by CI unit tests.
 */
@RunWith(AndroidJUnit4::class)
class EndToEndFlowTest {
    private lateinit var device: UiDevice
    private val timeout = 5000L // ms
    private val appPackage = "com.mavo.app"

    @Before
    fun setUp() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.pressHome()
        val context = InstrumentationRegistry.getInstrumentation().context
        val intent = requireNotNull(context.packageManager.getLaunchIntentForPackage(appPackage)) {
            "No launch intent for $appPackage"
        }
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        assertTrue(
            "App window did not appear",
            device.wait(Until.hasObject(By.pkg(appPackage).depth(0)), timeout)
        )
    }

    @Test
    fun appLaunchesToForeground() {
        assertEquals(appPackage, device.currentPackageName)
    }
}
