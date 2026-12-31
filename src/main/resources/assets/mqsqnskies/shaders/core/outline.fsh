#version 330
in vec2 uv;
in vec4 col;
out vec4 fragColor;
void main() {
    // uv.x = code * 4 + distance across the ribbon (-1..1); code = glow*10 * 100 + core percentage
    float code = floor((uv.x + 2.0) / 4.0);
    float core = mod(code, 100.0) / 100.0;
    float glow = floor(code / 100.0) / 10.0;
    float d = abs(uv.x - code * 4.0);
    float aa = max(fwidth(uv.x), 1e-4);
    float line = 1.0 - smoothstep(core - aa * 0.5, core + aa * 0.5, d);
    float k = clamp((1.0 - d) / max(1.0 - core, 1e-3), 0.0, 1.0);
    float a = max(line, k * k * glow * 0.7);
    if (a <= 0.004) discard;
    fragColor = vec4(mix(col.rgb, vec3(1.0), line * 0.2), col.a * a);
}
