#version 330
in vec2 quv;
in vec2 data; // x = radius in pixels; y = 0 fill, >0 outline width, <0 glow width
in vec4 col;
out vec4 fragColor;
void main() {
    // gradient length rather than fwidth, so shapes keep their form when tilted
    vec2 size = 1.0 / max(vec2(length(vec2(dFdx(quv.x), dFdy(quv.x))), length(vec2(dFdx(quv.y), dFdy(quv.y)))), vec2(1e-5));
    float glow = max(-data.y, 0.0);
    vec2 half_ = size * 0.5 - glow;
    float r = min(data.x, min(half_.x, half_.y));
    vec2 q = abs((quv - 0.5) * size) - half_ + r;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float a;
    if (glow > 0.0) {
        // smooth falloff that meets the panel edge with the same one-pixel coverage as the fill
        float k = clamp(1.0 - max(d, 0.0) / glow, 0.0, 1.0);
        a = k * k * k * 0.6 * clamp(d + 0.5, 0.0, 1.0);
        // a little noise hides colour banding in wide soft gradients
        a += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0 * step(0.004, a);
    }
    else {
        a = clamp(0.5 - d, 0.0, 1.0);
        if (data.y > 0.0) a *= clamp(d + data.y + 0.5, 0.0, 1.0);
    }
    if (a <= 0.003) discard;
    fragColor = vec4(col.rgb, col.a * a);
}
