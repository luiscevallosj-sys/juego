package com.example.game.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEffects
import com.example.game.engine.GameEngine
import com.example.game.model.GameInputs
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel : ViewModel() {

    private val sfx = SoundEffects()
    private val engine = GameEngine(sfx)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var inputs = GameInputs()

    private var loopJob: Job? = null

    fun startNewCampaign(startLevel: Int = 1) {
        inputs = GameInputs()
        _uiState.update { cur ->
            engine.startLevel(
                levelNumber = startLevel,
                prevScore = 0,
                soundEnabled = cur.soundEnabled,
                bestScore = cur.bestScore
            )
        }
        startGameLoop()
    }

    fun nextLevel() {
        inputs = GameInputs()
        val cur = _uiState.value
        val next = (cur.currentLevel + 1).coerceAtMost(3)
        _uiState.update {
            engine.startLevel(
                levelNumber = next,
                prevScore = cur.score,
                soundEnabled = cur.soundEnabled,
                bestScore = cur.bestScore
            )
        }
        startGameLoop()
    }

    fun retryLevel() {
        inputs = GameInputs()
        val cur = _uiState.value
        _uiState.update {
            engine.startLevel(
                levelNumber = cur.currentLevel,
                prevScore = if (cur.currentLevel == 1) 0 else cur.score / 2,
                soundEnabled = cur.soundEnabled,
                bestScore = cur.bestScore
            )
        }
        startGameLoop()
    }

    fun pauseGame() {
        inputs = GameInputs()
        _uiState.update { if (it.phase == GamePhase.PLAYING) it.copy(phase = GamePhase.PAUSED) else it }
    }

    fun resumeGame() {
        _uiState.update { if (it.phase == GamePhase.PAUSED) it.copy(phase = GamePhase.PLAYING) else it }
        startGameLoop()
    }

    fun returnToMenu() {
        inputs = GameInputs()
        loopJob?.cancel()
        _uiState.update { it.copy(phase = GamePhase.MENU) }
    }

    fun toggleSound() {
        _uiState.update {
            val next = !it.soundEnabled
            sfx.enabled = next
            it.copy(soundEnabled = next)
        }
    }

    fun setJoystickVector(moveX: Float, moveForward: Float) {
        inputs = inputs.copy(
            moveX = moveX.coerceIn(-1f, 1f),
            moveForward = moveForward.coerceIn(-1f, 1f)
        )
    }

    fun setBreatheFire(pressed: Boolean) {
        inputs = inputs.copy(breatheFire = pressed)
    }

    fun onJumpPressed() {
        _uiState.update { engine.triggerJump(it) }
    }

    fun onCrushPressed() {
        _uiState.update { engine.triggerCrush(it) }
    }

    fun onShootPressed() {
        _uiState.update { engine.triggerShoot(it) }
    }

    fun onCameraOrbitDelta(deltaDeg: Float) {
        _uiState.update { engine.orbitCamera(it, deltaDeg) }
    }

    fun onCameraReset() {
        _uiState.update { engine.resetCameraOrbit(it) }
    }

    private fun startGameLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = (nowNs - lastTimeNs) / 1_000_000_000f
                lastTimeNs = nowNs

                val current = _uiState.value
                if (current.phase == GamePhase.PLAYING) {
                    _uiState.value = engine.step(current, inputs, dt)
                }
                delay(16L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        sfx.release()
    }
}
