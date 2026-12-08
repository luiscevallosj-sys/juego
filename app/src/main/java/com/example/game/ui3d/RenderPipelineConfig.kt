package com.example.game.ui3d

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

data class RenderPipelineConfig(
    val glEsVersion: Int = 2,
    val preferredDepthBits: Int = 24,
    val fallbackDepthBits: Int = 16,
    val enableMsaa: Boolean = true,
    val enableDynamicPointLight: Boolean = true,
    val enableNormalMatrix: Boolean = true,
    val preserveEglContext: Boolean = true
) {
    companion object {
        fun isOpenGlEs2Supported(context: Context): Boolean {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return true
            return am.deviceConfigurationInfo.reqGlEsVersion >= 0x20000
        }
    }
}

/**
 * Selects an RGBA8888 EGL surface with 24-bit depth precision (preventing ground color
 * banding and Z-fighting) and optional 2x/4x MSAA, with graceful fallback to 16-bit depth.
 */
class EglConfigChooser3D(
    private val config: RenderPipelineConfig
) : GLSurfaceView.EGLConfigChooser {

    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val candidates = buildList {
            if (config.enableMsaa) {
                add(intArrayOf(
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, config.preferredDepthBits,
                    EGL10.EGL_SAMPLE_BUFFERS, 1,
                    EGL10.EGL_SAMPLES, 2,
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_NONE
                ))
            }
            add(intArrayOf(
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, config.preferredDepthBits,
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_NONE
            ))
            add(intArrayOf(
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, config.fallbackDepthBits,
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_NONE
            ))
            add(intArrayOf(
                EGL10.EGL_DEPTH_SIZE, config.fallbackDepthBits,
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_NONE
            ))
        }

        val numConfig = IntArray(1)
        val chosen = arrayOfNulls<EGLConfig>(1)
        for (spec in candidates) {
            if (egl.eglChooseConfig(display, spec, chosen, 1, numConfig) && numConfig[0] > 0) {
                chosen[0]?.let { return it }
            }
        }
        throw IllegalStateException("No se encontró una configuración EGL compatible con OpenGL ES 2.0")
    }
}
