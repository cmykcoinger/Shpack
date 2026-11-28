#version 150

// Обводка предмета с ДВУМЯ цветами: одна половина экрана — ведущая рука, вторая — оффхенд.
// Шейдер знает, где какая рука, по uniform mainSide (+1 = ведущая справа, -1 = слева).
//   Sampler0 — маска предмета (r=1 внутри силуэта)
//   Sampler1 — сцена после рендера рук (сам пиксель предмета)

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec2 texelSize;      // (1/W, 1/H)
uniform vec3 colorMain;      // цвет обводки для ведущей руки
uniform vec3 colorOff;       // цвет обводки для оффхенда
uniform float mainSide;      // +1 = ведущая на правой половине, -1 = на левой
uniform float thickness;     // ширина обводки в пикселях
uniform float intensity;     // множитель яркости

in vec2 TexCoord;
out vec4 OutColor;

float sampleMask(vec2 uv) {
    return clamp(texture(Sampler0, uv).r, 0.0, 1.0);
}

void main() {
    float inside = sampleMask(TexCoord);
    float t = max(1.0, thickness);

    // 8-направлений на радиусе thickness: ищем границу маски вокруг этой точки.
    float maxN = 0.0;
    float minN = 1.0;
    for (int i = 0; i < 8; i++) {
        float a = 6.2831853 * float(i) / 8.0;
        vec2 dir = vec2(cos(a), sin(a));
        float m = sampleMask(TexCoord + dir * texelSize * t);
        maxN = max(maxN, m);
        minN = min(minN, m);
    }
    float edge = clamp(maxN - minN, 0.0, 1.0);
    if (edge <= 0.01) discard;

    // Только внешний контур + тонкая полоска по границе внутри силуэта. Без bloom-halo.
    float outer = edge * (1.0 - inside);
    float border = edge * inside * 0.6;
    float a = clamp((outer + border) * intensity, 0.0, 1.0);
    if (a <= 0.001) discard;

    // Правая/левая половина экрана определяет, чей это пиксель. mainSide инвертируется для левшей.
    vec3 tint = ((TexCoord.x - 0.5) * mainSide > 0.0) ? colorMain : colorOff;
    OutColor = vec4(tint * a, a);
}
