#version 150

in vec2 texCoord;
in vec4 fragColors[4];
out vec4 fragColor;
uniform sampler2D Sampler0;

// Minecraft 1.21.11 applies HUD alpha after rendering each complete item into
// its GUI atlas. Reproduce that compositing on 1.21.4, retaining glint/cutout.
void main() {
    vec4 item = texture(Sampler0, texCoord);
    if (item.a <= 0.0) discard;
    fragColor = vec4(item.rgb / item.a * fragColors[0].rgb, item.a * fragColors[0].a);
}
