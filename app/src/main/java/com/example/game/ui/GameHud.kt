package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.GameUiState
import com.example.game.ui3d.OverlayProjectionSnapshot
import com.example.ui.theme.AbyssPurple
import com.example.ui.theme.AshText
import com.example.ui.theme.DragonCrimson
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldFlame
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianSurface
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun Projected3DOverlays(
    snapshot: OverlayProjectionSnapshot,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        for (bar in snapshot.enemyBars) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((bar.screenX - 24f).roundToInt(), (bar.screenY - 6f).roundToInt()) }
                    .size(width = 48.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xAA000000))
                    .border(0.75.dp, Color(0x88FFFFFF), RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bar.hpRatio)
                        .height(6.dp)
                        .background(HealthCrimson)
                )
            }
        }

        for (ft in snapshot.floatingTexts) {
            Text(
                text = ft.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(ft.colorArgb).copy(alpha = ft.alpha),
                modifier = Modifier.offset {
                    IntOffset((ft.screenX - 26f).roundToInt(), ft.screenY.roundToInt())
                }
            )
        }
    }
}

@Composable
fun GameHudOverlay(
    state: GameUiState,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.84f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, EmberOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Vida",
                            tint = HealthCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        LinearProgressIndicator(
                            progress = { (state.dragon.hp.toFloat() / state.dragon.maxHp).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(104.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = HealthCrimson,
                            trackColor = Color(0xFF3A1D20),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${state.dragon.hp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Energía de Fuego",
                            tint = MoltenGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        LinearProgressIndicator(
                            progress = { (state.dragon.fireEnergy / state.dragon.maxFireEnergy).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(104.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MoltenGold,
                            trackColor = Color(0xFF3A2916),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, MoltenGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "NIVEL ${state.currentLevel}/5 • 3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = MoltenGold
                        )
                        if (state.dragon.chillTimer > 0f) {
                            Text(
                                text = "CONGELADO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF40E0FF)
                            )
                        }
                        Text(
                            text = "${state.score} PTS",
                            style = MaterialTheme.typography.titleMedium,
                            color = AshText
                        )
                    }
                }

                IconButton(
                    onClick = onResetCamera,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ObsidianSurface.copy(alpha = 0.84f), CircleShape)
                        .testTag("reset_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = "Centrar cámara",
                        tint = AshText
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ObsidianSurface.copy(alpha = 0.84f), CircleShape)
                        .testTag("sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (state.soundEnabled) "Silenciar" else "Activar sonido",
                        tint = AshText
                    )
                }

                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ObsidianSurface.copy(alpha = 0.84f), CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pausar",
                        tint = AshText
                    )
                }
            }
        }

        val boss = state.boss
        if (boss != null && boss.active && !boss.defeated) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.5.dp, if (boss.enraged) AbyssPurple else DragonCrimson, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (boss.enraged) "${boss.name} (FURIA)" else boss.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (boss.enraged) Color(0xFFE040FB) else MoltenGold
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (boss.hp.toFloat() / boss.maxHp).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (boss.enraged) AbyssPurple else DragonCrimson,
                        trackColor = Color(0xFF2B1218),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        } else {
            val badgeAccent = if (state.gateUnlocked) EmeraldFlame else MoltenGold
            Surface(
                color = ObsidianSurface.copy(alpha = 0.82f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .border(1.dp, badgeAccent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .testTag("gate_objective_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (state.gateUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (state.gateUnlocked) {
                            "¡PUERTA ABIERTA! ENTRA AL JEFE"
                        } else {
                            "PUERTA: ${state.enemiesDefeated}/${state.gateKillsRequired} ENEMIGOS"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeAccent
                    )
                }
            }
        }
    }
}

@Composable
fun ArcadeControlsBar(
    onJoystickMove: (Float, Float) -> Unit,
    onJump: () -> Unit,
    onCrush: () -> Unit,
    onShoot: () -> Unit,
    onBreatheFire: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        VirtualJoystick3D(
            onVectorChanged = onJoystickMove,
            modifier = Modifier.testTag("joystick_3d")
        )

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TapActionButton(
                    icon = Icons.Filled.ArrowDownward,
                    label = "APLASTAR",
                    accent = MoltenGold,
                    tag = "crush_button",
                    onTap = onCrush
                )
                TapActionButton(
                    icon = Icons.Filled.ArrowUpward,
                    label = "SALTAR",
                    accent = Color(0xFF39D98A),
                    tag = "jump_button",
                    onTap = onJump
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TapActionButton(
                    icon = Icons.Filled.Whatshot,
                    label = "DISPARAR",
                    accent = EmberOrange,
                    tag = "shoot_button",
                    onTap = onShoot
                )
                HoldActionButton(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = "LLAMA",
                    accent = DragonCrimson,
                    tag = "flame_breath_button",
                    onHoldChanged = onBreatheFire
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick3D(
    onVectorChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizeDp = 124.dp
    val maxRadiusPx = with(LocalDensity.current) { 40.dp.toPx() }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun updateFromPos(pos: Offset) {
                        var dx = pos.x - center.x
                        var dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        if (dist > maxRadiusPx) {
                            dx = (dx / dist) * maxRadiusPx
                            dy = (dy / dist) * maxRadiusPx
                        }
                        knobX = dx
                        knobY = dy
                        onVectorChanged(dx / maxRadiusPx, -dy / maxRadiusPx)
                    }
                    updateFromPos(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed) {
                            updateFromPos(change.position)
                        }
                    } while (event.changes.any { it.id == down.id && it.pressed })

                    active = false
                    knobX = 0f
                    knobY = 0f
                    onVectorChanged(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = Color(0x991F1412),
                radius = size.minDimension * 0.48f,
                center = center
            )
            drawCircle(
                color = if (active) EmberOrange else AshText.copy(alpha = 0.4f),
                radius = size.minDimension * 0.48f,
                center = center,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = if (active) EmberOrange else MoltenGold.copy(alpha = 0.85f),
                radius = 22.dp.toPx(),
                center = Offset(center.x + knobX, center.y + knobY)
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onHoldChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(width = 68.dp, height = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) accent.copy(alpha = 0.34f) else ObsidianSurface.copy(alpha = 0.86f)
            )
            .border(
                width = 1.5.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                if (!pressed) {
                                    pressed = true
                                    onHoldChanged(true)
                                }
                            }
                            PointerEventType.Release, PointerEventType.Exit -> {
                                if (pressed) {
                                    pressed = false
                                    onHoldChanged(false)
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(26.dp))
            Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AshText)
        }
    }
}

@Composable
private fun TapActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(width = 68.dp, height = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) accent.copy(alpha = 0.34f) else ObsidianSurface.copy(alpha = 0.86f)
            )
            .border(
                width = 1.5.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                if (!pressed) {
                                    pressed = true
                                    onTap()
                                }
                            }
                            PointerEventType.Release, PointerEventType.Exit -> {
                                pressed = false
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(24.dp))
            Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AshText)
        }
    }
}
