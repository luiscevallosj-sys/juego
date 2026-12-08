package com.example.game.ui3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.BossAction
import com.example.game.model.BossState
import com.example.game.model.DragonState
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.GameUiState
import com.example.game.model.HazardKind
import com.example.game.model.LevelTheme
import com.example.game.model.PickupKind
import com.example.game.model.ProjectileKind
import com.example.game.model.SceneryKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin
import kotlin.random.Random

data class ProjectedEnemyBar(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val hpRatio: Float
)

data class ProjectedFloatingText(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val text: String,
    val colorArgb: Long,
    val alpha: Float
)

data class OverlayProjectionSnapshot(
    val enemyBars: List<ProjectedEnemyBar> = emptyList(),
    val floatingTexts: List<ProjectedFloatingText> = emptyList()
)

class Game3DRenderer(
    private val onOverlaysProjected: (OverlayProjectionSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var latestState: GameUiState = GameUiState()

    private var program = 0
    private var aPositionLoc = 0
    private var aNormalLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uEmissiveLoc = 0
    private var uFogColorLoc = 0
    private var uTilePatternLoc = 0

    private lateinit var cubeMesh: MeshData
    private lateinit var coneMesh: MeshData
    private lateinit var octaMesh: MeshData
    private lateinit var ringMesh: MeshData
    private lateinit var discMesh: MeshData

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempWorldVec = FloatArray(4)
    private val tempClipVec = FloatArray(4)

    private var viewportW = 1
    private var viewportH = 1
    private var animClock = 0f

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        cubeMesh = MeshBuilder.createUnitCube()
        coneMesh = MeshBuilder.createCone(10)
        octaMesh = MeshBuilder.createOctahedron()
        ringMesh = MeshBuilder.createRing(26, 0.72f)
        discMesh = MeshBuilder.createDisc(18)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }

        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(program, "aNormal")
        uMvpLoc = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelLoc = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColorLoc = GLES20.glGetUniformLocation(program, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(program, "uEmissive")
        uFogColorLoc = GLES20.glGetUniformLocation(program, "uFogColor")
        uTilePatternLoc = GLES20.glGetUniformLocation(program, "uTilePattern")
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.8f, 135f)
    }

    override fun onDrawFrame(unused: GL10?) {
        animClock += 0.016f
        val state = latestState

        val fogRgb = when (state.levelTheme) {
            LevelTheme.ASHEN_WOODS -> floatArrayOf(0.06f, 0.16f, 0.14f)
            LevelTheme.OBSIDIAN_RUINS -> floatArrayOf(0.18f, 0.05f, 0.05f)
            LevelTheme.DARK_CITADEL -> floatArrayOf(0.08f, 0.05f, 0.16f)
        }
        GLES20.glClearColor(fogRgb[0], fogRgb[1], fogRgb[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3fv(uFogColorLoc, 1, fogRgb, 0)
        GLES20.glUniform1f(uTilePatternLoc, 0f)

        val shakeX = if (state.screenShake > 0.02f) (Random.nextFloat() - 0.5f) * state.screenShake * 0.5f else 0f
        val shakeY = if (state.screenShake > 0.02f) (Random.nextFloat() - 0.5f) * state.screenShake * 0.5f else 0f

        Matrix.setLookAtM(
            viewMatrix, 0,
            state.camera.eyeX + shakeX, state.camera.eyeY + shakeY, state.camera.eyeZ,
            state.camera.targetX, state.camera.targetY, state.camera.targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. 3D Platforms (non-overlapping body and top slab to prevent Z-fighting)
        val (platBody, platTop) = when (state.levelTheme) {
            LevelTheme.ASHEN_WOODS -> Pair(floatArrayOf(0.22f, 0.19f, 0.17f, 1f), floatArrayOf(0.20f, 0.72f, 0.45f, 1f))
            LevelTheme.OBSIDIAN_RUINS -> Pair(floatArrayOf(0.16f, 0.10f, 0.12f, 1f), floatArrayOf(0.95f, 0.40f, 0.10f, 1f))
            LevelTheme.DARK_CITADEL -> Pair(floatArrayOf(0.15f, 0.13f, 0.22f, 1f), floatArrayOf(0.62f, 0.22f, 0.85f, 1f))
        }
        GLES20.glUniform1f(uTilePatternLoc, 1f)
        for (p in state.platforms) {
            val topThickness = 0.24f.coerceAtMost(p.height * 0.5f)
            val bodyHeight = (p.height - topThickness).coerceAtLeast(0.1f)
            val bodyCenterY = p.topY - topThickness - bodyHeight * 0.5f
            val topCenterY = p.topY - topThickness * 0.5f
            drawTransformed(
                cubeMesh,
                p.x, bodyCenterY, p.z,
                0f, p.width, bodyHeight, p.depth,
                platBody
            )
            drawTransformed(
                cubeMesh,
                p.x, topCenterY, p.z,
                0f, p.width + 0.08f, topThickness, p.depth + 0.08f,
                platTop
            )
        }
        GLES20.glUniform1f(uTilePatternLoc, 0f)

        // 2. 3D Hazards
        for (hz in state.hazards) {
            when (hz.kind) {
                HazardKind.LAVA_POOL -> {
                    drawTransformed(
                        cubeMesh,
                        hz.x, hz.y, hz.z,
                        0f, hz.width, 0.4f, hz.depth,
                        floatArrayOf(1.0f, 0.35f, 0.05f, 1f),
                        emissive = floatArrayOf(0.75f, 0.25f, 0.02f)
                    )
                }
                HazardKind.SPIKES -> {
                    val cols = 3
                    val rows = 3
                    for (ix in 0 until cols) {
                        for (iz in 0 until rows) {
                            val sx = hz.x - hz.width * 0.35f + (ix / 2f) * hz.width * 0.7f
                            val sz = hz.z - hz.depth * 0.35f + (iz / 2f) * hz.depth * 0.7f
                            drawTransformed(
                                coneMesh,
                                sx, hz.y + 0.42f, sz,
                                0f, 0.45f, 0.85f, 0.45f,
                                floatArrayOf(0.78f, 0.84f, 0.88f, 1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. 3D Scenery Props
        for (sc in state.scenery) {
            when (sc.kind) {
                SceneryKind.ASHEN_TREE -> {
                    drawTransformed(cubeMesh, sc.x, sc.y + 1.1f * sc.scale, sc.z, 0f, 0.45f * sc.scale, 2.2f * sc.scale, 0.45f * sc.scale, floatArrayOf(0.32f, 0.21f, 0.14f, 1f))
                    drawTransformed(coneMesh, sc.x, sc.y + 2.5f * sc.scale, sc.z, 0f, 2.2f * sc.scale, 2.2f * sc.scale, 2.2f * sc.scale, floatArrayOf(0.11f, 0.48f, 0.32f, 1f))
                    drawTransformed(coneMesh, sc.x, sc.y + 3.6f * sc.scale, sc.z, 0f, 1.6f * sc.scale, 1.8f * sc.scale, 1.6f * sc.scale, floatArrayOf(0.15f, 0.62f, 0.40f, 1f))
                }
                SceneryKind.OBSIDIAN_SPIRE -> {
                    drawTransformed(coneMesh, sc.x, sc.y + 2.2f * sc.scale, sc.z, 0f, 1.5f * sc.scale, 4.4f * sc.scale, 1.5f * sc.scale, floatArrayOf(0.18f, 0.10f, 0.16f, 1f))
                    drawTransformed(octaMesh, sc.x, sc.y + 4.3f * sc.scale, sc.z, animClock * 40f, 0.45f * sc.scale, 0.7f * sc.scale, 0.45f * sc.scale, floatArrayOf(1f, 0.45f, 0.1f, 1f), floatArrayOf(0.7f, 0.25f, 0.02f))
                }
                SceneryKind.CITADEL_PILLAR -> {
                    drawTransformed(cubeMesh, sc.x, sc.y + 2.8f * sc.scale, sc.z, 0f, 1.1f * sc.scale, 5.6f * sc.scale, 1.1f * sc.scale, floatArrayOf(0.20f, 0.18f, 0.28f, 1f))
                    drawTransformed(cubeMesh, sc.x, sc.y + 5.7f * sc.scale, sc.z, 0f, 1.5f * sc.scale, 0.5f * sc.scale, 1.5f * sc.scale, floatArrayOf(0.55f, 0.20f, 0.75f, 1f), floatArrayOf(0.2f, 0.05f, 0.3f))
                }
                SceneryKind.TORCH -> {
                    drawTransformed(cubeMesh, sc.x, sc.y + 1.0f * sc.scale, sc.z, 0f, 0.24f, 2.0f * sc.scale, 0.24f, floatArrayOf(0.28f, 0.22f, 0.20f, 1f))
                    val flicker = 0.55f + sin(animClock * 14f + sc.x) * 0.12f
                    drawTransformed(octaMesh, sc.x, sc.y + 2.2f * sc.scale, sc.z, animClock * 90f, flicker, flicker * 1.4f, flicker, floatArrayOf(1f, 0.65f, 0.1f, 1f), floatArrayOf(0.9f, 0.45f, 0.05f))
                }
            }
        }

        // 4. 3D Exit Portal
        if (state.portalX != null && state.portalZ != null) {
            val px = state.portalX
            val py = state.portalY ?: 0f
            val pz = state.portalZ
            drawTransformed(cubeMesh, px - 1.5f, py + 1.8f, pz, 0f, 0.6f, 3.6f, 0.6f, floatArrayOf(0.22f, 0.25f, 0.30f, 1f))
            drawTransformed(cubeMesh, px + 1.5f, py + 1.8f, pz, 0f, 0.6f, 3.6f, 0.6f, floatArrayOf(0.22f, 0.25f, 0.30f, 1f))
            drawTransformed(cubeMesh, px, py + 3.6f, pz, 0f, 3.8f, 0.6f, 0.7f, floatArrayOf(0.22f, 0.25f, 0.30f, 1f))
            drawTransformed(
                octaMesh,
                px, py + 1.8f, pz,
                animClock * 80f, 1.9f, 2.7f, 0.35f,
                floatArrayOf(0.15f, 0.95f, 0.78f, 0.88f),
                emissive = floatArrayOf(0.1f, 0.65f, 0.55f)
            )
        }

        // 5. 3D Pickups
        for (pk in state.pickups) {
            val bobY = pk.y + sin(pk.bobOffset) * 0.22f
            val spin = animClock * 110f + pk.id * 25f
            when (pk.kind) {
                PickupKind.HEART_MEAT -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.65f, 0.65f, 0.65f, floatArrayOf(1f, 0.22f, 0.32f, 1f), floatArrayOf(0.45f, 0.08f, 0.12f))
                }
                PickupKind.FURY_CRYSTAL -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.55f, 0.9f, 0.55f, floatArrayOf(1f, 0.58f, 0.12f, 1f), floatArrayOf(0.55f, 0.28f, 0.04f))
                }
                PickupKind.DRAGON_GEM -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.65f, 0.75f, 0.65f, floatArrayOf(1f, 0.82f, 0.22f, 1f), floatArrayOf(0.48f, 0.35f, 0.05f))
                }
            }
        }

        // 6. Boss Target Ring & Boss 3D
        state.boss?.let { boss ->
            if (!boss.defeated) {
                if (boss.action == BossAction.JUMP_CRUSH_ASCEND) {
                    drawTransformed(
                        ringMesh,
                        boss.targetCrushX, 0.08f, boss.targetCrushZ,
                        0f, 2.6f, 1f, 2.6f,
                        floatArrayOf(1f, 0.15f, 0.25f, 0.85f),
                        emissive = floatArrayOf(0.8f, 0.08f, 0.12f)
                    )
                }
                drawBoss3D(boss, state)
            }
        }

        // 7. Enemies 3D
        for (en in state.enemies) {
            drawEnemy3D(en, state)
        }

        // 8. Dragon Hero 3D
        drawDragon3D(state.dragon, state)

        // 9. Shockwave Rings 3D
        for (sw in state.shockwaves) {
            val alpha = (sw.life / 0.75f).coerceIn(0.15f, 0.9f)
            val r = ((sw.colorArgb shr 16) and 0xFF) / 255f
            val g = ((sw.colorArgb shr 8) and 0xFF) / 255f
            val b = (sw.colorArgb and 0xFF) / 255f
            drawTransformed(
                ringMesh,
                sw.x, sw.y, sw.z,
                0f, sw.currentRadius, 1f, sw.currentRadius,
                floatArrayOf(r, g, b, alpha),
                emissive = floatArrayOf(r * 0.7f, g * 0.7f, b * 0.7f)
            )
        }

        // 10. Projectiles 3D
        for (pr in state.projectiles) {
            val col = when (pr.kind) {
                ProjectileKind.DRAGON_FIREBALL -> floatArrayOf(1f, 0.52f, 0.08f, 1f)
                ProjectileKind.GOBLIN_BOLT -> floatArrayOf(0.42f, 1f, 0.18f, 1f)
                ProjectileKind.IMP_FIRE -> floatArrayOf(1f, 0.25f, 0.05f, 1f)
                ProjectileKind.SALAMANDER_EMBER -> floatArrayOf(1f, 0.65f, 0.10f, 1f)
                ProjectileKind.BOSS_HELL_ORB -> floatArrayOf(0.88f, 0.22f, 0.98f, 1f)
            }
            val em = floatArrayOf(col[0] * 0.8f, col[1] * 0.8f, col[2] * 0.8f)
            drawTransformed(
                octaMesh,
                pr.x, pr.y, pr.z,
                animClock * 240f, pr.radius * 2.1f, pr.radius * 2.1f, pr.radius * 2.1f,
                col, em
            )
        }

        // 11. 3D Particles
        for (pt in state.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val r = ((pt.colorArgb shr 16) and 0xFF) / 255f
            val g = ((pt.colorArgb shr 8) and 0xFF) / 255f
            val b = (pt.colorArgb and 0xFF) / 255f
            val s = pt.size * (0.4f + alpha * 0.7f)
            drawTransformed(
                octaMesh,
                pt.x, pt.y, pt.z,
                0f, s, s, s,
                floatArrayOf(r, g, b, alpha),
                emissive = floatArrayOf(r * 0.7f, g * 0.7f, b * 0.7f)
            )
        }

        // 12. Project 3D positions to 2D screen coordinates for crisp Enemy HP bars & damage numbers
        val projectedBars = ArrayList<ProjectedEnemyBar>(state.enemies.size)
        for (en in state.enemies) {
            val screen = projectToScreen(en.x, en.y + en.height + 0.45f, en.z)
            if (screen != null) {
                projectedBars += ProjectedEnemyBar(
                    id = en.id,
                    screenX = screen.first,
                    screenY = screen.second,
                    hpRatio = (en.hp.toFloat() / en.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                )
            }
        }
        val projectedTexts = ArrayList<ProjectedFloatingText>(state.floatingTexts.size)
        for (ft in state.floatingTexts) {
            val screen = projectToScreen(ft.x, ft.y, ft.z)
            if (screen != null) {
                projectedTexts += ProjectedFloatingText(
                    id = ft.id,
                    screenX = screen.first,
                    screenY = screen.second,
                    text = ft.text,
                    colorArgb = ft.colorArgb,
                    alpha = (ft.life / 0.9f).coerceIn(0f, 1f)
                )
            }
        }
        onOverlaysProjected(OverlayProjectionSnapshot(projectedBars, projectedTexts))
    }

    private fun findShadowY(state: GameUiState, x: Float, y: Float, z: Float): Float {
        var best = -10f
        for (p in state.platforms) {
            val hw = p.width * 0.5f
            val hd = p.depth * 0.5f
            if (x > p.x - hw && x < p.x + hw && z > p.z - hd && z < p.z + hd && p.topY <= y + 0.35f) {
                if (p.topY > best) best = p.topY
            }
        }
        return if (best > -9f) best + 0.05f else 0.05f
    }

    private fun drawDragon3D(d: DragonState, state: GameUiState) {
        val shadowY = findShadowY(state, d.x, d.y, d.z)
        drawTransformed(discMesh, d.x, shadowY, d.z, 0f, 0.95f, 1f, 0.95f, floatArrayOf(0f, 0f, 0f, 0.38f))

        if (d.invulnTimer > 0f && ((d.invulnTimer * 18f).toInt() % 2 == 0)) return

        val crimson = floatArrayOf(0.90f, 0.22f, 0.18f, 1f)
        val gold = floatArrayOf(1f, 0.78f, 0.26f, 1f)
        val wingOrange = floatArrayOf(1f, 0.48f, 0.10f, 1f)
        val crushGlow = if (d.isCrushing) floatArrayOf(0.6f, 0.45f, 0.08f) else floatArrayOf(0f, 0f, 0f)

        // Torso
        drawPartRelative(cubeMesh, d.x, d.y + 0.65f, d.z, d.yawDeg, 0f, 0f, 0f, 0.85f, 0.72f, 1.25f, crimson, crushGlow)
        // Golden belly
        drawPartRelative(cubeMesh, d.x, d.y + 0.50f, d.z, d.yawDeg, 0f, 0f, 0f, 0.65f, 0.45f, 1.15f, gold, crushGlow)
        // Head & Snout
        drawPartRelative(cubeMesh, d.x, d.y + 1.18f, d.z, d.yawDeg, 0f, 0f, -0.78f, 0.62f, 0.50f, 0.82f, crimson, crushGlow)
        // Lower Jaw
        val jawDrop = if (d.jawOpen > 0f) -0.14f else 0f
        drawPartRelative(cubeMesh, d.x, d.y + 0.94f + jawDrop, d.z, d.yawDeg, 0f, 0f, -0.84f, 0.48f, 0.16f, 0.66f, floatArrayOf(0.72f, 0.12f, 0.10f, 1f), crushGlow)
        // Twin Horns
        drawPartRelative(coneMesh, d.x, d.y + 1.54f, d.z, d.yawDeg, -0.22f, 0f, -0.58f, 0.18f, 0.45f, 0.18f, gold)
        drawPartRelative(coneMesh, d.x, d.y + 1.54f, d.z, d.yawDeg, 0.22f, 0f, -0.58f, 0.18f, 0.45f, 0.18f, gold)
        // Tail
        drawPartRelative(coneMesh, d.x, d.y + 0.55f, d.z, d.yawDeg, 0f, 0f, 0.95f, 0.35f, 0.35f, 1.0f, crimson)
        // Animated Flapping Wings
        val flapDeg = sin(d.wingPhase) * 28f
        drawWingRelative(d.x, d.y + 0.92f, d.z, d.yawDeg, -0.42f, flapDeg, 1.35f, 0.10f, 0.72f, wingOrange)
        drawWingRelative(d.x, d.y + 0.92f, d.z, d.yawDeg, 0.42f, -flapDeg, 1.35f, 0.10f, 0.72f, wingOrange)
    }

    private fun drawEnemy3D(e: Enemy, state: GameUiState) {
        val shadowY = findShadowY(state, e.x, e.y, e.z)
        drawTransformed(discMesh, e.x, shadowY, e.z, 0f, e.radius * 1.1f, 1f, e.radius * 1.1f, floatArrayOf(0f, 0f, 0f, 0.36f))
        val flash = e.hitFlashTimer > 0f
        val em = if (flash) floatArrayOf(0.8f, 0.8f, 0.8f) else floatArrayOf(0f, 0f, 0f)

        when (e.type) {
            EnemyType.GOBLIN_SHOOTER -> {
                val green = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.25f, 0.68f, 0.28f, 1f)
                drawPartRelative(cubeMesh, e.x, e.y + 0.55f, e.z, e.yawDeg, 0f, 0f, 0f, 0.72f, 0.92f, 0.62f, green, em)
                drawPartRelative(cubeMesh, e.x, e.y + 1.18f, e.z, e.yawDeg, 0f, 0f, 0f, 0.54f, 0.48f, 0.54f, floatArrayOf(0.38f, 0.82f, 0.38f, 1f), em)
                drawPartRelative(cubeMesh, e.x, e.y + 0.65f, e.z, e.yawDeg, 0.42f, 0f, -0.45f, 0.18f, 0.18f, 0.78f, floatArrayOf(0.85f, 0.72f, 0.55f, 1f), em)
            }
            EnemyType.CRUSHER_GOLEM -> {
                val slate = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.34f, 0.42f, 0.48f, 1f)
                drawPartRelative(cubeMesh, e.x, e.y + 0.95f, e.z, e.yawDeg, 0f, 0f, 0f, 1.35f, 1.65f, 1.1f, slate, em)
                drawPartRelative(cubeMesh, e.x, e.y + 1.0f, e.z, e.yawDeg, 0f, 0f, -0.58f, 0.65f, 0.45f, 0.15f, floatArrayOf(1f, 0.38f, 0.05f, 1f), floatArrayOf(0.6f, 0.2f, 0.02f))
                drawPartRelative(cubeMesh, e.x, e.y + 0.85f, e.z, e.yawDeg, -0.82f, 0f, -0.15f, 0.42f, 1.1f, 0.45f, slate, em)
                drawPartRelative(cubeMesh, e.x, e.y + 0.85f, e.z, e.yawDeg, 0.82f, 0f, -0.15f, 0.42f, 1.1f, 0.45f, slate, em)
            }
            EnemyType.FIRE_IMP -> {
                val red = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.88f, 0.12f, 0.12f, 1f)
                drawPartRelative(octaMesh, e.x, e.y + 0.68f, e.z, e.yawDeg, 0f, 0f, 0f, 0.95f, 1.1f, 0.95f, red, if (flash) em else floatArrayOf(0.3f, 0.05f, 0.02f))
                val flap = sin(e.animPhase) * 28f
                drawWingRelative(e.x, e.y + 0.75f, e.z, e.yawDeg, -0.35f, flap, 0.95f, 0.08f, 0.5f, floatArrayOf(1f, 0.45f, 0.08f, 1f))
                drawWingRelative(e.x, e.y + 0.75f, e.z, e.yawDeg, 0.35f, -flap, 0.95f, 0.08f, 0.5f, floatArrayOf(1f, 0.45f, 0.08f, 1f))
            }
            EnemyType.MAGMA_SALAMANDER -> {
                val mag = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.92f, 0.32f, 0.05f, 1f)
                drawPartRelative(cubeMesh, e.x, e.y + 0.45f, e.z, e.yawDeg, 0f, 0f, 0f, 0.85f, 0.65f, 1.45f, mag, em)
                drawPartRelative(coneMesh, e.x, e.y + 0.92f, e.z, e.yawDeg, 0f, 0f, 0f, 0.35f, 0.45f, 0.35f, floatArrayOf(1f, 0.75f, 0.15f, 1f), floatArrayOf(0.4f, 0.25f, 0.02f))
            }
        }
    }

    private fun drawBoss3D(b: BossState, state: GameUiState) {
        val shadowY = findShadowY(state, b.x, b.y, b.z)
        drawTransformed(discMesh, b.x, shadowY, b.z, 0f, 2.3f, 1f, 2.3f, floatArrayOf(0f, 0f, 0f, 0.45f))
        val flash = b.hitFlashTimer > 0f
        val body = when {
            flash -> floatArrayOf(1f, 1f, 1f, 1f)
            b.enraged -> floatArrayOf(0.32f, 0.08f, 0.55f, 1f)
            else -> floatArrayOf(0.16f, 0.10f, 0.18f, 1f)
        }
        val accent = if (b.enraged) floatArrayOf(0.88f, 0.25f, 1f, 1f) else floatArrayOf(1f, 0.25f, 0.08f, 1f)
        val em = if (flash) floatArrayOf(0.8f, 0.8f, 0.8f) else floatArrayOf(accent[0] * 0.35f, accent[1] * 0.35f, accent[2] * 0.35f)

        drawPartRelative(cubeMesh, b.x, b.y + 1.35f, b.z, b.yawDeg, 0f, 0f, 0f, 2.1f, 1.8f, 2.8f, body, em)
        drawPartRelative(octaMesh, b.x, b.y + 1.35f, b.z, b.yawDeg, 0f, 0f, -1.35f, 1.1f, 1.1f, 0.5f, accent, em)
        // Massive Head + Horns
        drawPartRelative(cubeMesh, b.x, b.y + 2.55f, b.z, b.yawDeg, 0f, 0f, -1.65f, 1.35f, 1.1f, 1.65f, body, em)
        drawPartRelative(coneMesh, b.x, b.y + 3.35f, b.z, b.yawDeg, -0.5f, 0f, -1.3f, 0.35f, 1.1f, 0.35f, floatArrayOf(1f, 0.78f, 0.22f, 1f))
        drawPartRelative(coneMesh, b.x, b.y + 3.35f, b.z, b.yawDeg, 0.5f, 0f, -1.3f, 0.35f, 1.1f, 0.35f, floatArrayOf(1f, 0.78f, 0.22f, 1f))

        val flap = sin(b.wingPhase) * 26f
        drawWingRelative(b.x, b.y + 2.0f, b.z, b.yawDeg, -1.0f, flap, 3.2f, 0.16f, 1.6f, accent)
        drawWingRelative(b.x, b.y + 2.0f, b.z, b.yawDeg, 1.0f, -flap, 3.2f, 0.16f, 1.6f, accent)
    }

    private fun drawPartRelative(
        mesh: MeshData,
        rootX: Float, rootY: Float, rootZ: Float, yawDeg: Float,
        offX: Float, offY: Float, offZ: Float,
        sx: Float, sy: Float, sz: Float,
        color: FloatArray,
        emissive: FloatArray = ZERO_EMISSIVE
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, offX, offY, offZ)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(mesh, color, emissive)
    }

    private fun drawWingRelative(
        rootX: Float, rootY: Float, rootZ: Float, yawDeg: Float,
        hingeX: Float, rollDeg: Float,
        spanX: Float, thickY: Float, chordZ: Float,
        color: FloatArray
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, hingeX, 0f, 0.15f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        val sign = if (hingeX < 0f) -1f else 1f
        Matrix.translateM(modelMatrix, 0, sign * spanX * 0.5f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, spanX, thickY, chordZ)
        submitMesh(cubeMesh, color, ZERO_EMISSIVE)
    }

    private fun drawTransformed(
        mesh: MeshData,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        color: FloatArray,
        emissive: FloatArray = ZERO_EMISSIVE
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(mesh, color, emissive)
    }

    private fun submitMesh(mesh: MeshData, color: FloatArray, emissive: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform4fv(uColorLoc, 1, color, 0)
        GLES20.glUniform3fv(uEmissiveLoc, 1, emissive, 0)

        val buf = mesh.buffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 24, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, 24, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        tempWorldVec[0] = wx
        tempWorldVec[1] = wy
        tempWorldVec[2] = wz
        tempWorldVec[3] = 1f
        Matrix.multiplyMV(tempClipVec, 0, vpMatrix, 0, tempWorldVec, 0)
        val w = tempClipVec[3]
        if (w <= 0.1f) return null
        val ndcX = tempClipVec[0] / w
        val ndcY = tempClipVec[1] / w
        if (ndcX < -1.15f || ndcX > 1.15f || ndcY < -1.15f || ndcY > 1.15f) return null
        val sx = (ndcX * 0.5f + 0.5f) * viewportW
        val sy = (0.5f - ndcY * 0.5f) * viewportH
        return Pair(sx, sy)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private val ZERO_EMISSIVE = floatArrayOf(0f, 0f, 0f)

        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec4 clipPos = uMVPMatrix * aPosition;
                gl_Position = clipPos;
                vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vWorldPos = (uModelMatrix * aPosition).xyz;
                vDepth = clipPos.w;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uEmissive;
            uniform vec3 uFogColor;
            uniform float uTilePattern;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 lightDir = normalize(vec3(0.45, 0.85, 0.35));
                float diff = max(dot(n, lightDir), 0.0);
                vec3 baseColor = uColor.rgb;
                if (uTilePattern > 0.5 && n.y > 0.65) {
                    float tx = floor(vWorldPos.x * 0.5);
                    float tz = floor(vWorldPos.z * 0.5);
                    float checker = mod(tx + tz, 2.0);
                    float seamX = abs(fract(vWorldPos.x * 0.5) - 0.5);
                    float seamZ = abs(fract(vWorldPos.z * 0.5) - 0.5);
                    float isSeam = step(0.47, max(seamX, seamZ));
                    baseColor *= mix(0.92 + checker * 0.14, 0.72, isSeam * 0.55);
                }
                vec3 lit = baseColor * (0.48 + diff * 0.62) + uEmissive;
                float fogFactor = clamp((vDepth - 36.0) / 74.0, 0.0, 0.72);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a);
            }
        """
    }
}
