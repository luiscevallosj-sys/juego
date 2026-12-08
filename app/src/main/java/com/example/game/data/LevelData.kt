package com.example.game.data

import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.Hazard3D
import com.example.game.model.HazardKind
import com.example.game.model.LevelConfig
import com.example.game.model.LevelTheme
import com.example.game.model.Pickup3D
import com.example.game.model.PickupKind
import com.example.game.model.Platform3D
import com.example.game.model.SceneryKind
import com.example.game.model.SceneryProp3D

object LevelData {

    fun getLevel(levelNumber: Int): LevelConfig {
        return when (levelNumber) {
            1 -> level1AshenWoods()
            2 -> level2ObsidianRuins()
            else -> level3DarkCitadel()
        }
    }

    private fun makeEnemy(
        id: Int,
        type: EnemyType,
        x: Float,
        y: Float,
        z: Float,
        patrolRadius: Float = 5.5f
    ): Enemy {
        return when (type) {
            EnemyType.GOBLIN_SHOOTER -> Enemy(
                id = id,
                type = type,
                x = x,
                y = y,
                z = z,
                radius = 0.7f,
                height = 1.45f,
                hp = 65,
                maxHp = 65,
                homeX = x,
                homeZ = z,
                patrolRadius = patrolRadius,
                actionTimer = 1.0f + (id % 3) * 0.35f,
                baseY = y
            )
            EnemyType.CRUSHER_GOLEM -> Enemy(
                id = id,
                type = type,
                x = x,
                y = y,
                z = z,
                radius = 1.05f,
                height = 2.0f,
                hp = 135,
                maxHp = 135,
                homeX = x,
                homeZ = z,
                patrolRadius = patrolRadius,
                actionTimer = 1.5f,
                baseY = y
            )
            EnemyType.FIRE_IMP -> Enemy(
                id = id,
                type = type,
                x = x,
                y = y,
                z = z,
                radius = 0.78f,
                height = 1.35f,
                hp = 75,
                maxHp = 75,
                homeX = x,
                homeZ = z,
                patrolRadius = patrolRadius,
                actionTimer = 1.35f,
                baseY = y
            )
            EnemyType.MAGMA_SALAMANDER -> Enemy(
                id = id,
                type = type,
                x = x,
                y = y,
                z = z,
                radius = 0.85f,
                height = 1.15f,
                hp = 95,
                maxHp = 95,
                homeX = x,
                homeZ = z,
                patrolRadius = patrolRadius,
                actionTimer = 1.15f,
                baseY = y
            )
        }
    }

    private fun level1AshenWoods(): LevelConfig {
        val platforms = listOf(
            // Starting clearing
            Platform3D(x = 0f, topY = 0f, z = -14f, width = 22f, height = 3f, depth = 40f),
            // Bridge & mid clearing
            Platform3D(x = 0f, topY = 0f, z = -46.1f, width = 10f, height = 3f, depth = 24f),
            Platform3D(x = 0f, topY = 0f, z = -82.2f, width = 24f, height = 3f, depth = 48f),
            // Elevated mossy stone ledges for vertical 3D platforming
            Platform3D(x = -5.5f, topY = 2.2f, z = -22f, width = 6.5f, height = 0.7f, depth = 6.5f),
            Platform3D(x = 5.5f, topY = 3.6f, z = -34f, width = 6.5f, height = 0.7f, depth = 6.5f),
            Platform3D(x = -6.5f, topY = 2.3f, z = -66f, width = 7f, height = 0.7f, depth = 7f),
            Platform3D(x = 6.5f, topY = 3.5f, z = -76f, width = 7f, height = 0.7f, depth = 7f),
            Platform3D(x = 0f, topY = 2.1f, z = -94f, width = 8f, height = 0.7f, depth = 6f)
        )

        val hazards = listOf(
            Hazard3D(x = -3.8f, y = 0.02f, z = -44f, width = 2.4f, depth = 3.2f, kind = HazardKind.SPIKES, damage = 16),
            Hazard3D(x = 3.8f, y = 0.02f, z = -50f, width = 2.4f, depth = 3.2f, kind = HazardKind.SPIKES, damage = 16),
            Hazard3D(x = 0f, y = 0.02f, z = -72f, width = 3.6f, depth = 3.6f, kind = HazardKind.SPIKES, damage = 18)
        )

        val scenery = listOf(
            SceneryProp3D(-9.5f, 0f, -6f, 1.3f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(9.5f, 0f, -10f, 1.5f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(-9.5f, 0f, -26f, 1.4f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(9.5f, 0f, -28f, 1.2f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(-10.5f, 0f, -64f, 1.5f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(10.5f, 0f, -68f, 1.6f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(-10.5f, 0f, -96f, 1.4f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(10.5f, 0f, -96f, 1.4f, SceneryKind.ASHEN_TREE),
            SceneryProp3D(-4.2f, 0f, -103f, 1.0f, SceneryKind.TORCH),
            SceneryProp3D(4.2f, 0f, -103f, 1.0f, SceneryKind.TORCH)
        )

        val enemies = listOf(
            makeEnemy(1, EnemyType.GOBLIN_SHOOTER, -3.5f, 0f, -16f),
            makeEnemy(2, EnemyType.GOBLIN_SHOOTER, 5.5f, 3.6f, -34f, patrolRadius = 2.4f),
            makeEnemy(3, EnemyType.CRUSHER_GOLEM, 0f, 0f, -27f, patrolRadius = 5f),
            makeEnemy(4, EnemyType.FIRE_IMP, 2.5f, 3.2f, -48f, patrolRadius = 5f),
            makeEnemy(5, EnemyType.GOBLIN_SHOOTER, -6.5f, 2.3f, -66f, patrolRadius = 2.6f),
            makeEnemy(6, EnemyType.CRUSHER_GOLEM, 3.5f, 0f, -68f, patrolRadius = 5.5f),
            makeEnemy(7, EnemyType.MAGMA_SALAMANDER, -3f, 0f, -84f, patrolRadius = 6f),
            makeEnemy(8, EnemyType.FIRE_IMP, 3f, 3.3f, -88f, patrolRadius = 5f),
            makeEnemy(9, EnemyType.CRUSHER_GOLEM, 0f, 0f, -96f, patrolRadius = 5.5f)
        )

        val pickups = listOf(
            Pickup3D(1, -5.5f, 2.9f, -22f, PickupKind.DRAGON_GEM),
            Pickup3D(2, 5.5f, 4.3f, -34f, PickupKind.FURY_CRYSTAL),
            Pickup3D(3, 0f, 0.75f, -54f, PickupKind.HEART_MEAT),
            Pickup3D(4, -6.5f, 3.0f, -66f, PickupKind.DRAGON_GEM),
            Pickup3D(5, 6.5f, 4.2f, -76f, PickupKind.HEART_MEAT),
            Pickup3D(6, 0f, 2.8f, -94f, PickupKind.FURY_CRYSTAL)
        )

        return LevelConfig(
            levelNumber = 1,
            title = "Nivel 1: Bosque de Ceniza",
            subtitle = "Explora el bosque en 3D y alcanza el portal ancestral.",
            theme = LevelTheme.ASHEN_WOODS,
            minX = -15f,
            maxX = 15f,
            minZ = -108f,
            maxZ = 6f,
            spawnX = 0f,
            spawnY = 0.2f,
            spawnZ = 0f,
            portalX = 0f,
            portalY = 0f,
            portalZ = -103f,
            platforms = platforms,
            hazards = hazards,
            scenery = scenery,
            initialEnemies = enemies,
            initialPickups = pickups
        )
    }

    private fun level2ObsidianRuins(): LevelConfig {
        val platforms = listOf(
            Platform3D(0f, 0f, -10f, 20f, 3f, 26f),
            // Stepping islands over molten lava sea
            Platform3D(-5.5f, 0.8f, -30f, 9f, 3f, 11f),
            Platform3D(5.5f, 1.6f, -42f, 9f, 3f, 11f),
            Platform3D(0f, 0.6f, -60f, 20f, 3f, 22f),
            Platform3D(-6f, 2.2f, -78f, 8f, 0.8f, 10f),
            Platform3D(6f, 2.8f, -86f, 8f, 0.8f, 10f),
            Platform3D(0f, 0f, -106f, 22f, 3f, 32f),
            Platform3D(0f, 3.2f, -102f, 7f, 0.8f, 6f)
        )

        val hazards = listOf(
            // Lava bed beneath the floating islands
            Hazard3D(0f, -1.8f, -38f, 34f, 28f, HazardKind.LAVA_POOL, damage = 24),
            Hazard3D(0f, -1.8f, -82f, 34f, 22f, HazardKind.LAVA_POOL, damage = 24),
            Hazard3D(0f, 0.62f, -60f, 3.8f, 3.8f, HazardKind.SPIKES, damage = 18)
        )

        val scenery = listOf(
            SceneryProp3D(-8.5f, 0f, -6f, 1.4f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(8.5f, 0f, -12f, 1.6f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(-8.5f, 0.6f, -56f, 1.5f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(8.5f, 0.6f, -64f, 1.7f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(-9f, 0f, -100f, 1.6f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(9f, 0f, -100f, 1.6f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(-4f, 0f, -118f, 1.0f, SceneryKind.TORCH),
            SceneryProp3D(4f, 0f, -118f, 1.0f, SceneryKind.TORCH)
        )

        val enemies = listOf(
            makeEnemy(101, EnemyType.MAGMA_SALAMANDER, 0f, 0f, -14f, patrolRadius = 5.5f),
            makeEnemy(102, EnemyType.FIRE_IMP, -4.5f, 3.5f, -30f, patrolRadius = 4f),
            makeEnemy(103, EnemyType.GOBLIN_SHOOTER, 5.5f, 1.6f, -42f, patrolRadius = 3f),
            makeEnemy(104, EnemyType.CRUSHER_GOLEM, -4f, 0.6f, -60f, patrolRadius = 5.5f),
            makeEnemy(105, EnemyType.MAGMA_SALAMANDER, 4f, 0.6f, -62f, patrolRadius = 5f),
            makeEnemy(106, EnemyType.FIRE_IMP, 0f, 4.4f, -80f, patrolRadius = 6f),
            makeEnemy(107, EnemyType.GOBLIN_SHOOTER, 6f, 2.8f, -86f, patrolRadius = 2.8f),
            makeEnemy(108, EnemyType.CRUSHER_GOLEM, -3.5f, 0f, -106f, patrolRadius = 5f),
            makeEnemy(109, EnemyType.MAGMA_SALAMANDER, 4.5f, 0f, -110f, patrolRadius = 5f)
        )

        val pickups = listOf(
            Pickup3D(101, -5.5f, 1.5f, -30f, PickupKind.DRAGON_GEM),
            Pickup3D(102, 5.5f, 2.3f, -42f, PickupKind.FURY_CRYSTAL),
            Pickup3D(103, 0f, 1.3f, -53f, PickupKind.HEART_MEAT),
            Pickup3D(104, -6f, 2.9f, -78f, PickupKind.HEART_MEAT),
            Pickup3D(105, 6f, 3.5f, -86f, PickupKind.DRAGON_GEM),
            Pickup3D(106, 0f, 3.9f, -102f, PickupKind.FURY_CRYSTAL)
        )

        return LevelConfig(
            levelNumber = 2,
            title = "Nivel 2: Ruinas de Obsidiana",
            subtitle = "Salta entre islas volcánicas sobre el lago de magma.",
            theme = LevelTheme.OBSIDIAN_RUINS,
            minX = -16f,
            maxX = 16f,
            minZ = -122f,
            maxZ = 6f,
            spawnX = 0f,
            spawnY = 0.2f,
            spawnZ = 0f,
            portalX = 0f,
            portalY = 0f,
            portalZ = -118f,
            platforms = platforms,
            hazards = hazards,
            scenery = scenery,
            initialEnemies = enemies,
            initialPickups = pickups
        )
    }

    private fun level3DarkCitadel(): LevelConfig {
        val platforms = listOf(
            // Fortress approach causeway
            Platform3D(0f, 0f, -16f, 16f, 3f, 40f),
            Platform3D(0f, 1.0f, -46f, 12f, 3f, 20f),
            Platform3D(-5f, 2.8f, -24f, 6f, 0.7f, 6f),
            Platform3D(5f, 3.2f, -38f, 6f, 0.7f, 6f),
            // Grand 3D Boss Arena (centered around z = -98)
            Platform3D(0f, 0f, -96f, 34f, 4f, 44f),
            // Tactical raised platforms in the boss arena to jump onto & dodge flame sweeps
            Platform3D(-10f, 2.5f, -92f, 6.5f, 0.8f, 6.5f),
            Platform3D(10f, 2.5f, -92f, 6.5f, 0.8f, 6.5f),
            Platform3D(0f, 3.2f, -106f, 7.5f, 0.8f, 6.5f)
        )

        val hazards = listOf(
            Hazard3D(0f, -1.8f, -66f, 30f, 16f, HazardKind.LAVA_POOL, damage = 24)
        )

        val scenery = listOf(
            SceneryProp3D(-7f, 0f, -10f, 1.3f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(7f, 0f, -10f, 1.3f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(-7f, 0f, -28f, 1.3f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(7f, 0f, -28f, 1.3f, SceneryKind.CITADEL_PILLAR),
            // Arena perimeter pillars & torches
            SceneryProp3D(-15f, 0f, -80f, 1.7f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(15f, 0f, -80f, 1.7f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(-15f, 0f, -112f, 1.7f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(15f, 0f, -112f, 1.7f, SceneryKind.CITADEL_PILLAR),
            SceneryProp3D(-12f, 0f, -80f, 1.1f, SceneryKind.TORCH),
            SceneryProp3D(12f, 0f, -80f, 1.1f, SceneryKind.TORCH),
            SceneryProp3D(-12f, 0f, -112f, 1.1f, SceneryKind.TORCH),
            SceneryProp3D(12f, 0f, -112f, 1.1f, SceneryKind.TORCH)
        )

        val enemies = listOf(
            makeEnemy(201, EnemyType.GOBLIN_SHOOTER, -4f, 0f, -18f, patrolRadius = 4f),
            makeEnemy(202, EnemyType.CRUSHER_GOLEM, 3.5f, 0f, -26f, patrolRadius = 5f),
            makeEnemy(203, EnemyType.FIRE_IMP, 0f, 3.6f, -38f, patrolRadius = 5f),
            makeEnemy(204, EnemyType.MAGMA_SALAMANDER, 0f, 1.0f, -48f, patrolRadius = 4.5f)
        )

        val pickups = listOf(
            Pickup3D(201, -5f, 3.5f, -24f, PickupKind.DRAGON_GEM),
            Pickup3D(202, 5f, 3.9f, -38f, PickupKind.FURY_CRYSTAL),
            Pickup3D(203, 0f, 1.7f, -52f, PickupKind.HEART_MEAT),
            Pickup3D(204, -10f, 3.2f, -92f, PickupKind.HEART_MEAT),
            Pickup3D(205, 10f, 3.2f, -92f, PickupKind.FURY_CRYSTAL),
            Pickup3D(206, 0f, 3.9f, -106f, PickupKind.HEART_MEAT)
        )

        return LevelConfig(
            levelNumber = 3,
            title = "Nivel 3: Ciudadela del Abismo",
            subtitle = "Cruza la fortaleza en 3D y derrota a Malakor.",
            theme = LevelTheme.DARK_CITADEL,
            minX = -17f,
            maxX = 17f,
            minZ = -117f,
            maxZ = 6f,
            spawnX = 0f,
            spawnY = 0.2f,
            spawnZ = 0f,
            bossArenaCenterZ = -96f,
            bossArenaRadius = 17f,
            platforms = platforms,
            hazards = hazards,
            scenery = scenery,
            initialEnemies = enemies,
            initialPickups = pickups,
            hasBoss = true
        )
    }
}
