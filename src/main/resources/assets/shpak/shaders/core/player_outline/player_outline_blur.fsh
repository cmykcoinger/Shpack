#version 150

uniform sampler2D Sampler0;

uniform vec4 Color;
uniform vec4 Glow;
uniform vec4 Screen;

in vec2 TexCoord;
out vec4 OutColor;

float coverageAt(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return 0.0;
    return texture(Sampler0, uv).a;
}

void main() {
    float covered = 0.0;
    float weightSum = 0.0;
    for (int x = -22; x <= 22; x++) {
        float sampleWeight = exp(-float(x * x) / 110.0);
        covered += coverageAt(TexCoord + vec2(float(x) * 2.2 * Screen.x, 0.0)) * sampleWeight;
        weightSum += sampleWeight;
    }
    float lineCovered = 0.0;
    for (int x = -7; x <= 7; x++) {
        lineCovered = max(lineCovered, coverageAt(TexCoord + vec2(float(x) * Screen.x, 0.0)) * (1.0 - abs(float(x)) / 8.0));
    }
    OutColor = vec4(covered / weightSum, lineCovered, 0.0, 1.0);
}
