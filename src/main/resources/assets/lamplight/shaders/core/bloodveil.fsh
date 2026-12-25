#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

// Look, in one place.
const float WARP_TEXELS = 0.4;              // how far the skin swims
const float BASE_ALPHA = 0.22;              // between ripples
const float CREST_ALPHA = 0.50;             // added on a ripple crest
const vec3 BLOOD_TINT = vec3(1.35, 0.30, 0.42);
const vec3 CREST_GLOW = vec3(0.60, 0.03, 0.10);

void main() {
    vec4 base = texture(Sampler0, texCoord0);
    if (base.a < ALPHA_CUTOUT) {
        discard;
    }

    // Screen space, so ripples run unbroken across the model's separate boxes, in the world, hand and inventory alike.
    vec2 screen = gl_FragCoord.xy / ScreenSize.y;
    // GameTime wraps every 1200 s; a whole number of turns per wrap keeps the motion seamless.
    float turn = GameTime * 6.28318530718;

    vec2 warp = vec2(sin(screen.y * 60.0 + turn * 900.0), sin(screen.x * 48.0 - turn * 700.0));
    vec4 color = texture(Sampler0, texCoord0 + warp * WARP_TEXELS / vec2(textureSize(Sampler0, 0)));
    if (color.a < ALPHA_CUTOUT) {
        color = base;
    }

    color *= vertexColor * ColorModulator;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;

    // Two sets of rings from slowly wandering centres interfere with each other.
    vec2 middle = vec2(0.5 * ScreenSize.x / ScreenSize.y, 0.5);
    vec2 first = middle + 0.30 * vec2(sin(turn * 97.0), cos(turn * 83.0));
    vec2 second = middle - 0.25 * vec2(cos(turn * 71.0), sin(turn * 113.0));
    float rings = sin(length(screen - first) * 95.0 - turn * 1300.0)
                + sin(length(screen - second) * 70.0 - turn * 900.0);
    float crest = pow(clamp(rings * 0.25 + 0.5, 0.0, 1.0), 4.0);

    float luma = dot(color.rgb, vec3(0.299, 0.587, 0.114));
    color.rgb = mix(color.rgb, luma * BLOOD_TINT, 0.55) + CREST_GLOW * crest;
    color.a *= BASE_ALPHA + CREST_ALPHA * crest;

    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
