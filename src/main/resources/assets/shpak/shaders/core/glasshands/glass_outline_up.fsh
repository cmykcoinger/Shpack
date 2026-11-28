#version 150

in vec2 TexCoord;
out vec4 fragColor;

uniform sampler2D Sampler0;

uniform vec2 HalfPixel;
uniform float Offset;

void main() {
    vec2 hp = HalfPixel * Offset;

    vec4 sum = texture(Sampler0, TexCoord + vec2(-hp.x * 2.0, 0.0));
    sum += texture(Sampler0, TexCoord + vec2(-hp.x,  hp.y)) * 2.0;
    sum += texture(Sampler0, TexCoord + vec2( 0.0,   hp.y * 2.0));
    sum += texture(Sampler0, TexCoord + vec2( hp.x,  hp.y)) * 2.0;
    sum += texture(Sampler0, TexCoord + vec2( hp.x * 2.0, 0.0));
    sum += texture(Sampler0, TexCoord + vec2( hp.x, -hp.y)) * 2.0;
    sum += texture(Sampler0, TexCoord + vec2( 0.0,  -hp.y * 2.0));
    sum += texture(Sampler0, TexCoord + vec2(-hp.x, -hp.y)) * 2.0;

    fragColor = vec4((sum * 0.0833).rgb, 1.0);
}
