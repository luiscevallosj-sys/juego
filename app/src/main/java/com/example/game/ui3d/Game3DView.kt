package com.example.game.ui3d

import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.model.GameUiState
import kotlinx.coroutines.flow.StateFlow

private class GlViewHolder {
    var view: GLSurfaceView? = null
    var isResumed: Boolean = false

    fun resumeIfNeeded() {
        val v = view ?: return
        if (!isResumed) {
            isResumed = true
            v.onResume()
        }
    }

    fun pauseIfNeeded() {
        val v = view ?: return
        if (isResumed) {
            isResumed = false
            v.onPause()
        }
    }
}

@Composable
fun Game3DViewport(
    stateFlow: StateFlow<GameUiState>,
    onOverlaysProjected: (OverlayProjectionSnapshot) -> Unit,
    onOrbitDelta: (Float) -> Unit,
    pipelineConfig: RenderPipelineConfig = RenderPipelineConfig(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val holder = remember { GlViewHolder() }

    val renderer = remember(pipelineConfig) {
        var lastPostNs = 0L
        var lastWasEmpty = true
        Game3DRenderer(
            context = context,
            pipelineConfig = pipelineConfig,
            onOverlaysProjected = { snap ->
                val isEmpty = snap.enemyBars.isEmpty() && snap.floatingTexts.isEmpty()
                if (isEmpty && lastWasEmpty) return@Game3DRenderer
                val now = System.nanoTime()
                if (now - lastPostNs >= 32_000_000L || (isEmpty && !lastWasEmpty)) {
                    lastPostNs = now
                    lastWasEmpty = isEmpty
                    mainHandler.post { onOverlaysProjected(snap) }
                }
            }
        ).apply {
            latestState = stateFlow.value
        }
    }

    LaunchedEffect(stateFlow, renderer) {
        stateFlow.collect { latest ->
            renderer.latestState = latest
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> holder.resumeIfNeeded()
                Lifecycle.Event.ON_PAUSE -> holder.pauseIfNeeded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            holder.resumeIfNeeded()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mainHandler.removeCallbacksAndMessages(null)
            holder.pauseIfNeeded()
        }
    }

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(pipelineConfig.glEsVersion)
                setEGLConfigChooser(EglConfigChooser3D(pipelineConfig))
                preserveEGLContextOnPause = pipelineConfig.preserveEglContext
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                holder.view = this
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    holder.resumeIfNeeded()
                }
            }
        },
        update = {},
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    onOrbitDelta(-dragAmount * 0.25f)
                }
            }
    )
}
