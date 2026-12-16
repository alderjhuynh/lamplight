#version 330

// Grows the occupied tiles by the furthest the outline can reach, so sketch_outline.fsh can skip everything else.

uniform sampler2D InSampler;
uniform sampler2D FullSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 FullSize;
};

out vec4 fragColor;

// Must be >= WOBBLE + gap + thickest stroke from sketch_outline.fsh (currently ~8.1). Raise it if you
// raise those a lot, otherwise the line will get clipped in blocky chunks.
const float MAX_REACH = 12.0;

void main() {
    float unit = max(FullSize.y / 540.0, 1.0);
    ivec2 radius = ivec2(ceil((MAX_REACH * unit + 2.0) * OutSize / FullSize));
    ivec2 tile = ivec2(gl_FragCoord.xy);
    ivec2 lo = max(tile - radius, ivec2(0));
    ivec2 hi = min(tile + radius, ivec2(InSize) - 1);
    for (int y = lo.y; y <= hi.y; y++) {
        for (int x = lo.x; x <= hi.x; x++) {
            if (texelFetch(InSampler, ivec2(x, y), 0).r > 0.5) {
                fragColor = vec4(1.0);
                return;
            }
        }
    }
    fragColor = vec4(0.0);
}
