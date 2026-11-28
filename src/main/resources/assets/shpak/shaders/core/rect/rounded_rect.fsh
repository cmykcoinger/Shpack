#version 150

#moj_import <shpak:common.glsl>

in vec2 FragCoord;
in vec4 FragColor;

uniform vec2 Size;
uniform vec4 Radius;
uniform float Smoothness;
uniform vec4 ColorModulator;

out vec4 OutColor;

void main() {
    vec2 center = Size * 0.5;
    float distance = roundedBoxSDF(center - (FragCoord * Size), center - 1.0, Radius);

    // fwidth(distance) is the SDF's rate of change per real screen pixel, so it automatically
    // widens the AA band under any extra transform scale instead of the fixed 1.0 always
    // landing sub-pixel (and looking stair-stepped) once something is drawn smaller than 1:1.
    float aa = clamp(fwidth(distance), Smoothness, 4.0);
    float alpha = 1.0 - smoothstep(1.0 - aa, 1.0, distance);
    vec4 finalColor = vec4(FragColor.rgb, FragColor.a * alpha);

    if (finalColor.a == 0.0) { // alpha test
        discard;
    }

    OutColor = finalColor * ColorModulator;
}
