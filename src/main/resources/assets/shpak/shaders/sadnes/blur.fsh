#version 150

in vec2 fragCoord;
in vec2 pixelCoord;
in vec2 texCoord;
in vec2 rectSize;
in vec4 cornerRadii;
in float guiScale;
in float blurRadius;
in vec2 texelSize;
in vec4 tintColor;
in vec2 resolution;
in vec4 glass;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec3 sampleBackdrop(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0))).rgb;
}

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    r.xy = (p.x > 0.0) ? r.yz : r.xw;
    r.x = (p.y > 0.0) ? r.y : r.x;
    vec2 q = abs(p) - b + r.x;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
}

vec3 getBlurredGlassColor(vec2 uv, float radiusPixels, vec2 chromaticShiftPixels) {
    vec3 color = vec3(0.0);
    float totalWeight = 0.0;
    vec2 chromaticUv = chromaticShiftPixels * texelSize;

    // The article's 5x5 Gaussian kernel. Each colour channel samples a
    // slightly different coordinate, producing physical-looking dispersion.
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            vec2 kernelOffset = vec2(float(x), float(y)) * radiusPixels * texelSize;
            float weight = exp(-0.5 * float(x * x + y * y) / 2.0);
            vec2 sampleUv = uv + kernelOffset;
            color += vec3(
                    sampleBackdrop(sampleUv - chromaticUv).r,
                    sampleBackdrop(sampleUv).g,
                    sampleBackdrop(sampleUv + chromaticUv).b
            ) * weight;
            totalWeight += weight;
        }
    }

    return color / totalWeight;
}

void main() {
    vec2 halfSize = rectSize * 0.5;
    vec2 localPoint = pixelCoord - halfSize;
    float maxRadius = min(halfSize.x, halfSize.y);
    vec4 radii = min(cornerRadii, vec4(maxRadius));
    float distance = roundedBoxSDF(localPoint, halfSize, radii);
    float smoothing = max(fwidth(distance), 0.5 / guiScale);
    float mask = 1.0 - smoothstep(-smoothing, smoothing, distance);
    if (mask <= 0.001) {
        discard;
    }

    if (glass.x > 0.0) {
        float minSize = max(min(rectSize.x, rectSize.y), 1.0);
        float inversedSDF = max(-distance / minSize, 0.0);

        // Circular lens profile: almost clear in the middle and strongly
        // refractive at the rounded panel's perimeter.
        float distFromCenter = 1.0 - clamp(inversedSDF / 0.4, 0.0, 1.0);
        float distortion = 1.0 - sqrt(max(0.0,
                1.0 - distFromCenter * distFromCenter));
        distortion = min(distortion * 1.8, 1.0);
        vec2 radial = length(localPoint) > 0.0001
                ? normalize(localPoint)
                : vec2(0.0);
        // The playground uses half the whole panel as its maximum offset.
        // That explodes on tall ClickGUI columns, so use a bounded optical
        // bevel: still visible on compact HUD cards, stable on large panels.
        float lensReach = clamp(min(halfSize.x, halfSize.y) * 0.75, 5.0, 36.0);
        vec2 lensOffsetPixels = distortion * radial * lensReach * glass.x;
        vec2 glassUv = texCoord - lensOffsetPixels * texelSize;

        // Aberration belongs to the steep rim, not the clean centre. The
        // source article's narrative calls for edge-only RGB separation;
        // this falloff makes that intent explicit for rounded HUD panels.
        float edgeBand = 1.0 - smoothstep(0.0, 0.16, inversedSDF);
        vec2 chromaticShiftPixels = radial * edgeBand * glass.z * 1.25;

        float dynamicBlur = glass.y * (1.0 - distFromCenter * 0.5) * 0.7;
        vec3 glassColor = getBlurredGlassColor(
                glassUv, dynamicBlur, chromaticShiftPixels);
        glassColor *= clamp(glass.w, 0.0, 1.0);

        // HUD opacity controls the surface tint, not the optical refraction.
        // Capping its contribution keeps the lens visible on opaque themes
        // and also when the user makes the panel more transparent.
        float surfaceTint = clamp(tintColor.a * 0.32, 0.0, 0.38);
        vec3 color = mix(glassColor, tintColor.rgb, surfaceTint);

        fragColor = vec4(clamp(color, 0.0, 1.0), mask * clamp(blurRadius, 0.0, 1.0));
        return;
    }

    vec3 backdrop = sampleBackdrop(texCoord);
    vec3 color = mix(backdrop, tintColor.rgb, tintColor.a);
    fragColor = vec4(color, mask * clamp(blurRadius, 0.0, 1.0));
}
