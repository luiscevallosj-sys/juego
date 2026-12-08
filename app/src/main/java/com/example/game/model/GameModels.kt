package com.example.game.model

import androidx.compose.runtime.Immutable

enum class GamePhase {
    MENU,
    LEVEL_SELECT,
    PLAYING,
    PAUSED,
    LEVEL_CLEAR,
    VICTORY,
    GAME_OVER
}

enum class LevelTheme {
    ASHEN_WOODS,     // 1. Bosque Cenicero (Hojas)
    SHADOW_REFUGE,   // 2. Refugio Umbrío (Oscuridad / Cosas negras)
    ABYSS_CITADEL,   // 3. Ciudadela del Abismo (Fuego)
    FROST_PEAKS,     // 4. Cumbres de Hielo (Hielo)
    STORM_TEMPLE     // 5. Templo de la Tormenta (Eléctrico / Aire)
}

enum class BossElement {
    FOREST_LEAVES,
    SHADOW_DARKNESS,
    FIRE_INFERNO,
    ICE_FROST,
    STORM_LIGHTNING_WIND
}

enum class EnemyType {
    GOBLIN_SHOOTER,   // Patrols, jumps, shoots bolts in 3D
    CRUSHER_GOLEM,    // Leaps high and slams down with 3D shockwave ring
    FIRE_IMP,         // Flies in 3D and breathes/throws fire
    MAGMA_SALAMANDER  // Agile leaper spraying spread fireballs
}

enum class BossAction {
    IDLE,
    STALKING,
    SHOOTING_VOLLEY,
    FLAME_SWEEP_WINDUP,
    FLAME_SWEEP,
    JUMP_CRUSH_ASCEND,
    JUMP_CRUSH_SLAM,
    CHARGE_DASH
}

enum class ProjectileOwner {
    PLAYER,
    ENEMY,
    BOSS
}

enum class ProjectileKind {
    DRAGON_FIREBALL,
    GOBLIN_BOLT,
    IMP_FIRE,
    SALAMANDER_EMBER,
    BOSS_LEAF_BLADE,
    BOSS_DARK_ORB,
    BOSS_FIRE_ORB,
    BOSS_ICE_SHARD,
    BOSS_LIGHTNING_BOLT,
    BOSS_WIND_GUST
}

enum class PickupKind {
    HEART_MEAT,
    DRAGON_GEM,
    FURY_CRYSTAL
}

enum class HazardKind {
    SPIKES,
    LAVA_POOL,
    SWAMP_WATER
}

enum class SceneryKind {
    ASHEN_TREE,
    FOREST_ROCK,
    GLOW_MUSHROOM,
    FOREST_HILL,
    FALLEN_LOG,
    SHADOW_MONOLITH,
    OBSIDIAN_SPIRE,
    ICE_CRYSTAL,
    STORM_OBELISK,
    TORCH,
    BOSS_GATE
}

@Immutable
data class Platform3D(
    val x: Float,
    val topY: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val isLogBridge: Boolean = false
)

@Immutable
data class Hazard3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val kind: HazardKind,
    val damage: Int = 18
)

@Immutable
data class SceneryProp3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val kind: SceneryKind
)

@Immutable
data class Pickup3D(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val kind: PickupKind,
    val bobOffset: Float = 0f
)

@Immutable
data class DragonState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val yawDeg: Float = 0f,
    val radius: Float = 0.85f,
    val height: Float = 1.4f,
    val hp: Int = 120,
    val maxHp: Int = 120,
    val fireEnergy: Float = 100f,
    val maxFireEnergy: Float = 100f,
    val onGround: Boolean = false,
    val jumpsRemaining: Int = 2,
    val isCrushing: Boolean = false,
    val isBreathingFire: Boolean = false,
    val shootCooldown: Float = 0f,
    val invulnTimer: Float = 0f,
    val chillTimer: Float = 0f,
    val wingPhase: Float = 0f,
    val crushCooldown: Float = 0f,
    val jawOpen: Float = 0f
)

@Immutable
data class Enemy(
    val id: Int,
    val type: EnemyType,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val yawDeg: Float = 180f,
    val radius: Float,
    val height: Float,
    val hp: Int,
    val maxHp: Int,
    val homeX: Float,
    val homeZ: Float,
    val patrolRadius: Float,
    val onGround: Boolean = false,
    val actionTimer: Float = 1.2f,
    val attackAnimTimer: Float = 0f,
    val isJumpingCrush: Boolean = false,
    val isBreathingFire: Boolean = false,
    val hitFlashTimer: Float = 0f,
    val animPhase: Float = 0f,
    val baseY: Float = y
)

@Immutable
data class BossState(
    val name: String,
    val element: BossElement,
    val difficultyTier: Int,
    val active: Boolean = false,
    val defeated: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = -84f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val yawDeg: Float = 180f,
    val radius: Float = 2.0f,
    val height: Float = 3.2f,
    val hp: Int = 600,
    val maxHp: Int = 600,
    val onGround: Boolean = true,
    val action: BossAction = BossAction.IDLE,
    val actionTimer: Float = 1.2f,
    val hitFlashTimer: Float = 0f,
    val wingPhase: Float = 0f,
    val targetCrushX: Float = 0f,
    val targetCrushZ: Float = -84f,
    val sweepStartYaw: Float = 180f,
    val enraged: Boolean = false,
    val shotsRemainingInVolley: Int = 0,
    val volleyInterval: Float = 0f
)

@Immutable
data class Projectile3D(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val radius: Float,
    val damage: Int,
    val owner: ProjectileOwner,
    val kind: ProjectileKind,
    val life: Float = 2.8f
)

@Immutable
data class ShockwaveRing3D(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val currentRadius: Float,
    val maxRadius: Float,
    val expandSpeed: Float,
    val damage: Int,
    val fromPlayer: Boolean,
    val life: Float = 0.75f,
    val colorArgb: Long = 0xFFFF8C24,
    val hitPlayerAlready: Boolean = false,
    val hitEnemyIds: Set<Int> = emptySet()
)

@Immutable
data class Particle3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val colorArgb: Long
)

@Immutable
data class FloatingText3D(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val text: String,
    val colorArgb: Long,
    val life: Float = 0.9f
)

@Immutable
data class Camera3DState(
    val eyeX: Float = 0f,
    val eyeY: Float = 6.5f,
    val eyeZ: Float = 11f,
    val targetX: Float = 0f,
    val targetY: Float = 1.8f,
    val targetZ: Float = -4f,
    val orbitYawDeg: Float = 0f
)

@Immutable
data class LevelSummary(
    val levelNumber: Int,
    val title: String,
    val bossName: String,
    val elementLabel: String,
    val difficulty: Int,
    val theme: LevelTheme,
    val bossElement: BossElement
)

@Immutable
data class LevelConfig(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val theme: LevelTheme,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val spawnX: Float = 0f,
    val spawnY: Float = 0.2f,
    val spawnZ: Float = 0f,
    val bossGateZ: Float = -210f,
    val gateKillsRequired: Int = 8,
    val bossArenaCenterZ: Float,
    val bossArenaRadius: Float = 20f,
    val bossName: String,
    val bossElement: BossElement,
    val bossMaxHp: Int,
    val difficultyTier: Int,
    val platforms: List<Platform3D>,
    val hazards: List<Hazard3D>,
    val scenery: List<SceneryProp3D>,
    val initialEnemies: List<Enemy>,
    val initialPickups: List<Pickup3D>
)

data class GameInputs(
    val moveX: Float = 0f,
    val moveForward: Float = 0f,
    val breatheFire: Boolean = false
)

@Immutable
data class GameUiState(
    val phase: GamePhase = GamePhase.MENU,
    val currentLevel: Int = 1,
    val completedLevels: Set<Int> = emptySet(),
    val levelTitle: String = "Bosque Perdido",
    val levelTheme: LevelTheme = LevelTheme.ASHEN_WOODS,
    val score: Int = 0,
    val bestScore: Int = 0,
    val enemiesDefeated: Int = 0,
    val bossGateZ: Float = -210f,
    val gateKillsRequired: Int = 8,
    val gateUnlocked: Boolean = false,
    val soundEnabled: Boolean = true,
    val screenShake: Float = 0f,
    val introTime: Float = 0f,
    val camera: Camera3DState = Camera3DState(),
    val dragon: DragonState = DragonState(),
    val platforms: List<Platform3D> = emptyList(),
    val hazards: List<Hazard3D> = emptyList(),
    val scenery: List<SceneryProp3D> = emptyList(),
    val enemies: List<Enemy> = emptyList(),
    val pickups: List<Pickup3D> = emptyList(),
    val projectiles: List<Projectile3D> = emptyList(),
    val shockwaves: List<ShockwaveRing3D> = emptyList(),
    val particles: List<Particle3D> = emptyList(),
    val floatingTexts: List<FloatingText3D> = emptyList(),
    val boss: BossState? = null,
    val bannerMessage: String? = null,
    val bannerTimer: Float = 0f
)
