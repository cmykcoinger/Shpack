#version 150

// Раскалённая нить: тонкое добела-белое ядро постоянной пиксельной ширины + мягкое
// цветное гало на всю ширину ленты.
in vec4 vertexColor;
in float edgePx;
in float halfPx;

uniform float CoreAmount;

out vec4 fragColor;

void main() {
    float d = abs(edgePx);
    float coverage = clamp(halfPx - d + 0.5, 0.0, 1.0);
    if (coverage <= 0.0) discard;

    // Ядро задаётся проходом явно (а не по ширине) — ширина теперь зависит от
    // дистанции, и иначе гало вдали превращалось бы в белую кашу. Сигма ядра
    // тоже следует за шириной, чтобы вдали нить оставалась тонкой.
    float sigma = clamp(halfPx * 0.38, 0.6, 1.7);
    float core  = exp(-(d * d) / (2.0 * sigma * sigma)) * CoreAmount;
    float halo  = pow(clamp(1.0 - d / max(halfPx, 0.001), 0.0, 1.0), 2.2);

    vec3 col = mix(vertexColor.rgb, vec3(1.0), core);
    float a = clamp((core * 1.4 + halo * 0.55) * coverage * vertexColor.a, 0.0, 1.0);
    if (a <= 0.003) discard;

    fragColor = vec4(col, a);
}
