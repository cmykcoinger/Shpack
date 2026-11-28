#version 150

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;   // маска рук
uniform sampler2D Sampler1;   // размытая маска (свечение)
uniform sampler2D Sampler2;   // сцена после рендера рук

uniform vec4 OutlineColor;  // цвет обводки/свечения
uniform vec4 Params1;       // texelX, texelY, outlineWidth, unused
uniform vec4 Params2;       // glowMode, unused, shimmerT, shimmerEnabled
uniform vec4 Params3;       // shimmerWidth, useItemColor, itemColorReach, unused

float maxChan(vec4 s) {
    return max(s.r, max(s.g, s.b));
}

// "оживитель" цвета — тянет к насыщенному тону предмета
vec3 itemColor(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    float mx = max(max(c.r, c.g), c.b);
    if (mx < 0.04) {
        return vec3(0.0);
    }
    float gray = dot(c, vec3(0.299, 0.587, 0.114));
    float sat = mx - min(min(c.r, c.g), c.b);
    vec3 vivid = mix(vec3(gray), c, 1.0 + sat * 0.45);
    return clamp(vivid / max(max(max(vivid.r, vivid.g), vivid.b), 0.20), 0.0, 1.0) * min(mx * 1.18, 1.0);
}

// небольшое усреднение цвета сцены вокруг точки — гасит текстурный шум предмета
vec3 sceneAvg(vec2 c, vec2 ts) {
    vec3 s = texture(Sampler2, c).rgb;
    s += texture(Sampler2, c + vec2(ts.x, 0.0)).rgb;
    s += texture(Sampler2, c - vec2(ts.x, 0.0)).rgb;
    s += texture(Sampler2, c + vec2(0.0, ts.y)).rgb;
    s += texture(Sampler2, c - vec2(0.0, ts.y)).rgb;
    return s / 5.0;
}

// цвет предмета: марш к силуэту по градиенту свечения, на первом пикселе маски
// берём цвет предмета из сцены
vec3 sampleItemColor(vec3 fallback) {
    vec2 ts = Params1.xy;
    int maxSteps = int(clamp(Params3.z, 8.0, 48.0));

    float gx = maxChan(texture(Sampler1, TexCoord + vec2(ts.x, 0.0)))
             - maxChan(texture(Sampler1, TexCoord - vec2(ts.x, 0.0)));
    float gy = maxChan(texture(Sampler1, TexCoord + vec2(0.0, ts.y)))
             - maxChan(texture(Sampler1, TexCoord - vec2(0.0, ts.y)));
    vec2 dir = vec2(gx, gy);

    if (dot(dir, dir) > 1e-9) {
        dir = normalize(dir);
        for (int s = 1; s <= 48; s++) {
            if (s > maxSteps) break;
            vec2 c = TexCoord + dir * ts * float(s);
            if (maxChan(texture(Sampler0, c)) > 0.5) {
                vec3 boosted = itemColor(sceneAvg(c + dir * ts * 1.5, ts));
                if (max(max(boosted.r, boosted.g), boosted.b) >= 0.04) return boosted;
                return fallback;
            }
        }
    }

    // запасной вариант — расширяющиеся кольца
    vec3 sum = vec3(0.0);
    float wsum = 0.0;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5235987756;
        for (int r = 1; r <= 6; r++) {
            vec2 off = vec2(cos(a), sin(a)) * ts * (float(maxSteps) * float(r) / 6.0);
            vec2 c = TexCoord + off;
            float m = maxChan(texture(Sampler0, c));
            if (m > 0.3) {
                sum += texture(Sampler2, c).rgb * m;
                wsum += m;
            }
        }
    }
    if (wsum < 0.001) return fallback;
    vec3 boosted = itemColor(sum / wsum);
    if (max(max(boosted.r, boosted.g), boosted.b) < 0.04) return fallback;
    return boosted;
}

float getOutlineAlpha() {
    int w = int(Params1.z);
    if (w == 0) return 0.0;
    if (maxChan(texture(Sampler0, TexCoord)) > 0.5) return 0.0;
    if (maxChan(texture(Sampler1, TexCoord)) < 0.01) return 0.0;

    vec2 ts = Params1.xy;
    for (int x = -w; x <= w; x++) {
        for (int y = -w; y <= w; y++) {
            if (x == 0 && y == 0) continue;
            vec2 off = vec2(float(x), float(y)) * ts;
            if (maxChan(texture(Sampler0, TexCoord + off)) > 0.5)
                return 1.0;
        }
    }
    return 0.0;
}

void main() {
    float blurredMask = maxChan(texture(Sampler1, TexCoord));
    float sharpMask   = maxChan(texture(Sampler0, TexCoord));

    int glowMode = int(Params2.x);

    float glowAlpha;
    if      (glowMode == 0) glowAlpha = max(0.0, blurredMask - sharpMask);
    else if (glowMode == 1) glowAlpha = max(0.0, sharpMask - blurredMask);
    else                    glowAlpha = abs(blurredMask - sharpMask);

    float outlineAlpha = getOutlineAlpha();
    float finalAlpha   = max(outlineAlpha, glowAlpha);

    if (finalAlpha < 0.01) discard;

    vec4 finalColor = OutlineColor;

    // режим "Предмет" — цвет берём прямо из сцены
    if (Params3.y > 0.5) {
        finalColor.rgb = sampleItemColor(OutlineColor.rgb);
    }

    float shimmerT       = Params2.z;
    float shimmerEnabled = Params2.w;
    if (shimmerEnabled > 0.5) {
        float sw      = Params3.x;
        float dist    = abs(TexCoord.y - shimmerT);
        float shimmer = smoothstep(sw, 0.0, dist) * 0.65;
        finalColor.rgb = mix(finalColor.rgb, vec3(1.0), shimmer);
    }

    fragColor = vec4(finalColor.rgb, finalColor.a * finalAlpha);
}
