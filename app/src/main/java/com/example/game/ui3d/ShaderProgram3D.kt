package com.example.game.ui3d

import android.opengl.GLES20
import android.util.Log

/**
 * Multi-light, textured OpenGL ES 2.0 Shader Program with:
 * - Inverse-transpose uNormalMatrix for accurate lighting under non-uniform scaling
 * - Hemisphere sky/ground ambient lighting
 * - Directional sunlight + Blinn-Phong specular highlights
 * - Dynamic point light for dragon fire, torches, and bioluminescent forest glow
 * - Fresnel rim lighting for crisp dragon & boss silhouettes
 * - High-precision multi-texture terrain splatting for Lost Forest
 * - Exponential atmospheric fog
 */
class ShaderProgram3D {

    var programId: Int = 0; private set

    var aPositionLoc = 0; private set
    var aNormalLoc = 0; private set
    var aTexCoordLoc = 0; private set

    var uMvpLoc = 0; private set
    var uModelLoc = 0; private set
    var uNormalMatLoc = 0; private set
    var uColorLoc = 0; private set
    var uEmissiveLoc = 0; private set
    var uCameraPosLoc = 0; private set
    var uSunDirLoc = 0; private set
    var uSunColorLoc = 0; private set
    var uSkyColorLoc = 0; private set
    var uGroundColorLoc = 0; private set
    var uPointLightPosLoc = 0; private set
    var uPointLightColorLoc = 0; private set
    var uPointLightRadiusLoc = 0; private set
    var uFogColorLoc = 0; private set
    var uRimColorLoc = 0; private set
    var uSpecularStrengthLoc = 0; private set
    var uShininessLoc = 0; private set
    var uTexScaleLoc = 0; private set
    var uRenderModeLoc = 0; private set
    var uTimeLoc = 0; private set

    var uTexPrimaryLoc = 0; private set
    var uTexDirtLoc = 0; private set
    var uTexMudLoc = 0; private set
    var uTexWaterLoc = 0; private set

    fun compile() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(it, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                Log.e(TAG, "Shader link failed: ${GLES20.glGetProgramInfoLog(it)}")
            }
        }
        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uMvpLoc = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uNormalMatLoc = GLES20.glGetUniformLocation(programId, "uNormalMatrix")
        uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uSunDirLoc = GLES20.glGetUniformLocation(programId, "uSunDir")
        uSunColorLoc = GLES20.glGetUniformLocation(programId, "uSunColor")
        uSkyColorLoc = GLES20.glGetUniformLocation(programId, "uSkyColor")
        uGroundColorLoc = GLES20.glGetUniformLocation(programId, "uGroundColor")
        uPointLightPosLoc = GLES20.glGetUniformLocation(programId, "uPointLightPos")
        uPointLightColorLoc = GLES20.glGetUniformLocation(programId, "uPointLightColor")
        uPointLightRadiusLoc = GLES20.glGetUniformLocation(programId, "uPointLightRadius")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uRimColorLoc = GLES20.glGetUniformLocation(programId, "uRimColor")
        uSpecularStrengthLoc = GLES20.glGetUniformLocation(programId, "uSpecularStrength")
        uShininessLoc = GLES20.glGetUniformLocation(programId, "uShininess")
        uTexScaleLoc = GLES20.glGetUniformLocation(programId, "uTexScale")
        uRenderModeLoc = GLES20.glGetUniformLocation(programId, "uRenderMode")
        uTimeLoc = GLES20.glGetUniformLocation(programId, "uTime")

        uTexPrimaryLoc = GLES20.glGetUniformLocation(programId, "uTexPrimary")
        uTexDirtLoc = GLES20.glGetUniformLocation(programId, "uTexDirt")
        uTexMudLoc = GLES20.glGetUniformLocation(programId, "uTexMud")
        uTexWaterLoc = GLES20.glGetUniformLocation(programId, "uTexWater")
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($type): ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val TAG = "ShaderProgram3D"

        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform mat4 uNormalMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            varying float vDepth;
            void main() {
                vec4 clipPos = uMVPMatrix * aPosition;
                gl_Position = clipPos;
                vNormal = normalize((uNormalMatrix * vec4(aNormal, 0.0)).xyz);
                vWorldPos = (uModelMatrix * aPosition).xyz;
                vTexCoord = aTexCoord;
                vDepth = clipPos.w;
            }
        """

        private const val FRAGMENT_SHADER = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif

            uniform vec4 uColor;
            uniform vec3 uEmissive;
            uniform vec3 uCameraPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uPointLightPos;
            uniform vec3 uPointLightColor;
            uniform float uPointLightRadius;
            uniform vec3 uFogColor;
            uniform vec3 uRimColor;
            uniform float uSpecularStrength;
            uniform float uShininess;
            uniform float uTexScale;
            uniform float uRenderMode;
            uniform float uTime;

            uniform sampler2D uTexPrimary;
            uniform sampler2D uTexDirt;
            uniform sampler2D uTexMud;
            uniform sampler2D uTexWater;

            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            varying float vDepth;

            void main() {
                vec3 n = normalize(vNormal);
                vec3 sunDir = normalize(uSunDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);

                vec3 albedo = uColor.rgb;
                float specBoost = uSpecularStrength;
                float shininess = max(uShininess, 2.0);

                if (uRenderMode > 1.5 && uRenderMode < 2.5 && n.y > 0.65) {
                    // Lost Forest multi-texture splatting: Grass + Dirt trail + Mud bank + Rippling Swamp Water
                    vec2 worldUv = vWorldPos.xz * 0.16;
                    vec3 grassSample = texture2D(uTexPrimary, worldUv).rgb;
                    vec3 dirtSample = texture2D(uTexDirt, worldUv * 1.35).rgb;
                    vec3 mudSample = texture2D(uTexMud, worldUv * 1.15).rgb;
                    vec2 waterUv1 = worldUv * 1.1 + vec2(uTime * 0.025, -uTime * 0.018);
                    vec2 waterUv2 = worldUv * 0.85 - vec2(uTime * 0.015, uTime * 0.022);
                    vec3 waterSample = (texture2D(uTexWater, waterUv1).rgb + texture2D(uTexWater, waterUv2).rgb) * 0.5;

                    float wx = vWorldPos.x;
                    float wz = vWorldPos.z;
                    float n2 = cos(wx * 0.52 - wz * 0.43) * 0.5 + 0.5;
                    vec3 floorCol = grassSample * vec3(0.95, 1.08, 0.90);

                    // Winding dirt path across the 266u valley
                    float trailX = sin(wz * 0.045) * 5.0;
                    float trailDist = abs(wx - trailX) + (n2 - 0.5) * 1.2;
                    float trailMask = 1.0 - smoothstep(1.3, 3.0, trailDist);
                    floorCol = mix(floorCol, dirtSample * 1.12, trailMask * 0.88);

                    // Four curved swamp lagoons (z ~ -38, -86, -138, -184)
                    float warp = sin(wx * 0.42) * 1.15 + cos(wz * 0.38) * 1.15;
                    float d1 = length(vec2(wx * 0.72, wz + 38.0)) + warp;
                    float d2 = length(vec2((wx - 0.5) * 0.68, wz + 86.0)) - warp * 0.8;
                    float d3 = length(vec2(wx * 0.68, wz + 138.0)) + warp * 0.9;
                    float d4 = length(vec2(wx * 0.70, wz + 184.0)) - warp * 0.7;
                    float swampDist = min(min(d1, d2), min(d3, d4));

                    float mudMask = 1.0 - smoothstep(6.2, 8.2, swampDist);
                    float waterMask = 1.0 - smoothstep(4.8, 5.7, swampDist);

                    floorCol = mix(floorCol, mudSample * 1.08, mudMask);
                    floorCol = mix(floorCol, waterSample * 1.18, waterMask);
                    specBoost = mix(specBoost, 0.52, waterMask);
                    shininess = mix(shininess, 42.0, waterMask);
                    albedo = floorCol;
                } else if (uRenderMode > 0.5 && uRenderMode < 1.5 && n.y > 0.65) {
                    // World-space stone tile texture for Levels 2-5 platforms
                    vec2 worldUv = vWorldPos.xz * 0.24;
                    vec3 tileSample = texture2D(uTexPrimary, worldUv).rgb;
                    albedo = uColor.rgb * tileSample * 1.12;
                } else {
                    // Standard object texture sampling (bark, leaves, dragon scales, rock, GLB/OBJ maps)
                    vec2 uv = vTexCoord * uTexScale;
                    vec3 texSample = texture2D(uTexPrimary, uv).rgb;
                    albedo = uColor.rgb * texSample;
                }

                // Hemisphere sky/ground ambient + directional sun + Blinn-Phong specular
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * albedo;
                float diff = max(dot(n, sunDir), 0.0);
                vec3 diffuse = diff * uSunColor * albedo;

                vec3 halfVec = normalize(sunDir + viewDir);
                float specAngle = max(dot(n, halfVec), 0.0);
                float spec = pow(specAngle, shininess) * specBoost;
                vec3 specular = spec * uSunColor;

                // Dynamic Point Light (dragon fire / forest bioluminescence / elemental aura)
                vec3 toLight = uPointLightPos - vWorldPos;
                float distToLight = length(toLight);
                float atten = clamp(1.0 - distToLight / max(uPointLightRadius, 0.1), 0.0, 1.0);
                atten = atten * atten;
                vec3 pDir = toLight / max(distToLight, 0.001);
                float pDiff = max(dot(n, pDir), 0.0);
                vec3 pointContrib = uPointLightColor * albedo * pDiff * atten;

                // Fresnel rim highlight
                float rimTerm = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0);
                vec3 rim = rimTerm * uRimColor;

                vec3 lit = ambient + diffuse + specular + pointContrib + rim + uEmissive;

                float fogFactor = clamp((vDepth - 38.0) / 86.0, 0.0, 0.78);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a);
            }
        """
    }
}
