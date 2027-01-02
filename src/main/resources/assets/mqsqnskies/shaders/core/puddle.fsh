#version 330
in vec2 uv;
in vec4 col;
out vec4 fragColor;
void main() {
    // uv = code * 4 + position on the face (0..1)
    float phase = floor((uv.x + 1.0) / 4.0);
    float packed = floor((uv.y + 1.0) / 4.0);
    vec2 p = vec2(uv.x - phase * 4.0, uv.y - packed * 4.0);
    float t = phase / 1024.0 * 6.2831853; // only whole multiples of t, so the loop has no jump
    float shine = mod(packed, 21.0) / 10.0;
    float move = mod(floor(packed / 21.0), 21.0) / 10.0;
    float ripple = floor(packed / 441.0) / 10.0;

    // surface distortion
    vec2 q = p + ripple * 0.06 * vec2(sin(p.y * 11.0 + t * 2.0) + sin(p.x * 7.0 - t),
                                      cos(p.x * 9.0 - t * 2.0) + sin(p.y * 13.0 + t));
    // irregular puddle outline
    vec2 c = q - 0.5;
    float ang = atan(c.y, c.x);
    float edge = 0.46 + 0.035 * sin(ang * 3.0 + t) + 0.025 * sin(ang * 5.0 - t * 2.0);
    float r = length(c);
    float mask = 1.0 - smoothstep(edge - 0.03, edge + 0.01, r);
    if (mask <= 0.004) discard;
    float rim = smoothstep(edge - 0.08, edge - 0.015, r);

    vec2 d = move * 0.12 * vec2(sin(t), cos(t));
    // broad reflected band plus a thinner second one
    float band = q.x * 0.8 + q.y * 0.6 - 0.7 - d.x - d.y;
    float sheen = exp(-band * band * 40.0) + 0.5 * exp(-pow(band - 0.24, 2.0) * 300.0);
    // moving caustic-like lines
    float w = sin((q.x + d.x) * 14.0 + sin(q.y * 9.0 + t)) + sin((q.y - d.y) * 12.0 + sin(q.x * 10.0 - t * 2.0));
    float caustic = pow(max(0.0, 1.0 - abs(w)), 6.0);
    // small bright glints
    float glint = exp(-dot(q - vec2(0.32, 0.30) - d, q - vec2(0.32, 0.30) - d) * 500.0)
                + 0.6 * exp(-dot(q - vec2(0.68, 0.66) + d, q - vec2(0.68, 0.66) + d) * 900.0);

    float light = shine * (0.55 * sheen + 0.35 * caustic + glint + 0.35 * rim);
    vec3 water = col.rgb * 0.6;
    vec3 rgb = mix(water, vec3(1.0), clamp(light, 0.0, 1.0));
    float a = col.a * mask * clamp(0.22 + light, 0.0, 1.0);
    fragColor = vec4(rgb, a);
}
