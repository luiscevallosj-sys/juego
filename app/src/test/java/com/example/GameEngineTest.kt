package com.example

import com.example.game.audio.SoundEffects
import com.example.game.data.LevelData
import com.example.game.engine.GameEngine
import com.example.game.model.GameInputs
import com.example.game.model.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun createEngine(): GameEngine {
        val sfx = SoundEffects().apply { enabled = false }
        return GameEngine(sfx)
    }

    @Test
    fun allThree3DLevelsLoadWithEnemiesAndBossOnLevel3() {
        val l1 = LevelData.getLevel(1)
        val l2 = LevelData.getLevel(2)
        val l3 = LevelData.getLevel(3)

        assertTrue(l1.initialEnemies.isNotEmpty())
        assertTrue(l2.initialEnemies.isNotEmpty())
        assertTrue(l3.initialEnemies.isNotEmpty())
        assertTrue(l1.initialEnemies.all { it.hp > 0 })
        assertFalse(l1.hasBoss)
        assertFalse(l2.hasBoss)
        assertTrue(l3.hasBoss)
        assertNotNull(l3.bossArenaCenterZ)
    }

    @Test
    fun dragonMovesIn3DJumpsCrushesShootsAndBreathesFire() {
        val engine = createEngine()
        var state = engine.startLevel(1, prevScore = 0, soundEnabled = false, bestScore = 0)
        repeat(15) {
            state = engine.step(state, GameInputs(), 0.02f)
        }
        assertTrue(state.dragon.onGround)

        // Move forward (-Z) and diagonally (+X) in 3D
        val startZ = state.dragon.z
        val startX = state.dragon.x
        repeat(10) {
            state = engine.step(state, GameInputs(moveX = 0.7f, moveForward = 0.7f), 0.02f)
        }
        assertTrue(state.dragon.z < startZ)
        assertTrue(state.dragon.x > startX)

        // Jump + Double Jump (+Y)
        state = engine.triggerJump(state)
        assertFalse(state.dragon.onGround)
        assertEquals(1, state.dragon.jumpsRemaining)

        state = engine.triggerJump(state)
        assertEquals(0, state.dragon.jumpsRemaining)

        // Mid-air 3D Crush (-Y slam)
        state = engine.triggerCrush(state)
        assertTrue(state.dragon.isCrushing)
        assertTrue(state.dragon.vy < -20f)

        // Land from Crush -> spawns 3D shockwave ring
        repeat(35) {
            state = engine.step(state, GameInputs(), 0.02f)
        }
        assertFalse(state.dragon.isCrushing)
        assertTrue(state.dragon.onGround)

        // Shoot 3D Fireball
        state = engine.triggerShoot(state)
        assertTrue(state.projectiles.isNotEmpty())

        // Breathe 3D Fire consumes energy
        val startEnergy = state.dragon.fireEnergy
        state = engine.step(state, GameInputs(breatheFire = true), 0.03f)
        assertTrue(state.dragon.isBreathingFire)
        assertTrue(state.dragon.fireEnergy < startEnergy)
    }

    @Test
    fun bossActivatesIn3DArenaAndDefeatTriggersVictory() {
        val engine = createEngine()
        var state = engine.startLevel(3, prevScore = 0, soundEnabled = false, bestScore = 0)
        // Move dragon into 3D boss arena
        state = state.copy(dragon = state.dragon.copy(x = 0f, y = 0f, z = -80f))
        state = engine.step(state, GameInputs(), 0.02f)
        val activeBoss = state.boss!!
        assertTrue(activeBoss.active)

        // Lethal fireball aimed at boss along -Z
        state = state.copy(
            boss = activeBoss.copy(hp = 10)
        )
        state = engine.triggerShoot(
            state.copy(
                dragon = state.dragon.copy(
                    x = activeBoss.x,
                    y = activeBoss.y + 0.5f,
                    z = activeBoss.z + 5f,
                    yawDeg = 0f
                )
            )
        )
        repeat(20) {
            if (state.phase == GamePhase.PLAYING) {
                state = engine.step(state, GameInputs(), 0.02f)
            }
        }
        assertEquals(GamePhase.VICTORY, state.phase)
    }
}
