package com.minevillage.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** These reset-based scenarios must run on the isolated QA emulator. */
@RunWith(AndroidJUnit4::class)
class ProgressionUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun store() = GameStore(InstrumentationRegistry.getInstrumentation().targetContext.filesDir)

    private fun ready() {
        compose.waitForIdle()
        compose.waitUntil(15000) {
            compose.onAllNodesWithTag("game-root").fetchSemanticsNodes().any {
                it.config[SemanticsProperties.StateDescription] == "Готово"
            }
        }
    }

    @Before fun newVillage() {
        ready()
        if (compose.onAllNodesWithText("Отказаться").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Отказаться").performClick()
            ready()
        }
        compose.onNodeWithTag("open-settings").performClick()
        compose.onNodeWithTag("request-reset").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-reset").performClick()
        ready()
    }

    @Test fun harvestRewardAndHouseUpgradePersistTheirResults() {
        compose.onNodeWithTag("open-construction").performClick()
        compose.onNodeWithTag("build-FARM").performClick()
        compose.onNodeWithTag("confirm-build").performClick()
        ready()
        compose.onNodeWithTag("tab-residents").performClick()
        compose.onNodeWithTag("residents-list").performScrollToNode(hasTestTag("job-1"))
        compose.onNodeWithTag("job-1").performClick()
        compose.onNodeWithText("Фермер · №2").performClick()
        ready()

        compose.onNodeWithTag("tab-village").performClick()
        compose.onNodeWithTag("village-list").performScrollToNode(hasTestTag("claim-quest"))
        compose.onNodeWithTag("claim-quest").assertIsEnabled().performClick()
        ready()
        compose.onNodeWithTag("dismiss-reward").assertIsDisplayed().performClick()
        val rewarded = store().load()
        assertEquals(Resources(60, 45, 30, 13), rewarded.resources)
        assertEquals(setOf(Quest.FIRST_HARVEST.name), rewarded.claimedQuests)
        compose.onNodeWithTag("claim-quest").assertIsNotEnabled()

        val houseId = rewarded.buildings.first { it.type == BuildingType.HOUSE }.id
        compose.onNodeWithTag("village-list").performScrollToNode(hasTestTag("building-$houseId"))
        compose.onNodeWithTag("building-$houseId").performClick()
        compose.onNodeWithTag("upgrade-building-$houseId").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-upgrade-building").performClick()
        ready()
        val upgraded = store().load()
        assertEquals(2, upgraded.buildings.first { it.id == houseId }.level)
        assertEquals(5, upgraded.capacity)
        assertEquals(Resources(50, 40, 30, 12), upgraded.resources)
        assertEquals(rewarded.villagers, upgraded.villagers)
    }

    @Test fun agricultureResearchChargesOnceAndDisablesCompletedAction() {
        store().save(Village(level = 2, resources = Resources(100, 100, 100, 100)))
        compose.runOnUiThread {
            ViewModelProvider(compose.activity)[GameViewModel::class.java].load()
        }
        ready()
        compose.onNodeWithTag("tab-development").performClick()
        compose.onNodeWithTag("development-list").performScrollToNode(hasTestTag("research-AGRICULTURE"))
        compose.onNodeWithTag("research-AGRICULTURE").assertIsEnabled().performClick()
        compose.onNodeWithTag("confirm-research").performClick()
        ready()
        val researched = store().load()
        assertEquals(setOf(Research.AGRICULTURE), researched.researches)
        assertEquals(Resources(65, 80, 100, 88), researched.resources)
        compose.onNodeWithTag("research-AGRICULTURE").assertIsNotEnabled()

        compose.onNodeWithTag("tab-village").performClick()
        compose.onNodeWithTag("tab-development").performClick()
        compose.onNodeWithTag("development-list").performScrollToNode(hasTestTag("research-AGRICULTURE"))
        compose.onNodeWithTag("research-AGRICULTURE").assertIsNotEnabled()
        assertEquals(researched, store().load())
    }

    @Test fun tappingResourcesRewardsOnceAndKeepsDailyLimitAfterReload() {
        var game = Village().build(BuildingType.FARM)
        val farm = game.buildings.last()
        game = game.assign(game.villagers.first().id, farm.id)
        store().save(game)
        compose.runOnUiThread { ViewModelProvider(compose.activity)[GameViewModel::class.java].load() }
        ready()
        compose.onNodeWithTag("building-${farm.id}").performClick()
        compose.onNodeWithTag("collect-work").assertIsNotEnabled()
        repeat(3) { compose.onNodeWithTag("work-target").performClick(); compose.waitForIdle() }
        compose.onNodeWithTag("collect-work").assertIsEnabled().performClick()
        ready()
        compose.onNodeWithTag("dismiss-reward").performClick()
        assertEquals(game.resources + Resources(food = 4), store().load().resources)
        assertEquals(setOf(farm.id), store().load().helpedBuildings)
        compose.runOnUiThread { ViewModelProvider(compose.activity)[GameViewModel::class.java].load() }
        ready()
        compose.onNodeWithTag("building-${farm.id}").performClick()
        compose.onNodeWithTag("collect-work").assertIsNotEnabled()
        compose.onNodeWithTag("work-target").assertIsNotEnabled()
    }
}
