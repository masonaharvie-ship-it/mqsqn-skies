#version 330
in vec2 uv;
in vec4 col;
out vec4 fragColor;
void main() {
    int shape = int(floor((uv.x + 0.001) / 2.0));
    vec2 p = vec2(uv.x - float(shape) * 2.0, uv.y) * 2.0 - 1.0;
    float r = length(p), a = atan(p.y, p.x);
    vec2 q = abs(p);
    float core = 0.0;
    if (shape == 0) core = exp(-r * r * 14.0);
    else if (shape == 1) core = exp(-(q.x * q.y) * 40.0) * (1.0 - r) + exp(-r * r * 30.0);
    else if (shape == 2) core = exp(-pow((r - 0.62) * 11.0, 2.0)) + 0.15 * step(r, 0.62);
    else if (shape == 3) core = smoothstep(0.08, 0.0, q.x * 1.5 + q.y - 0.8);
    else if (shape == 4) { vec2 h = vec2(q.x, p.y * 1.1 - sqrt(q.x) * 0.55); core = smoothstep(0.75, 0.65, length(h)); }
    else if (shape == 5) core = smoothstep(0.05, 0.0, length(vec2(p.x * 2.0 + p.y * p.y, p.y)) - 0.8);
    else if (shape == 6) core = exp(-p.y * p.y * 180.0) * smoothstep(-1.0, 0.8, p.x) * smoothstep(1.0, 0.8, p.x);
    else if (shape == 7) for (int i = 0; i < 7; i++) { float f = float(i); vec2 c = vec2(sin(f * 2.4), cos(f * 3.7)) * 0.65; core += exp(-dot(p - c, p - c) * 120.0); }
    else if (shape == 8) core = exp(-r * r * 20.0) + pow(0.5 + 0.5 * cos(2.0 * a - r * 9.0), 3.0) * (1.0 - r);
    else if (shape == 9) core = smoothstep(0.55, 0.5, r) * (0.4 + 0.6 * clamp(0.6 - p.x + p.y, 0.0, 1.0)) + exp(-pow((length(vec2(p.x, p.y * 3.5)) - 0.85) * 14.0, 2.0));
    else if (shape == 10) core = (exp(-pow((r - 0.7) * 16.0, 2.0)) + step(q.x, 0.06) * step(q.y, 0.5) + step(abs(p.y - p.x * 0.8), 0.07) * step(r, 0.5));
    else if (shape == 11) core = smoothstep(0.06, 0.0, q.x * 3.5 + q.y - 0.9);
    else if (shape == 12) core = smoothstep(0.1, 0.0, min(min(q.y, abs(p.y - p.x * 1.73)), abs(p.y + p.x * 1.73))) * step(r, 0.85) + exp(-r * r * 20.0);
    else if (shape == 13) core = smoothstep(0.06, 0.0, r - (0.45 + 0.4 * abs(cos(a * 2.5)))) * (0.5 + 0.5 * r);
    else if (shape == 14) core = step(length(vec2(p.x, (p.y - 0.1) * 1.6)), 0.75) * step(0.1, p.y) + step(q.x, 0.16) * step(-0.6, p.y) * step(p.y, 0.1);
    else if (shape == 15) core = step(max(q.x, q.y), 0.55) * (0.4 + 0.6 * step(0.5, fract(p.y * 3.0)));
    else if (shape == 17) { // faceted crystal
        float body = q.x * 1.9 + q.y - 0.92;
        float inside = smoothstep(0.04, -0.04, body);
        core = inside * (0.35 + 0.3 * step(0.0, p.x) + 0.25 * step(0.25, p.y)) + exp(-body * body * 220.0) * 0.8 + inside * smoothstep(0.05, 0.0, q.x) * 0.5;
    }
    else core = exp(-abs(p.x - 0.3 * sign(sin(p.y * 7.0)) * fract(abs(p.y) * 3.0)) * 22.0) * (1.0 - q.y);
    float alpha = clamp(core + exp(-r * r * 5.0) * 0.25, 0.0, 1.0) * smoothstep(1.0, 0.75, r) * col.a;
    if (alpha < 0.01) discard;
    fragColor = vec4(mix(col.rgb, vec3(1.0), clamp(core - 0.7, 0.0, 0.6)), alpha);
}
