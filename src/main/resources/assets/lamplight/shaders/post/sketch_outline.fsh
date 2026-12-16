#version 330

#moj_import <minecraft:globals.glsl>

// Turns the silhouettes in the entity outline target into outlines. Spell outlines (tagged in the low bits of
// their colour, see EntityFxClient.outlineColorFor) get a thin, wobbly, hand-drawn line that redraws itself a few
// times a second. Anything else in the target (vanilla glowing) gets a plain thin edge.

uniform sampler2D InSampler;
uniform sampler2D NearSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 NearSize;
};

in vec2 texCoord;

out vec4 fragColor;

// ---- look: tweak freely. Lengths are in pixels at 540p and scale with the window. ----
const float LINE_WIDTH   = 3.0;   // main stroke thickness
const float LINE_GAP     = 0.8;   // space between the silhouette and the stroke
const float WOBBLE       = 3.2;   // how far the stroke strays from the true silhouette
const float SEGMENT      = 34.0;  // length of one roughly-straight run of the stroke
const float BOIL_FPS     = 6.0;   // how often the line is "redrawn"
const float SECOND_WIDTH = 1.6;   // thickness of the lighter second pass of the pen
const float SECOND_SHOW  = 0.52;  // 0 = second stroke everywhere, 1 = never

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Deliberately interpolated without smoothing: straight runs with kinks read as pen strokes.
float noise(vec2 p, float seed) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    return mix(mix(hash(vec3(i, seed)), hash(vec3(i + vec2(1, 0), seed)), f.x),
               mix(hash(vec3(i + vec2(0, 1), seed)), hash(vec3(i + vec2(1, 1), seed)), f.x), f.y);
}

bool isSpell(vec4 c) {
    ivec3 low = ivec3(c.rgb * 255.0 + 0.5) & 3;
    return c.a > 0.0 && low == ivec3(1, 2, 1);
}

// Is there a spell silhouette within r pixels of uv? Returns its colour, or alpha 0.
vec4 spellWithin(vec2 uv, float r) {
    vec2 px = 1.0 / InSize;
    vec4 c = texture(InSampler, uv);
    if (isSpell(c)) return vec4(c.rgb, 1.0);
    for (int ring = 1; ring <= 3; ring++) {
        float rr = r * float(ring) / 3.0;
        for (int k = 0; k < 12; k++) {
            float a = (float(k) + 0.5 * float(ring)) * 0.5235988;
            c = texture(InSampler, uv + vec2(cos(a), sin(a)) * rr * px);
            if (isSpell(c)) return vec4(c.rgb, 1.0);
        }
    }
    return vec4(0.0);
}

vec4 stroke(float unit, float seed, float gap, float width) {
    vec2 p = texCoord * OutSize / (SEGMENT * unit);
    vec2 warp = vec2(noise(p, seed), noise(p, seed + 17.0)) * 2.0 - 1.0;
    vec2 uv = texCoord + warp * WOBBLE * unit / InSize;
    float w = width * (0.65 + 0.7 * noise(p * 1.7, seed + 41.0));
    vec4 outer = spellWithin(uv, (gap + w) * unit);
    if (outer.a == 0.0 || spellWithin(uv, gap * unit).a > 0.0) return vec4(0.0);
    return outer;
}

void main() {
    // Most of the screen is nowhere near an outlined entity: one read and out.
    if (texture(NearSampler, texCoord).r < 0.5) {
        fragColor = vec4(0.0);
        return;
    }

    float unit = max(OutSize.y / 540.0, 1.0);
    float frame = mod(floor(GameTime * 1200.0 * BOIL_FPS), 97.0);

    vec4 first = stroke(unit, frame * 3.1, LINE_GAP, LINE_WIDTH);
    if (first.a > 0.0) {
        fragColor = first;
        return;
    }
    if (noise(texCoord * OutSize / (60.0 * unit), frame + 5.0) > SECOND_SHOW) {
        vec4 second = stroke(unit, frame * 3.1 + 71.0, LINE_GAP + 1.2, SECOND_WIDTH);
        if (second.a > 0.0) {
            fragColor = vec4(second.rgb * 0.72, 1.0);
            return;
        }
    }

    // vanilla glowing entities that happen to be on screen at the same time
    vec4 here = texture(InSampler, texCoord);
    if (here.a == 0.0) {
        vec2 px = unit / InSize;
        vec2 dirs[4] = vec2[4](vec2(1, 0), vec2(-1, 0), vec2(0, 1), vec2(0, -1));
        for (int i = 0; i < 4; i++) {
            vec4 c = texture(InSampler, texCoord + dirs[i] * 1.5 * px);
            if (c.a > 0.0 && !isSpell(c)) {
                fragColor = vec4(c.rgb, 1.0);
                return;
            }
        }
    }
    fragColor = vec4(0.0);
}
