#version 330
in vec2 quv;
in vec2 data; // x = radius in pixels; y = 0 fill, >0 outline width, <0 glow width
in vec4 col;
out vec4 fragColor;
void main() {
    vec2 size = 1.0 / max(fwidth(quv), vec2(1e-5));
    float glow = max(-data.y, 0.0);
    vec2 half_ = size * 0.5 - glow;
    float r = min(data.x, min(half_.x, half_.y));
    vec2 q = abs((quv - 0.5) * size) - half_ + r;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float a;
    if (glow > 0.0) a = d > 0.0 ? pow(clamp(1.0 - d / glow, 0.0, 1.0), 2.0) * 0.55 : 0.0;
    else {
        a = clamp(0.5 - d, 0.0, 1.0);
        if (data.y > 0.0) a *= clamp(d + data.y + 0.5, 0.0, 1.0);
    }
    if (a <= 0.003) discard;
    fragColor = vec4(col.rgb, col.a * a);
}
