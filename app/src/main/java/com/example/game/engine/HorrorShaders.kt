package com.example.game.engine

import android.opengl.GLES30
import android.util.Log

object HorrorShaders {

    const val VERTEX_SHADER = """#version 300 es
        layout(location = 0) in vec3 aPosition;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aTexCoord;

        uniform mat4 uModel;
        uniform mat4 uViewProj;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vTexCoord;

        void main() {
            vec4 worldPos = uModel * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vTexCoord = aTexCoord;
            gl_Position = uViewProj * worldPos;
        }
    """

    const val FRAGMENT_SHADER = """#version 300 es
        precision highp float;

        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vTexCoord;

        uniform sampler2D uTexture;
        uniform vec3 uCameraPos;
        uniform vec3 uCameraDir;
        uniform float uFlashlightPower;
        uniform float uBrightness;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uEmissive;
        uniform vec3 uTint;

        #define MAX_LIGHTS 6
        uniform int uLightCount;
        uniform vec3 uLightPos[MAX_LIGHTS];
        uniform vec3 uLightColor[MAX_LIGHTS];
        uniform float uLightIntensity[MAX_LIGHTS];

        out vec4 fragColor;

        void main() {
            vec4 texColor = texture(uTexture, vTexCoord);
            vec3 albedo = texColor.rgb * uTint;

            // Micro-bump surface normal perturbation from texture luminance gradient
            float lum = dot(texColor.rgb, vec3(0.299, 0.587, 0.114));
            vec3 dPosX = dFdx(vWorldPos);
            vec3 dPosY = dFdy(vWorldPos);
            float dLumX = dFdx(lum);
            float dLumY = dFdy(lum);
            vec3 bump = normalize(vNormal - (dPosX * dLumX + dPosY * dLumY) * 1.6);
            vec3 N = normalize(mix(normalize(vNormal), bump, 0.45));
            vec3 V = normalize(uCameraPos - vWorldPos);

            // Ambient + floor contact crevice shadow
            float creviceAO = smoothstep(0.0, 0.45, vWorldPos.y) * 0.35 + 0.65;
            vec3 lighting = uAmbientColor * (0.55 + uBrightness * 1.1) * creviceAO;

            // Dynamic flickering point lights
            for (int i = 0; i < MAX_LIGHTS; i++) {
                if (i >= uLightCount) break;
                vec3 toLight = uLightPos[i] - vWorldPos;
                float dist = length(toLight);
                vec3 L = toLight / max(dist, 0.001);
                float atten = uLightIntensity[i] / (1.0 + 0.18 * dist + 0.085 * dist * dist);
                float diff = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 24.0) * 0.25;
                lighting += uLightColor[i] * (diff + spec) * atten;
            }

            // Realistic first-person Flashlight Spotlight
            if (uFlashlightPower > 0.01) {
                vec3 toFrag = vWorldPos - uCameraPos;
                float dist = length(toFrag);
                vec3 dirToFrag = toFrag / max(dist, 0.001);
                float theta = dot(dirToFrag, normalize(uCameraDir));
                float innerCut = 0.945; // ~19 deg tight bright core
                float outerCut = 0.790; // ~38 deg soft outer spill
                float spot = clamp((theta - outerCut) / (innerCut - outerCut), 0.0, 1.0);
                spot = spot * spot * (3.0 - 2.0 * spot);

                float atten = 1.0 / (1.0 + 0.06 * dist + 0.022 * dist * dist);
                vec3 L = -dirToFrag;
                float diff = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 36.0) * 0.38;

                // Subtle tungsten warm beam core + cooler edge
                vec3 beamColor = mix(vec3(0.80, 0.86, 0.95), vec3(1.0, 0.94, 0.82), spot);
                lighting += beamColor * (diff * 1.9 + spec) * spot * atten * uFlashlightPower;
            }

            vec3 litColor = albedo * lighting + uEmissive;

            // Volumetric Distance + Low-Lying Ground Fog
            float viewDist = length(uCameraPos - vWorldPos);
            float groundMist = exp(-max(vWorldPos.y, 0.0) * 0.55) * 0.38;
            float fogFactor = 1.0 - exp(-pow(viewDist * (uFogDensity + groundMist * 0.025), 1.45));
            fogFactor = clamp(fogFactor, 0.0, 0.96);

            vec3 finalColor = mix(litColor, uFogColor, fogFactor);

            // Subtle filmic tone mapping
            finalColor = finalColor / (finalColor + vec3(0.65));
            finalColor = pow(finalColor, vec3(1.0 / 1.15));

            fragColor = vec4(finalColor, 1.0);
        }
    """

    fun compileProgram(): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vs)
        GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        val status = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("HorrorShaders", "Program link failed: ${GLES30.glGetProgramInfoLog(program)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("HorrorShaders", "Shader compile failed: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
