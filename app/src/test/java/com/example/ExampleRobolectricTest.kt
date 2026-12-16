package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.TrackStackTheme
import com.example.ui.viewmodel.TrackStackUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TrackStack", appName)
    }

    @Test
    fun `auth screen displays TrackStack branding and tabs`() {
        composeTestRule.setContent {
            TrackStackTheme(darkTheme = true) {
                AuthScreen(
                    state = TrackStackUiState(
                        isRestoringSession = false,
                        isAuthenticated = false,
                        isSupabaseConfigured = false
                    ),
                    onSignIn = { _, _ -> },
                    onSignUp = { _, _, _ -> },
                    onForgotPassword = {},
                    onToggleTheme = {},
                    onClearBanner = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("TRACKSTACK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_login").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_signup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_submit_button").performScrollTo().assertIsDisplayed()
    }
}
