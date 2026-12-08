package snake3d.graphics;

/**
 * GLSL 330 Core shaders for shadow depth pass, PBR-inspired 3D lighting, HDR bloom, ACES composite, and HUD overlay.
 */
public final class Shaders {
    private Shaders() {
    }

    public static final String SHADOW_VERT = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            uniform mat4 uLightSpaceMatrix;
            uniform mat4 uModel;
            void main() {
                gl_Position = uLightSpaceMatrix * uModel * vec4(aPos, 1.0);
            }
            """;

    public static final String SHADOW_FRAG = """
            #version 330 core
            void main() {
            }
            """;

    public static final String SCENE_VERT = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            layout (location = 1) in vec3 aNormal;
            layout (location = 2) in vec2 aUv;

            uniform mat4 uModel;
            uniform mat4 uViewProj;
            uniform mat4 uLightSpaceMatrix;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vUv;
            out vec4 vLightSpacePos;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = mat3(transpose(inverse(uModel))) * aNormal;
                vUv = aUv;
                vLightSpacePos = uLightSpaceMatrix * worldPos;
                gl_Position = uViewProj * worldPos;
            }
            """;

    public static final String SCENE_FRAG = """
            #version 330 core
            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vUv;
            in vec4 vLightSpacePos;

            uniform vec3 uCamPos;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;

            uniform vec3 uBaseColor;
            uniform float uRoughness;
            uniform float uMetallic;
            uniform vec3 uEmissiveColor;
            uniform float uEmissiveStrength;
            uniform float uAlpha;
            uniform int uTileMode;

            uniform vec3 uTileTrimColor;
            uniform float uTileTrimStrength;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform vec3 uRimColor;

            uniform sampler2D uShadowMap;

            uniform vec3 uPointPos[4];
            uniform vec3 uPointColor[4];
            uniform float uPointIntensity[4];

            out vec4 FragColor;

            const float PI = 3.14159265359;

            float distributionGGX(vec3 N, vec3 H, float roughness) {
                float a = roughness * roughness;
                float a2 = a * a;
                float NdotH = max(dot(N, H), 0.0);
                float NdotH2 = NdotH * NdotH;
                float denom = (NdotH2 * (a2 - 1.0) + 1.0);
                return a2 / max(PI * denom * denom, 0.0001);
            }

            float geometrySchlickGGX(float NdotV, float roughness) {
                float r = roughness + 1.0;
                float k = (r * r) / 8.0;
                return NdotV / max(NdotV * (1.0 - k) + k, 0.0001);
            }

            float geometrySmith(vec3 N, vec3 V, vec3 L, float roughness) {
                float NdotV = max(dot(N, V), 0.0);
                float NdotL = max(dot(N, L), 0.0);
                return geometrySchlickGGX(NdotV, roughness) * geometrySchlickGGX(NdotL, roughness);
            }

            vec3 fresnelSchlick(float cosTheta, vec3 F0) {
                return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
            }

            vec3 evaluatePBR(vec3 N, vec3 V, vec3 L, vec3 radiance, vec3 albedo, float roughness, float metallic, vec3 F0) {
                vec3 H = normalize(V + L);
                float NDF = distributionGGX(N, H, roughness);
                float G = geometrySmith(N, V, L, roughness);
                vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);

                vec3 numerator = NDF * G * F;
                float denom = 4.0 * max(dot(N, V), 0.0) * max(dot(N, L), 0.0) + 0.0001;
                vec3 specular = numerator / denom;

                vec3 kS = F;
                vec3 kD = (vec3(1.0) - kS) * (1.0 - metallic);
                float NdotL = max(dot(N, L), 0.0);
                return (kD * albedo / PI + specular) * radiance * NdotL;
            }

            float computeShadow(vec4 lightSpacePos, vec3 N, vec3 L) {
                vec3 projCoords = lightSpacePos.xyz / lightSpacePos.w;
                projCoords = projCoords * 0.5 + 0.5;
                if (projCoords.z > 1.0 || projCoords.x < 0.0 || projCoords.x > 1.0 || projCoords.y < 0.0 || projCoords.y > 1.0) {
                    return 0.0;
                }
                float bias = max(0.0025 * (1.0 - dot(N, L)), 0.0006);
                vec2 texelSize = 1.0 / textureSize(uShadowMap, 0);
                float shadow = 0.0;
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        float pcfDepth = texture(uShadowMap, projCoords.xy + vec2(x, y) * texelSize).r;
                        shadow += (projCoords.z - bias > pcfDepth) ? 1.0 : 0.0;
                    }
                }
                return shadow / 9.0;
            }

            void main() {
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);

                vec3 albedo = uBaseColor;
                float roughness = clamp(uRoughness, 0.05, 1.0);
                vec3 emissive = uEmissiveColor * uEmissiveStrength;

                if (uTileMode == 1) {
                    // Subtle beveled tile inner-edge micro-trim and slight surface polish
                    vec2 edgeDist = min(vUv, 1.0 - vUv);
                    float minEdge = min(edgeDist.x, edgeDist.y);
                    float borderGlow = smoothstep(0.085, 0.015, minEdge) * smoothstep(0.0, 0.025, minEdge);
                    float centerSoft = smoothstep(0.0, 0.45, length(vUv - 0.5));
                    albedo = mix(albedo * 1.10, albedo * 0.88, centerSoft);
                    roughness = clamp(roughness - 0.05 * (1.0 - centerSoft), 0.12, 1.0);
                    emissive += uTileTrimColor * borderGlow * uTileTrimStrength;
                }

                vec3 F0 = mix(vec3(0.04), albedo, uMetallic);
                vec3 L = normalize(uLightDir);

                float shadow = computeShadow(vLightSpacePos, N, L);
                vec3 Lo = evaluatePBR(N, V, L, uLightColor, albedo, roughness, uMetallic, F0) * (1.0 - shadow * 0.82);

                // Dynamic point lights (ruby food, golden bonus, snake head glow, burst)
                for (int i = 0; i < 4; i++) {
                    if (uPointIntensity[i] > 0.001) {
                        vec3 toLight = uPointPos[i] - vWorldPos;
                        float dist = length(toLight);
                        vec3 pL = toLight / max(dist, 0.0001);
                        float attenuation = 1.0 / (1.0 + 0.35 * dist + 0.22 * dist * dist);
                        vec3 radiance = uPointColor[i] * uPointIntensity[i] * attenuation;
                        Lo += evaluatePBR(N, V, pL, radiance, albedo, roughness, uMetallic, F0);
                    }
                }

                // Hemisphere ambient + subtle Fresnel rim separation
                float hemi = 0.5 * N.y + 0.5;
                vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * albedo * (1.0 - uMetallic * 0.45);

                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.4);
                vec3 rimLight = uRimColor * rim * (1.0 - roughness * 0.6) * 0.45;

                vec3 color = ambient + Lo + rimLight + emissive;
                FragColor = vec4(color, uAlpha);
            }
            """;

    public static final String QUAD_VERT = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            layout (location = 2) in vec2 aUv;
            out vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = vec4(aPos.xy, 0.0, 1.0);
            }
            """;

    public static final String BRIGHT_PASS_FRAG = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uSceneTex;
            uniform float uThreshold;
            out vec4 FragColor;

            void main() {
                vec3 hdr = texture(uSceneTex, vUv).rgb;
                float brightness = max(hdr.r, max(hdr.g, hdr.b));
                float knee = 0.35;
                float soft = clamp((brightness - uThreshold + knee) / (2.0 * knee), 0.0, 1.0);
                soft = soft * soft;
                float weight = max(brightness - uThreshold, 0.0) + soft * knee * 0.5;
                vec3 result = (brightness > 0.0001) ? hdr * (weight / brightness) : vec3(0.0);
                FragColor = vec4(max(result, vec3(0.0)), 1.0);
            }
            """;

    public static final String BLUR_FRAG = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uImage;
            uniform int uHorizontal;
            out vec4 FragColor;

            const float weights[5] = float[](0.227027, 0.1945946, 0.1216216, 0.054054, 0.016216);

            void main() {
                vec2 texel = 1.0 / textureSize(uImage, 0);
                vec3 result = texture(uImage, vUv).rgb * weights[0];
                vec2 stepDir = (uHorizontal == 1) ? vec2(texel.x, 0.0) : vec2(0.0, texel.y);
                for (int i = 1; i < 5; i++) {
                    vec2 offset = stepDir * float(i);
                    result += texture(uImage, vUv + offset).rgb * weights[i];
                    result += texture(uImage, vUv - offset).rgb * weights[i];
                }
                FragColor = vec4(result, 1.0);
            }
            """;

    public static final String COMPOSITE_FRAG = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uSceneTex;
            uniform sampler2D uBloomTex;
            uniform float uBloomStrength;
            uniform float uExposure;
            out vec4 FragColor;

            vec3 acesFilm(vec3 x) {
                const float a = 2.51;
                const float b = 0.03;
                const float c = 2.43;
                const float d = 0.59;
                const float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            void main() {
                vec3 hdr = texture(uSceneTex, vUv).rgb;
                vec3 bloom = texture(uBloomTex, vUv).rgb;
                vec3 color = (hdr + bloom * uBloomStrength) * uExposure;

                color = acesFilm(color);

                // Subtle vignette framing
                vec2 d = vUv - 0.5;
                float vig = 1.0 - dot(d, d) * 0.28;
                color *= clamp(vig, 0.72, 1.0);

                color = pow(color, vec3(1.0 / 2.2));
                FragColor = vec4(color, 1.0);
            }
            """;

    public static final String HUD_VERT = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            layout (location = 2) in vec2 aUv;
            out vec2 vUv;
            void main() {
                // Flip V so Java2D top-down BufferedImage maps right-side up to OpenGL screen space
                vUv = vec2(aUv.x, 1.0 - aUv.y);
                gl_Position = vec4(aPos.xy, 0.0, 1.0);
            }
            """;

    public static final String HUD_FRAG = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uHudTex;
            out vec4 FragColor;
            void main() {
                FragColor = texture(uHudTex, vUv);
            }
            """;
}
