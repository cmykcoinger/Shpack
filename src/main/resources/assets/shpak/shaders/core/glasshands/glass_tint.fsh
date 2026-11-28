#version 150

// Лёгкая заливка предмета цветом поверх уже отрисованной руки.
//   Sampler0 — маска рук/предмета

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;

uniform vec4 TintColor;  // rgb заливки, a — базовая непрозрачность
uniform vec4 Params1;    // x = сила заливки, yzw не используются

void main() {
    float mask = texture(Sampler0, TexCoord).r;
    if (mask < 0.01) discard;

    float strength = clamp(Params1.x, 0.0, 1.0);
    float alpha = TintColor.a * strength * mask;
    if (alpha < 0.002) discard;

    fragColor = vec4(TintColor.rgb, alpha);
}
