package com.example

import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.model.GamePhase
import com.example.game.ui.GameScreen
import com.example.game.ui.LevelSelectScreen
import com.example.game.ui.TitleScreen
import com.example.game.ui3d.RenderPipelineConfig
import com.example.game.viewmodel.GameViewModel
import com.example.ui.theme.DracoIgnisTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private data class AppShellUi(
    val phase: GamePhase,
    val bestScore: Int,
    val soundEnabled: Boolean,
    val completedLevels: Set<Int>
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val pipelineConfig = RenderPipelineConfig(
            glEsVersion = 2,
            preferredDepthBits = 24,
            fallbackDepthBits = 16,
            enableMsaa = true,
            enableDynamicPointLight = true,
            enableNormalMatrix = true,
            preserveEglContext = true
        )
        if (!RenderPipelineConfig.isOpenGlEs2Supported(this)) {
            Log.w("MainActivity", "Device reported GL ES version < 2.0; attempting pipeline fallback")
        }

        setContent {
            DracoIgnisTheme {
                val vm: GameViewModel = viewModel()
                val shellFlow = remember(vm) {
                    vm.uiState
                        .map { AppShellUi(it.phase, it.bestScore, it.soundEnabled, it.completedLevels) }
                        .distinctUntilChanged()
                }
                val shell by shellFlow.collectAsStateWithLifecycle(
                    initialValue = AppShellUi(
                        phase = vm.uiState.value.phase,
                        bestScore = vm.uiState.value.bestScore,
                        soundEnabled = vm.uiState.value.soundEnabled,
                        completedLevels = vm.uiState.value.completedLevels
                    )
                )

                val keepScreenOn = shell.phase == GamePhase.PLAYING
                DisposableEffect(keepScreenOn) {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                when (shell.phase) {
                    GamePhase.MENU -> {
                        TitleScreen(
                            bestScore = shell.bestScore,
                            soundEnabled = shell.soundEnabled,
                            onToggleSound = { vm.toggleSound() },
                            onStartAdventure = { vm.openLevelSelect() }
                        )
                    }
                    GamePhase.LEVEL_SELECT -> {
                        LevelSelectScreen(
                            completedLevels = shell.completedLevels,
                            bestScore = shell.bestScore,
                            onSelectLevel = { level -> vm.startNewCampaign(level) },
                            onBack = { vm.returnToMenu() }
                        )
                    }
                    else -> {
                        val state by vm.uiState.collectAsStateWithLifecycle()
                        GameScreen(
                            state = state,
                            viewModel = vm,
                            pipelineConfig = pipelineConfig
                        )
                    }
                }
            }
        }
    }
}
