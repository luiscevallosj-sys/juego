package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.ui3d.Game3DViewport
import com.example.game.ui3d.OverlayProjectionSnapshot
import com.example.game.ui3d.RenderPipelineConfig
import com.example.game.viewmodel.GameViewModel
import com.example.ui.theme.AshMuted
import com.example.ui.theme.AshText
import com.example.ui.theme.DragonCrimson
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldFlame
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface

@Composable
fun GameScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    pipelineConfig: RenderPipelineConfig = RenderPipelineConfig()
) {
    val focusRequester = remember { FocusRequester() }
    var overlaySnapshot by remember { mutableStateOf(OverlayProjectionSnapshot()) }
    var keyMoveX by remember { mutableStateOf(0f) }
    var keyMoveFwd by remember { mutableStateOf(0f) }

    LaunchedEffect(state.phase) {
        if (state.phase == GamePhase.PLAYING) {
            focusRequester.requestFocus()
        }
    }

    BackHandler(enabled = state.phase != GamePhase.MENU) {
        when (state.phase) {
            GamePhase.PLAYING -> viewModel.pauseGame()
            GamePhase.PAUSED -> viewModel.resumeGame()
            else -> viewModel.returnToMenu()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                when (event.key) {
                    Key.A, Key.DirectionLeft -> {
                        keyMoveX = if (isDown) -1f else if (isUp && keyMoveX < 0f) 0f else keyMoveX
                        viewModel.setJoystickVector(keyMoveX, keyMoveFwd)
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        keyMoveX = if (isDown) 1f else if (isUp && keyMoveX > 0f) 0f else keyMoveX
                        viewModel.setJoystickVector(keyMoveX, keyMoveFwd)
                        true
                    }
                    Key.W, Key.DirectionUp -> {
                        keyMoveFwd = if (isDown) 1f else if (isUp && keyMoveFwd > 0f) 0f else keyMoveFwd
                        viewModel.setJoystickVector(keyMoveX, keyMoveFwd)
                        true
                    }
                    Key.S, Key.DirectionDown -> {
                        keyMoveFwd = if (isDown) -1f else if (isUp && keyMoveFwd < 0f) 0f else keyMoveFwd
                        viewModel.setJoystickVector(keyMoveX, keyMoveFwd)
                        true
                    }
                    Key.Spacebar -> {
                        if (isDown) viewModel.onJumpPressed()
                        true
                    }
                    Key.E -> {
                        if (isDown) viewModel.onCrushPressed()
                        true
                    }
                    Key.J -> {
                        if (isDown) viewModel.onShootPressed()
                        true
                    }
                    Key.K -> {
                        if (isDown) viewModel.setBreatheFire(true) else if (isUp) viewModel.setBreatheFire(false)
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Real-time OpenGL ES 3D World Viewport
        Game3DViewport(
            stateFlow = viewModel.uiState,
            onOverlaysProjected = { snap -> overlaySnapshot = snap },
            onOrbitDelta = viewModel::onCameraOrbitDelta,
            pipelineConfig = pipelineConfig
        )

        // Projected 3D Enemy HP Bars & Floating Damage Numbers
        if (state.phase == GamePhase.PLAYING) {
            Projected3DOverlays(snapshot = overlaySnapshot)
        }

        // Top HUD
        GameHudOverlay(
            state = state,
            onPause = { viewModel.pauseGame() },
            onToggleSound = { viewModel.toggleSound() },
            onResetCamera = { viewModel.onCameraReset() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Level / Boss Banner
        AnimatedVisibility(
            visible = state.bannerMessage != null && state.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 112.dp)
        ) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.5.dp, MoltenGold, RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = state.bannerMessage.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MoltenGold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom 3D Joystick & Action Controls
        if (state.phase == GamePhase.PLAYING) {
            ArcadeControlsBar(
                onJoystickMove = viewModel::setJoystickVector,
                onJump = viewModel::onJumpPressed,
                onCrush = viewModel::onCrushPressed,
                onShoot = viewModel::onShootPressed,
                onBreatheFire = viewModel::setBreatheFire,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        when (state.phase) {
            GamePhase.PAUSED -> ModalOverlayCard(
                title = "JUEGO EN PAUSA",
                subtitle = state.levelTitle,
                accent = MoltenGold,
                primaryLabel = "CONTINUAR",
                primaryTag = "resume_button",
                onPrimary = { viewModel.resumeGame() },
                secondaryLabel = "REINICIAR NIVEL",
                onSecondary = { viewModel.retryLevel() },
                tertiaryLabel = "MENÚ PRINCIPAL",
                onTertiary = { viewModel.returnToMenu() }
            )

            GamePhase.LEVEL_CLEAR -> ModalOverlayCard(
                title = "¡NIVEL COMPLETADO!",
                subtitle = "Puntuación: ${state.score}  •  Enemigos derrotados: ${state.enemiesDefeated}",
                accent = EmeraldFlame,
                primaryLabel = "SIGUIENTE NIVEL",
                primaryTag = "next_level_button",
                onPrimary = { viewModel.nextLevel() },
                secondaryLabel = "ELEGIR NIVEL",
                onSecondary = { viewModel.openLevelSelect() },
                tertiaryLabel = "MENÚ PRINCIPAL",
                onTertiary = { viewModel.returnToMenu() }
            )

            GamePhase.VICTORY -> ModalOverlayCard(
                title = "¡VICTORIA LEGENDARIA!",
                subtitle = "Has derrotado a los 5 guardianes elementales en 3D.\nPuntuación final: ${state.score}",
                accent = MoltenGold,
                primaryLabel = "JUGAR DE NUEVO",
                primaryTag = "play_again_button",
                onPrimary = { viewModel.startNewCampaign(1) },
                secondaryLabel = "ELEGIR NIVEL",
                onSecondary = { viewModel.openLevelSelect() },
                tertiaryLabel = "MENÚ PRINCIPAL",
                onTertiary = { viewModel.returnToMenu() }
            )

            GamePhase.GAME_OVER -> ModalOverlayCard(
                title = "HAS CAÍDO EN BATALLA",
                subtitle = "Puntuación: ${state.score}  •  ¡Vuelve a intentarlo!",
                accent = DragonCrimson,
                primaryLabel = "REINTENTAR NIVEL",
                primaryTag = "retry_button",
                onPrimary = { viewModel.retryLevel() },
                secondaryLabel = "ELEGIR NIVEL",
                onSecondary = { viewModel.openLevelSelect() },
                tertiaryLabel = "MENÚ PRINCIPAL",
                onTertiary = { viewModel.returnToMenu() }
            )

            else -> Unit
        }
    }
}

@Composable
private fun ModalOverlayCard(
    title: String,
    subtitle: String,
    accent: Color,
    primaryLabel: String,
    primaryTag: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    tertiaryLabel: String? = null,
    onTertiary: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3080506)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .border(2.dp, accent, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AshMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(primaryTag),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
                }
                if (secondaryLabel != null && onSecondary != null) {
                    OutlinedButton(
                        onClick = onSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(secondaryLabel, color = AshText, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (tertiaryLabel != null && onTertiary != null) {
                    OutlinedButton(
                        onClick = onTertiary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(tertiaryLabel, color = AshMuted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
