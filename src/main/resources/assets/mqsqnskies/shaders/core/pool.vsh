#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;
out vec2 uv;
out vec4 col;
flat out vec4 cfg;
flat out vec3 feel;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    col = Color;
    cfg = vec4(float(UV1.x) / 32000.0, float(UV1.y), float(UV2.x) / 1000.0, float(UV2.y) / 100.0);
    feel = Normal;
}
