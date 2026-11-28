#version 150

// Маска рук/предмета: сравниваем глубину до и после рендера руки.
//   Sampler0 — сцена до руки
//   Sampler1 — сцена после руки
//   Sampler2 — глубина до руки
//   Sampler3 — глубина после руки

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;

void main() {
    float depthBefore = texture(Sampler2, TexCoord).r;
    float depthAfter = texture(Sampler3, TexCoord).r;

    float depthDiff = depthBefore - depthAfter;

    bool isHand = depthDiff > 0.0001;

    if (!isHand) {
        vec4 before = texture(Sampler0, TexCoord);
        vec4 after = texture(Sampler1, TexCoord);
        vec3 colorDiff = abs(after.rgb - before.rgb);
        float maxColorDiff = max(max(colorDiff.r, colorDiff.g), colorDiff.b);
        isHand = maxColorDiff > 0.01;
    }

    float result = isHand ? 1.0 : 0.0;
    fragColor = vec4(result, result, result, 1.0);
}
