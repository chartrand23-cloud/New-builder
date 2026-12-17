package com.example

import com.example.audio.SoundEngine
import com.example.game.BuildingType
import com.example.game.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun initialStateMatchesOriginalGame() {
        val engine = GameEngine(SoundEngine().apply { soundOn = false })
        assertEquals(140, engine.wood.toInt())
        assertEquals(50, engine.stone.toInt())
        assertEquals(100, engine.food.toInt())
        assertEquals(3, engine.villagers.size)
        assertEquals(5, engine.popCap())
        assertEquals(1, engine.townHall.level)
        assertFalse(engine.started)
    }

    @Test
    fun buildingHouseAndTrainingVillagerUpdatesPopCap() {
        val engine = GameEngine(SoundEngine().apply { soundOn = false })
        engine.startGame()
        engine.onBuildCardClick(BuildingType.HOUSE)
        engine.moveGhost(14f, 14f)
        assertTrue(engine.ghostValid)
        engine.confirmPlacing()

        // Step 6 seconds so the 5s house finishes
        repeat(150) { engine.step(0.04f) }
        assertEquals(9, engine.popCap())

        engine.onBuildCardClick(BuildingType.VILLAGER)
        repeat(120) { engine.step(0.04f) }
        assertEquals(4, engine.villagers.size)
    }
}
