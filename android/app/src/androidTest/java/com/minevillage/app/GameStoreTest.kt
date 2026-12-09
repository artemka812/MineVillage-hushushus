package com.minevillage.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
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
}
