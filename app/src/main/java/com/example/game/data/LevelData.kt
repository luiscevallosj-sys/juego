package com.example.game.data

import com.example.game.model.BossElement
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.Hazard3D
import com.example.game.model.HazardKind
import com.example.game.model.LevelConfig
import com.example.game.model.LevelSummary
import com.example.game.model.LevelTheme
import com.example.game.model.Pickup3D
import com.example.game.model.PickupKind
import com.example.game.model.Platform3D
import com.example.game.model.SceneryKind
import com.example.game.model.SceneryProp3D

object LevelData {

    val allLevelSummaries: List<LevelSummary> = listOf(
        LevelSummary(
            levelNumber = 1,
            title = "Bosque Perdido",
            bossName = "Silvanus",
            elementLabel = "Hojas Cortantes",
            difficulty = 1,
            theme = LevelTheme.ASHEN_WOODS,
            bossElement = BossElement.FOREST_LEAVES
        ),
        LevelSummary(
            levelNumber = 2,
            title = "Refugio Umbrío",
            bossName = "Noctis",
            elementLabel = "Oscuridad",
            difficulty = 2,
            theme = LevelTheme.SHADOW_REFUGE,
            bossElement = BossElement.SHADOW_DARKNESS
        ),
        LevelSummary(
            levelNumber = 3,
            title = "Ciudadela del Abismo",
            bossName = "Malakor",
            elementLabel = "Fuego Infernal",
            difficulty = 3,
            theme = LevelTheme.ABYSS_CITADEL,
            bossElement = BossElement.FIRE_INFERNO
        ),
        LevelSummary(
            levelNumber = 4,
            title = "Cumbres de Hielo",
            bossName = "Glacius",
            elementLabel = "Hielo Glacial",
            difficulty = 4,
            theme = LevelTheme.FROST_PEAKS,
            bossElement = BossElement.ICE_FROST
        ),
        LevelSummary(
            levelNumber = 5,
            title = "Templo de la Tormenta",
            bossName = "Tempestas",
            elementLabel = "Rayo y Aire",
            difficulty = 5,
            theme = LevelTheme.STORM_TEMPLE,
            bossElement = BossElement.STORM_LIGHTNING_WIND
        )
    )

    fun getLevel(levelNumber: Int): LevelConfig {
        return when (levelNumber) {
            1 -> level1Forest()
            2 -> level2ShadowRefuge()
            3 -> level3AbyssCitadel()
            4 -> level4FrostPeaks()
            else -> level5StormTemple()
        }
    }

    private fun makeEnemy(
        id: Int,
        type: EnemyType,
        x: Float,
        y: Float,
        z: Float,
        patrolRadius: Float = 6.5f,
        hpMult: Float = 1f
    ): Enemy {
        fun scaleHp(base: Int): Int = (base * hpMult).toInt()
        return when (type) {
            EnemyType.GOBLIN_SHOOTER -> {
                val hp = scaleHp(75)
                Enemy(
                    id = id, type = type, x = x, y = y, z = z,
                    radius = 0.72f, height = 1.45f, hp = hp, maxHp = hp,
                    homeX = x, homeZ = z, patrolRadius = patrolRadius,
                    actionTimer = 1.0f + (id % 3) * 0.35f, baseY = y
                )
            }
            EnemyType.CRUSHER_GOLEM -> {
                val hp = scaleHp(155)
                Enemy(
                    id = id, type = type, x = x, y = y, z = z,
                    radius = 1.08f, height = 2.0f, hp = hp, maxHp = hp,
                    homeX = x, homeZ = z, patrolRadius = patrolRadius,
                    actionTimer = 1.45f, baseY = y
                )
            }
            EnemyType.FIRE_IMP -> {
                val hp = scaleHp(88)
                Enemy(
                    id = id, type = type, x = x, y = y, z = z,
                    radius = 0.78f, height = 1.35f, hp = hp, maxHp = hp,
                    homeX = x, homeZ = z, patrolRadius = patrolRadius,
                    actionTimer = 1.3f, baseY = y
                )
            }
            EnemyType.MAGMA_SALAMANDER -> {
                val hp = scaleHp(115)
                Enemy(
                    id = id, type = type, x = x, y = y, z = z,
                    radius = 0.86f, height = 1.15f, hp = hp, maxHp = hp,
                    homeX = x, homeZ = z, patrolRadius = patrolRadius,
                    actionTimer = 1.15f, baseY = y
                )
            }
        }
    }

    private fun level1Forest(): LevelConfig {
        val platforms = listOf(
            // Wide, extensive continuous Lost Forest valley (48u wide x 284u long!)
            Platform3D(0f, 0f, -130f, 48f, 4f, 284f),
            // Fallen log bridges across the 4 swamp lagoons (troncos sobre el pantano)
            Platform3D(-1.5f, 0.55f, -35f, 2.8f, 0.6f, 8.2f, isLogBridge = true),
            Platform3D(3.2f, 0.55f, -41f, 2.8f, 0.6f, 7.6f, isLogBridge = true),
            Platform3D(-1.2f, 0.55f, -83f, 2.8f, 0.6f, 8.5f, isLogBridge = true),
            Platform3D(2.8f, 0.55f, -90f, 2.8f, 0.6f, 7.8f, isLogBridge = true),
            Platform3D(-2.0f, 0.55f, -135f, 2.8f, 0.6f, 8.5f, isLogBridge = true),
            Platform3D(2.4f, 0.55f, -142f, 2.8f, 0.6f, 8.0f, isLogBridge = true),
            Platform3D(0.0f, 0.55f, -184f, 3.0f, 0.6f, 9.0f, isLogBridge = true),
            // Elevated mossy rock plateaus along side glades & boss arena
            Platform3D(-12f, 2.0f, -20f, 7.5f, 2.0f, 7.5f),
            Platform3D(12f, 2.4f, -62f, 7.5f, 2.4f, 7.5f),
            Platform3D(-13f, 2.4f, -110f, 8.0f, 2.4f, 8.0f),
            Platform3D(13f, 2.6f, -162f, 8.0f, 2.6f, 8.0f),
            Platform3D(-12f, 2.2f, -234f, 7.0f, 2.2f, 7.0f),
            Platform3D(12f, 2.2f, -234f, 7.0f, 2.2f, 7.0f),
            Platform3D(0f, 3.0f, -252f, 8.5f, 3.0f, 7.0f)
        )
        val hazards = listOf(
            Hazard3D(0f, 0.02f, -38f, 15.0f, 10.5f, HazardKind.SWAMP_WATER, damage = 8),
            Hazard3D(0.5f, 0.02f, -86f, 16.0f, 11.0f, HazardKind.SWAMP_WATER, damage = 8),
            Hazard3D(0f, 0.02f, -138f, 16.0f, 11.0f, HazardKind.SWAMP_WATER, damage = 8),
            Hazard3D(0f, 0.02f, -184f, 16.0f, 10.5f, HazardKind.SWAMP_WATER, damage = 8)
        )
        val scenery = buildList {
            // Trees, rocks, and mushrooms distributed across the entire 260u forest
            val zBands = listOf(-8f, -24f, -48f, -68f, -98f, -118f, -150f, -170f, -196f, -222f, -254f)
            for ((idx, bz) in zBands.withIndex()) {
                val xOff = if (idx % 2 == 0) 14f else 17f
                add(SceneryProp3D(-xOff, 0f, bz, 1.45f + (idx % 3) * 0.15f, SceneryKind.ASHEN_TREE))
                add(SceneryProp3D(xOff, 0f, bz - 4f, 1.55f + ((idx + 1) % 3) * 0.12f, SceneryKind.ASHEN_TREE))
                if (idx < zBands.size - 2) {
                    val side = if (idx % 2 == 0) -8.5f else 8.5f
                    add(SceneryProp3D(side, 0f, bz - 6f, 1.25f, SceneryKind.FOREST_ROCK))
                    add(SceneryProp3D(-side * 0.85f, 0f, bz - 10f, 1.05f, SceneryKind.GLOW_MUSHROOM))
                }
            }
            add(SceneryProp3D(-6.5f, 0.25f, -39f, 1.1f, SceneryKind.FALLEN_LOG))
            add(SceneryProp3D(7.2f, 0.25f, -88f, 1.0f, SceneryKind.FALLEN_LOG))
            add(SceneryProp3D(-7.0f, 0.25f, -140f, 1.1f, SceneryKind.FALLEN_LOG))
            // Surrounding hills (montes) along both flanks and far horizon
            for (hz in listOf(-25f, -65f, -105f, -145f, -185f, -230f)) {
                add(SceneryProp3D(-27f, -0.5f, hz, 1.6f, SceneryKind.FOREST_HILL))
                add(SceneryProp3D(27f, -0.5f, hz - 8f, 1.65f, SceneryKind.FOREST_HILL))
            }
            add(SceneryProp3D(0f, -0.5f, -274f, 2.5f, SceneryKind.FOREST_HILL))
            // Sealed Boss Gate at z = -210
            add(SceneryProp3D(0f, 0f, -210f, 1.35f, SceneryKind.BOSS_GATE))
        }
        val enemies = listOf(
            makeEnemy(1, EnemyType.GOBLIN_SHOOTER, -5f, 0f, -16f),
            makeEnemy(2, EnemyType.GOBLIN_SHOOTER, 6f, 0f, -24f),
            makeEnemy(3, EnemyType.CRUSHER_GOLEM, -3f, 0f, -54f),
            makeEnemy(4, EnemyType.FIRE_IMP, 12f, 4.4f, -62f, patrolRadius = 5f),
            makeEnemy(5, EnemyType.GOBLIN_SHOOTER, -6f, 0f, -102f),
            makeEnemy(6, EnemyType.CRUSHER_GOLEM, 5f, 0f, -114f),
            makeEnemy(7, EnemyType.MAGMA_SALAMANDER, 0f, 0f, -124f),
            makeEnemy(8, EnemyType.FIRE_IMP, -4f, 2.8f, -155f, patrolRadius = 6f),
            makeEnemy(9, EnemyType.CRUSHER_GOLEM, 6f, 0f, -168f),
            makeEnemy(10, EnemyType.GOBLIN_SHOOTER, -2f, 0f, -198f)
        )
        val pickups = listOf(
            Pickup3D(1, -12f, 2.8f, -20f, PickupKind.DRAGON_GEM),
            Pickup3D(2, -1.5f, 1.3f, -35f, PickupKind.HEART_MEAT),
            Pickup3D(3, 12f, 3.2f, -62f, PickupKind.FURY_CRYSTAL),
            Pickup3D(4, -1.2f, 1.3f, -83f, PickupKind.DRAGON_GEM),
            Pickup3D(5, -13f, 3.2f, -110f, PickupKind.HEART_MEAT),
            Pickup3D(6, -2.0f, 1.3f, -135f, PickupKind.FURY_CRYSTAL),
            Pickup3D(7, 13f, 3.4f, -162f, PickupKind.HEART_MEAT),
            Pickup3D(8, 0f, 1.3f, -184f, PickupKind.DRAGON_GEM),
            Pickup3D(9, 0f, 0.9f, -204f, PickupKind.HEART_MEAT),
            Pickup3D(10, -12f, 3.0f, -234f, PickupKind.HEART_MEAT),
            Pickup3D(11, 12f, 3.0f, -234f, PickupKind.FURY_CRYSTAL)
        )
        return LevelConfig(
            levelNumber = 1,
            title = "Nivel 1: Bosque Perdido",
            subtitle = "Derrota 8 monstruos para abrir la puerta y vencer a Silvanus.",
            theme = LevelTheme.ASHEN_WOODS,
            minX = -22f, maxX = 22f, minZ = -266f, maxZ = 8f,
            bossGateZ = -210f,
            gateKillsRequired = 8,
            bossArenaCenterZ = -238f, bossArenaRadius = 20f,
            bossName = "Silvanus, Guardián del Bosque",
            bossElement = BossElement.FOREST_LEAVES,
            bossMaxHp = 600,
            difficultyTier = 1,
            platforms = platforms, hazards = hazards, scenery = scenery,
            initialEnemies = enemies, initialPickups = pickups
        )
    }

    private fun level2ShadowRefuge(): LevelConfig {
        val platforms = listOf(
            // Wide Shadow Courtyard 1
            Platform3D(0f, 0f, -24f, 40f, 4f, 64f),
            // Dual wide abyss bridges + center island
            Platform3D(-10f, 0.6f, -74f, 13f, 3.5f, 34f),
            Platform3D(10f, 0.6f, -74f, 13f, 3.5f, 34f),
            Platform3D(0f, 1.2f, -112f, 40f, 4f, 42f),
            // Shadow causeway to Gate
            Platform3D(-7f, 1.6f, -154f, 16f, 3.5f, 42f),
            Platform3D(7f, 1.8f, -172f, 16f, 3.5f, 34f),
            Platform3D(0f, 0.4f, -198f, 38f, 4f, 28f),
            // Vast Shadow Boss Arena centered at z = -240
            Platform3D(0f, 0f, -240f, 44f, 4f, 58f),
            Platform3D(-12f, 2.8f, -234f, 7.5f, 0.9f, 7.5f),
            Platform3D(12f, 2.8f, -234f, 7.5f, 0.9f, 7.5f),
            Platform3D(0f, 3.6f, -254f, 9f, 0.9f, 7f)
        )
        val hazards = listOf(
            Hazard3D(0f, 0.02f, -34f, 4.5f, 4.5f, HazardKind.SPIKES, damage = 16),
            Hazard3D(0f, -2.0f, -74f, 40f, 32f, HazardKind.LAVA_POOL, damage = 22),
            Hazard3D(0f, 1.22f, -116f, 4.5f, 4.5f, HazardKind.SPIKES, damage = 16),
            Hazard3D(0f, -2.0f, -162f, 40f, 46f, HazardKind.LAVA_POOL, damage = 22)
        )
        val scenery = buildList {
            for (sz in listOf(-12f, -44f, -74f, -104f, -132f, -164f, -196f, -224f, -258f)) {
                add(SceneryProp3D(-17f, 0f, sz, 1.55f, SceneryKind.SHADOW_MONOLITH))
                add(SceneryProp3D(17f, 0f, sz, 1.55f, SceneryKind.SHADOW_MONOLITH))
            }
            add(SceneryProp3D(0f, 0.4f, -210f, 1.35f, SceneryKind.BOSS_GATE))
        }
        val enemies = listOf(
            makeEnemy(101, EnemyType.GOBLIN_SHOOTER, -7f, 0f, -18f, hpMult = 1.15f),
            makeEnemy(102, EnemyType.CRUSHER_GOLEM, 7f, 0f, -28f, hpMult = 1.15f),
            makeEnemy(103, EnemyType.FIRE_IMP, -10f, 3.0f, -70f, hpMult = 1.15f),
            makeEnemy(104, EnemyType.MAGMA_SALAMANDER, 10f, 0.6f, -78f, hpMult = 1.15f),
            makeEnemy(105, EnemyType.CRUSHER_GOLEM, -6f, 1.2f, -106f, hpMult = 1.15f),
            makeEnemy(106, EnemyType.GOBLIN_SHOOTER, 8f, 1.2f, -118f, hpMult = 1.15f),
            makeEnemy(107, EnemyType.MAGMA_SALAMANDER, -7f, 1.6f, -148f, hpMult = 1.15f),
            makeEnemy(108, EnemyType.FIRE_IMP, 0f, 4.0f, -162f, hpMult = 1.15f),
            makeEnemy(109, EnemyType.CRUSHER_GOLEM, 7f, 1.8f, -172f, hpMult = 1.15f),
            makeEnemy(110, EnemyType.GOBLIN_SHOOTER, -6f, 0.4f, -194f, hpMult = 1.15f),
            makeEnemy(111, EnemyType.MAGMA_SALAMANDER, 6f, 0.4f, -200f, hpMult = 1.15f)
        )
        val pickups = listOf(
            Pickup3D(101, 0f, 0.8f, -45f, PickupKind.DRAGON_GEM),
            Pickup3D(102, -10f, 1.4f, -74f, PickupKind.HEART_MEAT),
            Pickup3D(103, 10f, 1.4f, -74f, PickupKind.FURY_CRYSTAL),
            Pickup3D(104, 0f, 2.0f, -112f, PickupKind.HEART_MEAT),
            Pickup3D(105, -7f, 2.4f, -154f, PickupKind.DRAGON_GEM),
            Pickup3D(106, 7f, 2.6f, -172f, PickupKind.FURY_CRYSTAL),
            Pickup3D(107, 0f, 1.2f, -202f, PickupKind.HEART_MEAT),
            Pickup3D(108, -12f, 3.5f, -234f, PickupKind.HEART_MEAT),
            Pickup3D(109, 12f, 3.5f, -234f, PickupKind.FURY_CRYSTAL),
            Pickup3D(110, 0f, 4.3f, -254f, PickupKind.HEART_MEAT)
        )
        return LevelConfig(
            levelNumber = 2,
            title = "Nivel 2: Refugio Umbrío",
            subtitle = "Derrota 9 monstruos entre las sombras y vence a Noctis.",
            theme = LevelTheme.SHADOW_REFUGE,
            minX = -20f, maxX = 20f, minZ = -268f, maxZ = 8f,
            bossGateZ = -210f,
            gateKillsRequired = 9,
            bossArenaCenterZ = -240f, bossArenaRadius = 20f,
            bossName = "Noctis, Señor de las Sombras",
            bossElement = BossElement.SHADOW_DARKNESS,
            bossMaxHp = 780,
            difficultyTier = 2,
            platforms = platforms, hazards = hazards, scenery = scenery,
            initialEnemies = enemies, initialPickups = pickups
        )
    }

    private fun level3AbyssCitadel(): LevelConfig {
        val platforms = listOf(
            Platform3D(0f, 0f, -26f, 40f, 4f, 68f),
            Platform3D(0f, 1.0f, -84f, 28f, 3.5f, 44f),
            Platform3D(-10f, 2.2f, -134f, 14f, 3f, 40f),
            Platform3D(10f, 2.2f, -148f, 14f, 3f, 40f),
            Platform3D(0f, 0.8f, -194f, 38f, 4f, 42f),
            // Vast Volcanic Citadel Boss Arena centered at z = -244
            Platform3D(0f, 0f, -244f, 44f, 4f, 58f),
            Platform3D(-13f, 2.8f, -238f, 7.5f, 0.9f, 7.5f),
            Platform3D(13f, 2.8f, -238f, 7.5f, 0.9f, 7.5f),
            Platform3D(0f, 3.6f, -258f, 9f, 0.9f, 7f)
        )
        val hazards = listOf(
            Hazard3D(0f, -2.0f, -60f, 42f, 14f, HazardKind.LAVA_POOL, damage = 24),
            Hazard3D(0f, -2.0f, -114f, 42f, 18f, HazardKind.LAVA_POOL, damage = 24),
            Hazard3D(0f, -2.0f, -172f, 42f, 14f, HazardKind.LAVA_POOL, damage = 24)
        )
        val scenery = buildList {
            for (sz in listOf(-10f, -44f, -84f, -134f, -184f, -226f, -260f)) {
                add(SceneryProp3D(-17.5f, 0f, sz, 1.6f, SceneryKind.OBSIDIAN_SPIRE))
                add(SceneryProp3D(17.5f, 0f, sz, 1.6f, SceneryKind.OBSIDIAN_SPIRE))
            }
            for (tz in listOf(-24f, -84f, -194f, -258f)) {
                add(SceneryProp3D(-14f, 0f, tz, 1.2f, SceneryKind.TORCH))
                add(SceneryProp3D(14f, 0f, tz, 1.2f, SceneryKind.TORCH))
            }
            add(SceneryProp3D(0f, 0.8f, -214f, 1.4f, SceneryKind.BOSS_GATE))
        }
        val enemies = listOf(
            makeEnemy(201, EnemyType.MAGMA_SALAMANDER, -8f, 0f, -18f, hpMult = 1.28f),
            makeEnemy(202, EnemyType.CRUSHER_GOLEM, 8f, 0f, -32f, hpMult = 1.28f),
            makeEnemy(203, EnemyType.FIRE_IMP, 0f, 3.0f, -48f, hpMult = 1.28f),
            makeEnemy(204, EnemyType.GOBLIN_SHOOTER, -6f, 1.0f, -76f, hpMult = 1.28f),
            makeEnemy(205, EnemyType.MAGMA_SALAMANDER, 6f, 1.0f, -92f, hpMult = 1.28f),
            makeEnemy(206, EnemyType.CRUSHER_GOLEM, -10f, 2.2f, -126f, hpMult = 1.28f),
            makeEnemy(207, EnemyType.FIRE_IMP, -10f, 4.5f, -142f, hpMult = 1.28f),
            makeEnemy(208, EnemyType.MAGMA_SALAMANDER, 10f, 2.2f, -144f, hpMult = 1.28f),
            makeEnemy(209, EnemyType.CRUSHER_GOLEM, 10f, 2.2f, -158f, hpMult = 1.28f),
            makeEnemy(210, EnemyType.FIRE_IMP, 0f, 3.2f, -184f, hpMult = 1.28f),
            makeEnemy(211, EnemyType.MAGMA_SALAMANDER, -7f, 0.8f, -196f, hpMult = 1.28f),
            makeEnemy(212, EnemyType.CRUSHER_GOLEM, 7f, 0.8f, -202f, hpMult = 1.28f)
        )
        val pickups = listOf(
            Pickup3D(201, -10f, 0.9f, -26f, PickupKind.DRAGON_GEM),
            Pickup3D(202, 10f, 0.9f, -45f, PickupKind.HEART_MEAT),
            Pickup3D(203, 0f, 1.8f, -84f, PickupKind.FURY_CRYSTAL),
            Pickup3D(204, -10f, 3.0f, -134f, PickupKind.HEART_MEAT),
            Pickup3D(205, 10f, 3.0f, -148f, PickupKind.DRAGON_GEM),
            Pickup3D(206, 0f, 1.6f, -198f, PickupKind.HEART_MEAT),
            Pickup3D(207, -13f, 3.5f, -238f, PickupKind.HEART_MEAT),
            Pickup3D(208, 13f, 3.5f, -238f, PickupKind.FURY_CRYSTAL),
            Pickup3D(209, 0f, 4.3f, -258f, PickupKind.HEART_MEAT)
        )
        return LevelConfig(
            levelNumber = 3,
            title = "Nivel 3: Ciudadela del Abismo",
            subtitle = "Derrota 10 monstruos en el magma y vence a Malakor.",
            theme = LevelTheme.ABYSS_CITADEL,
            minX = -20f, maxX = 20f, minZ = -272f, maxZ = 8f,
            bossGateZ = -214f,
            gateKillsRequired = 10,
            bossArenaCenterZ = -244f, bossArenaRadius = 20f,
            bossName = "Malakor, Rey del Fuego",
            bossElement = BossElement.FIRE_INFERNO,
            bossMaxHp = 980,
            difficultyTier = 3,
            platforms = platforms, hazards = hazards, scenery = scenery,
            initialEnemies = enemies, initialPickups = pickups
        )
    }

    private fun level4FrostPeaks(): LevelConfig {
        val platforms = listOf(
            Platform3D(0f, 0f, -28f, 42f, 4f, 70f),
            Platform3D(-10f, 1.2f, -82f, 14f, 3f, 36f),
            Platform3D(10f, 1.8f, -96f, 14f, 3f, 36f),
            Platform3D(0f, 1.4f, -140f, 40f, 4f, 46f),
            Platform3D(0f, 0.8f, -192f, 36f, 4f, 48f),
            // Frost Boss Arena centered at z = -246
            Platform3D(0f, 0f, -246f, 44f, 4f, 58f),
            Platform3D(-13f, 2.8f, -240f, 7.5f, 0.9f, 7.5f),
            Platform3D(13f, 2.8f, -240f, 7.5f, 0.9f, 7.5f),
            Platform3D(0f, 3.6f, -260f, 9f, 0.9f, 7f)
        )
        val hazards = listOf(
            Hazard3D(-7f, 0.02f, -24f, 3.5f, 3.5f, HazardKind.SPIKES, damage = 18),
            Hazard3D(7f, 0.02f, -38f, 3.5f, 3.5f, HazardKind.SPIKES, damage = 18),
            Hazard3D(0f, 1.42f, -142f, 4.5f, 4.5f, HazardKind.SPIKES, damage = 20),
            Hazard3D(-6f, 0.82f, -190f, 3.5f, 3.5f, HazardKind.SPIKES, damage = 20),
            Hazard3D(6f, 0.82f, -190f, 3.5f, 3.5f, HazardKind.SPIKES, damage = 20)
        )
        val scenery = buildList {
            for (sz in listOf(-10f, -44f, -84f, -130f, -172f, -228f, -262f)) {
                add(SceneryProp3D(-18f, 0f, sz, 1.7f, SceneryKind.ICE_CRYSTAL))
                add(SceneryProp3D(18f, 0f, sz, 1.7f, SceneryKind.ICE_CRYSTAL))
            }
            add(SceneryProp3D(0f, 0.8f, -216f, 1.4f, SceneryKind.BOSS_GATE))
        }
        val enemies = listOf(
            makeEnemy(301, EnemyType.GOBLIN_SHOOTER, -8f, 0f, -18f, hpMult = 1.4f),
            makeEnemy(302, EnemyType.CRUSHER_GOLEM, 8f, 0f, -30f, hpMult = 1.4f),
            makeEnemy(303, EnemyType.FIRE_IMP, 0f, 3.2f, -50f, hpMult = 1.4f),
            makeEnemy(304, EnemyType.CRUSHER_GOLEM, -10f, 1.2f, -78f, hpMult = 1.4f),
            makeEnemy(305, EnemyType.GOBLIN_SHOOTER, -10f, 1.2f, -92f, hpMult = 1.4f),
            makeEnemy(306, EnemyType.MAGMA_SALAMANDER, 10f, 1.8f, -92f, hpMult = 1.4f),
            makeEnemy(307, EnemyType.FIRE_IMP, 10f, 4.2f, -106f, hpMult = 1.4f),
            makeEnemy(308, EnemyType.CRUSHER_GOLEM, -8f, 1.4f, -132f, hpMult = 1.4f),
            makeEnemy(309, EnemyType.MAGMA_SALAMANDER, 8f, 1.4f, -148f, hpMult = 1.4f),
            makeEnemy(310, EnemyType.GOBLIN_SHOOTER, 0f, 1.4f, -156f, hpMult = 1.4f),
            makeEnemy(311, EnemyType.CRUSHER_GOLEM, -8f, 0.8f, -182f, hpMult = 1.4f),
            makeEnemy(312, EnemyType.FIRE_IMP, 0f, 3.5f, -196f, hpMult = 1.4f),
            makeEnemy(313, EnemyType.MAGMA_SALAMANDER, 8f, 0.8f, -204f, hpMult = 1.4f)
        )
        val pickups = listOf(
            Pickup3D(301, 0f, 0.9f, -40f, PickupKind.DRAGON_GEM),
            Pickup3D(302, -10f, 2.0f, -82f, PickupKind.HEART_MEAT),
            Pickup3D(303, 10f, 2.6f, -96f, PickupKind.FURY_CRYSTAL),
            Pickup3D(304, 0f, 2.2f, -140f, PickupKind.HEART_MEAT),
            Pickup3D(305, 0f, 1.6f, -192f, PickupKind.DRAGON_GEM),
            Pickup3D(306, -13f, 3.5f, -240f, PickupKind.HEART_MEAT),
            Pickup3D(307, 13f, 3.5f, -240f, PickupKind.FURY_CRYSTAL),
            Pickup3D(308, 0f, 4.3f, -260f, PickupKind.HEART_MEAT)
        )
        return LevelConfig(
            levelNumber = 4,
            title = "Nivel 4: Cumbres de Hielo",
            subtitle = "Derrota 11 monstruos en la ventisca y vence a Glacius.",
            theme = LevelTheme.FROST_PEAKS,
            minX = -20f, maxX = 20f, minZ = -274f, maxZ = 8f,
            bossGateZ = -216f,
            gateKillsRequired = 11,
            bossArenaCenterZ = -246f, bossArenaRadius = 20f,
            bossName = "Glacius, Titán de Hielo",
            bossElement = BossElement.ICE_FROST,
            bossMaxHp = 1160,
            difficultyTier = 4,
            platforms = platforms, hazards = hazards, scenery = scenery,
            initialEnemies = enemies, initialPickups = pickups
        )
    }

    private fun level5StormTemple(): LevelConfig {
        val platforms = listOf(
            Platform3D(0f, 0f, -28f, 42f, 4f, 70f),
            Platform3D(-11f, 1.2f, -84f, 15f, 3f, 40f),
            Platform3D(11f, 1.8f, -98f, 15f, 3f, 40f),
            Platform3D(0f, 1.4f, -144f, 42f, 4f, 48f),
            Platform3D(0f, 0.8f, -196f, 38f, 4f, 50f),
            // Grand Storm Final Arena centered at z = -252
            Platform3D(0f, 0f, -252f, 46f, 4f, 60f),
            Platform3D(-13.5f, 3.0f, -246f, 8f, 0.9f, 8f),
            Platform3D(13.5f, 3.0f, -246f, 8f, 0.9f, 8f),
            Platform3D(0f, 3.8f, -266f, 9.5f, 0.9f, 7.5f)
        )
        val hazards = listOf(
            Hazard3D(0f, 0.02f, -32f, 4.5f, 4.5f, HazardKind.SPIKES, damage = 20),
            Hazard3D(0f, 1.42f, -144f, 4.8f, 4.8f, HazardKind.SPIKES, damage = 22),
            Hazard3D(-8f, 0.82f, -196f, 3.8f, 3.8f, HazardKind.SPIKES, damage = 22),
            Hazard3D(8f, 0.82f, -196f, 3.8f, 3.8f, HazardKind.SPIKES, damage = 22)
        )
        val scenery = buildList {
            for (sz in listOf(-10f, -46f, -88f, -138f, -182f, -232f, -268f)) {
                add(SceneryProp3D(-18.5f, 0f, sz, 1.75f, SceneryKind.STORM_OBELISK))
                add(SceneryProp3D(18.5f, 0f, sz, 1.75f, SceneryKind.STORM_OBELISK))
            }
            add(SceneryProp3D(0f, 0.8f, -220f, 1.45f, SceneryKind.BOSS_GATE))
        }
        val enemies = listOf(
            makeEnemy(401, EnemyType.GOBLIN_SHOOTER, -8f, 0f, -18f, hpMult = 1.55f),
            makeEnemy(402, EnemyType.MAGMA_SALAMANDER, 8f, 0f, -26f, hpMult = 1.55f),
            makeEnemy(403, EnemyType.CRUSHER_GOLEM, 0f, 0f, -48f, hpMult = 1.55f),
            makeEnemy(404, EnemyType.FIRE_IMP, -11f, 3.8f, -80f, hpMult = 1.55f),
            makeEnemy(405, EnemyType.CRUSHER_GOLEM, -11f, 1.2f, -94f, hpMult = 1.55f),
            makeEnemy(406, EnemyType.MAGMA_SALAMANDER, 11f, 1.8f, -92f, hpMult = 1.55f),
            makeEnemy(407, EnemyType.GOBLIN_SHOOTER, 11f, 1.8f, -108f, hpMult = 1.55f),
            makeEnemy(408, EnemyType.CRUSHER_GOLEM, -9f, 1.4f, -136f, hpMult = 1.55f),
            makeEnemy(409, EnemyType.MAGMA_SALAMANDER, 9f, 1.4f, -148f, hpMult = 1.55f),
            makeEnemy(410, EnemyType.FIRE_IMP, 0f, 4.0f, -156f, hpMult = 1.55f),
            makeEnemy(411, EnemyType.GOBLIN_SHOOTER, -8f, 0.8f, -184f, hpMult = 1.55f),
            makeEnemy(412, EnemyType.CRUSHER_GOLEM, 8f, 0.8f, -190f, hpMult = 1.55f),
            makeEnemy(413, EnemyType.FIRE_IMP, 0f, 3.6f, -204f, hpMult = 1.55f),
            makeEnemy(414, EnemyType.MAGMA_SALAMANDER, 0f, 0.8f, -210f, hpMult = 1.55f)
        )
        val pickups = listOf(
            Pickup3D(401, 0f, 0.9f, -42f, PickupKind.DRAGON_GEM),
            Pickup3D(402, -11f, 2.0f, -84f, PickupKind.HEART_MEAT),
            Pickup3D(403, 11f, 2.6f, -98f, PickupKind.FURY_CRYSTAL),
            Pickup3D(404, 0f, 2.2f, -144f, PickupKind.HEART_MEAT),
            Pickup3D(405, 0f, 1.6f, -196f, PickupKind.FURY_CRYSTAL),
            Pickup3D(406, 0f, 1.6f, -214f, PickupKind.HEART_MEAT),
            Pickup3D(407, -13.5f, 3.7f, -246f, PickupKind.HEART_MEAT),
            Pickup3D(408, 13.5f, 3.7f, -246f, PickupKind.FURY_CRYSTAL),
            Pickup3D(409, 0f, 4.5f, -266f, PickupKind.HEART_MEAT)
        )
        return LevelConfig(
            levelNumber = 5,
            title = "Nivel 5: Templo de la Tormenta",
            subtitle = "Derrota 12 monstruos y conquista a Tempestas.",
            theme = LevelTheme.STORM_TEMPLE,
            minX = -21f, maxX = 21f, minZ = -280f, maxZ = 8f,
            bossGateZ = -220f,
            gateKillsRequired = 12,
            bossArenaCenterZ = -252f, bossArenaRadius = 21f,
            bossName = "Tempestas, Dragón del Rayo y Aire",
            bossElement = BossElement.STORM_LIGHTNING_WIND,
            bossMaxHp = 1420,
            difficultyTier = 5,
            platforms = platforms, hazards = hazards, scenery = scenery,
            initialEnemies = enemies, initialPickups = pickups
        )
    }
}
