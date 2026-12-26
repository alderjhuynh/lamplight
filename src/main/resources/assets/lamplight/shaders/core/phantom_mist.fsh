#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

#if !defined(SHELL) && !defined(BLADE) && !defined(SLASH)
#define FIGURE
uniform sampler2D Sampler0;
#endif

in vec4 vertexColor;
in vec2 texCoord;
in vec3 bodyPos;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 DEEP  = vec3(0.141, 0.333, 0.373);
const vec3 EDGE  = vec3(0.247, 0.561, 0.541);
const vec3 MINT  = vec3(0.498, 0.831, 0.776);
const vec3 PALE  = vec3(0.863, 0.953, 0.941);
const vec3 WHITE = vec3(1.000, 1.000, 1.000);

float hash31(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float frameNow() {
    return floor(GameTime * 1200.0 * 12.0);
}

float mist(vec3 p, float size, float speed) {
    vec3 cell = floor((p + vec3(0.0, frameNow() * speed, 0.0) + 0.01) / size);
    float coarse = hash31(floor(cell / 2.0) + 17.0);
    return mix(hash31(cell), coarse, 0.55);
}

void main() {
    float dissolve = vertexColor.g;
    vec3 color;
    float alpha = 1.0;

#ifdef FIGURE
    vec4 skin = texture(Sampler0, texCoord);
    if (skin.a < 0.1) {
        discard;
    }
    float low = clamp((bodyPos.y - 15.0) / 9.0, 0.0, 1.0);
    if (mist(bodyPos, 2.0, 1.0) < dissolve * 1.05 + low * low * 0.55) {
        discard;
    }
    float luma = dot(skin.rgb, vec3(0.299, 0.587, 0.114)) * vertexColor.r;
    color = luma < 0.18 ? DEEP : (luma < 0.42 ? EDGE : (luma < 0.66 ? MINT : PALE));
    float band = mod(bodyPos.y + frameNow() * 1.5 + floor(mist(bodyPos, 3.0, 0.0) * 4.0), 16.0);
    if (band < 2.0) {
        color = mix(color, WHITE, 0.35);
    }
    alpha = (band < 2.0 || low > 0.45) ? 0.74 : 0.94;
#endif

#ifdef SHELL
    float n = mist(bodyPos, 2.0, 1.7);
    float low = clamp((bodyPos.y - 6.0) / 18.0, 0.0, 1.0);
    if (n < 0.80 - low * 0.17 + dissolve * 0.24 || dissolve > 0.95) {
        discard;
    }
    color = n > 0.84 ? WHITE : PALE;
    alpha = n > 0.84 ? 0.50 : 0.28;
#endif

#ifdef BLADE
    if (mist(bodyPos, 1.25, 1.0) < dissolve * 1.05) {
        discard;
    }
    float tone = floor(vertexColor.b * 3.0 + 0.5);
    color = tone < 0.5 ? DEEP : (tone < 1.5 ? EDGE : (tone < 2.5 ? PALE : WHITE));
    if (tone > 0.5 && mod(bodyPos.z + frameNow() * 4.0, 40.0) < 3.0) {
        color = WHITE;
    }
    color *= mix(1.0, vertexColor.r, 0.6);
#endif

#ifdef SLASH
    vec2 p = (floor(texCoord * 8.0) + 0.5) / 8.0;
    float r = length(p);
    float s = (2.35 - atan(p.x, p.y)) / 4.7;
    float reveal = vertexColor.b;
    if (s < 0.0 || s > 1.0 || s > reveal) {
        discard;
    }
    float belly = pow(sin(3.14159 * pow(s, 0.8)), 0.8);
    float inner = hash31(vec3(floor(s * 26.0), 3.0, 1.0));
    float depth = 2.6 - r;
    float width = 1.4 * belly;
    bool body = depth >= 0.0 && depth < width + (inner - 0.5) * 0.3 * belly;
    bool echo = depth > 1.65 && depth < 1.65 + 0.3 * belly && s > 0.2 && s < 0.85;
    if (!body && !echo) {
        discard;
    }
    if (hash31(vec3(floor(p * 4.0), 7.0)) < dissolve * 2.0 - s * 0.8) {
        discard;
    }
    float t = depth / max(width, 0.001);
    color = depth < 0.125 ? EDGE : (t < 0.38 ? WHITE : (t < 0.66 ? PALE : (t < 0.90 ? MINT : EDGE)));
    if (echo && !body) {
        color = MINT;
    }
    alpha = t < 0.66 ? 0.96 : 0.72;
#endif

    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), alpha);
}
