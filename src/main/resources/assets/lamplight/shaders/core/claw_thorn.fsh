#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

// Living bramble: pixel-art bark, sap veins that pulse, pale thorn points.
// UV.x is distance along a vine (pixels) or 0..1 along a talon, UV.y runs round the tube.
// Color.r = when this bit grows, Color.g = how grown the claws are, Color.b = light, Color.a = talon or bark.
in vec4 vertexColor;
in vec2 thornUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 BARK_DARK = vec3(0.141, 0.118, 0.067); // #241e11
const vec3 BARK      = vec3(0.263, 0.243, 0.114); // #433e1d
const vec3 MOSS      = vec3(0.243, 0.412, 0.165); // #3e692a
const vec3 LEAF      = vec3(0.369, 0.561, 0.227); // #5e8f3a
const vec3 SAP       = vec3(0.494, 0.851, 0.341); // #7ed957
const vec3 TIP       = vec3(0.918, 1.000, 0.722); // #eaffb8
const vec3 RED       = vec3(0.478, 0.149, 0.133); // #7a2622

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    float grow = vertexColor.g;
    float born = vertexColor.r;
    if (born > grow * 1.02) {
        discard;
    }
    bool talon = vertexColor.a > 0.5;
    float time = GameTime * 1200.0;

    float along = talon ? thornUv.x * 10.0 : thornUv.x;
    vec2 texel = vec2(floor(along * 2.0), floor(thornUv.y * 3.0));
    float noise = hash21(texel);

    vec3 color = noise < 0.4 ? BARK_DARK : (noise < 0.78 ? BARK : MOSS);
    float light = vertexColor.b;
    float glow = 0.0;

    if (talon) {
        float t = thornUv.x;
        if (t > 0.42) color = noise < 0.5 ? BARK : RED;
        if (t > 0.66) color = noise < 0.5 ? MOSS : LEAF;
        if (t > 0.84) {
            color = TIP;
            glow = 0.6;
        }
    } else if (noise > 0.93) {
        color = LEAF;
    }

    // A bead of sap runs from the elbow to the points.
    float run = fract((talon ? 0.6 + thornUv.x * 0.4 : thornUv.x / 40.0) - time * 0.7);
    if (thornUv.y > 0.34 && thornUv.y < 0.66 && run < 0.14) {
        color = run < 0.05 ? TIP : SAP;
        glow = 1.0;
    }

    // Whatever is still sprouting burns bright.
    if (grow < 0.999 && grow - born < 0.12) {
        color = SAP;
        glow = 1.0;
    }

    color *= mix(light, 1.0, glow);
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), 1.0);
}
