#version 150

#moj_import <shpak:common.glsl>

in vec2 FragCoord;
in vec4 FragColor;

uniform vec2 Size;
uniform vec4 Radius;
uniform float Smoothness;
uniform float Outline;
uniform float StartAngle;
uniform float EndAngle;
uniform vec4 ColorModulator;
uniform vec4 TopLeftColor;
uniform vec4 BottomLeftColor;
uniform vec4 TopRightColor;
uniform vec4 BottomRightColor;

out vec4 OutColor;

vec4 bilinearInterpolation(vec2 uv) {
    vec4 topColor = mix(TopLeftColor, TopRightColor, uv.x);
    vec4 bottomColor = mix(BottomLeftColor, BottomRightColor, uv.x);
    return mix(topColor, bottomColor, uv.y);
}

void main() {
    vec2 center = Size * 0.5;
    vec2 p = center - (FragCoord * Size);

    float distance = roundedBoxSDF(p, center - 1.0, Radius);
    float outer = 1.0 - smoothstep(1.0 - Smoothness, 1.0, distance);
    float inner = 1.0 - smoothstep(1.0 - Smoothness, 1.0, distance + Outline);
    float shape = clamp(outer - inner, 0.0, 1.0);

    // Same clockwise angle test as the ring-arc shader, so a square outline can be swept exactly
    // like the circular timer rings elsewhere in the HUD instead of being wiped in a straight line.
    float angle = atan(p.y, p.x);
    if (angle < 0.0) angle += 6.28318530718;
    float a = angle;
    if (a < StartAngle) a += 6.28318530718;
    float inArc = step(a, EndAngle);

    vec4 gradientColor = bilinearInterpolation(FragCoord);
    vec4 finalColor = vec4(gradientColor.rgb, gradientColor.a * shape * inArc);

    if (finalColor.a == 0.0) {
        discard;
    }

    OutColor = finalColor * ColorModulator;
}
