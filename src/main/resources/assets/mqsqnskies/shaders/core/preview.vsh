#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec3 dir;
out vec2 data;
out vec4 opt;
out vec2 quv;
void main() {
    int i = gl_VertexID % 4;
    quv = vec2(i >= 2 ? 1.0 : 0.0, (i == 1 || i == 2) ? 1.0 : 0.0);
    int id = int(floor(UV0.y));
    vec3 f = vec3(-1.0, 0.0, 0.0);
    if (id == 6 || id == 15) f = vec3(1.0, 0.0, 0.0);
    vec3 r = normalize(cross(f, vec3(0.0, 1.0, 0.0)));
    dir = f + r * (quv.x - 0.5) * 1.5 + vec3(0.0, 0.85 - quv.y * 1.0, 0.0);
    if (id == 16 || id == 17) {
        vec3 c = normalize(vec3(0.3, 0.75, 0.55));
        vec3 x = normalize(cross(c, vec3(0.0, 0.0, 1.0))), y = cross(x, c);
        dir = c + x * (quv.x - 0.5) * 0.95 + y * (0.45 - quv.y) * 0.65;
    }
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    data = UV0;
    opt = Color;
}
