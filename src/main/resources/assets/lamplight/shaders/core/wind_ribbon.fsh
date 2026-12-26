#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

// Pixel art wind: a few flat colours, hard cut-outs, no alpha blending.
// UV.x is distance along the ribbon in blocks, UV.y runs -1..1 across it.
// Color.r = seed, Color.g = how dissolved, Color.b = 1 for solid strokes (bow, arrow).
in vec4 vertexColor;
in vec2 ribbonUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 EDGE  = vec3(0.247, 0.561, 0.541); // #3f8f8a
const vec3 MINT  = vec3(0.498, 0.831, 0.776); // #7fd4c6
const vec3 PALE  = vec3(0.863, 0.953, 0.941); // #dcf3f0
const vec3 WHITE = vec3(1.000, 1.000, 1.000);

const float TEXELS = 16.0;  // along the ribbon, per block
const float ROWS = 6.0;     // across it

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    // Snapped back to the byte it came from, so interpolation noise can't flicker the pattern.
    float seed = floor(vertexColor.r * 255.0 + 0.5) / 255.0;
    float dissolve = vertexColor.g;
    bool solid = vertexColor.b > 0.5;

    // Animation steps 12 times a second, like a hand drawn loop.
    float frame = floor(GameTime * 1200.0 * 12.0);
    float x = floor(ribbonUv.x * TEXELS);
    float row = clamp(floor((ribbonUv.y * 0.5 + 0.5) * ROWS), 0.0, ROWS - 1.0);
    float y = (row + 0.5) / ROWS * 2.0 - 1.0;
    float d = abs(y);

    // Ribbons break up into chunky pixels as they die.
    if (hash21(vec2(floor(x / 2.0), row) + floor(seed * 91.0)) < dissolve) {
        discard;
    }

    vec3 color;
    if (solid) {
        color = d < 0.34 ? WHITE : (d < 0.67 ? PALE : EDGE);
        if (d < 0.67 && mod(x - frame * 2.0 + floor(seed * 40.0), 9.0) < 2.0) {
            color = MINT;
        }
    } else {
        // Gusts: long dashes scrolling forward, the lower rows trailing the upper ones.
        float scroll = x - frame * 3.0 + row * 2.0 + floor(seed * 64.0);
        float dash = mod(scroll, 16.0);
        float thickness = dash < 7.0 ? 0.9 : (dash < 11.0 ? 0.55 : 0.2);
        if (d > thickness) {
            discard;
        }
        color = d < 0.2 ? WHITE : (d < 0.55 ? PALE : MINT);
        if (d + 0.34 > thickness && thickness > 0.5) {
            color = EDGE;
        }
        if (dash >= 14.0) {
            color = MINT;
        }
    }

    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), 1.0);
}
