#version 150

#moj_import <shpak:common.glsl>

in vec2 FragCoord;
in vec4 FragColor;
in vec2 TexCoord;

uniform sampler2D Sampler0;
uniform vec2 Size;
uniform vec4 Radius;
uniform float Smoothness;
uniform float Mix;
uniform vec4 ColorModulator;

const float SATURATION = 0.78;
const float BRIGHTNESS = 0.25;

out vec4 OutColor;

void main() {
    vec2 center = Size * 0.5;
    float distance = roundedBoxSDF(center - (FragCoord * Size), center - 1.0, Radius);

    float aa = clamp(fwidth(distance), Smoothness, 4.0);
    float alpha = 1.0 - smoothstep(1.0 - aa, 1.0, distance);

    vec4 blurred = texture(Sampler0, TexCoord);

    float luma = dot(blurred.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 matte = mix(vec3(luma), blurred.rgb, SATURATION) * BRIGHTNESS;

    vec3 rgb = mix(matte, FragColor.rgb, Mix);

    vec4 finalColor = vec4(rgb, FragColor.a * alpha);

    if (finalColor.a == 0.0) {
        discard;
    }

    OutColor = finalColor * ColorModulator;
}
