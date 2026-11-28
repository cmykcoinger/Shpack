#version 150

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;   // сцена до рук
uniform sampler2D Sampler1;   // размытая сцена
uniform sampler2D Sampler2;   // маска рук

uniform vec4 Resolution;   // x=width, y=height, z=saturation, w=doReflect
uniform vec4 TintColor;    // rgb оттенок
uniform vec4 Settings;     // x=tintIntensity, y=edgeGlowIntensity, z=edgeSoftness(px), w=unused
uniform vec4 IceParams;    // x=time(sec), y=iceIntensity, z=frostScale, w=crackIntensity
uniform vec4 SmokeParams;  // x=smokeAmount, y=smokeScale, z=smokeSpeed, w=smokeReach(px)

// ---------- noise helpers ----------
float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 345.45));
    p += dot(p, p + 34.345);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 5; i++) {
        v += amp * vnoise(p);
        p *= 2.02;
        amp *= 0.5;
    }
    return v;
}

vec3 adjustSaturation(vec3 color, float saturation) {
    float gray = dot(color, vec3(0.299, 0.587, 0.114));
    return mix(vec3(gray), color, saturation);
}

// сглаженная маска — усреднённый диск: и антиалиас силуэта, и нормаль преломления
float softMask(vec2 uv, float r) {
    vec2 px = r / Resolution.xy;
    float s = texture(Sampler2, uv).r;
    float w = 1.0;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5235987756; // 2pi/12
        vec2 d = vec2(cos(a), sin(a));
        s += texture(Sampler2, uv + d * px).r * 0.6;
        s += texture(Sampler2, uv + d * px * 0.55).r * 0.9;
        w += 1.5;
    }
    return s / w;
}

// широкий многокольцевой блюр маски — скругляет ступеньки силуэта
float edgeCoverage(vec2 uv, float r) {
    vec2 px = r / Resolution.xy;
    float s = texture(Sampler2, uv).r;
    float w = 1.0;
    for (int ring = 1; ring <= 4; ring++) {
        float rr = float(ring) / 4.0;
        float wr = 1.0 - rr * 0.45;
        for (int i = 0; i < 12; i++) {
            float a = float(i) * 0.5235987756 + rr * 0.6; // сдвиг углов по кольцам
            vec2 d = vec2(cos(a), sin(a)) * px * rr;
            s += texture(Sampler2, uv + d).r * wr;
            w += wr;
        }
    }
    return s / w;
}

// источник дымки: сколько силуэта лежит ниже этого пикселя, с боковым покачиванием
float smokeSource(vec2 uv, float reachPx, float t, float spd) {
    float src = 0.0;
    for (int i = 0; i <= 8; i++) {
        float f = float(i) / 8.0;
        float wob = (vnoise(vec2(uv.x * 40.0, t * spd * 1.5 + f * 4.0)) - 0.5)
                  * reachPx * 0.30;
        vec2 off = vec2(wob / Resolution.x, -(f * reachPx) / Resolution.y);
        float m = texture(Sampler2, uv + off).r;
        src = max(src, m * (1.0 - f * 0.80));
    }
    return src;
}

void main() {
    vec4 scene = texture(Sampler0, TexCoord);
    float maskValue = texture(Sampler2, TexCoord).r;

    float time = IceParams.x;
    float smokeAmount = SmokeParams.x;
    float smokeScale = max(0.5, SmokeParams.y);
    float smokeSpeed = SmokeParams.z;
    float smokeReach = SmokeParams.w;

    float saturation = Resolution.z;
    float doReflect = Resolution.w;
    float tintIntensity = Settings.x;

    float refractStrength = IceParams.y;          // насколько сильно гнутся края
    float refractReach = max(2.0, IceParams.z);   // ширина полосы искажения (px)

    // радиус сглаживания кромки в px (0 = силуэт копирует предмет)
    float edgeSmoothPx = max(0.0, Settings.z);

    // нормали преломления всегда нужен широкий радиус, иначе градиент — шум
    float gradPx = max(edgeSmoothPx, 8.0);

    // ---- быстрый выход: пиксели далеко от руки не считаем ----
    float dilatePx = (refractStrength > 0.001 ? gradPx : max(edgeSmoothPx, 1.0)) + 2.0;
    vec2 dpx = vec2(dilatePx) / Resolution.xy;
    float md = maskValue;
    md = max(md, texture(Sampler2, TexCoord + vec2(dpx.x, 0.0)).r);
    md = max(md, texture(Sampler2, TexCoord - vec2(dpx.x, 0.0)).r);
    md = max(md, texture(Sampler2, TexCoord + vec2(0.0, dpx.y)).r);
    md = max(md, texture(Sampler2, TexCoord - vec2(0.0, dpx.y)).r);

    float fireSrc = 0.0;
    if (smokeAmount > 0.001) {
        fireSrc = smokeSource(TexCoord, smokeReach, time, smokeSpeed);
    }

    if (md < 0.01 && fireSrc < 0.004) {
        fragColor = scene;
        return;
    }

    // покрытие силуэта (0 = сцена, 1 = стекло)
    float cov = edgeSmoothPx <= 0.75
              ? softMask(TexCoord, 1.0)
              : edgeCoverage(TexCoord, edgeSmoothPx);
    float coverage = smoothstep(0.45, 0.55, cov);

    // ---------------- преломляющее стекло (линза) ----------------
    vec2 grad = vec2(0.0);
    if (refractStrength > 0.001) {
        vec2 px = vec2(gradPx) / Resolution.xy;
        float sx = edgeCoverage(TexCoord + vec2(px.x, 0.0), gradPx)
                 - edgeCoverage(TexCoord - vec2(px.x, 0.0), gradPx);
        float sy = edgeCoverage(TexCoord + vec2(0.0, px.y), gradPx)
                 - edgeCoverage(TexCoord - vec2(0.0, px.y), gradPx);
        grad = vec2(sx, sy);
    }
    vec2 disp = grad * refractStrength * 0.06;

    vec2 blurUV = TexCoord;
    if (doReflect > 0.5) {
        vec2 center = vec2(0.5, 0.5);
        vec2 offset = TexCoord - center;
        blurUV = center - offset * 0.3 + offset;
    }
    blurUV += disp;

    vec4 blur = texture(Sampler1, blurUV);
    vec3 glassColor = blur.rgb;
    glassColor = adjustSaturation(glassColor, saturation);

    if (tintIntensity > 0.001) {
        glassColor = mix(glassColor, TintColor.rgb, tintIntensity);
    }

    // мягкий блик по преломляющей кромке
    float rim = smoothstep(0.0, 1.0, length(grad) * refractStrength * 1.5);
    glassColor += rim * 0.12 * vec3(0.85, 0.92, 1.0);
    glassColor = clamp(glassColor, vec3(0.0), vec3(1.0));

    // плавный переход фон <-> стекло
    fragColor = vec4(mix(scene.rgb, glassColor, coverage), 1.0);

    // ---------------- дымка / поднимающийся дым ----------------
    if (smokeAmount > 0.001) {
        float src = max(fireSrc, maskValue * 0.55);
        if (src > 0.004) {
            float aspect = Resolution.x / Resolution.y;
            vec2 nuv = vec2(TexCoord.x * aspect, TexCoord.y);
            float t1 = time * smokeSpeed;

            float n1 = fbm(nuv * smokeScale + vec2(0.0, -t1 * 1.4));
            float n2 = fbm(nuv * smokeScale * 2.1 + vec2(4.7, -t1 * 2.4));
            float wisp = clamp(n1 * 0.62 + n2 * 0.55, 0.0, 1.0);
            wisp = smoothstep(0.28, 0.88, wisp);

            float mist = smokeAmount * src * wisp;

            vec3 haze = mix(vec3(0.80, 0.88, 1.00), TintColor.rgb, 0.65);
            vec3 core = mix(vec3(1.0), TintColor.rgb, 0.35);
            vec3 mistCol = mix(haze, core, clamp(src * src, 0.0, 1.0));

            fragColor.rgb = clamp(fragColor.rgb + mistCol * mist, 0.0, 1.0);
        }
    }
}
