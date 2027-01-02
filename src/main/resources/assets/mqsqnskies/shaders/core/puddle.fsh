#version 330
in vec2 uv;
in vec4 col;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0)), f.x), f.y);
}

void main() {
    // uv = code * 4 + position on the face (0..1)
    float code = floor((uv.x + 1.0) / 4.0);
    float settings = floor((uv.y + 1.0) / 4.0);
    vec2 p = vec2(uv.x - code * 4.0, uv.y - settings * 4.0);
    float open = step(2047.5, code); // ground around the player: no block border
    float top = step(1023.5, mod(code, 2048.0));
    float t = mod(code, 1024.0) / 1024.0 * 6.2831853; // whole multiples only, so the loop has no jump
    float shine = mod(settings, 21.0) / 10.0;
    float move = mod(floor(settings / 21.0), 21.0) / 10.0;
    float ripple = floor(settings / 441.0) / 10.0;

    vec2 edge = min(p, 1.0 - p);
    float border = exp(-min(edge.x, edge.y) * 22.0) * (1.0 - open);
    float corner = exp(-length(edge) * 11.0) * (1.0 - open);
    vec3 deep = col.rgb * 0.28;
    vec3 light = mix(col.rgb, vec3(1.0), 0.65);

    vec2 q = p + ripple * 0.07 * vec2(sin(p.y * 11.0 + t * 2.0), cos(p.x * 9.0 - t * 2.0));
    vec2 d = move * 0.18 * vec2(sin(t), cos(t));
    // thin branching energy veins where two noise layers cross their middle
    float n = noise(q * 4.0 + d * 3.0) + 0.5 * noise(q * 9.0 - d * 5.0);
    float vein = pow(max(0.0, 1.0 - abs(n - 0.75) * 7.0), 3.0);
    // broad water reflections
    float w = sin(q.x * 9.0 + sin(q.y * 7.0 + t) * 1.5) * sin(q.y * 11.0 + sin(q.x * 8.0 - t) * 1.5);
    float glint = pow(max(0.0, w), 4.0);

    float energy = top * shine * (0.8 * vein + 0.6 * glint);
    vec3 rgb = mix(deep, col.rgb, clamp(p.y * 0.35 + top * 0.35 + border, 0.0, 1.0));
    rgb = mix(rgb, light, clamp(energy + corner * 0.6, 0.0, 1.0));
    float a = mix(0.2, 0.48, top) + energy * 0.6 + border * 0.35 + corner * 0.3;
    fragColor = vec4(rgb, col.a * clamp(a, 0.0, 1.0));
}
