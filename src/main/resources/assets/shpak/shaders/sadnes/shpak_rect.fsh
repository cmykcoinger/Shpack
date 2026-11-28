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

in vec2 uv;
out vec4 fragColor;

float signedDistanceField(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0)
         + length(max(q, 0.0))
         - r;
}

void main() {
    vec2 size = sizeData.xy;
    vec2 halfSize = size * 0.5;
    vec2 p = halfSize - uv * size;

    float r = (uv.x < 0.5)
        ? ((uv.y < 0.5) ? radii.x : radii.z)
        : ((uv.y < 0.5) ? radii.y : radii.w);
    float dist = signedDistanceField(p, halfSize - 1.0, r);
    float mask = 1.0 - smoothstep(0.0, 1.0, dist);

    vec4 color;
    if (sizeData.z > 0.5) {
        vec4 topColor = mix(color1, color2, uv.x);
        vec4 bottomColor = mix(color3, color4, uv.x);
        color = mix(topColor, bottomColor, uv.y);
    } else {
        color = color1;
    }
    fragColor = vec4(color.rgb, color.a * mask);
}
