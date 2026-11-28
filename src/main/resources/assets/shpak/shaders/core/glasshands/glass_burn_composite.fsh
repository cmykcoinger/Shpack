#version 150

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;   // маска рук (канал r)
uniform sampler2D Sampler1;   // выход burn_glow
uniform sampler2D Sampler2;   // текущий трейл

uniform vec4 Res;       // x=width, y=height, z=time(sec), w=fillMode
uniform vec4 TrailP;    // x=decay, y=flameHeightPx, z=flowSpeed, w=trailStrength
uniform vec4 FireCol;   // rgb=цвет огня, w=glowStrength

float sampleMask(vec2 coord) {
    return clamp(texture(Sampler0, coord).r, 0.0, 1.0);
}

void main() {
    vec2 TexelSize = 1.0 / Res.xy;
    float FillMode = Res.w;
    float TrailStrength = TrailP.w;
    float GlowStrength = FireCol.w;

    vec4 glow = texture(Sampler1, TexCoord);
    vec4 trail = texture(Sampler2, TexCoord);

    float handMask = sampleMask(TexCoord);
    float outsideMask = 1.0 - smoothstep(0.015, 0.20, handMask);
    // В режиме прожига гейт снимается — огонь ложится по всему кадру;
    // в обычном режиме остаётся только по кромке.
    float fireGate = mix(outsideMask, 1.0, clamp(FillMode, 0.0, 1.0));
    float neighborAlpha = 0.0;
    neighborAlpha = max(neighborAlpha, sampleMask(TexCoord + vec2(TexelSize.x, 0.0)));
    neighborAlpha = max(neighborAlpha, sampleMask(TexCoord - vec2(TexelSize.x, 0.0)));
    neighborAlpha = max(neighborAlpha, sampleMask(TexCoord + vec2(0.0, TexelSize.y)));
    neighborAlpha = max(neighborAlpha, sampleMask(TexCoord - vec2(0.0, TexelSize.y)));
    float objectEdge = clamp(max(glow.a * 1.12, neighborAlpha) * fireGate, 0.0, 1.0);

    // аддитивный проход: на выходе только то, что прибавляется к сцене
    vec3 addition = vec3(0.0);
    float trailVisibility = clamp(0.88 + objectEdge * 0.32, 0.0, 1.0) * fireGate;
    addition += trail.rgb * trailVisibility * TrailStrength * 0.86;

    float glowAlpha = clamp(glow.a * (0.94 + objectEdge * 0.32) * fireGate, 0.0, 0.76);
    addition += glow.rgb * glowAlpha * (0.72 + GlowStrength * 0.26);

    fragColor = vec4(clamp(addition, 0.0, 1.0), 1.0);
}
