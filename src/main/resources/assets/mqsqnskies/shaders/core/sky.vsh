#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec3 dir;
out vec2 data;
out vec4 opt;
void main() {
    vec4 p = ProjMat * ModelViewMat * vec4(Position, 1.0);
    p.z = p.w * 0.99999; // far plane: terrain stays in front
    gl_Position = p;
    dir = Position;
    data = UV0;
    opt = Color;
}
