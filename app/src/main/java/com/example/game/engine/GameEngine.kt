package com.example.game.engine

import com.example.game.audio.SoundEffects
import com.example.game.data.LevelData
import com.example.game.model.BossAction
import com.example.game.model.BossElement
import com.example.game.model.BossState
import com.example.game.model.Camera3DState
import com.example.game.model.DragonState
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.FloatingText3D
import com.example.game.model.GameInputs
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.HazardKind
import com.example.game.model.LevelConfig
import com.example.game.model.LevelTheme
import com.example.game.model.Particle3D
import com.example.game.model.Pickup3D
import com.example.game.model.PickupKind
import com.example.game.model.Platform3D
import com.example.game.model.Projectile3D
import com.example.game.model.ProjectileKind
import com.example.game.model.ProjectileOwner
import com.example.game.model.SceneryKind
import com.example.game.model.SceneryProp3D
import com.example.game.model.ShockwaveRing3D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(private val sfx: SoundEffects) {

    private var nextId = 1000
    private var flameTickTimer = 0f
    private var bossFlameTickTimer = 0f
    private var currentConfig: LevelConfig = LevelData.getLevel(1)

    private fun genId(): Int = ++nextId

    fun createIntroScene(bestScore: Int = 0, completedLevels: Set<Int> = emptySet(), soundEnabled: Boolean = true): GameUiState {
        val platforms = listOf(
            Platform3D(0f, -1.5f, 0f, 18f, 2.5f, 18f),
            Platform3D(-12f, 0.5f, -14f, 8f, 2f, 8f),
            Platform3D(12f, 1.2f, -12f, 8f, 2f, 8f),
            Platform3D(0f, -0.5f, -24f, 14f, 2.5f, 10f)
        )
        val scenery = listOf(
            SceneryProp3D(-12f, 0.5f, -14f, 1.3f, SceneryKind.OBSIDIAN_SPIRE),
            SceneryProp3D(12f, 1.2f, -12f, 1.4f, SceneryKind.ICE_CRYSTAL),
            SceneryProp3D(-6f, -1.5f, -5f, 1.1f, SceneryKind.TORCH),
            SceneryProp3D(6f, -1.5f, -5f, 1.1f, SceneryKind.TORCH),
            SceneryProp3D(0f, -0.5f, -24f, 1.3f, SceneryKind.BOSS_GATE)
        )
        val dragon = DragonState(x = 0f, y = 2.6f, z = -4f, yawDeg = -18f)
        return GameUiState(
            phase = GamePhase.MENU,
            bestScore = bestScore,
            completedLevels = completedLevels,
            soundEnabled = soundEnabled,
            levelTheme = LevelTheme.ABYSS_CITADEL,
            platforms = platforms,
            scenery = scenery,
            dragon = dragon,
            camera = Camera3DState(
                eyeX = 5.5f, eyeY = 4.6f, eyeZ = 6.5f,
                targetX = 0f, targetY = 2.5f, targetZ = -4f
            )
        )
    }

    fun stepIntroScene(state: GameUiState, rawDt: Float): GameUiState {
        val dt = rawDt.coerceIn(0.001f, 0.033f)
        val t = state.introTime + dt

        val dx = sin(t * 0.7f) * 3.4f
        val dy = 2.6f + sin(t * 1.6f) * 0.75f
        val dz = -4.5f + cos(t * 0.7f) * 2.2f
        val vx = cos(t * 0.7f) * 2.4f
        val vz = -sin(t * 0.7f) * 1.5f
        val yaw = Math.toDegrees(atan2(-vx.toDouble(), -vz.toDouble())).toFloat()

        val orbitAngle = t * 0.32f
        val eyeX = dx + sin(orbitAngle) * 7.8f
        val eyeZ = dz + cos(orbitAngle) * 7.8f
        val eyeY = dy + 1.8f + sin(t * 0.5f) * 0.4f

        val particles = state.particles.mapNotNull { p ->
            val nl = p.life - dt
            if (nl <= 0f) null
            else p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, z = p.z + p.vz * dt, life = nl)
        }.toMutableList()

        if (particles.size < 45 && Random.nextFloat() < 0.45f) {
            particles += Particle3D(
                x = dx + (Random.nextFloat() - 0.5f) * 14f,
                y = -0.5f + Random.nextFloat() * 3f,
                z = dz + (Random.nextFloat() - 0.5f) * 14f,
                vx = (Random.nextFloat() - 0.5f) * 0.8f,
                vy = 1.1f + Random.nextFloat() * 1.4f,
                vz = (Random.nextFloat() - 0.5f) * 0.8f,
                size = 0.16f + Random.nextFloat() * 0.15f,
                life = 2.2f,
                maxLife = 2.2f,
                colorArgb = if (Random.nextBoolean()) 0xFFFF7A1A else 0xFFFFC845
            )
        }

        return state.copy(
            introTime = t,
            dragon = state.dragon.copy(
                x = dx, y = dy, z = dz,
                yawDeg = yaw,
                wingPhase = t * 9.5f,
                jawOpen = if (sin(t * 2.2f) > 0.7f) 0.2f else 0f
            ),
            camera = state.camera.copy(
                eyeX = eyeX, eyeY = eyeY, eyeZ = eyeZ,
                targetX = dx, targetY = dy + 0.6f, targetZ = dz
            ),
            particles = particles
        )
    }

    fun startLevel(
        levelNumber: Int,
        prevScore: Int,
        soundEnabled: Boolean,
        bestScore: Int,
        completedLevels: Set<Int>
    ): GameUiState {
        val config = LevelData.getLevel(levelNumber)
        currentConfig = config
        flameTickTimer = 0f
        bossFlameTickTimer = 0f

        val boss = BossState(
            name = config.bossName,
            element = config.bossElement,
            difficultyTier = config.difficultyTier,
            active = false,
            defeated = false,
            x = 0f,
            y = 0f,
            z = config.bossArenaCenterZ - 8f,
            targetCrushZ = config.bossArenaCenterZ - 8f,
            yawDeg = 180f,
            hp = config.bossMaxHp,
            maxHp = config.bossMaxHp
        )

        val dragon = DragonState(
            x = config.spawnX,
            y = config.spawnY,
            z = config.spawnZ,
            yawDeg = 0f,
            hp = 120,
            maxHp = 120,
            fireEnergy = 100f
        )

        return GameUiState(
            phase = GamePhase.PLAYING,
            currentLevel = levelNumber,
            completedLevels = completedLevels,
            levelTitle = config.title,
            levelTheme = config.theme,
            score = prevScore,
            bestScore = max(bestScore, prevScore),
            bossGateZ = config.bossGateZ,
            gateKillsRequired = config.gateKillsRequired,
            gateUnlocked = false,
            soundEnabled = soundEnabled,
            camera = computeCamera(dragon, Camera3DState(), null, 1f),
            dragon = dragon,
            platforms = config.platforms,
            hazards = config.hazards,
            scenery = config.scenery,
            enemies = config.initialEnemies,
            pickups = config.initialPickups,
            boss = boss,
            bannerMessage = config.subtitle,
            bannerTimer = 3.2f
        )
    }

    fun triggerJump(state: GameUiState): GameUiState {
        if (state.phase != GamePhase.PLAYING) return state
        val d = state.dragon
        return when {
            d.onGround -> {
                sfx.playJump()
                val burst = spawnBurst(d.x, d.y + 0.1f, d.z, 8, 0xFFFFB74D)
                state.copy(
                    dragon = d.copy(vy = 13.8f, onGround = false, jumpsRemaining = 1, isCrushing = false),
                    particles = (state.particles + burst).takeLast(280)
                )
            }
            d.jumpsRemaining > 0 -> {
                sfx.playFlap()
                val burst = spawnBurst(d.x, d.y + 0.4f, d.z, 12, 0xFFFF7A1A)
                state.copy(
                    dragon = d.copy(vy = 12.2f, jumpsRemaining = d.jumpsRemaining - 1, isCrushing = false, wingPhase = 0f),
                    particles = (state.particles + burst).takeLast(280)
                )
            }
            else -> state
        }
    }

    fun triggerCrush(state: GameUiState): GameUiState {
        if (state.phase != GamePhase.PLAYING) return state
        val d = state.dragon
        if (d.onGround || d.isCrushing || d.crushCooldown > 0f) return state
        return state.copy(
            dragon = d.copy(isCrushing = true, vy = -26f, vx = d.vx * 0.35f, vz = d.vz * 0.35f, crushCooldown = 0.42f),
            particles = (state.particles + spawnBurst(d.x, d.y + 0.8f, d.z, 10, 0xFFFFD54F)).takeLast(280)
        )
    }

    fun triggerShoot(state: GameUiState): GameUiState {
        if (state.phase != GamePhase.PLAYING) return state
        val d = state.dragon
        if (d.shootCooldown > 0f) return state
        sfx.playFireball()

        val yawRad = Math.toRadians(d.yawDeg.toDouble())
        var dirX = -sin(yawRad).toFloat()
        var dirY = 0f
        var dirZ = -cos(yawRad).toFloat()

        var bestScore = Float.MAX_VALUE
        val candidates = mutableListOf<Triple<Float, Float, Float>>()
        for (e in state.enemies) candidates += Triple(e.x, e.y + e.height * 0.5f, e.z)
        state.boss?.takeIf { it.active && !it.defeated }?.let { b ->
            candidates += Triple(b.x, b.y + b.height * 0.5f, b.z)
        }
        for ((tx, ty, tz) in candidates) {
            val dx = tx - d.x
            val dy = ty - (d.y + d.height * 0.6f)
            val dz = tz - d.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist in 0.5f..22f) {
                val dot = (dx * dirX + dz * dirZ) / max(0.001f, hypot(dx, dz))
                if (dot > 0.45f && dist < bestScore) {
                    bestScore = dist
                    dirX = dx / dist
                    dirY = (dy / dist).coerceIn(-0.45f, 0.45f)
                    dirZ = dz / dist
                }
            }
        }

        val spawnX = d.x + dirX * 1.15f
        val spawnY = d.y + d.height * 0.6f
        val spawnZ = d.z + dirZ * 1.15f

        val proj = Projectile3D(
            id = genId(),
            x = spawnX, y = spawnY, z = spawnZ,
            vx = dirX * 22f, vy = dirY * 22f, vz = dirZ * 22f,
            radius = 0.42f, damage = 32,
            owner = ProjectileOwner.PLAYER, kind = ProjectileKind.DRAGON_FIREBALL
        )
        return state.copy(
            dragon = d.copy(shootCooldown = 0.22f, jawOpen = 0.24f),
            projectiles = state.projectiles + proj,
            particles = (state.particles + spawnBurst(spawnX, spawnY, spawnZ, 6, 0xFFFF8F00)).takeLast(280)
        )
    }

    fun orbitCamera(state: GameUiState, deltaDeg: Float): GameUiState {
        val nextOrbit = (state.camera.orbitYawDeg + deltaDeg).coerceIn(-75f, 75f)
        return state.copy(camera = state.camera.copy(orbitYawDeg = nextOrbit))
    }

    fun resetCameraOrbit(state: GameUiState): GameUiState {
        return state.copy(camera = state.camera.copy(orbitYawDeg = 0f))
    }

    fun step(state: GameUiState, inputs: GameInputs, rawDt: Float): GameUiState {
        if (state.phase != GamePhase.PLAYING) return state
        val dt = rawDt.coerceIn(0.001f, 0.033f)

        val particles = state.particles.mapNotNull { p ->
            val nl = p.life - dt
            if (nl <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt, y = p.y + p.vy * dt, z = p.z + p.vz * dt,
                vy = p.vy - 5.5f * dt, life = nl
            )
        }.toMutableList()

        val floatingTexts = state.floatingTexts.mapNotNull { ft ->
            val nl = ft.life - dt
            if (nl <= 0f) null else ft.copy(y = ft.y + 1.4f * dt, life = nl)
        }.toMutableList()

        var screenShake = max(0f, state.screenShake - dt * 2.2f)
        var score = state.score
        var enemiesDefeated = state.enemiesDefeated
        var bannerMessage = state.bannerMessage
        var bannerTimer = max(0f, state.bannerTimer - dt)
        if (bannerTimer <= 0f) bannerMessage = null

        // 1. Update Dragon
        var d = state.dragon
        val orbitRad = Math.toRadians(state.camera.orbitYawDeg.toDouble())
        val camFwdX = -sin(orbitRad).toFloat()
        val camFwdZ = -cos(orbitRad).toFloat()
        val camRightX = cos(orbitRad).toFloat()
        val camRightZ = -sin(orbitRad).toFloat()

        var wishX = inputs.moveX * camRightX + inputs.moveForward * camFwdX
        var wishZ = inputs.moveX * camRightZ + inputs.moveForward * camFwdZ
        val wishMag = hypot(wishX, wishZ)
        if (wishMag > 1f) {
            wishX /= wishMag
            wishZ /= wishMag
        }

        val chillMult = if (d.chillTimer > 0f) 0.65f else 1f
        val maxSpeed = 10.5f * chillMult
        val accel = if (d.onGround) 58f else 38f
        var newVx = moveToward(d.vx, wishX * maxSpeed, accel * dt)
        var newVz = moveToward(d.vz, wishZ * maxSpeed, accel * dt)

        val newYaw = if (wishMag > 0.12f) {
            val desiredYaw = Math.toDegrees(atan2(-wishX.toDouble(), -wishZ.toDouble())).toFloat()
            rotateTowardDeg(d.yawDeg, desiredYaw, 540f * dt)
        } else d.yawDeg

        val gravity = if (d.isCrushing) -52f else -31f
        var newVy = max(-34f, d.vy + gravity * dt)
        if (d.isCrushing) {
            newVx *= 0.92f
            newVz *= 0.92f
        }

        val prevY = d.y
        val arenaMaxZ = if (state.boss?.active == true) {
            currentConfig.bossGateZ - 1.5f
        } else currentConfig.maxZ

        var newX = (d.x + newVx * dt).coerceIn(currentConfig.minX, currentConfig.maxX)
        var newZ = (d.z + newVz * dt).coerceIn(currentConfig.minZ, arenaMaxZ)
        val gateBarrierZ = state.bossGateZ + 1.6f
        if (!state.gateUnlocked && newZ < gateBarrierZ) {
            newZ = gateBarrierZ
            if (inputs.moveForward > 0.1f) {
                val remainingKills = max(1, state.gateKillsRequired - enemiesDefeated)
                bannerMessage = "Puerta sellada: derrota $remainingKills monstruos"
                bannerTimer = 1.6f
            }
        }
        var newY = d.y + newVy * dt

        var onGround = false
        var landedFromCrush = false
        var landedTopY = 0f

        if (newVy <= 0f) {
            for (plat in state.platforms) {
                val halfW = plat.width * 0.5f
                val halfD = plat.depth * 0.5f
                val insideXZ = newX + d.radius * 0.65f > plat.x - halfW &&
                    newX - d.radius * 0.65f < plat.x + halfW &&
                    newZ + d.radius * 0.65f > plat.z - halfD &&
                    newZ - d.radius * 0.65f < plat.z + halfD

                if (insideXZ && prevY >= plat.topY - 0.45f && newY <= plat.topY) {
                    newY = plat.topY
                    newVy = 0f
                    onGround = true
                    landedTopY = plat.topY
                    if (d.isCrushing) landedFromCrush = true
                    break
                }
            }
        }

        val wantsFlame = inputs.breatheFire && d.fireEnergy > 3f
        val newFireEnergy = if (wantsFlame) max(0f, d.fireEnergy - 28f * dt) else min(d.maxFireEnergy, d.fireEnergy + 20f * dt)

        d = d.copy(
            x = newX, y = newY, z = newZ,
            vx = newVx, vy = newVy, vz = newVz,
            yawDeg = newYaw,
            onGround = onGround,
            jumpsRemaining = if (onGround) 2 else d.jumpsRemaining,
            isCrushing = if (landedFromCrush) false else d.isCrushing,
            isBreathingFire = wantsFlame,
            fireEnergy = newFireEnergy,
            shootCooldown = max(0f, d.shootCooldown - dt),
            invulnTimer = max(0f, d.invulnTimer - dt),
            chillTimer = max(0f, d.chillTimer - dt),
            crushCooldown = max(0f, d.crushCooldown - dt),
            jawOpen = if (wantsFlame) 0.25f else max(0f, d.jawOpen - dt),
            wingPhase = d.wingPhase + dt * (if (onGround) 4.5f else 11.5f)
        )

        val shockwaves = state.shockwaves.mapNotNull { sw ->
            val nl = sw.life - dt
            val nr = sw.currentRadius + sw.expandSpeed * dt
            if (nl <= 0f || nr > sw.maxRadius) null else sw.copy(currentRadius = nr, life = nl)
        }.toMutableList()

        if (landedFromCrush) {
            sfx.playCrushSlam()
            screenShake = max(screenShake, 0.85f)
            shockwaves += ShockwaveRing3D(
                id = genId(), x = d.x, y = landedTopY + 0.08f, z = d.z,
                currentRadius = 0.8f, maxRadius = 6.8f, expandSpeed = 12f,
                damage = 40, fromPlayer = true, life = 0.6f, colorArgb = 0xFFFFB300
            )
            particles += spawnBurst(d.x, landedTopY + 0.2f, d.z, 20, 0xFFFF9800)
        }

        val dYawRad = Math.toRadians(d.yawDeg.toDouble())
        val dDirX = -sin(dYawRad).toFloat()
        val dDirZ = -cos(dYawRad).toFloat()

        if (d.isBreathingFire) {
            val mouthX = d.x + dDirX * 1.15f
            val mouthY = d.y + d.height * 0.62f
            val mouthZ = d.z + dDirZ * 1.15f
            repeat(3) {
                val spd = 11f + Random.nextFloat() * 6f
                particles += Particle3D(
                    x = mouthX, y = mouthY + (Random.nextFloat() - 0.5f) * 0.25f, z = mouthZ,
                    vx = dDirX * spd + (Random.nextFloat() - 0.5f) * 4.5f,
                    vy = (Random.nextFloat() - 0.3f) * 2.2f,
                    vz = dDirZ * spd + (Random.nextFloat() - 0.5f) * 4.5f,
                    size = 0.26f + Random.nextFloat() * 0.2f,
                    life = 0.34f, maxLife = 0.34f,
                    colorArgb = if (Random.nextBoolean()) 0xFFFF6D00 else 0xFFFFD54F
                )
            }
        }

        val projectiles = state.projectiles.mapNotNull { pr ->
            val nl = pr.life - dt
            if (nl <= 0f) null
            else {
                val grav = if (pr.kind == ProjectileKind.SALAMANDER_EMBER) -9.5f * dt else 0f
                pr.copy(
                    x = pr.x + pr.vx * dt, y = pr.y + pr.vy * dt, z = pr.z + pr.vz * dt,
                    vy = pr.vy + grav, life = nl
                )
            }
        }.toMutableList()

        // 2. Update Enemies
        val updatedEnemies = mutableListOf<Enemy>()
        val spawnedPickups = state.pickups.toMutableList()

        for (rawEnemy in state.enemies) {
            var e = rawEnemy.copy(
                hitFlashTimer = max(0f, rawEnemy.hitFlashTimer - dt),
                attackAnimTimer = max(0f, rawEnemy.attackAnimTimer - dt),
                animPhase = rawEnemy.animPhase + dt * 6f
            )

            val dx = d.x - e.x
            val dz = d.z - e.z
            val distXZ = hypot(dx, dz)
            val inAggro = distXZ < 18.5f
            val dirToDragonX = if (distXZ > 0.01f) dx / distXZ else 0f
            val dirToDragonZ = if (distXZ > 0.01f) dz / distXZ else 1f
            val targetYaw = Math.toDegrees(atan2(-dirToDragonX.toDouble(), -dirToDragonZ.toDouble())).toFloat()

            when (e.type) {
                EnemyType.GOBLIN_SHOOTER -> {
                    val yaw = if (inAggro) targetYaw else Math.toDegrees(atan2(-e.vx.toDouble(), -e.vz.toDouble())).toFloat()
                    var evx = e.vx
                    var evz = e.vz
                    if (inAggro) {
                        when {
                            distXZ < 4.5f -> { evx = -dirToDragonX * 3.8f; evz = -dirToDragonZ * 3.8f }
                            distXZ > 9.5f -> { evx = dirToDragonX * 3.4f; evz = dirToDragonZ * 3.4f }
                            else -> { evx = 0f; evz = 0f }
                        }
                    } else {
                        val angle = e.animPhase * 0.25f
                        evx = cos(angle) * 2.5f
                        evz = sin(angle) * 2.5f
                    }
                    var evy = e.vy - 28f * dt
                    var timer = e.actionTimer - dt
                    if (inAggro && timer <= 0f) {
                        val sx = e.x + dirToDragonX * 0.9f
                        val sy = e.y + e.height * 0.65f
                        val sz = e.z + dirToDragonZ * 0.9f
                        val dy = (d.y + d.height * 0.5f) - sy
                        val dist3 = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
                        projectiles += Projectile3D(
                            id = genId(), x = sx, y = sy, z = sz,
                            vx = (dx / dist3) * 14f, vy = (dy / dist3) * 14f, vz = (dz / dist3) * 14f,
                            radius = 0.28f, damage = 14, owner = ProjectileOwner.ENEMY, kind = ProjectileKind.GOBLIN_BOLT
                        )
                        if (e.onGround && Random.nextFloat() < 0.45f) evy = 10.5f
                        timer = 1.65f
                    }
                    e = moveEnemy3D(e.copy(vx = evx, vy = evy, vz = evz, yawDeg = yaw, actionTimer = timer), state.platforms, dt, !inAggro)
                }

                EnemyType.CRUSHER_GOLEM -> {
                    val yaw = if (inAggro) targetYaw else e.yawDeg
                    var evx = if (e.isJumpingCrush) e.vx else if (inAggro) dirToDragonX * 2.8f else cos(e.animPhase * 0.2f) * 2.0f
                    var evz = if (e.isJumpingCrush) e.vz else if (inAggro) dirToDragonZ * 2.8f else sin(e.animPhase * 0.2f) * 2.0f
                    var evy = e.vy - (if (e.isJumpingCrush) 36f else 28f) * dt
                    var timer = e.actionTimer - dt
                    var crushing = e.isJumpingCrush

                    if (inAggro && e.onGround && !crushing && timer <= 0f && distXZ < 11f) {
                        evy = 14.5f; evx = dirToDragonX * 7.2f; evz = dirToDragonZ * 7.2f
                        crushing = true; timer = 2.5f
                    }
                    val wasOnGround = e.onGround
                    e = moveEnemy3D(e.copy(vx = evx, vy = evy, vz = evz, yawDeg = yaw, actionTimer = timer, isJumpingCrush = crushing), state.platforms, dt, !inAggro)
                    if (!wasOnGround && e.onGround && crushing) {
                        e = e.copy(isJumpingCrush = false, vx = 0f, vz = 0f)
                        screenShake = max(screenShake, 0.55f)
                        shockwaves += ShockwaveRing3D(
                            id = genId(), x = e.x, y = e.y + 0.08f, z = e.z,
                            currentRadius = 0.7f, maxRadius = 5.4f, expandSpeed = 9.5f,
                            damage = 18, fromPlayer = false, life = 0.55f, colorArgb = 0xFFFF5252
                        )
                        particles += spawnBurst(e.x, e.y + 0.2f, e.z, 12, 0xFFBDBDBD)
                    }
                }

                EnemyType.FIRE_IMP -> {
                    val yaw = if (inAggro) targetYaw else e.yawDeg
                    val hoverY = e.baseY + sin(e.animPhase * 0.7f) * 0.85f
                    var ex = e.x + (if (inAggro && distXZ > 4.5f) dirToDragonX * 3.4f else cos(e.animPhase * 0.3f) * 2.6f) * dt
                    var ez = e.z + (if (inAggro && distXZ > 4.5f) dirToDragonZ * 3.4f else sin(e.animPhase * 0.3f) * 2.6f) * dt
                    ex = ex.coerceIn(e.homeX - e.patrolRadius, e.homeX + e.patrolRadius)
                    ez = ez.coerceIn(e.homeZ - e.patrolRadius, e.homeZ + e.patrolRadius)

                    var timer = e.actionTimer - dt
                    var breathing = e.isBreathingFire
                    if (inAggro && timer <= 0f) {
                        breathing = !breathing
                        timer = if (breathing) 0.95f else 1.55f
                        if (breathing) {
                            val sx = ex + dirToDragonX * 0.9f
                            val sy = hoverY + 0.7f
                            val sz = ez + dirToDragonZ * 0.9f
                            val dy = (d.y + 0.7f) - sy
                            val dist3 = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
                            projectiles += Projectile3D(
                                id = genId(), x = sx, y = sy, z = sz,
                                vx = (dx / dist3) * 12.5f, vy = (dy / dist3) * 12.5f, vz = (dz / dist3) * 12.5f,
                                radius = 0.32f, damage = 15, owner = ProjectileOwner.ENEMY, kind = ProjectileKind.IMP_FIRE
                            )
                        }
                    }
                    if (breathing && inAggro) {
                        particles += Particle3D(
                            x = ex + dirToDragonX * 0.9f, y = hoverY + 0.65f, z = ez + dirToDragonZ * 0.9f,
                            vx = dirToDragonX * 8f + (Random.nextFloat() - 0.5f) * 2f, vy = -0.5f,
                            vz = dirToDragonZ * 8f + (Random.nextFloat() - 0.5f) * 2f,
                            size = 0.25f, life = 0.28f, maxLife = 0.28f, colorArgb = 0xFFFF5722
                        )
                        if (d.invulnTimer <= 0f && distXZ < 4.3f && abs(d.y - hoverY) < 1.8f) {
                            d = damageDragon(d, 10, -dirToDragonX, -dirToDragonZ, particles, floatingTexts)
                            screenShake = max(screenShake, 0.35f)
                        }
                    }
                    e = e.copy(x = ex, y = hoverY, z = ez, yawDeg = yaw, actionTimer = timer, isBreathingFire = breathing)
                }

                EnemyType.MAGMA_SALAMANDER -> {
                    val yaw = if (inAggro) targetYaw else e.yawDeg
                    val evx = if (inAggro) dirToDragonX * 4.5f else cos(e.animPhase * 0.35f) * 3.4f
                    val evz = if (inAggro) dirToDragonZ * 4.5f else sin(e.animPhase * 0.35f) * 3.4f
                    var evy = e.vy - 29f * dt
                    var timer = e.actionTimer - dt
                    if (inAggro && timer <= 0f) {
                        if (e.onGround) evy = 11.2f
                        val baseAngle = atan2(dx, dz)
                        for (off in listOf(-0.22f, 0.22f)) {
                            val a = baseAngle + off
                            projectiles += Projectile3D(
                                id = genId(), x = e.x + sin(a) * 0.9f, y = e.y + 0.7f, z = e.z + cos(a) * 0.9f,
                                vx = sin(a) * 10.5f, vy = 4.2f, vz = cos(a) * 10.5f,
                                radius = 0.3f, damage = 14, owner = ProjectileOwner.ENEMY, kind = ProjectileKind.SALAMANDER_EMBER
                            )
                        }
                        timer = 1.7f
                    }
                    e = moveEnemy3D(e.copy(vx = evx, vy = evy, vz = evz, yawDeg = yaw, actionTimer = timer), state.platforms, dt, !inAggro)
                }
            }

            if (d.isCrushing && cylindersOverlap(d.x, d.y, d.z, d.radius + 0.45f, d.height + 0.4f, e.x, e.y, e.z, e.radius + 0.3f, e.height)) {
                val dmg = 60
                e = e.copy(hp = e.hp - dmg, hitFlashTimer = 0.16f)
                d = d.copy(vy = 11.5f, isCrushing = false, jumpsRemaining = 1)
                sfx.playCrushSlam()
                screenShake = max(screenShake, 0.7f)
                particles += spawnBurst(e.x, e.y + 0.8f, e.z, 16, 0xFFFFC107)
                floatingTexts += FloatingText3D(genId(), e.x, e.y + e.height + 0.5f, e.z, "¡APLASTADO -$dmg!", 0xFFFFD54F)
            }

            if (e.hp > 0) updatedEnemies += e
            else {
                score += if (e.type == EnemyType.CRUSHER_GOLEM) 200 else 120
                enemiesDefeated += 1
                particles += spawnBurst(e.x, e.y + 0.8f, e.z, 20, 0xFFFF6D00)
                if (Random.nextFloat() < 0.48f) {
                    val dropKind = if (d.hp < d.maxHp * 0.65f) PickupKind.HEART_MEAT else PickupKind.DRAGON_GEM
                    spawnedPickups += Pickup3D(genId(), e.x, e.y + 0.7f, e.z, dropKind)
                }
            }
        }

        // 3. Flame Breath Cone
        if (d.isBreathingFire) {
            flameTickTimer -= dt
            projectiles.removeAll { pr ->
                pr.owner != ProjectileOwner.PLAYER && isInsideFlameCone(d.x, d.y, d.z, dDirX, dDirZ, 7.2f, 0.45f, pr.x, pr.y, pr.z)
            }
            if (flameTickTimer <= 0f) {
                flameTickTimer = 0.14f
                for (i in updatedEnemies.indices) {
                    val en = updatedEnemies[i]
                    if (isInsideFlameCone(d.x, d.y, d.z, dDirX, dDirZ, 7.5f, 0.42f, en.x, en.y + 0.6f, en.z)) {
                        val dmg = 18
                        updatedEnemies[i] = en.copy(hp = en.hp - dmg, hitFlashTimer = 0.12f)
                        floatingTexts += FloatingText3D(genId(), en.x, en.y + en.height + 0.4f, en.z, "-$dmg", 0xFFFF8F00)
                        particles += spawnBurst(en.x, en.y + 0.7f, en.z, 5, 0xFFFF6D00)
                    }
                }
            }
        }

        val finalEnemies = mutableListOf<Enemy>()
        for (en in updatedEnemies) {
            if (en.hp > 0) finalEnemies += en
            else {
                score += if (en.type == EnemyType.CRUSHER_GOLEM) 200 else 120
                enemiesDefeated += 1
                particles += spawnBurst(en.x, en.y + 0.8f, en.z, 18, 0xFFFF6D00)
            }
        }

        // 4. Update Elemental Boss for ALL 5 levels!
        var boss = state.boss
        if (boss != null && !boss.defeated) {
            val arenaCenterZ = currentConfig.bossArenaCenterZ
            if (!boss.active && state.gateUnlocked && d.z <= arenaCenterZ + 22f) {
                boss = boss.copy(active = true, action = BossAction.STALKING, actionTimer = 1.15f)
                sfx.playBossRoar()
                bannerMessage = "¡${boss.name}!"
                bannerTimer = 2.8f
                screenShake = 0.7f
            }

            if (boss.active) {
                val tier = boss.difficultyTier
                val tierSpeedMult = 0.85f + tier * 0.14f
                val tierDmgBonus = (tier - 1) * 3

                boss = boss.copy(
                    hitFlashTimer = max(0f, boss.hitFlashTimer - dt),
                    wingPhase = boss.wingPhase + dt * (if (boss.enraged) 10.5f else 6.5f),
                    enraged = boss.hp <= boss.maxHp / 2
                )
                val dx = d.x - boss.x
                val dz = d.z - boss.z
                val distXZ = hypot(dx, dz).coerceAtLeast(0.01f)
                val dirX = dx / distXZ
                val dirZ = dz / distXZ
                val toDragonYaw = Math.toDegrees(atan2(-dirX.toDouble(), -dirZ.toDouble())).toFloat()
                val enrageMult = if (boss.enraged) 1.28f else 1f
                val speedMult = tierSpeedMult * enrageMult

                when (boss.action) {
                    BossAction.IDLE, BossAction.STALKING -> {
                        val bx = (boss.x + dirX * 3.8f * speedMult * dt).coerceIn(-16f, 16f)
                        val bz = (boss.z + dirZ * 3.8f * speedMult * dt).coerceIn(arenaCenterZ - 18f, arenaCenterZ + 18f)
                        val timer = boss.actionTimer - dt
                        boss = boss.copy(x = bx, z = bz, yawDeg = rotateTowardDeg(boss.yawDeg, toDragonYaw, 220f * dt), actionTimer = timer)
                        if (timer <= 0f) {
                            val movePick = Random.nextInt(4)
                            boss = when (movePick) {
                                0 -> boss.copy(
                                    action = BossAction.SHOOTING_VOLLEY,
                                    shotsRemainingInVolley = (2 + tier / 2) + if (boss.enraged) 2 else 0,
                                    volleyInterval = 0.05f
                                )
                                1 -> {
                                    sfx.playBossRoar()
                                    boss.copy(
                                        action = BossAction.FLAME_SWEEP_WINDUP,
                                        actionTimer = (0.78f - tier * 0.04f).coerceAtLeast(0.52f),
                                        sweepStartYaw = toDragonYaw - 55f
                                    )
                                }
                                2 -> {
                                    sfx.playJump()
                                    boss.copy(
                                        action = BossAction.JUMP_CRUSH_ASCEND,
                                        vy = 18f,
                                        onGround = false,
                                        targetCrushX = d.x.coerceIn(-16f, 16f),
                                        targetCrushZ = d.z.coerceIn(arenaCenterZ - 18f, arenaCenterZ + 18f),
                                        actionTimer = 0.82f
                                    )
                                }
                                else -> {
                                    sfx.playBossRoar()
                                    boss.copy(
                                        action = BossAction.CHARGE_DASH,
                                        vx = dirX * 14f * speedMult,
                                        vz = dirZ * 14f * speedMult,
                                        yawDeg = toDragonYaw,
                                        actionTimer = 0.8f
                                    )
                                }
                            }
                        }
                    }

                    BossAction.SHOOTING_VOLLEY -> {
                        var interval = boss.volleyInterval - dt
                        var shots = boss.shotsRemainingInVolley
                        if (interval <= 0f && shots > 0) {
                            val baseYaw = Math.toRadians(toDragonYaw.toDouble())
                            val fan = if (boss.enraged || tier >= 4) listOf(-0.26, 0.0, 0.26) else listOf(-0.16, 0.16)
                            val projKind = bossProjectileKind(boss.element, shots)
                            val projSpeed = 13.5f + tier * 1.4f
                            for (off in fan) {
                                val a = baseYaw + off
                                val ox = -sin(a).toFloat()
                                val oz = -cos(a).toFloat()
                                projectiles += Projectile3D(
                                    id = genId(),
                                    x = boss.x + ox * 2.2f,
                                    y = boss.y + 1.9f,
                                    z = boss.z + oz * 2.2f,
                                    vx = ox * projSpeed,
                                    vy = ((d.y + 0.7f) - (boss.y + 1.9f)) * 0.7f,
                                    vz = oz * projSpeed,
                                    radius = if (projKind == ProjectileKind.BOSS_WIND_GUST) 0.65f else 0.5f,
                                    damage = 12 + tierDmgBonus,
                                    owner = ProjectileOwner.BOSS,
                                    kind = projKind
                                )
                            }
                            sfx.playFireball()
                            shots -= 1
                            interval = (0.48f - tier * 0.04f).coerceAtLeast(0.26f)
                        }
                        boss = boss.copy(
                            yawDeg = rotateTowardDeg(boss.yawDeg, toDragonYaw, 260f * dt),
                            shotsRemainingInVolley = shots,
                            volleyInterval = interval
                        )
                        if (shots <= 0 && interval <= -0.25f) {
                            boss = boss.copy(action = BossAction.STALKING, actionTimer = if (boss.enraged) 0.85f else 1.25f)
                        }
                    }

                    BossAction.FLAME_SWEEP_WINDUP -> {
                        val timer = boss.actionTimer - dt
                        val bYawRad = Math.toRadians(boss.yawDeg.toDouble())
                        val windColor = bossSweepColor(boss.element, boss.enraged, alt = false)
                        particles += spawnBurst(
                            boss.x - sin(bYawRad).toFloat() * 2.1f,
                            boss.y + 2.0f,
                            boss.z - cos(bYawRad).toFloat() * 2.1f,
                            2,
                            windColor
                        )
                        boss = if (timer <= 0f) {
                            boss.copy(action = BossAction.FLAME_SWEEP, actionTimer = 1.35f, yawDeg = boss.sweepStartYaw)
                        } else {
                            boss.copy(actionTimer = timer, yawDeg = rotateTowardDeg(boss.yawDeg, boss.sweepStartYaw, 240f * dt))
                        }
                    }

                    BossAction.FLAME_SWEEP -> {
                        val timer = boss.actionTimer - dt
                        val nextYaw = boss.yawDeg + 82f * dt
                        val bYawRad = Math.toRadians(nextYaw.toDouble())
                        val bDirX = -sin(bYawRad).toFloat()
                        val bDirZ = -cos(bYawRad).toFloat()
                        val mouthX = boss.x + bDirX * 2.1f
                        val mouthY = boss.y + 1.6f
                        val mouthZ = boss.z + bDirZ * 2.1f
                        repeat(4) {
                            val col = bossSweepColor(boss.element, boss.enraged, alt = Random.nextBoolean())
                            particles += Particle3D(
                                x = mouthX, y = mouthY + (Random.nextFloat() - 0.5f) * 0.45f, z = mouthZ,
                                vx = bDirX * 15f + (Random.nextFloat() - 0.5f) * 3f,
                                vy = (Random.nextFloat() - 0.5f) * 2f,
                                vz = bDirZ * 15f + (Random.nextFloat() - 0.5f) * 3f,
                                size = 0.45f, life = 0.42f, maxLife = 0.42f, colorArgb = col
                            )
                        }
                        bossFlameTickTimer -= dt
                        if (bossFlameTickTimer <= 0f && d.invulnTimer <= 0f && d.y < 2.2f &&
                            isInsideFlameCone(boss.x, boss.y, boss.z, bDirX, bDirZ, 12.5f, 0.72f, d.x, d.y + 0.6f, d.z)
                        ) {
                            bossFlameTickTimer = 0.35f
                            d = damageDragon(d, 14 + tierDmgBonus, bDirX, bDirZ, particles, floatingTexts)
                            if (boss.element == BossElement.ICE_FROST) d = d.copy(chillTimer = 1.4f)
                            screenShake = max(screenShake, 0.55f)
                        }
                        boss = if (timer <= 0f) {
                            boss.copy(action = BossAction.STALKING, actionTimer = 1.15f)
                        } else {
                            boss.copy(actionTimer = timer, yawDeg = nextYaw)
                        }
                    }

                    BossAction.JUMP_CRUSH_ASCEND -> {
                        val timer = boss.actionTimer - dt
                        val nextX = moveToward(boss.x, boss.targetCrushX, 14f * dt)
                        val nextZ = moveToward(boss.z, boss.targetCrushZ, 14f * dt)
                        val nextY = min(11.5f, boss.y + boss.vy * dt)
                        val nextVy = boss.vy - 18f * dt
                        boss = if (timer <= 0f) {
                            boss.copy(x = nextX, y = nextY, z = nextZ, vy = -30f, action = BossAction.JUMP_CRUSH_SLAM)
                        } else {
                            boss.copy(x = nextX, y = nextY, z = nextZ, vy = nextVy, actionTimer = timer)
                        }
                    }

                    BossAction.JUMP_CRUSH_SLAM -> {
                        val nextVy = max(-36f, boss.vy - 45f * dt)
                        val nextY = boss.y + nextVy * dt
                        if (nextY <= 0f) {
                            sfx.playCrushSlam()
                            screenShake = 1.1f
                            val waveColor = bossSweepColor(boss.element, boss.enraged, alt = false)
                            shockwaves += ShockwaveRing3D(
                                id = genId(), x = boss.x, y = 0.1f, z = boss.z,
                                currentRadius = 1.5f, maxRadius = 21f, expandSpeed = 13f * speedMult,
                                damage = 18 + tierDmgBonus, fromPlayer = false, life = 1.45f, colorArgb = waveColor
                            )
                            particles += spawnBurst(boss.x, 0.3f, boss.z, 28, waveColor)
                            boss = boss.copy(
                                y = 0f, vy = 0f, onGround = true,
                                action = BossAction.STALKING,
                                actionTimer = if (boss.enraged) 0.9f else 1.25f
                            )
                        } else {
                            boss = boss.copy(y = nextY, vy = nextVy)
                        }
                    }

                    BossAction.CHARGE_DASH -> {
                        val timer = boss.actionTimer - dt
                        val bx = (boss.x + boss.vx * dt).coerceIn(-16f, 16f)
                        val bz = (boss.z + boss.vz * dt).coerceIn(arenaCenterZ - 18f, arenaCenterZ + 18f)
                        particles += spawnBurst(boss.x, boss.y + 0.5f, boss.z, 2, bossSweepColor(boss.element, boss.enraged, alt = true))
                        boss = if (timer <= 0f) {
                            boss.copy(x = bx, z = bz, vx = 0f, vz = 0f, action = BossAction.STALKING, actionTimer = 1.05f)
                        } else {
                            boss.copy(x = bx, z = bz, actionTimer = timer)
                        }
                    }
                }

                if (d.isCrushing && cylindersOverlap(d.x, d.y, d.z, d.radius + 0.5f, d.height + 0.5f, boss.x, boss.y, boss.z, boss.radius + 0.3f, boss.height)) {
                    val dmg = 75
                    boss = boss.copy(hp = boss.hp - dmg, hitFlashTimer = 0.16f)
                    d = d.copy(vy = 13f, isCrushing = false, jumpsRemaining = 1)
                    sfx.playCrushSlam()
                    screenShake = max(screenShake, 0.85f)
                    particles += spawnBurst(boss.x, boss.y + 1.8f, boss.z, 20, 0xFFFFC107)
                    floatingTexts += FloatingText3D(genId(), boss.x, boss.y + boss.height + 0.6f, boss.z, "¡APLASTADO -$dmg!", 0xFFFFD54F)
                }

                if (d.isBreathingFire && flameTickTimer <= 0.02f &&
                    isInsideFlameCone(d.x, d.y, d.z, dDirX, dDirZ, 8.2f, 0.42f, boss.x, boss.y + 1.2f, boss.z)
                ) {
                    val dmg = 18
                    boss = boss.copy(hp = boss.hp - dmg, hitFlashTimer = 0.1f)
                    floatingTexts += FloatingText3D(genId(), boss.x, boss.y + boss.height + 0.3f, boss.z, "-$dmg", 0xFFFF8F00)
                }

                if (d.invulnTimer <= 0f && !d.isCrushing &&
                    cylindersOverlap(d.x, d.y, d.z, d.radius, d.height, boss.x, boss.y, boss.z, boss.radius * 0.82f, boss.height * 0.85f)
                ) {
                    d = damageDragon(d, 16 + tierDmgBonus, dirX, dirZ, particles, floatingTexts)
                    screenShake = max(screenShake, 0.6f)
                }

                if (boss.hp <= 0) {
                    return finishLevelBossDefeated(state, d, boss, finalEnemies, particles, floatingTexts, score, enemiesDefeated)
                }
            }
        }

        // 5. Projectile Collisions
        val survivingProjectiles = mutableListOf<Projectile3D>()
        val mutableEnemies = finalEnemies.toMutableList()

        for (pr in projectiles) {
            var consumed = false
            if (pr.y <= 0f) {
                for (plat in state.platforms) {
                    val hw = plat.width * 0.5f
                    val hd = plat.depth * 0.5f
                    if (pr.x > plat.x - hw && pr.x < plat.x + hw && pr.z > plat.z - hd && pr.z < plat.z + hd && pr.y <= plat.topY) {
                        consumed = true
                        particles += spawnBurst(pr.x, plat.topY + 0.1f, pr.z, 6, 0xFFFF9800)
                        break
                    }
                }
            }
            if (consumed) continue

            if (pr.owner == ProjectileOwner.PLAYER) {
                for (i in mutableEnemies.indices) {
                    val en = mutableEnemies[i]
                    if (cylindersOverlap(pr.x, pr.y - pr.radius, pr.z, pr.radius + 0.3f, pr.radius * 2f, en.x, en.y, en.z, en.radius + 0.25f, en.height)) {
                        sfx.playHit()
                        val dmg = pr.damage
                        mutableEnemies[i] = en.copy(hp = en.hp - dmg, hitFlashTimer = 0.14f)
                        floatingTexts += FloatingText3D(genId(), en.x, en.y + en.height + 0.4f, en.z, "-$dmg", 0xFFFFB74D)
                        particles += spawnBurst(pr.x, pr.y, pr.z, 10, 0xFFFF6D00)
                        consumed = true
                        break
                    }
                }
                if (!consumed && boss != null && boss.active && !boss.defeated &&
                    cylindersOverlap(pr.x, pr.y - pr.radius, pr.z, pr.radius + 0.4f, pr.radius * 2f, boss.x, boss.y, boss.z, boss.radius + 0.3f, boss.height)
                ) {
                    sfx.playHit()
                    val dmg = pr.damage
                    boss = boss.copy(hp = boss.hp - dmg, hitFlashTimer = 0.12f)
                    floatingTexts += FloatingText3D(genId(), pr.x, pr.y + 0.5f, pr.z, "-$dmg", 0xFFFFB74D)
                    particles += spawnBurst(pr.x, pr.y, pr.z, 12, 0xFFFF6D00)
                    consumed = true
                }
            } else {
                if (d.invulnTimer <= 0f &&
                    cylindersOverlap(pr.x, pr.y - pr.radius, pr.z, pr.radius, pr.radius * 2f, d.x, d.y, d.z, d.radius * 0.85f, d.height)
                ) {
                    val kMag = hypot(pr.vx, pr.vz).coerceAtLeast(0.1f)
                    val pushScale = if (pr.kind == ProjectileKind.BOSS_WIND_GUST) 1.75f else 1f
                    d = damageDragon(d, pr.damage, (pr.vx / kMag) * pushScale, (pr.vz / kMag) * pushScale, particles, floatingTexts)
                    if (pr.kind == ProjectileKind.BOSS_ICE_SHARD) {
                        d = d.copy(chillTimer = 1.4f)
                    }
                    screenShake = max(screenShake, 0.45f)
                    consumed = true
                }
            }

            if (!consumed) survivingProjectiles += pr
        }

        val afterProjEnemies = mutableListOf<Enemy>()
        for (en in mutableEnemies) {
            if (en.hp > 0) afterProjEnemies += en
            else {
                score += if (en.type == EnemyType.CRUSHER_GOLEM) 200 else 120
                enemiesDefeated += 1
                particles += spawnBurst(en.x, en.y + 0.8f, en.z, 18, 0xFFFF6D00)
                if (Random.nextFloat() < 0.48f) {
                    val dropKind = if (d.hp < d.maxHp * 0.65f) PickupKind.HEART_MEAT else PickupKind.DRAGON_GEM
                    spawnedPickups += Pickup3D(genId(), en.x, en.y + 0.7f, en.z, dropKind)
                }
            }
        }

        if (boss != null && boss.active && boss.hp <= 0) {
            return finishLevelBossDefeated(state, d, boss, afterProjEnemies, particles, floatingTexts, score, enemiesDefeated)
        }

        // 6. Shockwave Ring Collisions
        val survivingShockwaves = mutableListOf<ShockwaveRing3D>()
        val enemiesAfterWave = afterProjEnemies.toMutableList()
        for (rawSw in shockwaves) {
            var sw = rawSw
            if (sw.fromPlayer) {
                for (i in enemiesAfterWave.indices) {
                    val en = enemiesAfterWave[i]
                    if (en.id !in sw.hitEnemyIds) {
                        val dist = hypot(en.x - sw.x, en.z - sw.z)
                        if (abs(dist - sw.currentRadius) < 1.3f && abs(en.y - sw.y) < 1.5f) {
                            enemiesAfterWave[i] = en.copy(hp = en.hp - sw.damage, hitFlashTimer = 0.14f)
                            floatingTexts += FloatingText3D(genId(), en.x, en.y + en.height + 0.4f, en.z, "-${sw.damage}", 0xFFFFD54F)
                            sw = sw.copy(hitEnemyIds = sw.hitEnemyIds + en.id)
                        }
                    }
                }
            } else if (!sw.hitPlayerAlready && d.invulnTimer <= 0f) {
                val dist = hypot(d.x - sw.x, d.z - sw.z)
                if (abs(dist - sw.currentRadius) < 1.15f && d.y < sw.y + 1.25f) {
                    val kDirX = if (dist > 0.01f) (d.x - sw.x) / dist else 0f
                    val kDirZ = if (dist > 0.01f) (d.z - sw.z) / dist else 1f
                    d = damageDragon(d, sw.damage, kDirX, kDirZ, particles, floatingTexts)
                    screenShake = max(screenShake, 0.55f)
                    sw = sw.copy(hitPlayerAlready = true)
                }
            }
            survivingShockwaves += sw
        }

        val finalEnemyList = mutableListOf<Enemy>()
        for (en in enemiesAfterWave) {
            if (en.hp > 0) finalEnemyList += en
            else {
                score += if (en.type == EnemyType.CRUSHER_GOLEM) 200 else 120
                enemiesDefeated += 1
                particles += spawnBurst(en.x, en.y + 0.8f, en.z, 16, 0xFFFF9800)
            }
        }

        val gateUnlockedNow = state.gateUnlocked || enemiesDefeated >= state.gateKillsRequired
        if (!state.gateUnlocked && gateUnlockedNow) {
            sfx.playPickup()
            particles += spawnBurst(0f, 2.2f, state.bossGateZ, 30, 0xFF39D98A)
            bannerMessage = "¡PUERTA DEL JEFE ABIERTA!"
            bannerTimer = 3.2f
        }

        // 7. Enemy Body Contact
        if (d.invulnTimer <= 0f && !d.isCrushing) {
            for (en in finalEnemyList) {
                if (cylindersOverlap(d.x, d.y, d.z, d.radius * 0.8f, d.height, en.x, en.y, en.z, en.radius * 0.85f, en.height)) {
                    val kDist = hypot(d.x - en.x, d.z - en.z).coerceAtLeast(0.01f)
                    d = damageDragon(d, 14, (d.x - en.x) / kDist, (d.z - en.z) / kDist, particles, floatingTexts)
                    screenShake = max(screenShake, 0.45f)
                    break
                }
            }
        }

        // 8. Hazards
        if (d.invulnTimer <= 0f) {
            for (hz in state.hazards) {
                val hw = hz.width * 0.5f
                val hd = hz.depth * 0.5f
                val yThresh = if (hz.kind == HazardKind.SWAMP_WATER) 0.35f else 1.1f
                if (d.x > hz.x - hw && d.x < hz.x + hw && d.z > hz.z - hd && d.z < hz.z + hd && abs(d.y - hz.y) < yThresh) {
                    d = damageDragon(d, hz.damage, -dDirX * 0.6f, -dDirZ * 0.6f, particles, floatingTexts)
                    d = d.copy(vy = if (hz.kind == HazardKind.SWAMP_WATER) 7.5f else 11f)
                    if (hz.kind == HazardKind.SWAMP_WATER) {
                        particles += spawnBurst(d.x, hz.y + 0.15f, d.z, 12, 0xFF4ED9B2)
                    }
                    screenShake = max(screenShake, if (hz.kind == HazardKind.SWAMP_WATER) 0.25f else 0.55f)
                    break
                }
            }
        }

        // Chasm fallback
        if (d.y < -5.5f) {
            d = damageDragon(d, 22, 0f, 1f, particles, floatingTexts)
            val safePlat = state.platforms.filter { it.z >= d.z - 5f }.minByOrNull { abs(it.z - d.z) } ?: state.platforms.first()
            d = d.copy(x = safePlat.x, y = safePlat.topY + 0.5f, z = safePlat.z, vx = 0f, vy = 0f, vz = 0f, isCrushing = false)
        }

        // 9. Pickups
        val remainingPickups = mutableListOf<Pickup3D>()
        for (pk in spawnedPickups) {
            if (hypot(d.x - pk.x, d.z - pk.z) < 1.6f && abs((d.y + 0.6f) - pk.y) < 1.8f) {
                sfx.playPickup()
                when (pk.kind) {
                    PickupKind.HEART_MEAT -> {
                        d = d.copy(hp = min(d.maxHp, d.hp + 35))
                        floatingTexts += FloatingText3D(genId(), d.x, d.y + 2.0f, d.z, "+35 VIDA", 0xFF39D98A)
                    }
                    PickupKind.FURY_CRYSTAL -> {
                        d = d.copy(fireEnergy = d.maxFireEnergy)
                        score += 75
                        floatingTexts += FloatingText3D(genId(), d.x, d.y + 2.0f, d.z, "¡FUEGO AL 100%!", 0xFFFFB74D)
                    }
                    PickupKind.DRAGON_GEM -> {
                        score += 150
                        floatingTexts += FloatingText3D(genId(), d.x, d.y + 2.0f, d.z, "+150 PTS", 0xFFFFD54F)
                    }
                }
                particles += spawnBurst(pk.x, pk.y, pk.z, 10, 0xFFFFD54F)
            } else {
                remainingPickups += pk.copy(bobOffset = pk.bobOffset + dt * 4f)
            }
        }

        if (d.hp <= 0) {
            return state.copy(
                phase = GamePhase.GAME_OVER,
                score = score,
                bestScore = max(state.bestScore, score),
                enemiesDefeated = enemiesDefeated,
                gateUnlocked = gateUnlockedNow,
                dragon = d.copy(hp = 0),
                enemies = finalEnemyList,
                pickups = remainingPickups,
                projectiles = survivingProjectiles,
                shockwaves = survivingShockwaves,
                particles = particles.takeLast(280),
                floatingTexts = floatingTexts
            )
        }

        val updatedCam = computeCamera(d, state.camera, boss, dt)

        return state.copy(
            score = score,
            bestScore = max(state.bestScore, score),
            enemiesDefeated = enemiesDefeated,
            gateUnlocked = gateUnlockedNow,
            screenShake = screenShake,
            camera = updatedCam,
            dragon = d,
            enemies = finalEnemyList,
            boss = boss,
            pickups = remainingPickups,
            projectiles = survivingProjectiles,
            shockwaves = survivingShockwaves,
            particles = particles.takeLast(280),
            floatingTexts = floatingTexts,
            bannerMessage = bannerMessage,
            bannerTimer = bannerTimer
        )
    }

    private fun finishLevelBossDefeated(
        state: GameUiState,
        d: DragonState,
        boss: BossState,
        enemies: List<Enemy>,
        particles: MutableList<Particle3D>,
        floatingTexts: MutableList<FloatingText3D>,
        score: Int,
        enemiesDefeated: Int
    ): GameUiState {
        val bonus = 500 + state.currentLevel * 250
        val totalScore = score + bonus
        sfx.playVictory()
        particles += spawnBurst(boss.x, boss.y + 1.8f, boss.z, 45, 0xFFFFD54F)
        val nextPhase = if (state.currentLevel >= 5) GamePhase.VICTORY else GamePhase.LEVEL_CLEAR
        return state.copy(
            phase = nextPhase,
            completedLevels = state.completedLevels + state.currentLevel,
            score = totalScore,
            bestScore = max(state.bestScore, totalScore),
            enemiesDefeated = enemiesDefeated + 1,
            dragon = d,
            boss = boss.copy(hp = 0, defeated = true, active = false),
            enemies = enemies,
            particles = particles.takeLast(280),
            floatingTexts = floatingTexts
        )
    }

    private fun bossProjectileKind(element: BossElement, shotIndex: Int): ProjectileKind {
        return when (element) {
            BossElement.FOREST_LEAVES -> ProjectileKind.BOSS_LEAF_BLADE
            BossElement.SHADOW_DARKNESS -> ProjectileKind.BOSS_DARK_ORB
            BossElement.FIRE_INFERNO -> ProjectileKind.BOSS_FIRE_ORB
            BossElement.ICE_FROST -> ProjectileKind.BOSS_ICE_SHARD
            BossElement.STORM_LIGHTNING_WIND ->
                if (shotIndex % 2 == 0) ProjectileKind.BOSS_LIGHTNING_BOLT else ProjectileKind.BOSS_WIND_GUST
        }
    }

    private fun bossSweepColor(element: BossElement, enraged: Boolean, alt: Boolean): Long {
        return when (element) {
            BossElement.FOREST_LEAVES -> if (alt) 0xFF81C784 else 0xFF2E7D32
            BossElement.SHADOW_DARKNESS -> if (alt) 0xFF7E57C2 else 0xFF14111D
            BossElement.FIRE_INFERNO -> if (enraged) 0xFFD500F9 else if (alt) 0xFFFFD54F else 0xFFFF3D00
            BossElement.ICE_FROST -> if (alt) 0xFFE0F7FA else 0xFF00E5FF
            BossElement.STORM_LIGHTNING_WIND -> if (alt) 0xFFFFEA00 else 0xFF40C4FF
        }
    }

    private fun computeCamera(
        d: DragonState,
        prev: Camera3DState,
        boss: BossState?,
        dt: Float
    ): Camera3DState {
        val orbitRad = Math.toRadians(prev.orbitYawDeg.toDouble())
        val dist = if (boss != null && boss.active) 13.5f else 11.2f
        val height = if (boss != null && boss.active) 7.5f else 6.2f

        val desiredEyeX = d.x + sin(orbitRad).toFloat() * dist
        val desiredEyeZ = d.z + cos(orbitRad).toFloat() * dist
        val desiredEyeY = max(2.8f, d.y + height)

        val desiredTargetX = if (boss != null && boss.active) (d.x * 0.7f + boss.x * 0.3f) else d.x
        val desiredTargetY = d.y + 1.5f
        val desiredTargetZ = if (boss != null && boss.active) (d.z * 0.65f + boss.z * 0.35f) else d.z - 3.5f

        val lerp = min(1f, dt * 7f)
        return prev.copy(
            eyeX = prev.eyeX + (desiredEyeX - prev.eyeX) * lerp,
            eyeY = prev.eyeY + (desiredEyeY - prev.eyeY) * lerp,
            eyeZ = prev.eyeZ + (desiredEyeZ - prev.eyeZ) * lerp,
            targetX = prev.targetX + (desiredTargetX - prev.targetX) * lerp,
            targetY = prev.targetY + (desiredTargetY - prev.targetY) * lerp,
            targetZ = prev.targetZ + (desiredTargetZ - prev.targetZ) * lerp
        )
    }

    private fun damageDragon(
        d: DragonState,
        amount: Int,
        knockX: Float,
        knockZ: Float,
        particles: MutableList<Particle3D>,
        floatingTexts: MutableList<FloatingText3D>
    ): DragonState {
        sfx.playHit()
        val newHp = max(0, d.hp - amount)
        particles += spawnBurst(d.x, d.y + 0.8f, d.z, 12, 0xFFFF3B4E)
        floatingTexts += FloatingText3D(genId(), d.x, d.y + 2.0f, d.z, "-$amount", 0xFFFF3B4E)
        return d.copy(
            hp = newHp,
            invulnTimer = 1.05f,
            vx = knockX * 7f,
            vz = knockZ * 7f,
            vy = max(d.vy, 6.5f)
        )
    }

    private fun moveEnemy3D(
        e: Enemy,
        platforms: List<Platform3D>,
        dt: Float,
        clampToHome: Boolean
    ): Enemy {
        var nx = e.x + e.vx * dt
        var nz = e.z + e.vz * dt
        if (clampToHome) {
            nx = nx.coerceIn(e.homeX - e.patrolRadius, e.homeX + e.patrolRadius)
            nz = nz.coerceIn(e.homeZ - e.patrolRadius, e.homeZ + e.patrolRadius)
        } else {
            nx = nx.coerceIn(currentConfig.minX + 0.5f, currentConfig.maxX - 0.5f)
            nz = nz.coerceIn(currentConfig.minZ + 1f, currentConfig.maxZ - 1f)
        }
        val prevY = e.y
        var ny = e.y + max(-28f, e.vy) * dt
        var nvy = max(-28f, e.vy)
        var onGround = false

        if (nvy <= 0f) {
            for (plat in platforms) {
                val hw = plat.width * 0.5f
                val hd = plat.depth * 0.5f
                val inside = nx > plat.x - hw + 0.3f && nx < plat.x + hw - 0.3f &&
                    nz > plat.z - hd + 0.3f && nz < plat.z + hd - 0.3f
                if (inside && prevY >= plat.topY - 0.5f && ny <= plat.topY) {
                    ny = plat.topY
                    nvy = 0f
                    onGround = true
                    break
                }
            }
        }

        if (!onGround && ny < -3.5f) {
            nx = e.homeX; ny = e.baseY + 0.5f; nz = e.homeZ; nvy = 0f
        }
        return e.copy(x = nx, y = ny, z = nz, vy = nvy, onGround = onGround)
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, colorArgb: Long): List<Particle3D> {
        return List(count) {
            val theta = Random.nextFloat() * (2f * PI.toFloat())
            val spd = 2.5f + Random.nextFloat() * 5.5f
            val life = 0.25f + Random.nextFloat() * 0.35f
            Particle3D(
                x = x, y = y, z = z,
                vx = cos(theta) * spd, vy = 2f + Random.nextFloat() * 4.5f, vz = sin(theta) * spd,
                size = 0.16f + Random.nextFloat() * 0.18f, life = life, maxLife = life, colorArgb = colorArgb
            )
        }
    }

    private fun isInsideFlameCone(
        ox: Float, oy: Float, oz: Float,
        dirX: Float, dirZ: Float,
        range: Float, minDot: Float,
        tx: Float, ty: Float, tz: Float
    ): Boolean {
        if (abs(ty - oy) > 2.2f) return false
        val dx = tx - ox
        val dz = tz - oz
        val dist = hypot(dx, dz)
        if (dist > range) return false
        if (dist < 1.1f) return true
        val dot = (dx * dirX + dz * dirZ) / dist
        return dot >= minDot
    }

    private fun cylindersOverlap(
        ax: Float, ay: Float, az: Float, ar: Float, ah: Float,
        bx: Float, by: Float, bz: Float, br: Float, bh: Float
    ): Boolean {
        val distXZ = hypot(ax - bx, az - bz)
        if (distXZ > ar + br) return false
        return ay < by + bh && ay + ah > by
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            target > current -> current + maxDelta
            else -> current - maxDelta
        }
    }

    private fun rotateTowardDeg(current: Float, target: Float, maxDelta: Float): Float {
        var diff = (target - current) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return if (abs(diff) <= maxDelta) target else current + (if (diff > 0f) maxDelta else -maxDelta)
    }
}
