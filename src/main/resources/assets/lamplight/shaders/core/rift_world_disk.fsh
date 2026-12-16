#version 330

#moj_import <minecraft:globals.glsl>

in vec2 uv;
in vec4 vertexColor;

out vec4 fragColor;

const float TAU = 6.28318530718;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 345.45));
    p += dot(p, p + 34.345);
    return fract(p.x * p.y);
}

float periodicNoise(vec2 p, float period) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float x0 = mod(i.x, period);
    float x1 = mod(i.x + 1.0, period);
    float a = hash(vec2(x0, i.y));
    float b = hash(vec2(x1, i.y));
    float c = hash(vec2(x0, i.y + 1.0));
    float d = hash(vec2(x1, i.y + 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    float intensity = vertexColor.a;
    float r = clamp(uv.x, 0.0, 1.0);
    vec3 signature = vertexColor.rgb;

#ifdef RIFT_GLOW
    float g = pow(1.0 - r, 2.6);
    fragColor = vec4(signature * g * 0.55 * intensity, 1.0);
#else
    // 4x the sky rift's swirl speed; loops cleanly when GameTime wraps
    float phase = GameTime * 24000.0 * 0.04;
    float angle = uv.y * 24.0;
    float streaks = periodicNoise(vec2(angle + r * 5.0 - phase * 3.0, r * 9.0), 24.0) * 0.6
        + periodicNoise(vec2(angle * 2.0 - phase * 5.0 + r * 11.0, r * 20.0 + 3.0), 48.0) * 0.4;

    float innerFade = smoothstep(0.0, 0.10, r);
    float outerFade = 1.0 - smoothstep(0.45, 1.0, r);
    float heat = pow(1.0 - r, 1.5);
    float doppler = 1.0 + 0.5 * sin(uv.y * TAU);
    float strength = innerFade * outerFade * (0.25 + heat) * mix(0.45, 1.25, streaks) * doppler * intensity;

    vec3 hot = mix(signature, vec3(1.0), pow(1.0 - r, 3.0) * 0.6);
    fragColor = vec4(hot * strength, 1.0);
#endif
}
