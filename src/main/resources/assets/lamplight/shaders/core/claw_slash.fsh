#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

// One claw's rend: a crescent that whips on from the start of the swipe and tears away behind it.
// UV.x runs 0..1 along the swipe, UV.y -1..1 across it (+1 is the cutting edge).
// Color.r = seed, Color.g = age 0..1.
in vec4 vertexColor;
in vec2 slashUv;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 INK   = vec3(0.051, 0.110, 0.047); // #0d1c0c
const vec3 DEEP  = vec3(0.184, 0.490, 0.196); // #2f7d32
const vec3 SAP   = vec3(0.494, 0.851, 0.341); // #7ed957
const vec3 TIP   = vec3(0.918, 1.000, 0.722); // #eaffb8
const vec3 WHITE = vec3(1.000, 1.000, 0.960);

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

void main() {
    float seed = vertexColor.r;
    float age = vertexColor.g;
    float u = slashUv.x;
    float v = slashUv.y;

    float head = clamp(age / 0.34, 0.0, 1.0);
    head = 1.0 - (1.0 - head) * (1.0 - head) * (1.0 - head);
    float tail = clamp((age - 0.22) / 0.74, 0.0, 1.0);
    tail = tail * tail * (3.0 - 2.0 * tail);
    if (u > head || u < tail) {
        discard;
    }

    // Widest just behind the leading tip, needle thin at both ends.
    float span = max(head - tail, 0.001);
    float local = (u - tail) / span;
    float profile = pow(local, 0.7) * pow(max(1.0 - local, 0.0), 0.35) * 1.55;

    // Thorn barbs: the trailing edge is torn into backward-pointing teeth.
    float cell = u * 13.0 + seed * 40.0;
    float tooth = fract(cell);
    float barb = (0.35 + 0.65 * hash11(floor(cell))) * (1.0 - tooth);
    float front = profile * 0.62;
    float back = -profile * (0.40 + 0.60 * barb);
    if (v > front || v < back) {
        discard;
    }

    // 0 on the cutting edge. Measured without the barbs, so the colour bands stay smooth.
    float edge = clamp((front - v) / max(front + profile * 0.62, 0.001), 0.0, 1.0);
    float fade = 1.0 - smoothstep(0.7, 1.0, age);
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);

#ifdef GLOW
    float halo = (1.0 - edge) * (1.0 - edge);
    fragColor = vec4(mix(DEEP, SAP, halo) * (0.04 + 0.34 * halo) * fade * (1.0 - fog), 1.0);
#else
    vec3 color = INK;
    if (edge < 0.80) color = DEEP;
    if (edge < 0.50) color = SAP;
    if (edge < 0.26) color = TIP;
    if (edge < 0.11 && local > 0.35) color = WHITE;
    if (edge < 0.06) color = INK; // a hard outline ahead of the white-hot edge

    // Breaks into flecks as it dies.
    if (hash11(floor(u * 60.0) + floor(v * 5.0) * 71.0 + seed * 300.0) < smoothstep(0.55, 1.0, age)) {
        discard;
    }
    fragColor = vec4(color, 0.95 * fade * (1.0 - fog));
#endif
}
