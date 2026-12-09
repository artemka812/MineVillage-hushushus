package com.minevillage.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun ready() {
        compose.waitForIdle()
        compose.waitUntil(15000) {
            compose.onAllNodesWithTag("game-root").fetchSemanticsNodes().any { it.config[SemanticsProperties.StateDescription] == "Готово" }
        }
    }

    @Before fun newVillage() {
        ready()
        if (compose.onAllNodesWithText("Отказаться").fetchSemanticsNodes().isNotEmpty()) { compose.onNodeWithText("Отказаться").performClick(); ready() }
        compose.onNodeWithTag("open-settings").performClick()
        compose.onNodeWithTag("request-reset").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-reset").performClick()
        ready()
    }

    @Test fun buildFarmAndAssignFarmer() {
        compose.onNodeWithTag("village-list").performScrollToNode(hasTestTag("open-construction"))
        compose.onNodeWithTag("open-construction").performClick()
        compose.onNodeWithTag("build-FARM").performClick()
        compose.onNodeWithTag("confirm-build").performClick()
        ready()
        compose.onNodeWithTag("tab-residents").performClick()
        compose.onNodeWithTag("residents-list").performScrollToNode(hasTestTag("job-1"))
        compose.onNodeWithTag("job-1").performClick()
        compose.onNodeWithText("Фермер · №2").performClick()
        ready()
        compose.onNodeWithText("Фермер").assertIsDisplayed()
    }

    @Test fun tradeRequiresConfirmationAndUpdatesBalance() {
        compose.onNodeWithTag("tab-market").performClick()
        compose.onNodeWithTag("trade-SELL_WOOD").performClick()
        compose.onNodeWithText("Отмена").performClick()
        compose.onNodeWithTag("resource-WOOD").assertTextEquals("60")
        compose.onNodeWithTag("trade-SELL_WOOD").performClick()
        compose.onNodeWithTag("confirm-trade").performClick()
        ready()
        compose.onNodeWithTag("resource-WOOD").assertTextEquals("50")
        compose.onNodeWithTag("resource-EMERALD").assertTextEquals("12")
    }

    @Test fun nextDayShowsResultAndAdvancesOnce() {
        compose.onNodeWithTag("village-list").performScrollToNode(hasTestTag("next-day"))
        compose.onNodeWithTag("next-day").performClick()
        ready()
        compose.onNodeWithText("День 2 начинается").assertIsDisplayed()
        compose.onNodeWithTag("dismiss-day").performClick()
        if (compose.onAllNodesWithText("Отказаться").fetchSemanticsNodes().isNotEmpty()) { compose.onNodeWithText("Отказаться").performClick(); ready() }
        compose.onNodeWithTag("village-list").performScrollToNode(hasText("ДЕНЬ 2"))
        compose.onNodeWithText("ДЕНЬ 2").assertIsDisplayed()
    }
}
