package dev.tvsopen.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.tvsopen.ui.components.HeroTile
import dev.tvsopen.ui.theme.MaddyBike
import androidx.compose.ui.graphics.Color
import org.junit.Rule
import org.junit.Test

class MaddyBikeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun heroTile_displaysLabelAndUnit() {
        composeTestRule.setContent {
            MaddyBike {
                HeroTile(
                    label = "SPEED",
                    value = 45f,
                    unit = "km/h",
                    icon = {},
                    color = Color.Cyan,
                    isLive = true,
                )
            }
        }
        composeTestRule.onNodeWithText("SPEED").assertIsDisplayed()
        composeTestRule.onNodeWithText("km/h").assertIsDisplayed()
    }
}
