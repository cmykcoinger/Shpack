#version 150

// Fullscreen quad. Position приходит уже в clip-space (-1..1).
// Матрицы всё равно перемножаем — иначе GLSL-компилятор выкидывает неиспользованные
// uniform'ы, и Mojang ShaderLoader падает на bind-е с NPE. Дефолты в json — identity,
// поэтому итоговая позиция не меняется.
in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 TexCoord;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    TexCoord = UV0;
}
