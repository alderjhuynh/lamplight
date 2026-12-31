#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
in vec2 ribbonUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 BLACK   = vec3(0.020, 0.000, 0.002);
const vec3 DARK    = vec3(0.280, 0.000, 0.012);
const vec3 RED     = vec3(0.850, 0.015, 0.045);
const vec3 HOT     = vec3(1.000, 0.140, 0.140);

const float TEXELS = 16.0;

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
    float seed = floor(vertexColor.r * 255.0 + 0.5);
    float dissolve = vertexColor.g;
    float along = vertexColor.b;
    float time = GameTime * 1200.0;

    vec2 uv = vec2(floor(ribbonUv.x * TEXELS) / TEXELS, (floor(ribbonUv.y * 8.0) + 0.5) / 8.0);
    float d = abs(uv.y);

    float flow = noise(vec2(uv.x * 2.2 - time * 7.0 + seed, uv.y * 3.0));
    float fine = noise(vec2(uv.x * 6.0 - time * 12.0, uv.y * 7.0 + seed));

    float edge = 0.45 + 0.55 * flow;
    if (d > edge) {
        discard;
    }
    if (noise(vec2(uv.x * 4.0 + seed, uv.y * 4.0)) * 0.75 + along * 0.25 < dissolve) {
        discard;
    }

    float vein = 1.0 - smoothstep(0.02, 0.10, abs(uv.y * 0.8 + (flow - 0.5) * 1.4 + (fine - 0.5) * 0.5));
    vec3 color = mix(BLACK, DARK, smoothstep(0.55, 0.85, fine));
    color = mix(color, RED, vein);
    if (d > edge - 0.2) {
        color = fine > 0.62 ? HOT : RED;
    }

    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    float alpha = vertexColor.a * (1.0 - dissolve * 0.35) * 0.95;
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), alpha);
}
