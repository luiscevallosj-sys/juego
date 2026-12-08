package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.model.GamePhase
import com.example.game.ui.GameScreen
import com.example.game.ui.TitleScreen
import com.example.game.viewmodel.GameViewModel
import com.example.ui.theme.DracoIgnisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DracoIgnisTheme {
                val vm: GameViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()

                if (state.phase == GamePhase.MENU) {
                    TitleScreen(
                        bestScore = state.bestScore,
                        onStartLevel = { level -> vm.startNewCampaign(level) }
                    )
                } else {
                    GameScreen(
                        state = state,
                        viewModel = vm
                    )
                }
            }
        }
    }
}
