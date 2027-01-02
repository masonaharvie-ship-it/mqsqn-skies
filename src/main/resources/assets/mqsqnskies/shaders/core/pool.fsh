#version 330
in vec2 uv;      // world position, repeating every 32 blocks
in vec4 col;
flat in vec4 cfg; // loop time, quality, coverage, puddle size
flat in vec3 feel; // ripple strength, smoothness, variation
out vec4 fragColor;

const float TAU = 6.2831853;

float hash(vec2 p) { return fract(sin(dot(p, vec2(41.3, 289.1))) * 43758.5453); }
float noise(vec2 p, vec2 period) { // period keeps the 32-block repeat seamless
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(mod(i, period)), b = hash(mod(i + vec2(1.0, 0.0), period));
    float c = hash(mod(i + vec2(0.0, 1.0), period)), d = hash(mod(i + vec2(1.0), period));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    float T = cfg.x;
    // patches with soft shores, so water blends into the ground
    float cells = max(2.0, floor(32.0 / cfg.w + 0.5));
    float n = noise(uv * cells / 32.0, vec2(cells)) * 0.7 + noise(uv * cells / 16.0, vec2(cells * 2.0)) * 0.3;
    float level = mix(1.1, -0.2, cfg.z);
    float mask = smoothstep(level - 0.12, level + 0.14, n);
    if (mask <= 0.004) discard;

    // rain-drop rings: each cell has its own place, size, speed and phase
    vec2 slope = vec2(0.0);
    float rings = 0.0;
    float width = mix(0.035, 0.11, feel.y);
    int layers = int(cfg.y) + 1;
    for (int l = 0; l < layers; l++) {
        float count = 16.0 + float(l) * 5.0;
        float size = 32.0 / count;
        vec2 base = floor(uv / size);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) {
            vec2 cell = base + vec2(x, y);
            vec2 id = mod(cell, count) + float(l) * 37.0;
            float h = hash(id), h2 = hash(id + 7.1), h3 = hash(id + 13.7);
            float cycles = floor(90.0 + 130.0 * mix(0.5, h, feel.z));
            float age = fract(T * cycles + h2);
            vec2 center = (cell + 0.2 + 0.6 * vec2(h3, hash(id + 3.3))) * size;
            vec2 away = uv - center;
            float dist = length(away);
            float s = (dist - age * size * mix(0.45, 0.95, mix(0.5, h2, feel.z))) / width;
            float wave = exp(-s * s) * (1.0 - age) * (1.0 - age) * smoothstep(0.0, 0.18, age);
            rings += wave;
            slope += away / max(dist, 0.001) * wave * cos(s * 2.0);
        }
    }

    // slow swell, then the warped reflection
    vec2 swell = vec2(sin(TAU * (uv.x * 5.0 + uv.y * 3.0) / 32.0 + TAU * T * 47.0),
                      cos(TAU * (uv.y * 7.0 - uv.x * 2.0) / 32.0 - TAU * T * 61.0));
    vec2 p = uv + slope * 0.35 * feel.x + swell * 0.18;
    float sheen = noise(p * vec2(1.0, 0.5), vec2(32.0, 16.0)) * 0.65 + noise(p * 2.0, vec2(64.0)) * 0.35;
    sheen = smoothstep(0.45, 0.85, sheen);
    float sparkle = pow(noise(p * 4.0 + swell, vec2(128.0)), 8.0);

    float ring = clamp(rings * feel.x * 1.6, 0.0, 1.0);
    vec3 rgb = mix(col.rgb * 0.35, col.rgb, sheen);
    rgb = mix(rgb, vec3(1.0, 0.93, 1.0), clamp(ring * 0.75 + sparkle + sheen * sheen * 0.3, 0.0, 1.0));
    float a = 0.24 + sheen * 0.4 + ring * 0.5 + sparkle * 0.5;
    fragColor = vec4(rgb, clamp(col.a * mask * a, 0.0, 0.92));
}
