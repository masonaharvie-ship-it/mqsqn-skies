#version 330
in vec3 dir;
in vec2 data;
in vec4 opt; // r=brightness/2 g=glow b=count a=thickness
out vec4 fragColor;
#ifdef PREVIEW
in vec2 quv;
#endif
#define TAU 6.2831853

float hash(vec3 p) { p = fract(p * 0.3183099 + 0.1); p *= 17.0; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }
float noise(vec3 x) {
    vec3 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x), mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x), mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float fbm(vec3 p) { float v = 0.0, a = 0.5; for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.03 + 1.7; a *= 0.5; } return v; }
float stars(vec3 d, float scale, float t) {
    vec3 p = d * scale, c = floor(p);
    float h = hash(c);
    return step(0.93, h) * smoothstep(0.35, 0.0, length(fract(p) - 0.5)) * (0.6 + 0.4 * sin(t * 2.0 + h * 90.0));
}
vec3 hue(float h) { return 0.55 + 0.45 * cos(TAU * (h + vec3(0.0, 0.33, 0.67))); }
float line(float dist, float w) { // white-hot core plus soft halo
    return exp(-pow(dist / w, 2.0)) + opt.g * 0.35 * exp(-abs(dist) / (w * 6.0));
}

// integer azimuth frequencies keep every ribbon seamless
vec3 ribbons(vec3 d, float t, int style) {
    float a = atan(d.z, d.x), y = d.y;
    vec3 sum = vec3(0.0);
    int n = 3 + int(opt.b * 9.0);
    float w = 0.004 + opt.a * 0.022;
    for (int i = 0; i < n; i++) {
        float f = float(i), s = hash(vec3(f, 3.0, 7.0)), base = 0.08 + 0.7 * fract(f * 0.618);
        float k = 1.0 + floor(s * 3.0), sp = (0.25 + s * 0.5) * (mod(f, 2.0) < 1.0 ? 1.0 : -1.0);
        float wave = 0.13 * sin(a * k + t * sp + f) + 0.07 * sin(a * (k + 3.0) - t * sp * 1.7 + f * 2.0);
        vec3 c; float v;
        if (style == 7) { // neon waves: braided pairs
            c = mix(vec3(0.6, 0.1, 1.0), vec3(1.0, 0.2, 0.8), s);
            v = line(y - base - wave, w) + 0.6 * line(y - base - wave - 0.04 * sin(a * 6.0 + t + f), w * 0.5);
        } else if (style == 8) { // serpents: short bodies that travel, fat head to thin tail
            float body = fract(a / TAU - t * 0.06 * (1.0 + s) + s);
            c = hue(0.8 + s * 0.4);
            v = line(y - base - 0.09 * sin(a * 9.0 - t * 4.0 + f) - wave * 0.5, w * (0.3 + 2.0 * body)) * smoothstep(0.0, 0.3, body) * smoothstep(1.0, 0.9, body) * 1.5;
        } else if (style == 11) { // RGB: parallel bands splitting into channels
            c = hue(a / TAU + f * 0.13 + t * 0.05);
            v = line(y - base - wave, w * 1.8);
        } else if (style == 12) { // fiber optic: thin strands with light pulses
            c = mix(vec3(0.1, 0.5, 1.0), vec3(0.3, 1.0, 0.9), s);
            v = 0.0;
            for (int j = 0; j < 3; j++) {
                float g = float(j);
                v += line(y - base - wave - 0.018 * g * sin(a * 2.0 + f), w * 0.22) * (0.25 + 1.6 * pow(0.5 + 0.5 * sin(a * 8.0 - t * 5.0 + g * 2.0 + f), 12.0));
            }
        } else { // electric: jagged, flickering
            float j = (fbm(d * 14.0 + vec3(0.0, f, t * 2.5)) - 0.5) * 0.18;
            c = vec3(0.25, 0.7, 1.0);
            v = line(y - base - wave - j, w * 0.45) * (0.6 + 0.8 * noise(vec3(t * 9.0, f, 1.0)));
        }
        sum += c * v + vec3(pow(clamp(v, 0.0, 1.0), 4.0) * 0.6);
    }
    return sum * smoothstep(-0.05, 0.12, y);
}

void main() {
    vec3 d = normalize(dir);
    float t = data.x, y = d.y, up = clamp(y, 0.0, 1.0);
    int id = int(floor(data.y));
    float opacity = fract(data.y) / 0.9;
    vec3 night = mix(vec3(0.07, 0.02, 0.14), vec3(0.005, 0.0, 0.025), up);
    vec3 c = night;

    if (id == 0) {
        c = mix(vec3(0.72, 0.84, 1.0), vec3(0.35, 0.55, 0.98), up);
        vec2 cell = floor(d.xz / (up + 0.2) * 7.0);
        c = mix(c, vec3(1.0), 0.85 * step(0.62, noise(vec3(cell * 0.35 + t * 0.05, 1.0))) * step(0.08, y));
    } else if (id == 1) {
        vec3 sun = normalize(vec3(-1.0, 0.08, 0.0));
        c = mix(vec3(1.0, 0.45, 0.15), vec3(0.55, 0.15, 0.45), smoothstep(0.0, 0.3, y));
        c = mix(c, vec3(0.08, 0.07, 0.25), smoothstep(0.25, 0.8, y));
        float s = max(dot(d, sun), 0.0);
        c += vec3(1.0, 0.85, 0.5) * (smoothstep(0.9975, 0.998, s) + pow(s, 40.0) * 0.6 * (0.5 + opt.g));
        float cl = smoothstep(0.5, 0.8, fbm(d * vec3(3.0, 14.0, 3.0) + vec3(t * 0.02, 0.0, 0.0)));
        c = mix(c, vec3(1.0, 0.4, 0.35), cl * smoothstep(0.5, 0.05, y));
    } else if (id == 2) {
        float band = exp(-pow(dot(d, normalize(vec3(0.4, 0.3, 0.85))) * 4.0, 2.0));
        c = night + vec3(0.2, 0.22, 0.4) * band * fbm(d * 8.0) + (stars(d, 90.0, t) + stars(d, 180.0, t * 1.3) * 0.6);
    } else if (id == 3 || id == 4) {
        bool storm = id == 4;
        vec3 p = d / (up + 0.25);
        float n = fbm(p * 2.0 + vec3(t * (storm ? 0.12 : 0.03), 0.0, t * 0.01));
        float n2 = fbm(p * 5.0 - vec3(t * 0.04, 0.0, 0.0));
        c = storm ? mix(vec3(0.16, 0.17, 0.22), vec3(0.05, 0.06, 0.1), up) : mix(vec3(0.7, 0.83, 1.0), vec3(0.22, 0.45, 0.85), up);
        float cl = smoothstep(storm ? 0.3 : 0.48, 0.75, n * 0.75 + n2 * 0.25);
        c = mix(c, storm ? vec3(0.22, 0.23, 0.3) * n2 * 1.6 : vec3(0.75 + 0.3 * n2), cl);
        if (storm) {
            float k = floor(t * 1.5), flash = step(0.75, hash(vec3(k, 1.0, 2.0))) * exp(-fract(t * 1.5) * 8.0);
            float az = hash(vec3(k, 5.0, 9.0)) * TAU;
            vec3 bd = vec3(cos(az), 0.0, sin(az));
            float x = dot(d, vec3(-bd.z, 0.0, bd.x)) + (fbm(vec3(y * 14.0, k, 0.0)) - 0.5) * 0.25;
            c += vec3(0.7, 0.75, 1.0) * flash * (0.3 * cl + line(x, 0.004) * step(0.0, dot(d, bd)) * step(y, 0.6));
        }
    } else if (id == 5) {
        float a = atan(d.z, d.x);
        c = vec3(0.005, 0.02, 0.05) + stars(d, 130.0, t) * 0.7;
        for (int i = 0; i < 3; i++) {
            float f = float(i);
            float base = 0.15 + f * 0.13 + 0.12 * sin(a * (2.0 + f) + t * 0.15 + f * 2.0) + (fbm(d * 3.0 + t * 0.05) - 0.5) * 0.25;
            float h = y - base;
            float curtain = smoothstep(-0.02, 0.01, h) * exp(-max(h, 0.0) * 7.0);
            float rays = 0.35 + 0.9 * noise(vec3(d.x * 45.0, d.z * 45.0, t * 0.6 + f));
            c += mix(vec3(0.1, 1.0, 0.5), vec3(0.5, 0.2, 0.9), smoothstep(0.0, 0.25, h)) * curtain * rays * (0.4 + opt.g * 0.5);
        }
    } else if (id == 6) {
        vec3 m = normalize(vec3(0.7, 0.55, 0.3));
        float r = length(d - m);
        c = mix(vec3(0.22, 0.01, 0.02), vec3(0.03, 0.0, 0.01), up) + stars(d, 110.0, t) * 0.4;
        c = mix(c, vec3(0.85, 0.16, 0.08) * (0.55 + 0.8 * fbm(d * 30.0)), smoothstep(0.125, 0.118, r));
        c += vec3(0.8, 0.05, 0.03) * exp(-max(r - 0.12, 0.0) * 9.0) * opt.g * step(0.12, r);
        c += vec3(0.25, 0.0, 0.02) * smoothstep(0.45, 0.8, fbm(d * vec3(3.0, 10.0, 3.0) + t * 0.03));
    } else if (id == 7 || id == 8 || (id >= 11 && id <= 13)) {
        c = night + stars(d, 130.0, t) * 0.4 + ribbons(d, t, id);
    } else if (id == 9) { // liquid: domain-warped contour bands
        vec3 q = d * (1.5 + opt.b * 3.0);
        vec3 w = vec3(fbm(q + t * 0.08), fbm(q + 4.0 - t * 0.07), fbm(q + 8.0 + t * 0.05));
        float n = fbm(q + w * 2.5);
        float v = line(sin(n * 28.0) * 0.12, 0.01 + opt.a * 0.03);
        c = night + hue(0.68 + w.x * 0.5) * v * smoothstep(0.3, 0.6, w.y);
    } else if (id == 10) { // plasma: vertical filaments spiralling to the zenith
        float a = atan(d.z, d.x), n = 3.0 + floor(opt.b * 7.0);
        float warp = fbm(d * 4.0 + vec3(0.0, -t * 0.5, 0.0)) * 5.0;
        float v = line(sin(a * n + y * 9.0 - t + warp) * 0.15, 0.008 + opt.a * 0.03);
        float v2 = line(sin(a * (n + 2.0) - y * 6.0 + t * 0.7 - warp) * 0.15, 0.006 + opt.a * 0.015);
        c = night + (vec3(0.8, 0.2, 1.0) * v + vec3(0.2, 0.4, 1.0) * v2) * smoothstep(1.0, 0.75, y);
    } else if (id == 14) {
        vec3 sun = normalize(vec3(-1.0, 0.16, 0.0));
        c = mix(vec3(0.95, 0.2, 0.55), vec3(0.06, 0.01, 0.18), smoothstep(0.0, 0.55, up)) + stars(d, 120.0, t) * smoothstep(0.3, 0.6, y);
        float r = length(d - sun), sy = y - sun.y;
        float cut = sy > 0.02 ? 1.0 : step(0.35, fract(sy * 38.0 - t * 0.4));
        c = mix(c, mix(vec3(1.0, 0.15, 0.5), vec3(1.0, 0.9, 0.25), clamp(sy * 3.0 + 0.5, 0.0, 1.0)), smoothstep(0.2, 0.195, r) * cut);
        float ridge = 0.03 + 0.1 * noise(d * vec3(9.0, 0.0, 9.0));
        if (y < ridge) c = vec3(0.04, 0.0, 0.1) + vec3(0.1, 0.9, 1.0) * line(y - ridge, 0.002);
    } else if (id == 15) { // hyperspace: stars stretched toward a vanishing point
        vec3 f = normalize(vec3(1.0, 0.45, 0.0));
        vec3 u = normalize(cross(f, vec3(0.0, 0.0, 1.0))), v = cross(f, u);
        float r = acos(clamp(dot(d, f), -1.0, 1.0)), a = atan(dot(d, v), dot(d, u)) / TAU + 0.5;
        c = vec3(0.0, 0.0, 0.03) + vec3(0.6, 0.7, 1.0) * exp(-r * 6.0);
        for (int i = 0; i < 3; i++) {
            float n = 90.0 + float(i) * 70.0, cell = floor(a * n), h = hash(vec3(cell, float(i), 3.0));
            float head = fract(log(r + 0.05) * 0.55 - t * (0.25 + h * 0.5) + h);
            c += mix(vec3(0.4, 0.6, 1.0), vec3(0.9, 0.7, 1.0), h) * pow(head, 7.0) * exp(-pow((fract(a * n) - 0.5) * 5.0, 2.0)) * smoothstep(0.03, 0.3, r);
        }
    } else if (id == 16 || id == 17) {
        vec3 f = normalize(vec3(0.3, 0.75, 0.55));
        vec3 u = normalize(cross(f, vec3(0.0, 0.0, 1.0))), v = cross(f, u);
        vec2 p = vec2(dot(d, u), dot(d, v));
        float r = length(p) + (dot(d, f) < 0.0 ? 2.0 : 0.0), a = atan(p.y, p.x);
        c = night + stars(d, 140.0, t) * 0.8;
        if (id == 16) {
            float tw = a * 2.0 + log(r + 0.02) * 6.0 - t * 0.12;
            float arm = pow(0.5 + 0.5 * cos(tw), 2.0) * exp(-r * 2.6) * (0.4 + 1.2 * fbm(d * 14.0));
            c += mix(vec3(0.9, 0.4, 1.0), vec3(0.25, 0.2, 0.9), r * 1.6) * arm * 1.6 + vec3(1.0, 0.85, 0.95) * exp(-r * r * 90.0) * (0.6 + opt.g);
        } else {
            float e = length(vec2(p.x, p.y * 3.2));
            float swirl = fbm(vec3(cos(a - t * 0.4 + r * 9.0) * 3.0, sin(a - t * 0.4 + r * 9.0) * 3.0, r * 14.0));
            float disk = exp(-pow((e - 0.34) * 9.0, 2.0)) * (0.3 + 1.4 * swirl);
            if (dot(d, f) < 0.0) disk = 0.0;
            float ring = line(r - 0.165, 0.006);
            c = mix(c, vec3(0.0), smoothstep(0.17, 0.155, r));
            c += vec3(1.0, 0.55, 0.12) * (disk * (p.y < 0.0 || r > 0.16 ? 1.3 : 0.0) + ring);
        }
    } else if (id == 18) {
        float n = fbm(d * 2.5 + fbm(d * 4.0 + t * 0.02)), m = fbm(d * 3.5 + 9.0 - t * 0.015);
        c = vec3(0.01, 0.0, 0.03) + vec3(0.8, 0.15, 0.55) * pow(smoothstep(0.3, 0.8, n), 2.0) + vec3(0.1, 0.45, 0.75) * pow(smoothstep(0.4, 0.8, m), 2.0);
        c *= 1.0 - 0.6 * smoothstep(0.5, 0.75, fbm(d * 7.0));
        c += stars(d, 100.0, t) + stars(d, 220.0, t) * 0.5;
    } else if (id == 19) {
        c = night + stars(d, 120.0, t) * 0.8;
        vec2 p = d.xz / (up + 0.35);
        vec2 q = vec2(p.x * 0.8 + p.y * 0.6, p.y * 0.8 - p.x * 0.6) * vec2(1.0, 9.0);
        for (int i = 0; i < 2; i++) {
            float row = floor(q.y + float(i) * 0.5), h = hash(vec3(row, float(i), 4.0));
            float x = fract(q.x * 0.35 - t * (0.2 + h * 0.35) + h * 7.0);
            float core = exp(-pow((fract(q.y + float(i) * 0.5) - 0.5) * 9.0, 2.0));
            c += vec3(1.0, 0.65, 0.45) * pow(x, 18.0) * core * 1.8 * step(0.4, h) * smoothstep(0.0, 0.15, y);
        }
    } else if (id == 20) {
        float a = atan(d.z, d.x) / TAU + 0.5;
        float col = floor(a * 220.0), h = hash(vec3(col, 2.0, 8.0));
        float row = y * 55.0;
        float fall = fract(row / 24.0 + t * (0.2 + h * 0.5) + h * 5.0);
        vec2 cell = vec2(fract(a * 220.0), fract(row));
        float glyph = step(0.45, hash(vec3(floor(cell * vec2(3.0, 4.0)), col + floor(row) * 13.0 + floor(t * 3.0 + h * 9.0))));
        float body = pow(1.0 - fall, 3.0);
        c = vec3(0.0, 0.015, 0.0) + vec3(0.1, 1.0, 0.3) * glyph * body * step(0.1, cell.x) + vec3(0.7) * glyph * step(fall, 0.04);
    } else if (id == 21) {
        vec3 p = d / (up + 0.2) * 3.0;
        float n1 = noise(p * 1.6 + vec3(t * 0.4, 0.0, t * 0.2)), n2 = noise(p * 1.6 - vec3(t * 0.3, 0.0, t * 0.35) + 5.0);
        float caustic = pow(1.0 - abs(n1 - n2), 12.0);
        float shaft = pow(noise(vec3(d.x * 14.0, t * 0.25, d.z * 14.0)), 4.0);
        c = mix(vec3(0.0, 0.08, 0.14), vec3(0.03, 0.45, 0.6), up) + vec3(0.4, 0.9, 1.0) * (caustic * 0.55 * up + shaft * 0.6 * up);
    }
    c *= opt.r * 2.0;
#ifdef PREVIEW
    // blocky treeline and water, then rounded corners
    float cx = floor(quv.x * 46.0), h = hash(vec3(cx, 4.0, 1.0));
    float edge = abs(quv.x - 0.5) * 2.0;
    float tree = 0.80 - edge * edge * 0.2 * step(0.35, h) - floor(h * 4.0) * 0.018;
    float py = floor(quv.y * 60.0) / 60.0;
    if (py > tree && quv.y < 0.88) c = vec3(0.015, 0.005, 0.03);
    if (quv.y >= 0.88) c = c * 0.35 + vec3(0.25, 0.08, 0.45) * pow(noise(vec3(quv.x * 30.0, quv.y * 140.0, t)), 4.0);
    vec2 size = 1.0 / max(fwidth(quv), vec2(1e-5));
    float rad = min(min(size.x, size.y) * 0.09, 22.0);
    vec2 q = abs((quv - 0.5) * size) - size * 0.5 + rad;
    opacity = clamp(0.5 - (length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - rad), 0.0, 1.0);
#endif
    fragColor = vec4(c, opacity);
}
