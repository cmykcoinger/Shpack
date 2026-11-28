#version 150

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;   // трейл прошлого кадра (ping-pong)
uniform sampler2D Sampler1;   // выход burn_glow
uniform sampler2D Sampler2;   // сцена вместе с руками
uniform sampler2D Sampler3;   // маска рук (канал r)

uniform vec4 Res;       // x=width, y=height, z=time(sec), w=fillMode
uniform vec4 Fire;      // x=radiusPx, y=strength, z=flameSpeed, w=colorMix
uniform vec4 TrailP;    // x=decay, y=flameHeightPx, z=flowSpeed, w=trailStrength
uniform vec4 FireCol;   // rgb=цвет огня, w=glowStrength

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
        mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x),
        u.y
    );
}

vec4 sampleTrail(vec2 coord) {
    return texture(Sampler0, coord);
}

void main() {
    vec2 TexelSize = 1.0 / Res.xy;
    float Time = Res.z;
    float ColorMix = Fire.w;
    vec3 FireColor = FireCol.rgb;
    float Decay = TrailP.x;
    float FlameHeight = TrailP.y;
    float FlowSpeed = TrailP.z;

    float flowTime = Time * FlowSpeed;
    float curlA = noise(TexCoord * vec2(4.8, 7.2) + vec2(flowTime * 0.18, -flowTime * 0.28));
    float curlB = noise(TexCoord * vec2(10.0, 13.0) + vec2(-flowTime * 0.22, flowTime * 0.16));
    float angle = (curlA * 2.0 - 1.0) * 2.15 + sin((TexCoord.y + curlB) * 12.0 + flowTime * 1.7) * 0.74;
    float lift = mix(0.42, 1.28, clamp(FlameHeight / 56.0, 0.0, 1.0));
    vec2 flow = vec2(cos(angle) * 0.86, -lift + sin(angle) * 0.42) * TexelSize * FlowSpeed;

    vec4 previous = sampleTrail(TexCoord + flow) * 0.58;
    previous += sampleTrail(TexCoord + flow + vec2(TexelSize.x, 0.0) * 1.35) * 0.12;
    previous += sampleTrail(TexCoord + flow - vec2(TexelSize.x, 0.0) * 1.35) * 0.12;
    previous += sampleTrail(TexCoord + flow + vec2(0.0, TexelSize.y) * 1.15) * 0.09;
    previous += sampleTrail(TexCoord + flow - vec2(0.0, TexelSize.y) * 1.15) * 0.09;
    previous.rgb *= Decay;
    previous.a *= Decay;

    vec4 glow = texture(Sampler1, TexCoord);
    vec3 handRgb = texture(Sampler2, TexCoord).rgb;
    float handMask = clamp(texture(Sampler3, TexCoord).r, 0.0, 1.0);
    float outsideMask = 1.0 - smoothstep(0.02, 0.24, handMask);

    float broken = noise(TexCoord * vec2(16.0, 25.0) + vec2(flowTime * 0.35, -flowTime * 0.82));
    float ribbon = sin((TexCoord.x - TexCoord.y * 0.34) * 34.0 + flowTime * 4.2 + curlA * 5.5) * 0.5 + 0.5;
    float curlCut = smoothstep(0.20, 0.90, broken) * 0.55 + smoothstep(0.34, 0.98, ribbon) * 0.45;
    float flameAlpha = glow.a * outsideMask * (0.28 + curlCut * 0.42);
    float textureAlpha = handMask * (0.42 + glow.a * 0.18);
    vec3 handTinted = mix(handRgb, FireColor, clamp(ColorMix, 0.0, 1.0));
    vec3 sourceRgb = handTinted * textureAlpha + glow.rgb * flameAlpha;
    float sourceAlpha = clamp(max(textureAlpha, flameAlpha), 0.0, 0.74);

    float outAlpha = 1.0 - (1.0 - previous.a) * (1.0 - clamp(sourceAlpha, 0.0, 0.68));
    vec3 outRgb = previous.rgb + sourceRgb * (1.0 - previous.a * 0.38);
    fragColor = vec4(clamp(outRgb, 0.0, 1.0), clamp(outAlpha, 0.0, 0.88));
}
