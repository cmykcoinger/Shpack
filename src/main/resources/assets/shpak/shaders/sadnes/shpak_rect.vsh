#version 150

layout(std140) uniform ShpakRectData {
    vec4 screen;
    vec4 rectPx;
    vec4 sizeData;
    vec4 radii;
    vec4 color1;
    vec4 color2;
    vec4 color3;
    vec4 color4;
    vec4 rotation;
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
    if (rotation.x != 0.0) {
        float s = sin(rotation.x);
        float c = cos(rotation.x);
        vec2 local = screenPos - rotation.yz;
        screenPos = rotation.yz + vec2(local.x * c - local.y * s, local.x * s + local.y * c);
    }
    vec2 ndcPos = (screenPos / screen.xy) * 2.0 - 1.0;
    ndcPos.y = -ndcPos.y;

    gl_Position = vec4(ndcPos, 0.0, 1.0);
    uv = pos;
}
