package com.example

import com.example.game.audio.SoundEffects
import com.example.game.data.LevelData
import com.example.game.engine.GameEngine
import com.example.game.model.BossElement
import com.example.game.model.GameInputs
import com.example.game.model.GamePhase
import com.example.game.model.SceneryKind
import com.example.game.ui3d.MeshBuilder
import com.example.game.ui3d.Model3DLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun createEngine(): GameEngine {
        val sfx = SoundEffects().apply { enabled = false }
        return GameEngine(sfx)
    }

    @Test
    fun allFive3DLevelsLoadWithUniqueBossesAndGates() {
        assertEquals(5, LevelData.allLevelSummaries.size)
        val elements = mutableSetOf<BossElement>()
        var previousHp = 0
        for (lvl in 1..5) {
            val config = LevelData.getLevel(lvl)
            assertTrue(config.minZ <= -266f)
            assertTrue(config.maxX - config.minX >= 40f)
            assertTrue(config.initialEnemies.size >= config.gateKillsRequired)
            assertTrue(config.initialEnemies.all { it.hp > 0 })
            assertTrue(config.scenery.any { it.kind == SceneryKind.BOSS_GATE })
            assertTrue(config.bossMaxHp > previousHp)
            previousHp = config.bossMaxHp
            elements += config.bossElement
        }
        assertEquals(5, elements.size)
    }

    @Test
    fun introSceneMovesDragonAndCamera() {
        val engine = createEngine()
        val initial = engine.createIntroScene()
        assertEquals(GamePhase.MENU, initial.phase)
        val after = engine.stepIntroScene(initial, 0.03f)
        assertNotEquals(initial.introTime, after.introTime)
        assertNotEquals(initial.camera.eyeX, after.camera.eyeX)
    }

    @Test
    fun dragonMovesIn3DJumpsCrushesShootsAndBreathesFire() {
        val engine = createEngine()
        var state = engine.startLevel(1, prevScore = 0, soundEnabled = false, bestScore = 0, completedLevels = emptySet())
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
    fun bossGateBlocksEntryUntilRequiredMonstersDefeated() {
        val engine = createEngine()
        var state = engine.startLevel(1, prevScore = 0, soundEnabled = false, bestScore = 0, completedLevels = emptySet())
        assertFalse(state.gateUnlocked)

        // Attempt to walk past the sealed Boss Gate (-210f)
        state = state.copy(dragon = state.dragon.copy(x = 0f, y = 0f, z = state.bossGateZ + 1.5f))
        state = engine.step(state, GameInputs(moveForward = 1f), 0.03f)
        assertTrue(state.dragon.z >= state.bossGateZ + 1.5f)
        assertFalse(state.boss?.active ?: true)

        // Defeat the required number of enemies -> gate unlocks
        val killsNeeded = state.gateKillsRequired
        val weakened = state.enemies.mapIndexed { idx, e ->
            if (idx < killsNeeded) e.copy(hp = 0) else e
        }
        state = state.copy(enemies = weakened)
        state = engine.step(state, GameInputs(), 0.02f)
        assertTrue(state.gateUnlocked)
    }

    @Test
    fun level1BossDefeatClearsLevelAndLevel5TriggersVictory() {
        val engine = createEngine()

        // Level 1 Boss -> LEVEL_CLEAR
        val cfg1 = LevelData.getLevel(1)
        var state1 = engine.startLevel(1, prevScore = 0, soundEnabled = false, bestScore = 0, completedLevels = emptySet())
        state1 = state1.copy(
            gateUnlocked = true,
            enemiesDefeated = cfg1.gateKillsRequired,
            dragon = state1.dragon.copy(x = 0f, y = 0f, z = cfg1.bossArenaCenterZ + 18f)
        )
        state1 = engine.step(state1, GameInputs(), 0.02f)
        val boss1 = state1.boss!!
        assertTrue(boss1.active)
        state1 = state1.copy(boss = boss1.copy(hp = 10))
        state1 = engine.triggerShoot(
            state1.copy(
                dragon = state1.dragon.copy(x = boss1.x, y = boss1.y + 0.5f, z = boss1.z + 5f, yawDeg = 0f)
            )
        )
        repeat(20) {
            if (state1.phase == GamePhase.PLAYING) state1 = engine.step(state1, GameInputs(), 0.02f)
        }
        assertEquals(GamePhase.LEVEL_CLEAR, state1.phase)
        assertTrue(1 in state1.completedLevels)

        // Level 5 Boss -> VICTORY
        val cfg5 = LevelData.getLevel(5)
        var state5 = engine.startLevel(5, prevScore = 0, soundEnabled = false, bestScore = 0, completedLevels = setOf(1, 2, 3, 4))
        state5 = state5.copy(
            gateUnlocked = true,
            enemiesDefeated = cfg5.gateKillsRequired,
            dragon = state5.dragon.copy(x = 0f, y = 0f, z = cfg5.bossArenaCenterZ + 18f)
        )
        state5 = engine.step(state5, GameInputs(), 0.02f)
        val boss5 = state5.boss!!
        assertTrue(boss5.active)
        state5 = state5.copy(boss = boss5.copy(hp = 10))
        state5 = engine.triggerShoot(
            state5.copy(
                dragon = state5.dragon.copy(x = boss5.x, y = boss5.y + 0.5f, z = boss5.z + 5f, yawDeg = 0f)
            )
        )
        repeat(20) {
            if (state5.phase == GamePhase.PLAYING) state5 = engine.step(state5, GameInputs(), 0.02f)
        }
        assertEquals(GamePhase.VICTORY, state5.phase)
        assertTrue(5 in state5.completedLevels)
    }

    @Test
    fun meshBuilderAndObjLoaderProduceValidUvNormalGeometry() {
        val meshes = listOf(
            MeshBuilder.createUnitCube(),
            MeshBuilder.createCone(),
            MeshBuilder.createCylinder(),
            MeshBuilder.createIcosphere(subdivide = true),
            MeshBuilder.createUvSphere(),
            MeshBuilder.createDomeCap(),
            MeshBuilder.createDragonWingMesh()
        )
        for (m in meshes) {
            assertTrue(m.vertexCount > 0)
            assertEquals(m.vertexCount * MeshBuilder.FLOATS_PER_VERTEX, m.buffer.capacity())
        }

        val obj = """
            v -2.0 1.0 -2.0
            v  2.0 1.0 -2.0
            v  0.0 5.0  2.0
            vt 0.0 0.0
            vt 1.0 0.0
            vt 0.5 1.0
            f 1/1 2/2 3/3
        """.trimIndent()
        val parsed = Model3DLoader.parseObj(obj)
        assertNotNull(parsed)
        val sub = parsed!!.subMeshes.first()
        assertEquals(3 * MeshBuilder.FLOATS_PER_VERTEX, sub.vertices.size)
        // Normalized minY should sit at ground y = 0
        val minY = listOf(sub.vertices[1], sub.vertices[9], sub.vertices[17]).minOrNull()!!
        assertTrue(minY >= -0.001f && minY <= 0.001f)
    }
}
