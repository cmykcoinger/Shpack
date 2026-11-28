#version 150

uniform sampler2D Sampler0;

uniform mat4 InvViewProj;
uniform vec4 CameraPos;
uniform vec4 ColorA;
uniform vec4 ColorB;
uniform vec4 Params;
uniform vec4 Params2;
uniform vec4 Light;

#define TIME      (Params.x)
#define BASE_Y    (Params.y)
#define FALLOFF   (Params.z)
#define MAX_DIST  (Params.w)

#define MODE      (int(Params2.x))
#define STEPS     (int(Params2.y))
#define NEAR_DIST (Params2.z)
#define STRENGTH  (Params2.w)

#define GLOW      (ColorB.a)
#define SIGMA     (ColorA.a)

in vec2 TexCoord;
out vec4 OutColor;

float hash13(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

vec3 hash33(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float vnoise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);

    return mix(
        mix(mix(hash13(i), hash13(i + vec3(1.0, 0.0, 0.0)), f.x),
            mix(hash13(i + vec3(0.0, 1.0, 0.0)), hash13(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
        mix(mix(hash13(i + vec3(0.0, 0.0, 1.0)), hash13(i + vec3(1.0, 0.0, 1.0)), f.x),
            mix(hash13(i + vec3(0.0, 1.0, 1.0)), hash13(i + vec3(1.0, 1.0, 1.0)), f.x), f.y),
        f.z);
}

float fbm(vec3 p, int octaves) {
    float value = 0.0;
    float amplitude = 0.55;
    float total = 0.0;

    for (int i = 0; i < 5; i++) {
        if (i >= octaves) break;
        value += vnoise(p) * amplitude;
        total += amplitude;
        p = p * 2.03 + vec3(11.7, 4.3, 19.1);
        amplitude *= 0.5;
    }

    return value / max(total, 0.0001);
}

float henyey(float cosTheta, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (12.566 * pow(max(1.0 + g2 - 2.0 * g * cosTheta, 0.0001), 1.5));
}

float embers(vec3 p) {
    vec3 q = p * 0.55 + vec3(0.0, -TIME * 0.45, 0.0);
    vec3 cell = floor(q);
    vec3 local = fract(q);

    float alive = step(0.87, hash13(cell + 31.7));
    vec3 seed = hash33(cell);
    float d = length(local - seed);
    float flicker = 0.45 + 0.55 * sin(TIME * 7.0 + seed.x * 40.0);

    return (1.0 - smoothstep(0.0, 0.32, d)) * alive * flicker;
}

float density(vec3 p, out float accent) {
    float height = exp(-max(0.0, p.y - BASE_Y) / max(1.0, FALLOFF));
    accent = 0.0;

    if (MODE == 1) {
        float drift = fbm(vec3(p.xz * 0.014, TIME * 0.05), 3);
        float band = exp(-abs(p.y - (BASE_Y + (drift - 0.5) * 7.0)) / max(1.0, FALLOFF * 0.4));
        float detail = fbm(vec3(p.xz * 0.045, TIME * 0.09), 3);
        accent = band;
        return band * (0.4 + 0.9 * detail);
    }

    if (MODE == 2) {
        float n = fbm(p * 0.042 + vec3(TIME * 0.03, -TIME * 0.05, 0.0), 3);
        accent = n;
        return height * (0.25 + 1.0 * n);
    }

    if (MODE == 3) {
        float n = fbm(p * 0.028 + vec3(TIME * 0.035, 0.0, -TIME * 0.025), 4);
        float spark = embers(p) * height;
        accent = spark;
        return height * (0.2 + 0.9 * n) + spark * 1.6;
    }

    if (MODE == 4) {
        vec3 warp = vec3(
            fbm(p * 0.018 + TIME * 0.035, 3),
            fbm(p * 0.018 + 7.31, 3),
            fbm(p * 0.018 - TIME * 0.025 + 3.17, 3));
        float n = fbm(p * 0.05 + (warp - 0.5) * 5.0, 3);
        accent = n;
        return height * smoothstep(0.28, 0.85, n) * 1.6;
    }

    float n = fbm(p * 0.032 + vec3(TIME * 0.055, TIME * 0.015, 0.0), 4);
    accent = n;
    return height * smoothstep(0.3, 0.9, n) * 1.5;
}

vec3 shade(float accent, float travel, float sun) {
    float depthMix = clamp(travel / max(MAX_DIST, 1.0), 0.0, 1.0);

    if (MODE == 1) {
        vec3 col = mix(ColorA.rgb, ColorB.rgb, clamp(accent * 0.55 + sun * GLOW, 0.0, 1.0));
        return mix(col, ColorB.rgb, depthMix * 0.25 * GLOW);
    }

    if (MODE == 2) {
        float pulse = 0.5 + 0.5 * sin(travel * 0.22 - TIME * 2.4);
        vec3 col = mix(ColorA.rgb, ColorB.rgb, clamp(accent * 0.7 + pulse * 0.5, 0.0, 1.0));
        return col * (1.0 + GLOW * (0.35 + 0.65 * pulse));
    }

    if (MODE == 3) {
        vec3 col = mix(ColorA.rgb, ColorB.rgb, depthMix * 0.35);
        return mix(col, ColorB.rgb * (1.6 + GLOW * 2.2), clamp(accent * 2.2, 0.0, 1.0));
    }

    if (MODE == 4) {
        float churn = 0.5 + 0.5 * sin(accent * 12.0 - TIME * 1.6);
        vec3 col = mix(ColorA.rgb, ColorB.rgb, clamp(accent * 1.3 - 0.15, 0.0, 1.0));
        return col * (1.0 + GLOW * churn * 0.7);
    }

    vec3 col = mix(ColorA.rgb, ColorB.rgb, clamp(sun * GLOW * 1.8 + depthMix * 0.2, 0.0, 1.0));
    return col * (1.0 + sun * GLOW * 0.8);
}

void main() {
    float depth = texture(Sampler0, TexCoord).r;

    vec4 clip = vec4(TexCoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 unprojected = InvViewProj * clip;
    vec3 offset = unprojected.xyz / unprojected.w;

    float sceneDist = length(offset);
    if (sceneDist < 0.0001) discard;

    vec3 rayDir = offset / sceneDist;
    bool isSky = depth >= 0.9999;

    float limit = min(isSky ? MAX_DIST : sceneDist, MAX_DIST);
    float entry = min(NEAR_DIST, limit);
    float span = limit - entry;
    if (span <= 0.05) discard;

    float stepLen = span / float(STEPS);
    float jitter = hash13(vec3(gl_FragCoord.xy, fract(TIME) * 97.0));
    float sun = henyey(dot(rayDir, Light.xyz), 0.72);

    float transmittance = 1.0;
    vec3 scattered = vec3(0.0);

    for (int i = 0; i < 48; i++) {
        if (i >= STEPS) break;

        float travel = entry + (float(i) + jitter) * stepLen;
        vec3 samplePos = CameraPos.xyz + rayDir * travel;

        float accent;
        float d = density(samplePos, accent) * SIGMA;
        if (d > 0.0001) {
            float absorbed = 1.0 - exp(-d * stepLen);
            scattered += shade(accent, travel, sun) * absorbed * transmittance;
            transmittance *= 1.0 - absorbed;
        }

        if (transmittance < 0.012) break;
    }

    float alpha = 1.0 - transmittance;
    if (alpha < 0.002) discard;

    vec3 color = scattered / max(alpha, 0.0001);
    alpha *= STRENGTH * (isSky ? Light.w : 1.0);
    if (alpha < 0.002) discard;

    OutColor = vec4(clamp(color, 0.0, 1.0), clamp(alpha, 0.0, 1.0));
}
