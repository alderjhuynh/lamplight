#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
#ifdef PER_FACE_LIGHTING
in vec4 vertexPerFaceColorBack;
in vec4 vertexPerFaceColorFront;
#else
in vec4 vertexColor;
#endif

in vec2 texCoord0;

out vec4 fragColor;

// Cell size of one outline "segment" in texture space. Every cell pulses on its own timing.
const float SEGMENTS = 14.0;
const float PULSE_SPEED = 2.6;   // radians per second
const float PULSE_DEPTH = 0.22;  // how far a segment dips below full strength

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    if (tex.a < 0.1) {
        discard;
    }
    // Inverted hull: only the inside of the far surface of the enlarged model is drawn.
    if (gl_FrontFacing) {
        discard;
    }

#ifdef PER_FACE_LIGHTING
    vec4 tint = vertexPerFaceColorBack;
#else
    vec4 tint = vertexColor;
#endif
    // The CPU packs the colour as "hue at full brightness" with the real brightness in alpha (see
    // EntityFxRenderTypes.encodeOutline), which undoes the lighting the vertex shader applied.
    float peak = max(max(tint.r, tint.g), max(tint.b, 0.0001));
    vec3 base = tint.rgb / peak * tint.a;

    float seconds = GameTime * 1200.0;
    float phase = hash(floor(texCoord0 * SEGMENTS)) * 6.2831853;
    float pulse = 0.5 + 0.5 * sin(seconds * PULSE_SPEED + phase);
    float strength = 1.0 - PULSE_DEPTH * (1.0 - pulse);

    vec4 color = vec4(base * (0.9 + 0.2 * pulse), 0.45 + 0.5 * strength);
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
