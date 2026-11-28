#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

void main() {
    vec3 bloom = texture(Sampler0, texCoord).rgb;
    float alpha = max(bloom.r, max(bloom.g, bloom.b));
    if (alpha < 0.001) {
        discard;
    }

    vec3 tint = bloom / max(alpha, 0.0001);
    fragColor = vec4(clamp(tint, 0.0, 1.0), clamp(alpha, 0.0, 1.0));
}
