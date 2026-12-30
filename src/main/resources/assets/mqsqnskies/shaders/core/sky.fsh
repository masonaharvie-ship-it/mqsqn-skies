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
    for (int i = 0; i < n * 2; i++) { // second half covers the lower hemisphere
        float f = float(i), s = hash(vec3(f, 3.0, 7.0)), base = 0.08 + 0.7 * fract(float(i % n) * 0.618);
        if (i >= n) base = 0.04 - base;
        if (abs(y - base) > 0.55) continue; // too far to contribute: skip the noise work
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
    return sum;
}

float seg(vec2 p, vec2 a, vec2 b) { vec2 v = b - a; return length(p - a - v * clamp(dot(p - a, v) / dot(v, v), 0.0, 1.0)); }
float cells(vec3 p, out float id) { // returns edge distance between nearest two points
    vec3 i = floor(p), f = fract(p); float m = 8.0, n = 8.0; id = 0.0;
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
        vec3 g = vec3(x, y, z); float h = hash(i + g);
        float l = length(g + vec3(h, fract(h * 17.0), fract(h * 43.0)) - f);
        if (l < m) { n = m; m = l; id = h; } else if (l < n) n = l;
    }
    return n - m;
}
vec3 extra(int id, vec3 d, float t) {
    float y = d.y, up = abs(y), A = atan(d.z, d.x), a01 = A / TAU + 0.5, h, v, k;
    vec3 F = normalize(vec3(-1.0, 0.42, 0.0)), U = vec3(0.0, 0.0, -1.0), V = cross(U, F);
    if (V.y < 0.0) V = -V;
    float th = acos(clamp(dot(d, F), -1.0, 1.0)), front = smoothstep(3.1, 2.5, th);
    vec2 pr = vec2(dot(d, U), dot(d, V)), p = pr / max(length(pr), 1e-5) * th, q = d.xz / (up + 0.25);
    float r = length(p), a = atan(p.y, p.x);
    vec3 c = mix(vec3(0.06, 0.02, 0.13), vec3(0.0, 0.0, 0.025), up) + stars(d, 130.0, t) * 0.4;

    if (id == 22) { // neon waterfall
        k = floor(a01 * 110.0); h = hash(vec3(k, 1.0, 1.0));
        v = pow(fract(y * 1.4 + t * (0.35 + h * 0.5) + h * 7.0), 3.0) * exp(-pow((fract(a01 * 110.0) - 0.5) * 4.0, 2.0));
        c += hue(0.5 + h * 0.3) * v * 1.4 + vec3(0.3, 0.8, 1.0) * exp(-up * 9.0) * fbm(d * 9.0 + vec3(0.0, -t, 0.0));
    } else if (id == 23) { // rainbow serpents: beaded scaly bodies
        for (int i = 0; i < 10; i++) { float f = float(i);
            float path = (i < 5 ? 0.13 + f * 0.14 : -0.05 - (f - 5.0) * 0.16) + 0.09 * sin(A * (3.0 + mod(f, 3.0)) - t * 1.3 + f);
            float body = fract(a01 * 2.0 - t * 0.09 + f * 0.37);
            float scale = 0.55 + 0.45 * abs(sin(A * 70.0 - t * 9.0));
            c += hue(body + f * 0.2) * smoothstep(0.035 * body, 0.0, abs(y - path)) * scale * step(0.25, body) * 1.3;
        }
    } else if (id == 24) { // electric rainbow arch
        float rr = length(vec2(p.x, p.y + 0.35)) + (noise(d * 30.0 + t * 6.0) - 0.5) * 0.04;
        for (int i = 0; i < 7; i++) c += hue(float(i) / 7.0) * line(rr - 0.42 - float(i) * 0.038, 0.007) * front * (0.6 + 0.5 * noise(vec3(a * 8.0 - t * 7.0, float(i), 0.0)));
    } else if (id == 25) { // neon aurora: stepped hanging bars
        for (int i = 0; i < 6; i++) { float f = float(i % 3);
            k = floor(a01 * (60.0 + f * 25.0)); float low = (i < 3 ? 0.2 : -0.68) + f * 0.13 + 0.12 * sin(k * 0.21 + t * (1.0 + f * 0.4)) + 0.05 * hash(vec3(k, f, 2.0));
            c += hue(0.35 + f * 0.27) * step(low, y) * (exp(-(y - low) * 9.0) + line(y - low, 0.004)) * 0.6 * step(0.15, fract(a01 * (60.0 + f * 25.0)));
        }
    } else if (id == 26) { // plasma tunnel
        float z = 0.25 / (r + 0.03) + t * 0.8;
        v = fbm(vec3(cos(a + z * 0.3) * 2.0, sin(a + z * 0.3) * 2.0, z * 2.0));
        c = mix(vec3(0.05, 0.0, 0.15), vec3(1.0, 0.25, 0.9), smoothstep(0.4, 0.75, v)) + vec3(0.3, 0.8, 1.0) * line(sin(z * 7.0) * 0.1, 0.012) * smoothstep(0.05, 0.4, r) + vec3(exp(-r * 12.0));
    } else if (id == 27) { // liquid chrome
        vec3 w = d * 3.0 + vec3(fbm(d * 2.0 + t * 0.1), fbm(d * 2.0 + 5.0 - t * 0.08), fbm(d * 2.0 + 9.0));
        v = sin(w.x * 5.0 + w.y * 7.0 + fbm(w * 1.5) * 9.0);
        c = vec3(0.35, 0.38, 0.45) + 0.35 * v + vec3(pow(max(v, 0.0), 24.0)) + 0.12 * hue(w.z * 0.4);
    } else if (id == 28) { // laser dimension: straight sweeping beams
        for (int i = 0; i < 9; i++) { float f = float(i), s = t * (0.15 + 0.05 * f) + f * 2.4;
            vec3 n = normalize(vec3(sin(s), 0.6 * cos(f * 1.7), cos(s)));
            c += hue(f / 9.0) * line(dot(d, n), 0.0025) * 0.7;
        }
    } else if (id == 29) { // glowing infinity
        v = 10.0; h = 0.0;
        vec2 prev = vec2(0.5, 0.0);
        for (int i = 1; i <= 40; i++) { float s = float(i) / 40.0 * TAU, den = 1.0 + sin(s) * sin(s);
            vec2 cur = vec2(0.5 * cos(s), 0.55 * sin(s) * cos(s)) / den;
            float l = seg(p, prev, cur); if (l < v) { v = l; h = s; } prev = cur;
        }
        c += mix(vec3(0.3, 0.6, 1.0), vec3(1.0, 0.3, 0.9), 0.5 + 0.5 * sin(h - t * 2.0)) * line(v, 0.012) * (0.6 + 1.2 * pow(0.5 + 0.5 * cos(h - t * 3.0), 12.0)) * front;
    } else if (id == 30) { // RGB serpents: Lissajous trails
        for (int i = 0; i < 3; i++) { float f = float(i); vec3 col = vec3(f == 0.0, f == 1.0, f == 2.0);
            vec2 prev = vec2(0.0);
            v = 10.0; h = 0.0;
            for (int j = 0; j < 24; j++) { float s = t * 0.9 - float(j) * 0.09 + f * 2.1;
                vec2 cur = vec2(0.65 * sin(s * 1.3 + f), 0.35 * sin(s * 2.1));
                if (j > 0) { float l = seg(p, prev, cur) + float(j) * 0.0006; if (l < v) { v = l; h = float(j) / 24.0; } }
                prev = cur;
            }
            c += col * line(v, 0.022 * (1.0 - h) + 0.002) * (1.0 - h) * 1.5 * front;
        }
    } else if (id == 31) { // neon rain
        for (int i = 0; i < 2; i++) { float f = float(i), n = 140.0 + f * 90.0, x = a01 * n + y * 8.0;
            h = hash(vec3(floor(x), f, 5.0));
            float drop = fract(y * 3.0 + t * (1.2 + h) + h * 9.0);
            c += hue(floor(h * 4.0) * 0.17 + 0.5) * smoothstep(0.75, 1.0, drop) * step(abs(fract(x) - 0.5), 0.09) * (1.3 - f * 0.5);
        }
        c += vec3(0.5, 0.0, 0.6) * exp(-up * 7.0);
    } else if (id == 32) { // cyberpunk city
        c = mix(vec3(0.55, 0.05, 0.45), vec3(0.02, 0.02, 0.12), smoothstep(0.0, 0.6, up));
        for (int i = 0; i < 2; i++) { float f = float(i), n = 90.0 - f * 35.0; k = floor(a01 * n); h = hash(vec3(k, f, 9.0));
            float top = 0.08 + f * 0.02 + h * (0.3 - f * 0.12);
            if (y < top) { vec2 w = vec2(fract(a01 * n) * 4.0, y * 120.0);
                float lit = step(0.7, hash(vec3(floor(w), k + floor(t * 0.3 + h * 5.0)))) * step(0.25, fract(w.x)) * step(0.4, fract(w.y));
                c = vec3(0.02, 0.01, 0.06) * (1.0 + f) + hue(h) * lit * (0.6 + f * 0.6);
            }
        }
        c += vec3(0.1, 1.0, 1.0) * line(y - 0.45, 0.002) * step(0.93, fract(a01 * 3.0 - t * 0.2));
    } else if (id == 33) { // electric horizon: bolts growing upward
        for (int i = 0; i < 3; i++) { float f = float(i), x = sin(A * (5.0 + f * 4.0) + f * 2.0 + (fbm(vec3(y * 9.0, f, floor(t * 7.0))) - 0.5) * 7.0);
            float top = 0.15 + 0.4 * noise(vec3(cos(A * 3.0) * 2.0, sin(A * 3.0) * 2.0, t * 1.5 + f));
            c += vec3(0.3, 0.6, 1.0) * line(x * 0.04, 0.0025) * smoothstep(top, 0.0, abs(y)) * 1.4;
        }
        c += vec3(0.4, 0.7, 1.0) * exp(-up * 14.0);
    } else if (id == 34) { // rainbow plasma
        v = sin(d.x * 9.0 + t) + sin(d.y * 11.0 - t * 1.3) + sin(d.z * 8.0 + t * 0.7) + sin(length(d.xz - vec2(sin(t * 0.4), cos(t * 0.3))) * 12.0);
        c = hue(v * 0.25 + t * 0.05) * 0.95;
    } else if (id == 35) { // ultraviolet interference ripples
        float l1 = length(d - normalize(vec3(-1.0, 0.7, 0.6))), l2 = length(d - normalize(vec3(-1.0, 0.3, -0.7)));
        v = sin(l1 * 45.0 - t * 4.0) + sin(l2 * 45.0 - t * 3.2);
        c = vec3(0.04, 0.0, 0.12) + vec3(0.45, 0.05, 1.0) * pow(abs(v) * 0.5, 3.0) + vec3(0.8, 0.6, 1.0) * pow(max(v * 0.5, 0.0), 12.0);
    } else if (id == 36) { // neon lightning strikes
        for (int i = 0; i < 3; i++) { float f = float(i), beat = t * 1.3 + f * 0.33; k = floor(beat); h = hash(vec3(k, f, 3.0));
            float x = (p.x - (h - 0.5) * 1.2) + (fbm(vec3(p.y * 12.0, k, f)) - 0.5) * 0.3;
            float fork = x - max(0.0, 0.1 - p.y) * (h > 0.5 ? 0.6 : -0.6);
            c += hue(h + f * 0.3) * (line(x, 0.006) + 0.7 * line(fork, 0.003) * step(p.y, 0.1)) * exp(-fract(beat) * 4.0) * front * 1.6;
        }
    } else if (id == 37) { // galaxy collision
        for (int i = 0; i < 2; i++) { float s = i == 0 ? 1.0 : -1.0; vec2 m = p - vec2(0.27, 0.09) * s; m.y *= 1.0 + 0.5 * float(i);
            float l = length(m), arm = pow(0.5 + 0.5 * cos(atan(m.y, m.x) * 2.0 * s + log(l + 0.02) * 6.0 - t * 0.2 * s), 3.0);
            c += mix(vec3(0.3, 0.5, 1.0), vec3(1.0, 0.6, 0.3), float(i)) * (arm * exp(-l * 4.5) * 1.5 + exp(-l * l * 300.0)) * front;
        }
        c += vec3(0.9, 0.5, 0.8) * exp(-seg(p, vec2(-0.27, -0.09), vec2(0.27, 0.09)) * 18.0) * fbm(d * 18.0) * front;
    } else if (id == 38) { // ringed planet
        vec2 m = mat2(0.94, 0.34, -0.34, 0.94) * p;
        float ring = length(vec2(m.x, m.y * 3.8)), bands = (0.5 + 0.5 * sin(ring * 90.0)) * smoothstep(0.3, 0.33, ring) * smoothstep(0.62, 0.55, ring);
        if (r < 0.22) c = mix(vec3(0.85, 0.6, 0.35), vec3(0.5, 0.3, 0.3), noise(vec3(m.y * 28.0, t * 0.05, 0.0))) * clamp(0.75 - (p.x - p.y) * 2.8, 0.05, 1.1);
        if (r > 0.22 || m.y < 0.0) c += vec3(0.9, 0.8, 0.65) * bands * front;
    } else if (id == 39) { // cosmic rainbow: stardust arc
        float rr = length(vec2(p.x * 0.8, p.y + 0.45));
        v = smoothstep(0.42, 0.5, rr) * smoothstep(0.85, 0.7, rr) * front;
        c += hue((rr - 0.42) * 2.2) * v * fbm(d * 10.0 + t * 0.05) + stars(d, 210.0, t * 2.0) * v * 2.0;
    } else if (id == 40) { // red nebula: gas pillars
        float top = 0.05 + 0.6 * pow(noise(vec3(cos(A) * 6.0, sin(A) * 6.0, 1.0)), 2.0) + 0.12 * (fbm(d * 11.0) - 0.5);
        c += vec3(0.8, 0.12, 0.08) * fbm(d * 3.0 + t * 0.02) + vec3(0.2, 0.3, 0.35) * up;
        if (y < top && y > top - 0.32) c = vec3(0.09, 0.02, 0.03) * (0.5 + fbm(d * 18.0));
        c += vec3(1.0, 0.65, 0.3) * line(y - top, 0.008);
    } else if (id == 41) { // green nebula: bubble shell
        v = r + (fbm(d * 7.0 + t * 0.03) - 0.5) * 0.22;
        c += (vec3(0.15, 1.0, 0.5) * exp(-pow((v - 0.36) * 12.0, 2.0)) * fbm(d * 20.0) * 2.0 + vec3(0.1, 0.4, 0.5) * smoothstep(0.36, 0.0, v)) * front + vec3(exp(-r * 70.0));
    } else if (id == 42) { // blue supernova: shock rings and rays
        for (int i = 0; i < 3; i++) { k = fract(t * 0.18 + float(i) / 3.0); c += vec3(0.3, 0.65, 1.0) * line(r - k * 0.9, 0.008 + k * 0.02) * (1.0 - k) * front; }
        c += vec3(0.6, 0.85, 1.0) * (exp(-r * 14.0) + pow(noise(vec3(cos(a) * 12.0, sin(a) * 12.0, t)), 5.0) * exp(-r * 3.5) * 1.5) * front;
    } else if (id == 43) { // purple supernova: shattering shell
        float e = cells(vec3(p * 9.0 / (0.6 + 0.4 * fract(t * 0.12)), 1.0), h);
        float shell = exp(-pow((r - 0.15 - 0.4 * fract(t * 0.12)) * 6.0, 2.0));
        c += (vec3(0.8, 0.2, 1.0) * smoothstep(0.12, 0.0, e) + vec3(1.0, 0.7, 0.9) * step(0.8, h)) * shell * front + vec3(0.9, 0.6, 1.0) * exp(-r * 16.0);
    } else if (id == 44) { // starfield dimension: cross stars in layers
        for (int i = 0; i < 3; i++) { float f = float(i), s = t * 0.015 * (f + 1.0);
            vec2 g = mat2(cos(s), sin(s), -sin(s), cos(s)) * q * (5.0 + f * 5.0); h = hash(vec3(floor(g), f));
            vec2 m = fract(g) - 0.5;
            c += hue(h) * step(0.82, h) * (exp(-abs(m.x * m.y) * 500.0) * max(0.0, 0.5 - length(m)) * 3.0) * (0.7 + 0.3 * sin(t * 3.0 + h * 50.0));
        }
    } else if (id == 45) { // astral projection: mandala
        float s = abs(fract((a + t * 0.08) / TAU * 12.0) - 0.5);
        v = sin(r * 40.0 - t * 2.0 + sin(s * 14.0) * 2.0) * sin(s * 20.0 + r * 12.0);
        c += hue(r * 1.2 - t * 0.04) * line(v * 0.1, 0.014) * exp(-r * 1.8) * front;
    } else if (id == 46) { // planet limb rising over the horizon
        float l = length(vec2(p.x, p.y + 0.95));
        if (l < 0.85) c = mix(vec3(0.02, 0.1, 0.3), vec3(0.15, 0.45, 0.35), smoothstep(0.45, 0.6, fbm(vec3(p * 6.0, t * 0.02)))) * (0.4 + (l - 0.5));
        c += vec3(0.35, 0.7, 1.0) * exp(-abs(l - 0.85) * 28.0) * front;
    } else if (id == 47) { // infinite universe: endless zoom
        for (int i = 0; i < 5; i++) { float z = fract(float(i) / 5.0 + t * 0.07); vec2 g = p * mix(40.0, 2.0, z) + float(i) * 17.0;
            h = hash(vec3(floor(g), float(i)));
            c += hue(h) * step(0.75, h) * exp(-dot(fract(g) - 0.5, fract(g) - 0.5) * 60.0) * z * (1.0 - z) * 5.0 * front;
        }
    } else if (id == 48) { // celestial explosion: fireworks
        for (int i = 0; i < 5; i++) { float f = float(i), beat = t * 0.5 + f * 0.21; k = floor(beat); float age = fract(beat);
            vec2 m = p - vec2(hash(vec3(k, f, 1.0)) - 0.5, hash(vec3(k, f, 2.0)) * 0.5 - 0.15) * 1.3; m.y += age * age * 0.12;
            float spoke = pow(0.5 + 0.5 * cos(atan(m.y, m.x) * 18.0), 8.0);
            c += hue(hash(vec3(k, f, 3.0))) * spoke * exp(-pow((length(m) - sqrt(age) * 0.24) * 28.0, 2.0)) * (1.0 - age) * 2.0 * front;
        }
    } else if (id == 49) { // angelic heaven: rays over a cloud sea
        float ray = pow(noise(vec3(a * 9.0, t * 0.2, 0.0)), 3.0);
        c = mix(vec3(1.0, 0.82, 0.55), vec3(0.45, 0.65, 0.95), up) + vec3(1.0, 0.9, 0.6) * (ray * exp(-r * 1.5) + exp(-r * 7.0)) * front;
        c = mix(c, vec3(1.0, 0.95, 0.9) * (0.7 + 0.5 * fbm(d * 14.0)), smoothstep(0.28, 0.1, y - 0.2 * fbm(d * 6.0 + t * 0.03)));
    } else if (id == 50) { // dark heaven: vortex with a pale eye
        float s = a + 2.5 / (r + 0.25) - t * 0.15;
        v = fbm(vec3(cos(s) * 2.0, sin(s) * 2.0, r * 6.0));
        c = mix(vec3(0.02, 0.0, 0.01), vec3(0.35, 0.03, 0.05), v) + vec3(0.9, 0.85, 0.8) * exp(-r * 9.0);
    } else if (id == 51) { // divine light pillar
        v = abs(dot(d, U)) + max(-dot(d, F), 0.0);
        c = vec3(0.04, 0.03, 0.1) + vec3(1.0, 0.85, 0.5) * (exp(-v * 22.0) * (0.8 + 0.3 * noise(vec3(y * 20.0 - t * 3.0, 0.0, 0.0))) + exp(-v * 4.0) * 0.35);
        vec2 g = vec2(a01 * 90.0, y * 30.0 - t); h = hash(vec3(floor(g), 4.0));
        c += vec3(1.0, 0.9, 0.6) * step(0.9, h) * exp(-dot(fract(g) - 0.5, fract(g) - 0.5) * 40.0) * exp(-v * 2.0);
    } else if (id == 52) { // magical aurora: spiral overhead
        vec2 m = d.xz; float l = length(m), s = atan(m.y, m.x);
        v = pow(0.5 + 0.5 * sin(s * 3.0 + l * 16.0 - t * 0.8 + fbm(d * 4.0) * 3.0), 4.0);
        c += mix(vec3(0.2, 1.0, 0.8), vec3(1.0, 0.3, 0.9), l) * v * (0.4 + 0.8 * noise(vec3(cos(s) * 30.0, sin(s) * 30.0, l * 3.0 + t))) + stars(d, 60.0, t * 3.0);
    } else if (id == 53) { // crystal facets
        float e = cells(d * 5.0 + vec3(0.0, t * 0.06, 0.0), h);
        c = mix(vec3(0.1, 0.3, 0.6), vec3(0.65, 0.35, 0.9), h) * (0.35 + 0.65 * pow(0.5 + 0.5 * sin(t * 0.8 + h * 30.0), 3.0)) + vec3(0.8, 0.95, 1.0) * smoothstep(0.06, 0.0, e);
    } else if (id == 54) { // enchanted night: crescent and wisps
        c = mix(vec3(0.02, 0.14, 0.14), vec3(0.01, 0.01, 0.07), up) + stars(d, 100.0, t);
        float moon = smoothstep(0.11, 0.105, length(p - vec2(-0.3, 0.14))) * smoothstep(0.095, 0.105, length(p - vec2(-0.255, 0.17)));
        c += vec3(1.0, 0.95, 0.75) * moon * front;
        for (int i = 0; i < 7; i++) { float f = float(i); vec2 m = vec2(sin(t * 0.2 + f * 2.3) * 0.7, sin(t * 0.33 + f * 1.1) * 0.25);
            c += hue(0.25 + f * 0.05) * (exp(-length(p - m) * 45.0) + exp(-length(p - m) * 12.0) * 0.2) * front;
        }
    } else if (id == 55) { // rainbow paradise: double rainbow
        c = mix(vec3(0.75, 0.9, 1.0), vec3(0.25, 0.55, 1.0), up);
        float rr = length(vec2(p.x, p.y + 0.4));
        for (int i = 0; i < 2; i++) { float x = (rr - 0.5 - float(i) * 0.2) / 0.12; if (i == 1) x = 1.0 - x;
            c = mix(c, hue(0.8 - x * 0.8), step(0.0, x) * step(x, 1.0) * front * (0.75 - float(i) * 0.4));
        }
        c = mix(c, vec3(1.0), smoothstep(0.5, 0.7, fbm(vec3(q * 2.5 + t * 0.04, 0.0))) * 0.9);
    } else if (id == 56) { // floating islands
        c = mix(vec3(0.95, 0.75, 0.7), vec3(0.3, 0.5, 0.85), up);
        for (int i = 0; i < 9; i++) { float f = float(i), ang = f * 2.399 + t * 0.008;
            vec2 m = vec2(sin(A - ang), y - 0.17 - 0.3 * fract(f * 0.37) - 0.012 * sin(t + f));
            float w = 0.09 + 0.06 * fract(f * 0.71);
            if (cos(A - ang) > 0.0 && abs(m.x) < w) {
                float under = -(w - abs(m.x)) * (0.9 + 0.5 * noise(vec3(m.x * 60.0, f, 0.0)));
                if (m.y < 0.0 && m.y > under) c = vec3(0.28, 0.17, 0.14) * (0.7 + noise(d * 60.0));
                if (m.y >= 0.0 && m.y < 0.018 + 0.03 * step(0.7, hash(vec3(floor(m.x * 80.0), f, 0.0)))) c = vec3(0.2, 0.55, 0.22);
            }
        }
    } else if (id == 57) { // dragon galaxy
        float x = p.x, path = 0.2 * sin(x * 5.5 - t * 0.7), w = 0.02 + 0.07 * smoothstep(-0.8, 0.5, x);
        v = abs(p.y - path) + (fbm(d * 14.0) - 0.5) * 0.08;
        float body = smoothstep(w, w * 0.3, v) * step(-0.8, x) * step(x, 0.55) * front;
        c += vec3(1.0, 0.35, 0.1) * body * (0.4 + 0.8 * abs(sin(x * 80.0 + (p.y - path) * 60.0))) + vec3(0.5, 0.1, 0.6) * exp(-v * 9.0) * fbm(d * 5.0) * front;
        c += vec3(1.0, 0.95, 0.4) * exp(-length(p - vec2(0.52, 0.2 * sin(2.86 - t * 0.7) + 0.02)) * 90.0) * front;
    } else if (id == 58) { // eternal sunset: layered cloud bands
        c = mix(vec3(1.0, 0.6, 0.2), vec3(0.35, 0.1, 0.4), smoothstep(0.0, 0.7, up));
        float s = length(vec2(p.x, p.y + 0.3)); c = mix(c, vec3(1.0, 0.92, 0.55), smoothstep(0.34, 0.33, s) * front);
        for (int i = 0; i < 5; i++) { float f = float(i);
            float b = y - 0.06 - f * 0.11 - 0.05 * fbm(vec3(cos(A) * 4.0 + t * 0.03 * (f + 1.0), sin(A) * 4.0, f));
            c = mix(c, mix(vec3(0.4, 0.08, 0.25), vec3(1.0, 0.45, 0.35), f / 5.0), smoothstep(0.02, 0.0, abs(b)) * step(0.4, noise(vec3(cos(A) * 7.0, sin(A) * 7.0, f * 3.0))));
        }
    } else if (id == 59) { // mystic clouds: fog curling to the zenith
        float l = length(d.xz), s = atan(d.z, d.x) + l * 5.0 - t * 0.12;
        v = fbm(vec3(cos(s) * l * 5.0, sin(s) * l * 5.0, y * 2.0 + t * 0.03));
        c = mix(vec3(0.07, 0.04, 0.18), vec3(0.55, 0.75, 0.85), smoothstep(0.35, 0.75, v)) + vec3(0.5, 0.2, 0.7) * smoothstep(0.55, 0.8, fbm(d * 8.0 - t * 0.05));
    } else if (id == 60) { // fantasy kingdom: castle and lanterns
        c = mix(vec3(0.9, 0.45, 0.55), vec3(0.08, 0.08, 0.3), smoothstep(0.0, 0.6, up)) + stars(d, 110.0, t) * up;
        k = floor(a01 * 48.0); h = hash(vec3(k, 6.0, 6.0)); float x = abs(fract(a01 * 48.0) - 0.5);
        float top = 0.07 + h * 0.16, roof = top + max(0.0, 0.28 - x) * 0.4 * step(0.4, h);
        if (y < (x < 0.28 ? roof : 0.08 + 0.015 * step(0.5, fract(a01 * 480.0)))) c = vec3(0.08, 0.04, 0.14) + vec3(1.0, 0.75, 0.3) * step(x, 0.05) * step(abs(y - top * 0.7), 0.009);
        vec2 g = vec2(a01 * 40.0, y * 14.0 - t * 0.35); h = hash(vec3(floor(g), 8.0));
        c += vec3(1.0, 0.6, 0.2) * step(0.88, h) * exp(-dot(fract(g) - 0.5, fract(g) - 0.5) * 35.0) * step(0.1, y);
    } else if (id == 61) { // arctic lights: ice halo and light pillars
        c = mix(vec3(0.55, 0.75, 0.85), vec3(0.04, 0.12, 0.3), up);
        k = floor(a01 * 70.0); h = hash(vec3(k, 7.0, 1.0));
        c += hue(0.45 + h * 0.2) * step(0.6, h) * exp(-pow((fract(a01 * 70.0) - 0.5) * 5.0, 2.0)) * exp(-up * (3.0 + h * 4.0)) * (0.6 + 0.4 * sin(t + h * 30.0));
        c += (vec3(1.0, 0.9, 0.8) * (line(r - 0.36, 0.008) + exp(-r * 25.0)) + vec3(0.8) * (line(length(p - vec2(0.36, 0.0)), 0.015) + line(length(p + vec2(0.36, 0.0)), 0.015))) * front;
        c += stars(d, 190.0, t * 3.0) * 0.8;
    } else if (id == 62) { // pink thunderstorm: hanging pouches
        float e = cells(vec3(q * 4.0 + t * 0.06, t * 0.04), h);
        c = mix(vec3(0.22, 0.04, 0.16), vec3(0.95, 0.4, 0.65), smoothstep(0.0, 0.7, e));
        k = floor(t * 2.0); float flash = step(0.7, hash(vec3(k, 2.0, 2.0))) * exp(-fract(t * 2.0) * 6.0);
        c += vec3(1.0, 0.75, 0.95) * flash * exp(-length(q - vec2(-1.5 * hash(vec3(k)), hash(vec3(k + 3.0)) - 0.5)) * 1.8);
    } else { // ocean horizon
        c = mix(vec3(0.85, 0.93, 1.0), vec3(0.15, 0.4, 0.8), smoothstep(0.1, 0.8, y));
        vec3 sun = normalize(vec3(-1.0, 0.45, 0.0));
        c += vec3(1.0, 0.9, 0.6) * (smoothstep(0.997, 0.998, dot(d, sun)) + pow(max(dot(d, sun), 0.0), 60.0) * 0.5);
        if (y < 0.16) { float depth = 0.16 - y; float w = noise(vec3(A * 30.0, 1.0 / (depth + 0.02) * 2.0 + t, t * 0.5));
            c = mix(vec3(0.05, 0.35, 0.5), vec3(0.0, 0.1, 0.22), depth * 4.0) + w * 0.12 + vec3(1.0, 0.9, 0.6) * step(0.72, w) * exp(-abs(p.x) * 7.0) * front;
        }
        for (int i = 0; i < 5; i++) { float f = float(i); vec2 m = p - vec2(fract(t * 0.015 + f * 0.23) * 1.6 - 0.8, 0.02 + 0.05 * f);
            float flap = 0.35 + 0.25 * sin(t * 5.0 + f);
            if (front > 0.0 && abs(m.x) < 0.03 && abs(m.y - abs(m.x) * flap + 0.005 * sin(abs(m.x) * 100.0)) < 0.003) c = vec3(0.12);
        }
    }
    return c;
}

// ---- presets 64..98: every one is defined over the whole sphere ----
// angles are only used through sin/cos or whole-number multiples, so there is no seam
vec3 space(vec3 d, float t, vec3 lo) { return lo + stars(d, 130.0, t) * 0.5 + stars(d, 240.0, t * 1.4) * 0.3; }
// wavy great circle: x = distance from the ribbon, y = angle along it
vec2 orbit(vec3 d, vec3 n, float k, float amp, float ph) {
    n = normalize(n);
    vec3 u = normalize(cross(n, vec3(0.31, 0.12, 0.94))), v = cross(n, u);
    float a = atan(dot(d, v), dot(d, u));
    return vec2(asin(clamp(dot(d, n), -1.0, 1.0)) + amp * sin(a * k + ph), a);
}
vec3 axis(float f) { return normalize(vec3(sin(f * 2.4) * 0.7, 0.75 + 0.3 * cos(f * 1.3), cos(f * 3.1) * 0.7)); }
vec3 core(float v, vec3 col) { return col * v + vec3(pow(clamp(v, 0.0, 1.0), 4.0) * 0.7); }
float bolt(vec3 d, float scale, float t, float w) { // branching lightning web
    vec3 q = d * scale + vec3(fbm(d * scale * 1.7 + t), fbm(d * scale * 1.7 - t + 4.0), fbm(d * scale * 1.7 + 8.0)) * 1.6;
    return line((noise(q) - 0.5) * 0.35, w);
}
float spiral(float r, float a, float arms, float twist, float t) { return 0.5 + 0.5 * cos(a * arms + log(r + 0.03) * twist - t); }
vec2 around(vec3 d, vec3 c) { // flat map centred on direction c: radius is the true angle
    c = normalize(c);
    vec3 u = normalize(cross(c, vec3(0.0, 1.0, 0.0))), v = cross(u, c);
    vec2 pr = vec2(dot(d, u), dot(d, v));
    return pr / max(length(pr), 1e-5) * acos(clamp(dot(d, c), -1.0, 1.0));
}
vec3 nebula(vec3 d, float t, vec3 dark, vec3 mid, vec3 hot, float sc) {
    vec3 w = vec3(fbm(d * sc + t * 0.03), fbm(d * sc + 5.0), fbm(d * sc + 11.0 - t * 0.02));
    float n = fbm(d * sc * 1.5 + w * 2.2);
    return space(d, t, dark) + mid * smoothstep(0.35, 0.75, n) + hot * pow(smoothstep(0.55, 0.85, n), 2.0);
}

vec3 fresh(int n, vec3 d, float t) {
    float y = d.y, A = atan(d.z, d.x), a01 = A / TAU + 0.5, h, v, k;
    vec3 F = normalize(vec3(-1.0, 0.42, 0.0));
    vec2 p = around(d, F);
    float r = length(p), a = atan(p.y, p.x), far = smoothstep(3.1, 2.4, r), W = 0.5 + opt.a;
    vec3 c = space(d, t, vec3(0.035, 0.008, 0.09));

    if (n == 1) { // neon waterfall: soft falling curtains with a few bright torrents
        for (int i = 0; i < 3; i++) { float f = float(i), m = 46.0 + f * 31.0, x = a01 * m;
            h = hash(vec3(floor(x), f, 1.0));
            float col = exp(-pow((fract(x) - 0.5) * (3.0 + f * 2.0), 2.0));
            float flow = noise(vec3(floor(x) * 7.0, y * (7.0 + f * 3.0) + t * (2.0 + h * 2.0), f));
            c += mix(vec3(0.45, 0.1, 1.0), vec3(0.85, 0.5, 1.0), h) * col * flow * flow * (0.4 + step(0.82, h) * 1.6);
        }
        c += vec3(0.6, 0.25, 1.0) * fbm(d * 5.0 + vec3(0.0, t * 0.5, 0.0)) * exp(-abs(y + 0.1) * 4.0);
    } else if (n == 2) { // rainbow serpents: thick crossing ribbons with white hearts
        int m = 5 + int(opt.b * 5.0);
        for (int i = 0; i < m; i++) { float f = float(i);
            vec2 o = orbit(d, axis(f), 3.0 + mod(f, 3.0), 0.16, t * (0.6 + 0.1 * f) + f);
            v = line(o.x, (0.012 + 0.01 * sin(o.y * 2.0 - t + f)) * W);
            c += core(v, hue(f * 0.17 + o.y / TAU));
        }
    } else if (n == 3) { // electric rainbow: banded arches that spit sparks
        float e = (fbm(d * 18.0 + t * 3.0) - 0.5) * 0.09;
        for (int i = 0; i < 7; i++) { float f = float(i);
            float band = y - 0.55 + f * 0.04 - 0.22 * cos(A * 2.0 + t * 0.15);
            c += hue(f / 7.0) * (line(band, 0.012) + line(band + e, 0.002) * 0.8);
            c += hue(f / 7.0) * line(band + 0.95, 0.012) * 0.6;
        }
        c += vec3(0.8, 0.9, 1.0) * bolt(d, 5.0, floor(t * 8.0) * 0.37, 0.004) * smoothstep(0.55, 0.75, noise(d * 3.0 + t));
    } else if (n == 4) { // neon aurora: tall green spikes all the way round
        for (int i = 0; i < 4; i++) { float f = float(i);
            float base = 0.45 - f * 0.34 + 0.09 * sin(A * (2.0 + f) + t * 0.3 + f);
            float ray = noise(vec3(cos(A) * 38.0, sin(A) * 38.0, t * 0.7 + f * 9.0));
            float up = y - base;
            c += mix(vec3(0.2, 1.0, 0.55), vec3(0.0, 0.45, 0.6), clamp(up * 3.0, 0.0, 1.0)) * smoothstep(-0.015, 0.01, up) * exp(-max(up, 0.0) * (3.0 + 14.0 * (1.0 - ray))) * ray * 1.3;
        }
    } else if (n == 5) { // plasma tunnel: rings and streaks rushing outward
        float z = log(r + 0.04) * 3.0 - t;
        v = fbm(vec3(cos(a + z * 0.5) * 2.5, sin(a + z * 0.5) * 2.5, z * 1.5));
        c = mix(vec3(0.07, 0.0, 0.18), vec3(0.75, 0.15, 1.0), smoothstep(0.38, 0.72, v));
        c += vec3(1.0, 0.65, 1.0) * pow(0.5 + 0.5 * sin(z * 6.0 + v * 5.0), 10.0) * smoothstep(0.1, 0.6, r) * 0.7 + vec3(exp(-r * 9.0));
    } else if (n == 6) { // liquid chrome: broad pearly waves
        float w = y * 9.0 + 1.6 * sin(A * 2.0 + t * 0.4 + y * 3.0) + 2.2 * fbm(d * 2.0 + t * 0.08);
        v = sin(w * 2.0);
        c = mix(vec3(0.16, 0.14, 0.38), vec3(0.78, 0.82, 0.96), 0.5 + 0.5 * v) + 0.35 * hue(w * 0.12) * (1.0 - abs(v)) + vec3(pow(max(sin(w * 2.0 + 0.7), 0.0), 20.0));
    } else if (n == 7) { // laser dimension: red fan from a hot point
        float m = 26.0, x = a / TAU * m + t * 0.25;
        h = hash(vec3(mod(floor(x), m), 7.0, 2.0));
        c = space(d, t, vec3(0.09, 0.0, 0.02));
        c += vec3(1.0, 0.04, 0.12) * line((fract(x) - 0.5) * min(r, 1.0) * 0.2, 0.004 * W) * (0.4 + h) * (0.6 + 0.4 * sin(t * 3.0 + h * 40.0)) * far;
        c += vec3(1.0, 0.5, 0.45) * exp(-r * 8.0) + vec3(0.6, 0.0, 0.05) * exp(-r * 1.8);
    } else if (n == 8) { // glowing infinity: huge double loop
        v = 10.0; h = 0.0;
        vec2 prev = vec2(0.9, 0.0);
        for (int i = 1; i <= 48; i++) { float s = float(i) / 48.0 * TAU, den = 1.0 + sin(s) * sin(s);
            vec2 cur = vec2(0.9 * cos(s), 1.1 * sin(s) * cos(s)) / den;
            vec2 e = cur - prev; float q = clamp(dot(p - prev, e) / dot(e, e), 0.0, 1.0), l = length(p - prev - e * q);
            if (l < v) { v = l; h = s - (1.0 - q) * TAU / 48.0; } prev = cur;
        }
        float pulse = pow(0.5 + 0.5 * cos(h - t * 2.0), 16.0);
        c += core(line(v, 0.025) + 0.35 * exp(-pow((v - 0.08) / 0.012, 2.0)), mix(vec3(0.55, 0.1, 1.0), vec3(1.0, 0.45, 0.95), pulse)) * (0.8 + pulse) * far;
    } else if (n == 9) { // RGB serpents: rainbow streams pouring into a swirl
        float s = a * 5.0 + 9.0 * log(r + 0.08) - t * 1.2;
        v = pow(0.5 + 0.5 * sin(s), 3.0) * (0.55 + 0.45 * sin(a * 15.0 + 20.0 * log(r + 0.08) - t));
        c += hue(a / TAU * 2.0 + r * 0.4 - t * 0.05) * v * smoothstep(0.02, 0.2, r) * far * (0.6 + W * 0.7) + vec3(exp(-r * 14.0));
    } else if (n == 10) { // neon rain: thin blue and violet needles
        for (int i = 0; i < 3; i++) { float f = float(i), m = 110.0 + f * 70.0, x = a01 * m;
            h = hash(vec3(floor(x), f, 5.0));
            float drop = fract(y * (1.4 + f * 0.6) + t * (0.6 + h) + h * 9.0);
            c += mix(vec3(0.1, 0.5, 1.0), vec3(0.8, 0.2, 1.0), h) * pow(drop, 3.0) * step(0.35, h) * exp(-pow((fract(x) - 0.5) * 7.0, 2.0)) * 1.4 * (0.5 + W * 0.5);
        }
        c += vec3(0.15, 0.1, 0.55) * exp(-abs(y) * 5.0);
    } else if (n == 11) { // cosmic vortex: tight violet galaxy
        v = spiral(r, a, 3.0, 9.0, t * 0.8);
        float g = fbm(vec3(cos(a + log(r + 0.03) * 3.0 - t * 0.3) * 4.0, sin(a + log(r + 0.03) * 3.0 - t * 0.3) * 4.0, r * 8.0));
        c += (vec3(0.6, 0.15, 1.0) * pow(v, 2.0) * (0.4 + 1.4 * g) * exp(-r * 1.1) + vec3(1.0, 0.8, 1.0) * (pow(v, 8.0) * exp(-r * 3.0) + exp(-r * r * 60.0))) * far;
    } else if (n == 12) { // supernova burst: pulsing needle star
        float pulse = 0.85 + 0.15 * sin(t * 3.0);
        v = noise(vec3(cos(a) * 22.0, sin(a) * 22.0, t * 0.7));
        c = nebula(d, t, vec3(0.03, 0.0, 0.08), vec3(0.25, 0.04, 0.5), vec3(0.4, 0.1, 0.6), 2.5);
        c += vec3(1.0, 0.7, 1.0) * (pow(v, 6.0) * exp(-r * 2.6) * 4.0 + exp(-r * 10.0) * 1.5) * pulse * far;
        c += vec3(1.0, 0.6, 1.0) * step(0.9, hash(floor(vec3(a * 14.0, fract(log(r + 0.05) - t * 0.4) * 24.0, 1.0)))) * exp(-r * 2.0) * far * 0.7;
    } else if (n == 13) { // void collapse: black disc swallowing matter
        float infall = fbm(vec3(cos(a + 1.5 / (r + 0.15)) * 3.0, sin(a + 1.5 / (r + 0.15)) * 3.0, r * 5.0 + t * 0.9));
        c += vec3(0.5, 0.1, 0.85) * smoothstep(0.4, 0.75, infall) * exp(-r * 0.9) * far;
        c += vec3(0.85, 0.55, 1.0) * (line(r - 0.27, 0.012) + 0.6 * exp(-abs(r - 0.29) * 9.0));
        c = mix(c, vec3(0.0), smoothstep(0.265, 0.25, r));
    } else if (n == 14) { // galaxy collision: two large discs and a bridge
        for (int i = 0; i < 2; i++) { float s = i == 0 ? 1.0 : -1.0;
            vec2 m = p - vec2(0.55, 0.16) * s;
            m = mat2(0.9, 0.43 * s, -0.43 * s, 0.9) * m; m.y *= 2.1;
            float l = length(m), arm = pow(spiral(l, atan(m.y, m.x) * s, 2.0, 7.0, t * 0.4), 2.0);
            c += mix(vec3(0.65, 0.3, 1.0), vec3(1.0, 0.55, 0.35), float(i)) * (arm * exp(-l * 3.0) * (0.5 + fbm(d * 16.0)) * 1.8 + exp(-l * l * 120.0));
        }
        c += vec3(0.8, 0.35, 0.8) * exp(-seg(p, vec2(-0.55, -0.16), vec2(0.55, 0.16)) * 9.0) * fbm(d * 12.0 + t * 0.1);
    } else if (n == 15) { // planetary rings: blue giant with wide rings
        vec2 m = mat2(0.96, 0.27, -0.27, 0.96) * p;
        float ring = length(vec2(m.x, m.y * 4.0));
        float bands = (0.55 + 0.45 * sin(ring * 70.0)) * smoothstep(0.38, 0.42, ring) * smoothstep(1.05, 0.9, ring);
        float body = smoothstep(0.29, 0.28, r);
        vec3 pc = mix(vec3(0.05, 0.03, 0.22), vec3(0.45, 0.3, 0.9), clamp(0.5 - p.x * 1.6 + p.y * 1.8, 0.0, 1.0)) * (0.8 + 0.4 * noise(vec3(m.y * 26.0 + noise(d * 8.0), 0.0, t * 0.1)));
        c = mix(c, pc, body) + vec3(0.3, 0.5, 1.0) * exp(-max(r - 0.29, 0.0) * 14.0) * (1.0 - body) * 0.6;
        if (r > 0.285 || m.y < 0.0) c += mix(vec3(0.2, 0.55, 1.0), vec3(0.8, 0.4, 1.0), sin(ring * 9.0) * 0.5 + 0.5) * (bands + line(ring - 0.72 - 0.0 * t, 0.006) * (0.6 + 0.4 * sin(atan(m.y * 4.0, m.x) * 3.0 - t))) * far;
    } else if (n == 16) { // cosmic rainbow: cloudy pastel river of colour
        float w = y - 0.3 - 0.28 * sin(A + t * 0.05) + (fbm(d * 3.0 + t * 0.04) - 0.5) * 0.5;
        float cloud = 0.35 + 1.2 * fbm(d * 9.0 - t * 0.05);
        c += hue(w * 1.6 + 0.3) * exp(-w * w * 14.0) * cloud + hue(w * 1.6 + 0.8) * exp(-pow(w + 0.9, 2.0) * 20.0) * cloud * 0.6;
        c += stars(d, 190.0, t * 2.5) * exp(-w * w * 6.0);
    } else if (n == 17) { // red nebula: torn crimson clouds with embers
        c = nebula(d, t, vec3(0.08, 0.0, 0.01), vec3(0.7, 0.02, 0.04), vec3(1.0, 0.4, 0.2), 2.2);
        c *= 1.0 - 0.6 * smoothstep(0.5, 0.7, fbm(d * 6.0 + 3.0));
    } else if (n == 18) { // green nebula: wispy emerald filaments
        c = nebula(d, t, vec3(0.0, 0.035, 0.03), vec3(0.0, 0.3, 0.17), vec3(0.15, 0.8, 0.4), 1.8);
        float fil = 1.0 - abs(fbm(d * 5.0 + fbm(d * 3.0 + t * 0.03) * 2.0) * 2.0 - 1.0);
        c += vec3(0.4, 1.0, 0.55) * pow(fil, 10.0) * 0.8;
    } else if (n == 19) { // blue supernova: white star with spikes and shock waves
        for (int i = 0; i < 3; i++) { k = fract(t * 0.14 + float(i) / 3.0); c += vec3(0.2, 0.55, 1.0) * line(r - k * 1.6, 0.015 + k * 0.04) * (1.0 - k) * (0.4 + noise(d * 14.0)); }
        float spikes = pow(abs(cos(a * 4.0 + 0.2 * sin(t))), 60.0) * exp(-r * 3.0) + pow(noise(vec3(cos(a) * 16.0, sin(a) * 16.0, t * 0.5)), 5.0) * exp(-r * 2.0) * 2.0;
        c += vec3(0.4, 0.75, 1.0) * spikes * far + vec3(0.85, 0.95, 1.0) * exp(-r * 9.0) * 1.6 + vec3(0.0, 0.15, 0.6) * exp(-r * 1.3);
    } else if (n == 20) { // cosmic horizon: bright dawn line with light rising and falling
        float e = y - 0.06 - 0.02 * sin(A * 3.0 + t * 0.2);
        v = noise(vec3(cos(A) * 30.0, sin(A) * 30.0, t * 0.4));
        c = space(d, t, vec3(0.03, 0.01, 0.1));
        c += vec3(0.9, 0.55, 1.0) * line(e, 0.008) + vec3(0.45, 0.15, 0.9) * exp(-abs(e) * 5.0) + vec3(0.35, 0.3, 1.0) * pow(v, 4.0) * exp(-abs(e) * 2.2) * 1.4;
        c += vec3(0.5, 0.2, 0.8) * smoothstep(0.45, 0.8, fbm(d * vec3(3.0, 9.0, 3.0) + t * 0.03)) * 0.5;
    } else if (n == 21) { // fiber storm: hundreds of fine crossing strands
        int m = 9 + int(opt.b * 8.0);
        for (int i = 0; i < m; i++) { float f = float(i);
            vec2 o = orbit(d, axis(f * 1.7), 2.0 + mod(f, 2.0), 0.22 + 0.1 * sin(f), t * 0.35 + f);
            float pulse = pow(0.5 + 0.5 * sin(o.y * 5.0 - t * 6.0 + f * 2.0), 20.0);
            v = line(o.x, 0.0028 * W) + line(o.x - 0.03 * sin(o.y * 3.0 + f), 0.0016 * W);
            c += mix(vec3(0.1, 0.55, 1.0), vec3(1.0, 0.15, 0.85), mod(f, 3.0) * 0.5) * v * (0.7 + 2.5 * pulse);
        }
    } else if (n == 22) { // aurora fusion: teal and magenta curtains melting together
        float sw = fbm(d * 2.5 + t * 0.06) * 3.0;
        v = pow(noise(vec3(cos(A) * 14.0 + sw, sin(A) * 14.0 + sw, t * 0.25)), 2.0);
        float m = 0.5 + 0.5 * sin(A * 2.0 + sw + t * 0.2);
        for (int i = 0; i < 2; i++) { float up = y - (i == 0 ? -0.05 : -0.75) - 0.15 * sin(A * 3.0 + t * 0.25 + float(i));
            c += mix(vec3(0.0, 0.95, 0.75), vec3(0.85, 0.15, 1.0), m) * smoothstep(-0.1, 0.05, up) * exp(-max(up, 0.0) * 2.6) * (0.25 + 1.5 * v);
        }
    } else if (n == 23) { // electric ocean: storm swell with glowing crests
        c = space(d, t, vec3(0.005, 0.02, 0.1));
        for (int i = 0; i < 9; i++) { float f = float(i);
            float crest = y - 0.5 + f * 0.17 - 0.07 * sin(A * (3.0 + mod(f, 4.0)) + t * (0.8 + 0.1 * f) + f) - (fbm(d * 9.0 + vec3(t * 0.6, f, 0.0)) - 0.5) * 0.22;
            c += vec3(0.05, 0.4, 1.0) * line(crest, 0.006) + vec3(0.0, 0.08, 0.35) * smoothstep(0.0, -0.02, crest) * exp(crest * 14.0);
        }
        c += vec3(0.5, 0.85, 1.0) * bolt(d, 4.0, t * 0.6, 0.004) * smoothstep(0.5, 0.75, noise(d * 3.0 - t * 0.5));
    } else if (n == 24) { // infinite spiral: nested rings seen at a tilt
        vec2 m = p; m.y *= 2.3;
        float l = length(m), s = atan(m.y, m.x);
        float q = log(l + 0.02) * 4.0 - s / TAU - t * 0.35;
        float g = fract(q) - 0.5;
        c += core(line(g, 0.05), mix(vec3(0.75, 0.1, 1.0), vec3(0.2, 0.35, 1.0), 0.5 + 0.5 * sin(floor(q) * 2.0))) * (0.5 + 0.8 * pow(0.5 + 0.5 * cos(s - t * 2.0 + floor(q)), 4.0)) * smoothstep(0.05, 0.25, l) * far;
    } else if (n == 25) { // quantum explosion: multicolour shards flying apart
        for (int i = 0; i < 3; i++) { float f = float(i), m = 50.0 + f * 37.0, x = a / TAU * m;
            h = hash(vec3(mod(floor(x), m), f, 6.0));
            float head = fract(log(r + 0.06) * 0.7 - t * (0.2 + h * 0.3) + h);
            c += hue(a / TAU + f * 0.33) * pow(head, 4.0) * exp(-pow((fract(x) - 0.5) * 4.0, 2.0)) * exp(-r * 0.8) * 1.5 * far;
        }
        c += hue(a / TAU + t * 0.1) * fbm(d * 7.0 - t * 0.2) * exp(-r * 2.2) * far + vec3(exp(-r * 11.0));
    } else if (n == 26) { // rainbow tornado: wide colour bands twisting down a funnel
        vec2 m = p; m.y *= 1.6;
        float l = length(m), s = atan(m.y, m.x) + 2.6 / (l + 0.22) - t * 0.9;
        v = 0.5 + 0.5 * sin(s * 3.0);
        c += hue(s / TAU + l * 0.6) * pow(v, 1.5) * (0.6 + 0.7 * fbm(vec3(cos(s) * 3.0, sin(s) * 3.0, l * 9.0))) * smoothstep(0.03, 0.18, l) * exp(-l * 0.5) * far;
        c += vec3(1.0) * pow(v, 24.0) * exp(-l * 2.0) * far;
    } else if (n == 27) { // plasma rain: heavy violet downpour over mist
        for (int i = 0; i < 3; i++) { float f = float(i), m = 38.0 + f * 29.0, x = a01 * m + sin(y * 9.0 + t * 2.0 + f) * 0.12;
            h = hash(vec3(floor(x), f, 7.0));
            float drop = fract(y * (0.9 + 0.3 * f) + t * (0.7 + h * 0.6) + h * 11.0);
            c += mix(vec3(0.6, 0.08, 1.0), vec3(1.0, 0.4, 0.95), h) * exp(-pow((fract(x) - 0.5) * 4.5, 2.0)) * smoothstep(0.0, 0.85, drop) * smoothstep(1.0, 0.93, drop) * (1.4 - f * 0.3);
        }
        c += vec3(0.55, 0.08, 0.8) * (0.3 + fbm(d * 4.0 + t * 0.12)) * exp(-abs(y + 0.12) * 3.5);
    } else if (n == 28) { // cosmic pulse: magenta lightning beating like a heart
        float beat = exp(-fract(t * 0.9) * 4.0) + 0.6 * exp(-fract(t * 0.9 + 0.75) * 6.0);
        c = nebula(d, t, vec3(0.04, 0.0, 0.1), vec3(0.18, 0.02, 0.35), vec3(0.25, 0.0, 0.4), 2.0);
        c += vec3(1.0, 0.25, 0.95) * bolt(d, 2.6, t * 0.12, 0.006) * (0.5 + 1.3 * beat);
        k = fract(t * 0.9); c += vec3(0.8, 0.2, 1.0) * line(r - k * 2.4, 0.04) * (1.0 - k);
    } else if (n == 29) { // neon galaxy storm: tilted galaxy inside electric cloud
        vec2 m = mat2(0.93, 0.36, -0.36, 0.93) * p; m.y *= 2.0;
        float l = length(m), arm = pow(spiral(l, atan(m.y, m.x), 2.0, 8.0, t * 0.6), 2.0);
        c += (mix(vec3(1.0, 0.65, 0.4), vec3(0.75, 0.2, 1.0), smoothstep(0.05, 0.55, l)) * arm * exp(-l * 1.8) * (0.4 + 1.6 * fbm(d * 18.0)) * 1.5 + vec3(1.0, 0.85, 0.7) * exp(-l * l * 80.0)) * far;
        c += vec3(0.25, 0.6, 1.0) * bolt(d, 3.2, t * 0.5, 0.004) * smoothstep(0.3, 1.0, l) * smoothstep(0.45, 0.7, noise(d * 2.0 + t * 0.4));
    } else if (n == 30) { // ultraviolet dimension: dense layered violet storm
        c = nebula(d, t, vec3(0.06, 0.0, 0.18), vec3(0.3, 0.03, 0.8), vec3(0.65, 0.3, 1.0), 3.2);
        c += vec3(0.95, 0.55, 1.0) * (bolt(d, 3.0, t * 0.25, 0.004) + 0.5 * bolt(d, 6.5, -t * 0.3, 0.003)) * smoothstep(0.35, 0.65, noise(d * 2.5 + t * 0.2));
    } else if (n == 31) { // energy overload: pink and blue clouds arcing everywhere
        float s = fbm(d * 2.0 + t * 0.12);
        c = mix(vec3(0.02, 0.12, 0.55), vec3(0.6, 0.08, 0.65), smoothstep(0.35, 0.65, s)) * (0.3 + 1.3 * fbm(d * 7.0 - t * 0.3));
        c += vec3(0.6, 0.85, 1.0) * bolt(d, 4.5, floor(t * 6.0) * 0.23, 0.005) + vec3(1.0, 0.5, 0.95) * bolt(d, 7.0, t * 0.9, 0.003);
    } else if (n == 32) { // solar flare: erupting sun with arcing tongues
        float fl = fbm(vec3(cos(a) * 5.0, sin(a) * 5.0, r * 3.0 - t * 0.9));
        c = space(d, t, vec3(0.1, 0.01, 0.0)) + vec3(0.85, 0.12, 0.0) * exp(-r * 1.2) * (0.4 + fl);
        for (int i = 0; i < 9; i++) { float f = float(i);
            float da = atan(sin(a - f * 0.698 - 0.35 * sin(r * 5.0 - t + f)), cos(a - f * 0.698 - 0.35 * sin(r * 5.0 - t + f)));
            c += vec3(1.0, 0.45, 0.05) * line(da * r, 0.012) * exp(-r * (1.3 + hash(vec3(f, 1.0, 1.0)) * 1.5)) * far * 1.4;
        }
        c += vec3(1.0, 0.85, 0.45) * (exp(-r * 8.0) * 2.0 + pow(fl, 4.0) * exp(-r * 3.0) * 3.0);
    } else if (n == 33) { // dimensional fracture: sky broken into shards with light in the cracks
        float e = cells(d * 2.6 + (fbm(d * 7.0) - 0.5) * 0.7, h);
        c = nebula(d + h * 0.6, t, vec3(0.05, 0.0, 0.12), vec3(0.28, 0.03, 0.5), vec3(0.3, 0.1, 0.6), 2.0) * (0.45 + h);
        float pulse = 0.6 + 0.4 * sin(t * 2.0 + h * 20.0);
        c += vec3(1.0, 0.3, 0.95) * line(e, 0.022) * pulse + vec3(0.45, 0.15, 1.0) * exp(-e * 7.0) * 0.45;
    } else if (n == 34) { // liquid silk: soft translucent folded sheets
        int m = 4 + int(opt.b * 4.0);
        for (int i = 0; i < m; i++) { float f = float(i);
            vec2 o = orbit(d, vec3(0.2 * sin(f * 2.0), 1.0, 0.25 * cos(f * 3.0)), 2.0 + mod(f, 3.0), 0.14, t * 0.3 + f * 1.9);
            float x = o.x + (f - float(m) * 0.5) * 0.24;
            float fold = 0.6 + 0.4 * sin(x * 110.0 + sin(o.y * 3.0 - t * 0.5 + f) * 5.0);
            c += mix(vec3(1.0, 0.4, 0.75), vec3(0.35, 0.55, 1.0), fract(f * 0.37)) * exp(-pow(x / (0.07 * W), 2.0)) * fold * 0.6;
        }
    } else { // infinity rings: interlocking gyroscope hoops
        int m = 5 + int(opt.b * 4.0);
        for (int i = 0; i < m; i++) { float f = float(i), s = t * (0.12 + 0.03 * f) + f * 1.3;
            vec3 nn = normalize(vec3(sin(s), cos(s * 0.7 + f), cos(s)));
            float off = dot(d, nn) - 0.55 * sin(f * 2.2);
            float ang = atan(dot(d, normalize(cross(nn, vec3(0.3, 0.9, 0.2)))), dot(d, normalize(cross(nn, cross(nn, vec3(0.3, 0.9, 0.2))))));
            c += core(line(off, 0.007 * W), hue(0.72 + f * 0.06)) * (0.55 + pow(0.5 + 0.5 * cos(ang - t * 2.0 - f), 6.0));
        }
    }
    return c;
}

void main() {
    vec3 d = normalize(dir);
    float t = data.x, y = d.y, up = clamp(y, 0.0, 1.0);
    int id = int(floor(data.y));
    float opacity = fract(data.y) / 0.9;
    vec3 night = mix(vec3(0.07, 0.02, 0.14), vec3(0.005, 0.0, 0.025), up);
    vec3 c = night;

    if (id >= 64) {
        c = fresh(id - 63, d, t);
    } else if (id >= 22) {
        c = extra(id, d, t);
    } else if (id == 0) {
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
        up = abs(y);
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
        for (int i = 0; i < 6; i++) {
            float f = float(i % 3);
            float base = (i < 3 ? 0.15 : -0.7) + f * 0.13 + 0.12 * sin(a * (2.0 + f) + t * 0.15 + f * 2.0) + (fbm(d * 3.0 + t * 0.05) - 0.5) * 0.25;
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
        if (y < ridge) {
            vec2 g = d.xz / max(ridge - y, 0.02);
            float grid = max(smoothstep(0.06, 0.0, abs(fract(g.x + t * 0.4) - 0.5)), smoothstep(0.06, 0.0, abs(fract(g.y) - 0.5)));
            c = vec3(0.04, 0.0, 0.1) + vec3(0.8, 0.1, 0.9) * grid * smoothstep(0.0, 0.2, ridge - y) + vec3(0.1, 0.9, 1.0) * line(y - ridge, 0.002);
        }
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
        float r = acos(clamp(dot(d, f), -1.0, 1.0)), a = atan(p.y, p.x);
        p *= r / max(length(p), 1e-5);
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
        vec2 p = d.xz / (abs(y) + 0.35);
        vec2 q = vec2(p.x * 0.8 + p.y * 0.6, p.y * 0.8 - p.x * 0.6) * vec2(1.0, 9.0);
        for (int i = 0; i < 2; i++) {
            float row = floor(q.y + float(i) * 0.5), h = hash(vec3(row, float(i), 4.0));
            float x = fract(q.x * 0.35 - t * (0.2 + h * 0.35) + h * 7.0);
            float core = exp(-pow((fract(q.y + float(i) * 0.5) - 0.5) * 9.0, 2.0));
            c += vec3(1.0, 0.65, 0.45) * pow(x, 18.0) * core * 1.8 * step(0.4, h);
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
        vec3 p = d / (abs(y) + 0.2) * 3.0;
        float n1 = noise(p * 1.6 + vec3(t * 0.4, 0.0, t * 0.2)), n2 = noise(p * 1.6 - vec3(t * 0.3, 0.0, t * 0.35) + 5.0);
        float caustic = pow(1.0 - abs(n1 - n2), 12.0);
        float shaft = pow(noise(vec3(d.x * 14.0, t * 0.25, d.z * 14.0)), 4.0);
        c = mix(vec3(0.0, 0.08, 0.14), vec3(0.03, 0.45, 0.6), up) + vec3(0.4, 0.9, 1.0) * (caustic * 0.55 + shaft * 0.6) * (0.5 + 0.5 * y);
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
