package com.dedio.dailypulse.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Locale- and battery-independent smoke tests for [MainScreen]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        composeTestRule.setContent { MainScreen() }
    }

    @Test
    fun mainScreen_rendersSettingsButton() {
        // The settings trigger icon is always rendered in normal (non-dream) mode,
        // regardless of language, battery level, or enabled widgets.
        composeTestRule.onNodeWithText("⚙").assertIsDisplayed()
    }
}
