package com.example.pddapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pddapp.ui.auth.AuthMode
import com.example.pddapp.ui.auth.AuthScreen
import com.example.pddapp.ui.splash.SplashScreen
import com.example.pddapp.ui.theme.PddAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun splashScreen_displaysBrandAndNavigatesOnClick() {
        var clicked = false
        composeTestRule.setContent {
            PddAppTheme {
                SplashScreen(onGetStartedClick = { clicked = true })
            }
        }

        composeTestRule.onNodeWithText("FocusForge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("get_started_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun authScreen_validatesEmptyLoginAndSwitchesToSignUp() {
        composeTestRule.setContent {
            PddAppTheme {
                AuthScreen(initialMode = AuthMode.LOG_IN)
            }
        }

        composeTestRule.onNodeWithText("Welcome Back").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_submit_button").performClick()
        composeTestRule.onNodeWithTag("auth_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Please enter email and password").assertIsDisplayed()

        composeTestRule.onNodeWithText("Sign Up").performClick()
        composeTestRule.onNodeWithText("Full Name").assertIsDisplayed()
    }

    @Test
    fun mainDashboard_switchesBottomNavTabs() {
        composeTestRule.setContent {
            PddAppTheme {
                MainDashboard(userEmail = "student@example.com")
            }
        }

        composeTestRule.onNodeWithText("Daily Study Goals").assertIsDisplayed()
        composeTestRule.onNodeWithText("Focus").performClick()
        composeTestRule.onNodeWithText("Analytics").performClick()
        composeTestRule.onNodeWithText("Weekly study hours & discipline score").assertIsDisplayed()
        composeTestRule.onNodeWithText("Planner").performClick()
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
    }
}
