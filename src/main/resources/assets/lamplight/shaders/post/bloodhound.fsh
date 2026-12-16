#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

// Degrees of hue either side of pure red: fully kept inside the first, fully grey past the second.
const float KEEP_HUE = 13.0;
const float DROP_HUE = 24.0;

// How much of this pixel counts as red, 0 to 1.
float redness(vec3 c) {
    float high = max(c.r, max(c.g, c.b));
    float chroma = high - min(c.r, min(c.g, c.b));
    if (c.r < high || chroma <= 0.0) {
        return 0.0;
    }
    float hue = 60.0 * (c.g - c.b) / chroma; // signed: orange is positive, pink negative
    float byHue = 1.0 - smoothstep(KEEP_HUE, DROP_HUE, abs(hue));
    float bySaturation = smoothstep(0.35, 0.55, chroma / high); // drops skin, wood and pale pinks
    float byValue = smoothstep(0.04, 0.12, high);                // drops noise in near-black
    return byHue * bySaturation * byValue;
}

void main() {
    vec4 color = texture(InSampler, texCoord);
    float luma = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
    fragColor = vec4(mix(vec3(luma), color.rgb, redness(color.rgb)), color.a);
}
