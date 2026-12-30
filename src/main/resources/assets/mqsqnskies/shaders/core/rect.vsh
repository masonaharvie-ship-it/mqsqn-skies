#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 quv;
out vec2 data;
out vec4 col;
void main() {
    int i = gl_VertexID % 4;
    quv = vec2(i >= 2 ? 1.0 : 0.0, (i == 1 || i == 2) ? 1.0 : 0.0);
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    data = UV0;
    col = Color;
}
