#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform vec4 Color;
uniform vec4 Glow;
uniform vec4 Screen;

in vec2 TexCoord;
out vec4 OutColor;

float sourceAt(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return 0.0;
    return step(0.5, texture(Sampler1, uv).a);
}

vec2 coverageAt(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return vec2(0.0);
    return texture(Sampler0, uv).rg;
}

void main() {
    float blurred = 0.0;
    float weightSum = 0.0;
    for (int y = -22; y <= 22; y++) {
        float sampleWeight = exp(-float(y * y) / 110.0);
        blurred += coverageAt(TexCoord + vec2(0.0, float(y) * 2.2 * Screen.y)).r * sampleWeight;
        weightSum += sampleWeight;
    }
    blurred /= weightSum;

    float lineBlurred = 0.0;
    for (int y = -7; y <= 7; y++) {
        lineBlurred = max(lineBlurred, coverageAt(TexCoord + vec2(0.0, float(y) * Screen.y)).g * (1.0 - abs(float(y)) / 8.0));
    }

    if (sourceAt(TexCoord) > 0.5) {
        if (Color.a < 0.001) discard;
        OutColor = vec4(Color.rgb, Color.a);
        return;
    }

    float halo = max(smoothstep(0.05, 0.74, lineBlurred) * Glow.z, (1.0 - exp(-blurred * blurred * 3.0)) * Glow.w);
    if (halo < 0.004) discard;
    OutColor = vec4(Color.rgb, halo);
}
