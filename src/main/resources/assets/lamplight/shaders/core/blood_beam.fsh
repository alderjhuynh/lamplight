#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
in vec2 ribbonUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 WHITE = vec3(1.000, 0.940, 0.900);
const vec3 PINK  = vec3(1.000, 0.420, 0.400);
const vec3 RED   = vec3(0.920, 0.020, 0.070);
const vec3 DEEP  = vec3(0.300, 0.000, 0.015);

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
               mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float heat = vertexColor.r;
    float fade = vertexColor.g;
    float seed = vertexColor.b * 64.0;
    float time = GameTime * 1200.0;

    float streak = noise(vec2(ribbonUv.x * 0.9 - time * 22.0 + seed, ribbonUv.y * 7.0));
    float d = abs(ribbonUv.y) + (streak - 0.5) * 0.35 + fade * 0.6;
    if (d > 0.98) {
        discard;
    }

    float core = d + (1.0 - heat) * 0.55;
    vec3 color = core < 0.28 ? WHITE : core < 0.46 ? PINK : d < 0.78 ? RED : DEEP;
    if (core > 0.2 && streak > 0.72) {
        color = d < 0.55 ? WHITE : RED;
    }

    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    float alpha = vertexColor.a * (1.0 - smoothstep(0.75, 0.98, d) * 0.5) * (1.0 - fade * 0.5);
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), alpha);
}
