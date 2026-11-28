#version 150

// Ленты молний TargetESP («Молнии 2»). Расширяет сегмент в screen-space как ванильный
// rendertype_lines, но отдаёт во фрагмент знаковое пиксельное расстояние до оси (edgePx)
// и полуширину ленты (halfPx) — по ним фрагмент рисует ядро + гало с антиалиасом.
in vec3 Position;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform float LineWidth;
uniform vec2 ScreenSize;

out vec4 vertexColor;
out float edgePx;
out float halfPx;

// Запас геометрии за «истинным» краем под антиалиасинг (в пикселях).
const float FEATHER = 1.0;

const float VIEW_SHRINK = 1.0 - (1.0 / 256.0);
const mat4 VIEW_SCALE = mat4(
    VIEW_SHRINK, 0.0, 0.0, 0.0,
    0.0, VIEW_SHRINK, 0.0, 0.0,
    0.0, 0.0, VIEW_SHRINK, 0.0,
    0.0, 0.0, 0.0, 1.0
);

void main() {
    vec4 startClip = ProjMat * VIEW_SCALE * ModelViewMat * vec4(Position, 1.0);
    vec4 endClip   = ProjMat * VIEW_SCALE * ModelViewMat * vec4(Position + Normal, 1.0);

    vec3 ndcStart = startClip.xyz / startClip.w;
    vec3 ndcEnd   = endClip.xyz / endClip.w;

    vec2 dir = normalize((ndcEnd.xy - ndcStart.xy) * ScreenSize);
    vec2 perp = vec2(-dir.y, dir.x);

    halfPx = LineWidth * 0.5;
    float extentPx = halfPx + FEATHER;

    vec2 offset = perp * (2.0 * extentPx) / ScreenSize;
    if (offset.x < 0.0) offset *= -1.0;

    float side = (gl_VertexID % 2 == 0) ? 1.0 : -1.0;
    edgePx = side * extentPx;

    vec3 ndc = ndcStart + side * vec3(offset, 0.0);
    gl_Position = vec4(ndc * startClip.w, startClip.w);

    vertexColor = Color * ColorModulator;
}
