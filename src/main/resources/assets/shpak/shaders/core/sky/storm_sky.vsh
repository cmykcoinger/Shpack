#version 150

in vec3 Position;

uniform mat4 InvViewProj;

out vec3 vRay;
out vec2 TexCoord;

void main() {
    // Position already arrives in clip space: the quad covers the screen and sits on the far plane,
    // so the sky never needs the camera matrices to be placed.
    gl_Position = vec4(Position.xy, 1.0, 1.0);
    TexCoord = Position.xy * 0.5 + 0.5;

    vec4 far = InvViewProj * vec4(Position.xy, 1.0, 1.0);
    vRay = far.xyz / far.w;
}
