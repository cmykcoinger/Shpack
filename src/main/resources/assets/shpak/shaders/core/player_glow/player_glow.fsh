#version 150

// Тонкая обводка ровно по границе силуэта. Маска (Sampler0): 1.0 внутри модели, 0.0 снаружи.
// Пиксель окрашиваем, только если он внутри и хотя бы один сосед в радиусе Radius пикселей
// снаружи. Никакого затухания вглубь тела: либо полный цвет, либо discard.

uniform sampler2D Sampler0;
uniform vec2  TexelSize;
uniform vec3  GlowColor;
uniform float Radius;      // толщина обводки в пикселях (обычно 1–3)
uniform float Intensity;   // яркость 0..1

in vec2 TexCoord;
out vec4 OutColor;

const int SPOKES = 8;

void main() {
    if (texture(Sampler0, TexCoord).a < 0.5) discard;

    // Восемь направлений на дистанции Radius. Если хотя бы одно попало наружу маски —
    // это пиксель границы. Толщина линии = Radius.
    float t = max(1.0, Radius);
    for (int s = 0; s < SPOKES; s++) {
        float a = 6.2831853 * float(s) / float(SPOKES);
        vec2 off = vec2(cos(a), sin(a)) * t * TexelSize;
        if (texture(Sampler0, TexCoord + off).a < 0.5) {
            float alpha = clamp(Intensity, 0.0, 1.0);
            OutColor = vec4(GlowColor * alpha, alpha);
            return;
        }
    }
    discard;
}
