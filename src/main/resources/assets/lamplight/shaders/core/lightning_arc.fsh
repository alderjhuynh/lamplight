#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
in vec2 arcUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 INK   = vec3(0.075, 0.098, 0.239); // #13193d  outline
const vec3 DEEP  = vec3(0.075, 0.302, 0.553); // #134d8d
const vec3 MID   = vec3(0.204, 0.400, 0.639); // #3466a3
const vec3 BLUE  = vec3(0.267, 0.533, 0.788); // #4488c9
const vec3 SKY   = vec3(0.365, 0.659, 0.867); // #5da8dd
const vec3 HOT   = vec3(0.549, 0.980, 0.992); // #8cfafd  core
const vec3 WHITE = vec3(0.930, 1.000, 1.000);

const float DRAW = 0.25;
const float STEPS_PER_SECOND = 20.0;

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    float seed = vertexColor.r;
    float t = vertexColor.g;
    float s = vertexColor.b;
    bool fork = vertexColor.a < 0.75;
    float u = arcUv.x;

    float sec = GameTime * 1200.0;
    float step12 = floor(sec * STEPS_PER_SECOND);
    float salt = seed * 97.0 + step12 * 7.31;
    float jump1 = hash11(salt + 1.7);
    float jump2 = hash11(salt + 8.3);

    // ---- timeline: draw on from the caster, then erase from the caster side ---------------------
    float head = clamp(t / DRAW, 0.0, 1.0);
    head = 1.0 - (1.0 - head) * (1.0 - head);
    float tail = clamp((t - 0.34) / 0.64, 0.0, 1.0);
    // Ragged leading/trailing edges, but only while those edges are actually moving: otherwise the
    // jitter would nibble at the very ends of the arc and leave gaps where consecutive hops meet.
    float edgeJitter = (hash21(vec2(floor(u * 0.7), salt)) - 0.5) * 0.05;
    float headEdge = head + (head < 1.0 ? edgeJitter * 0.5 : 0.0);
    float tailEdge = tail + edgeJitter * smoothstep(0.0, 0.04, tail);
    if (s > headEdge || s < tailEdge) {
        discard;
    }

    // ---- energy: what makes the arc swell and whiten ------------------------------------------
    float bead = fract(u * 0.05 + jump1);
    float pulse = pow(bead, 7.0);                              // comet: sharp front, long tail
    float flare = (head < 1.0) ? exp(-(head - s) * 28.0) : 0.0;  // hot tip while drawing on
    float impact = (1.0 - smoothstep(DRAW, DRAW + 0.3, t)) * exp(-(1.0 - s) * 9.0);
    float strike = 1.0 - smoothstep(0.0, 0.2, t);
    float energy = clamp(0.55 * pulse + 0.9 * flare + 0.6 * impact + 0.4 * strike, 0.0, 1.4);
    if (fork) {
        energy *= 0.6;
    }

    // ---- ribbon shape: jittery width that re-rolls on the beat --------------------------------
    float fillNoise = hash11(floor(u * 0.9) + salt);
    float wob = mix(0.66, 1.0, fillNoise);
    wob *= mix(1.0, 0.4, step(0.6, t) * 0.6 + step(0.8, t) * 0.4);  // thins out in steps as it dies
    float side = arcUv.y;

#ifdef GLOW
    float h = 1.0 - abs(side);
    float soft = pow(h, 2.4);

    // Comic-book halftone: world-anchored 45 degree dot grid, dots swell toward the spine.
    vec2 g = vec2(u, side) * 3.4;
    g = mat2(0.7071, -0.7071, 0.7071, 0.7071) * g;
    float r = length(fract(g) - 0.5);
    float dotRadius = 0.56 * sqrt(clamp(h * 1.1 - 0.10, 0.0, 1.0));
    float dots = 1.0 - step(dotRadius, r);

    float flick = 0.80 + 0.20 * hash11(step12 + seed * 17.0);
    float strength = (0.50 * soft + 0.46 * dots * smoothstep(0.0, 0.45, h)) * flick * (0.75 + 0.5 * energy);
    strength *= 1.0 - smoothstep(0.7, 1.0, t);
    vec3 halo = mix(DEEP, MID, soft) * strength;
    halo += BLUE * 0.16 * soft * energy;

    float fogG = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(halo * (1.0 - fogG), 1.0);
#else
    float d = abs(side) / wob;
    if (d > 1.0) {
        discard;
    }

    // Inner bands swell with energy more than the outline does, so pulses read as a bright bead
    // swelling inside a steady dark-blue casing.
    float swell = 1.0 + 0.75 * energy;
    float d1 = d / mix(1.0, swell, 0.25);
    float d2 = d / mix(1.0, swell, 0.50);
    float d3 = d / mix(1.0, swell, 0.80);
    float d4 = d / swell;
    float d5 = d / (swell * swell);

    vec3 color = INK;
    if (d < 0.80) color = DEEP;
    if (d1 < 0.60) color = MID;
    if (d2 < 0.36) color = BLUE;
    if (d3 < 0.21) color = SKY;
    if (!fork || energy > 0.7) {
        if (d4 < 0.11) color = HOT;
        if (d5 < 0.045 && energy > 0.55) color = WHITE;
    }

    // A thin thread braiding around the spine.
    if (!fork) {
        float c = 0.52 * sin(u * 0.85 + jump2 * 6.2831);
        float thread = 1.0 - smoothstep(0.05, 0.09, abs(side / wob - c));
        if (thread > 0.5 && d > 0.13 && d < 0.80) {
            color = (d < 0.40) ? HOT : SKY;
        }
    }

    // Sparse flecks in the casing.
    float fleck = step(0.985, hash21(floor(vec2(u * 0.8, side * 3.0)) + salt)) * step(0.5, d);
    color = mix(color, HOT, fleck);

    float alpha = (d > 0.80) ? 0.94 : 1.0;
    alpha *= 1.0 - smoothstep(0.88, 1.0, t);
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(color, alpha * (1.0 - fog));
#endif
}
