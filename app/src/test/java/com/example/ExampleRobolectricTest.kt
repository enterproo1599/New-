package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.FirebaseAvailability
import com.example.data.remote.configureAppCheck
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Pivot", appName)
    }

    @Test
    fun `firebase unavailability fails gracefully without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FirebaseApp.getApps(context).toList().forEach { it.delete() }

        assertFalse(FirebaseAvailability.isAvailable())
        assertNull(FirebaseAvailability.safeAuth())

        val repo = CloudSyncRepository(db = null, auth = null)
        runBlocking {
            val res = repo.resolveMembership("u1", "a@b.com", "p1")
            assertTrue(res.isFailure)
        }

        configureAppCheck(context, null)
    }

    @Test
    fun `main activity launches past splash to auth and opens dashboard and settings safely`() {
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithTag("direct_admin_signin_button")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("google_signin_button").assertIsDisplayed()
        composeRule.onNodeWithTag("direct_admin_signin_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithTag("tab_settings")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("tab_sections").performClick()
        composeRule.onNodeWithTag("tab_requests").performClick()
        composeRule.onNodeWithTag("tab_chat").performClick()
        composeRule.onNodeWithTag("tab_ai").performClick()
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
    }
}
