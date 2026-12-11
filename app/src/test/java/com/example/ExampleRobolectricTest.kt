package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun `main activity launches past splash to auth with google primary and code option without direct admin button`() {
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithTag("google_signin_button")
                .fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(
            composeRule.onAllNodesWithTag("direct_admin_signin_button")
                .fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("auth_client_calligraphic_title").assertIsDisplayed()
        composeRule.onNodeWithTag("google_signin_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("other_auth_methods_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_footer_credits").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("other_auth_methods_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("auth_invite_code_input")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("auth_invite_code_input").performScrollTo().assertIsDisplayed()
        composeRule.waitForIdle()
    }
}
