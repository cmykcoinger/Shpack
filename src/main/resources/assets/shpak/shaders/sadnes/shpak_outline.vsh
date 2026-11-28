#version 150

layout(std140) uniform ShpakOutlineData {
    vec4 screen;
    vec4 rectPx;
    vec4 sizeData;
    vec4 radii;
    vec4 color;
};

out vec2 uv;

void main() {
    vec2 positions[6] = vec2[](
    vec2(0.0, 0.0),
    vec2(1.0, 0.0),
    vec2(1.0, 1.0),
    vec2(0.0, 0.0),
    vec2(1.0, 1.0),
    vec2(0.0, 1.0)
    );

    vec2 pos = positions[gl_VertexID];
    vec2 screenPos = rectPx.xy + pos * rectPx.zw;
    vec2 ndcPos = (screenPos / screen.xy) * 2.0 - 1.0;
    ndcPos.y = -ndcPos.y;

    gl_Position = vec4(ndcPos, 0.0, 1.0);
    uv = pos;
}
