package com.minevillage.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import java.io.File

@RunWith(AndroidJUnit4::class)
class GameStoreTest {
    private lateinit var directory: File
    @Before fun createDirectory() {
        directory = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "store-test-${System.nanoTime()}")
        check(directory.mkdirs())
    }
    @After fun cleanup() { directory.deleteRecursively() }

    @Test fun newGameIsWrittenAndReloaded() {
        val initial = GameStore(directory).load()
        assertEquals(initial, GameStore(directory).load())
    }
    @Test fun reloadPreservesJobsHistoryAndTrader() {
        var game = Village().build(BuildingType.FARM)
        game = game.assign(game.villagers.first().id, game.buildings.last().id).nextDay(EventKind.TRADER)
        GameStore(directory).save(game)
        assertEquals(game, GameStore(directory).load())
    }
    @Test fun corruptedSaveIsNotOverwritten() {
        val file = File(directory, "village-v1.json")
        file.writeText("invalid save")
        assertThrows(Exception::class.java) { GameStore(directory).load() }
        assertEquals("invalid save", file.readText())
    }
    @Test fun reloadPreservesUpgradesResearchAndClaimedQuest() {
        var game = Village(level = 2, resources = Resources(1000, 1000, 1000, 1000)).build(BuildingType.FARM)
        val farmId = game.buildings.last().id
        game = game.assign(game.villagers.first().id, farmId).upgradeBuilding(farmId).upgradeBuilding(farmId)
            .research(Research.AGRICULTURE).research(Research.MASONRY).claimQuest(Quest.FIRST_HARVEST)
            .nextDay(EventKind.TRADER)
        GameStore(directory).save(game)
        val restored = GameStore(directory).load()
        assertEquals(game, restored)
        assertEquals(3, restored.buildings.last().level)
        assertEquals(game.production, restored.production)
        assertEquals(Quest.WOODWORK, restored.activeQuest)
        assertThrows(IllegalArgumentException::class.java) { restored.claimQuest(Quest.FIRST_HARVEST) }
    }
    @Test fun legacySnapshotLoadsWithDefaultsAndKeepsProgress() {
        var game = Village().build(BuildingType.FARM)
        game = game.assign(game.villagers.first().id, game.buildings.last().id).nextDay(EventKind.TRADER)
        GameStore(directory).save(game)
        val file = File(directory, "village-v1.json")
        val legacy = JSONObject(file.readText())
        legacy.remove("researches")
        legacy.remove("claimedQuests")
        val buildings = legacy.getJSONArray("buildings")
        for (index in 0 until buildings.length()) buildings.getJSONObject(index).remove("level")
        file.writeText(legacy.toString())

        val restored = GameStore(directory).load()
        assertEquals(game, restored)
        assertTrue(restored.buildings.all { it.level == 1 })
        assertTrue(restored.researches.isEmpty())
        assertTrue(restored.claimedQuests.isEmpty())
        GameStore(directory).save(restored)
        assertEquals(game, GameStore(directory).load())
    }
    @Test fun invalidBuildingLevelDoesNotOverwriteSnapshot() {
        GameStore(directory).load()
        val file = File(directory, "village-v1.json")
        val invalid = JSONObject(file.readText())
        invalid.getJSONArray("buildings").getJSONObject(0).put("level", 4)
        file.writeText(invalid.toString())
        val original = file.readText()
        assertThrows(IllegalArgumentException::class.java) { GameStore(directory).load() }
        assertEquals(original, file.readText())
    }
}
