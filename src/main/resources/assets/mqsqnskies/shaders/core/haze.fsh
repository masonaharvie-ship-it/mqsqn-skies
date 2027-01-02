#version 330
in vec2 uv;
in vec4 col;
out vec4 fragColor;
void main() {
    fragColor = vec4(col.rgb, col.a * uv.y * uv.y);
}
