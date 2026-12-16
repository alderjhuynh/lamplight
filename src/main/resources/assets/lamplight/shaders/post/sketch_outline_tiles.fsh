#version 330

// Downsamples the entity outline target into coarse tiles: a tile is lit if ANY pixel under it was drawn to.

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

out vec4 fragColor;

void main() {
    ivec2 tile = ivec2(gl_FragCoord.xy);
    ivec2 inSize = ivec2(InSize);
    ivec2 outSize = ivec2(OutSize);
    ivec2 lo = tile * inSize / outSize;
    ivec2 hi = min(((tile + 1) * inSize + outSize - 1) / outSize, inSize);
    for (int y = lo.y; y < hi.y; y++) {
        for (int x = lo.x; x < hi.x; x++) {
            if (texelFetch(InSampler, ivec2(x, y), 0).a > 0.0) {
                fragColor = vec4(1.0);
                return;
            }
        }
    }
    fragColor = vec4(0.0);
}
