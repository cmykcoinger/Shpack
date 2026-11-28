#version 150

layout(std140) uniform ShpakOutlineData {
    vec4 screen;
    vec4 rectPx;
    vec4 sizeData;
    vec4 radii;
    vec4 color;
};

in vec2 uv;
out vec4 fragColor;

float signedDistanceField(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    float r = (uv.x < 0.5)
        ? ((uv.y < 0.5) ? radii.x : radii.z)
        : ((uv.y < 0.5) ? radii.y : radii.w);
    vec2 size = sizeData.xy;
    vec2 halfSize = size * 0.5;
    vec2 p = halfSize - uv * size;
    float dist = signedDistanceField(p, halfSize - 1.0, r);

    float b = sizeData.z;
    float outer = 1.0 - smoothstep(0.0, 1.0, dist - b * 0.5);
    float inner = 1.0 - smoothstep(0.0, 1.0, dist + b * 0.5);
    float a = clamp(outer - inner, 0.0, 1.0);
    fragColor = vec4(color.rgb, sizeData.w * a);
}
