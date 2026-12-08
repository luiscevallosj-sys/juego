package com.example.game.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEffects
import com.example.game.engine.GameEngine
import com.example.game.model.GameInputs
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import kotlinx.coroutines.Dispatchers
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
    private val engineLock = Any()

    private val _uiState = MutableStateFlow(engine.createIntroScene())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var inputs = GameInputs()

    private var loopJob: Job? = null

    init {
        startGameLoop()
    }

    fun openLevelSelect() {
        inputs = GameInputs()
        _uiState.update { it.copy(phase = GamePhase.LEVEL_SELECT) }
    }

    fun startNewCampaign(startLevel: Int = 1) {
        inputs = GameInputs()
        _uiState.update { cur ->
            synchronized(engineLock) {
                engine.startLevel(
                    levelNumber = startLevel,
                    prevScore = 0,
                    soundEnabled = cur.soundEnabled,
                    bestScore = cur.bestScore,
                    completedLevels = cur.completedLevels
                )
            }
        }
        startGameLoop()
    }

    fun nextLevel() {
        inputs = GameInputs()
        _uiState.update { cur ->
            val next = (cur.currentLevel + 1).coerceAtMost(5)
            synchronized(engineLock) {
                engine.startLevel(
                    levelNumber = next,
                    prevScore = cur.score,
                    soundEnabled = cur.soundEnabled,
                    bestScore = cur.bestScore,
                    completedLevels = cur.completedLevels
                )
            }
        }
        startGameLoop()
    }

    fun retryLevel() {
        inputs = GameInputs()
        _uiState.update { cur ->
            synchronized(engineLock) {
                engine.startLevel(
                    levelNumber = cur.currentLevel,
                    prevScore = if (cur.currentLevel == 1) 0 else cur.score / 2,
                    soundEnabled = cur.soundEnabled,
                    bestScore = cur.bestScore,
                    completedLevels = cur.completedLevels
                )
            }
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
        _uiState.update { cur ->
            synchronized(engineLock) {
                engine.createIntroScene(
                    bestScore = cur.bestScore,
                    completedLevels = cur.completedLevels,
                    soundEnabled = cur.soundEnabled
                )
            }
        }
        startGameLoop()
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
        _uiState.update { synchronized(engineLock) { engine.triggerJump(it) } }
    }

    fun onCrushPressed() {
        _uiState.update { synchronized(engineLock) { engine.triggerCrush(it) } }
    }

    fun onShootPressed() {
        _uiState.update { synchronized(engineLock) { engine.triggerShoot(it) } }
    }

    fun onCameraOrbitDelta(deltaDeg: Float) {
        _uiState.update { synchronized(engineLock) { engine.orbitCamera(it, deltaDeg) } }
    }

    fun onCameraReset() {
        _uiState.update { synchronized(engineLock) { engine.resetCameraOrbit(it) } }
    }

    private fun startGameLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch(Dispatchers.Default) {
            // Allow initial window & surface sync to complete before stepping animations
            delay(80L)
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = (nowNs - lastTimeNs) / 1_000_000_000f
                lastTimeNs = nowNs

                _uiState.update { current ->
                    when (current.phase) {
                        GamePhase.PLAYING -> synchronized(engineLock) { engine.step(current, inputs, dt) }
                        else -> current
                    }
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
