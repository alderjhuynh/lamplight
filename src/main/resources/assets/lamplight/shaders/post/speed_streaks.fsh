#version 330

uniform sampler2D InSampler;
uniform sampler2D InDepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 InDepthSize;
};

// Layout must match speed_streaks.json and SpeedFx.java (std140, 48 bytes).
layout(std140) uniform SpeedConfig {
    vec4 Heading; // xyz = unit travel direction in camera space (x right, y up, -z forward)
                  // w   = effect strength, 0..1.5
    vec4 Frame;   // xyz = unit vector perpendicular to Heading, parallel-transported in world
                  //       space so the streak pattern is anchored to the world, not the camera
                  // w   = distance travelled while the effect was active (blocks)
    vec4 Lens;    // x = focal length in screen-height units (0.5 / tan(fov / 2))
                  // y = streak amount 0..1, z = flow blur amount 0..1, w = burst 0..1
};

in vec2 texCoord;

out vec4 fragColor;

const float TAU = 6.28318530718;

// ---------------------------------------------------------------------------
// Why this is built around the travel direction instead of the screen centre:
//
// Anything that is standing still in the world appears to stream away from the
// point you are heading towards. Every one of those streams is a great circle
// through the heading, so the natural coordinates are:
//
//   alpha = angle between the pixel's view ray and the heading
//   phi   = which stream the ray belongs to (angle around the heading axis)
//
// A static object at distance d slides along its stream such that
// ln(tan(alpha / 2)) grows at (speed / d). Using that coordinate for the
// streaks gives the three cues a flat 2D overlay can never fake:
//   * streaks accelerate and stretch toward the edges (perspective),
//   * near layers move faster than far layers (parallax),
//   * it still works when you strafe, fall or backpedal, because the heading
//     is a 3D direction and not a screen position.
// ---------------------------------------------------------------------------

uint pcg(uint v) {
    uint s = v * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u;
    return (w >> 22u) ^ w;
}

float rand01(uint v) {
    return float(pcg(v) >> 8) / 16777215.0;
}

struct Layer {
    float slots;    // number of streams around the heading axis
    float depth;    // world distance this layer pretends to sit at (blocks)
    float cells;    // dashes per unit of ln(tan(alpha / 2))
    float widthPx;  // line thickness in pixels at 1080p
    float density;  // chance that a stream carries a dash
    float gain;     // brightness
    float onset;    // strength at which this layer starts to appear
};

const Layer LAYERS[3] = Layer[3](
    Layer( 40.0,  2.6, 1.5, 5.0, 0.62, 0.95, 0.00),
    Layer( 76.0,  5.5, 2.3, 3.2, 0.68, 0.70, 0.22),
    Layer(140.0, 11.0, 3.6, 2.0, 0.72, 0.50, 0.45)
);

// Returns the brightness contributed by one depth layer.
float windLayer(
    int index, Layer L, float q, float phi, float gradPhi,
    float travel, float strength, float burst, float pxScale
) {
    float fade = smoothstep(L.onset, L.onset + 0.35, strength);
    if (fade <= 0.0) {
        return 0.0;
    }

    uint salt = uint(index) * 7919u + 12345u;

    float slotCoord = (phi + 3.14159265) / TAU * L.slots;
    float slotId = floor(slotCoord);
    float slotFrac = slotCoord - slotId;
    uint base = pcg(uint(slotId) * 2654435761u + salt);

    // Each stream is nudged inside its slot so the pattern isn't a lattice.
    float centre = 0.5 + (rand01(base + 5u) - 0.5) * 0.5;
    float present = step(rand01(base), L.density * fade);
    float speedJitter = 0.75 + 0.5 * rand01(base + 31u);
    float cellOffset = rand01(base + 47u) * 16.0;

    // Dashes ride along the stream. Distance travelled / depth is exactly how
    // fast a static object at that depth slides through ln(tan(alpha / 2)).
    float x = (q - travel / L.depth * speedJitter) * L.cells + cellOffset;
    float cell = floor(x);
    float f = x - cell;
    uint cellHash = pcg(base ^ (uint(int(cell) + 100000) * 2246822519u));

    float lit = step(0.30, rand01(cellHash));
    // Soft tail that builds up to a crisp leading edge. The head sits at the
    // larger-q end because that is the direction the dashes travel.
    float head = 0.55 + 0.35 * rand01(cellHash + 3u);
    float rise = smoothstep(0.0, head, f);
    float dash = rise * rise * (1.0 - smoothstep(head, head + 0.07, f));

    // Constant on-screen thickness, expressed as an angle around the heading.
    float halfWidth = min(L.widthPx * pxScale * gradPhi, 0.22 * TAU / L.slots);
    float dist = abs(slotFrac - centre) * TAU / L.slots;
    float line = 1.0 - smoothstep(0.0, max(halfWidth, 1.0e-5), dist);
    line *= line;

    return present * lit * dash * line * L.gain * (1.0 + 0.5 * burst);
}

void main() {
    vec4 scene = texture(InSampler, texCoord);

    float strength = clamp(Heading.w, 0.0, 1.5);
    if (strength < 0.002) {
        fragColor = vec4(scene.rgb, 1.0);
        return;
    }

    // Anything the first-person hand drew is still in the depth buffer at this
    // point (the world depth is cleared before the hand renders), so it doubles
    // as a free "do not touch" mask: wind passes behind the hand, not over it.
    float hand = step(1.0e-6, texture(InDepthSampler, texCoord).r);

    float aspect = OutSize.x / max(OutSize.y, 1.0);
    float focal = max(Lens.x, 0.05);
    vec2 p = (texCoord - 0.5) * vec2(aspect, 1.0);
    vec3 ray = normalize(vec3(p, -focal));

    vec3 T = normalize(Heading.xyz);
    vec3 e1 = Frame.xyz - T * dot(Frame.xyz, T);
    e1 = normalize(e1);
    vec3 e2 = cross(T, e1);

    float cosA = clamp(dot(ray, T), -1.0, 1.0);
    float sinA = sqrt(max(1.0 - cosA * cosA, 0.0));
    float alpha = acos(cosA);
    float q = 0.5 * log(max(1.0 - cosA, 1.0e-6) / max(1.0 + cosA, 1.0e-6));

    vec2 perp = vec2(dot(ray, e1), dot(ray, e2));
    vec2 u = perp / max(length(perp), 1.0e-5);
    float phi = atan(u.y, u.x);

    // Radians of phi per pixel, taken from the unit vector so it stays
    // continuous across the atan() seam.
    vec2 ux = dFdx(u);
    vec2 uy = dFdy(u);
    float gradPhi = sqrt(dot(ux, ux) + dot(uy, uy));

    float shaped = pow(clamp(strength, 0.0, 1.5), 0.85);
    float burst = clamp(Lens.w, 0.0, 1.0);
    float pxScale = OutSize.y / 1080.0;

    // ---- Flow blur: smear the periphery along the streams -----------------
    vec3 colour = scene.rgb;
    float blurAmount = Lens.z * shaped * smoothstep(0.30, 0.90, sinA) * (1.0 + 0.6 * burst);
    if (blurAmount > 0.002 && hand < 0.5) {
        const int TAPS = 8;
        vec3 dirPerp = u.x * e1 + u.y * e2;
        float span = 0.034 * blurAmount * sinA;
        vec3 acc = scene.rgb;
        float wsum = 1.0;
        for (int k = 1; k <= TAPS; k++) {
            float t = float(k) / float(TAPS);
            // Content flows away from the heading, so the smear trails toward it.
            float a2 = alpha - span * t;
            vec3 r2 = T * cos(a2) + dirPerp * sin(a2);
            if (r2.z > -0.02) {
                continue;
            }
            vec2 p2 = r2.xy * (focal / -r2.z);
            vec2 uv2 = p2 / vec2(aspect, 1.0) + 0.5;
            if (uv2.x < 0.0 || uv2.x > 1.0 || uv2.y < 0.0 || uv2.y > 1.0) {
                continue;
            }
            // Never smear the hand into the world.
            if (texture(InDepthSampler, uv2).r > 1.0e-6) {
                continue;
            }
            float w = 1.0 - 0.55 * t;
            acc += texture(InSampler, uv2).rgb * w;
            wsum += w;
        }
        colour = acc / wsum;
    }

    // ---- Wind streaks -----------------------------------------------------
    float streakAmount = clamp(Lens.y, 0.0, 1.0);
    if (streakAmount > 0.002 && hand < 0.5) {
        float travel = Frame.w;
        float wind = 0.0;
        for (int i = 0; i < 3; i++) {
            wind += windLayer(i, LAYERS[i], q, phi, gradPhi, travel, strength, burst, pxScale);
        }

        // Keep the area around the heading readable; streaks live in the
        // periphery. sin(alpha) is also zero at the point they converge to
        // when moving backwards, so this covers that case too.
        float clearCentre = smoothstep(0.10, 0.46, sinA);
        float edgeLift = mix(0.65, 1.0, smoothstep(0.25, 0.85, sinA));

        float amount = wind * clearCentre * edgeLift * shaped * streakAmount;

        // Tint the wind with the surroundings so it reads as air in this place
        // instead of a white overlay: warm at sunset, green in a forest.
        vec3 airColour = mix(vec3(0.90, 0.96, 1.00), colour * 1.5 + 0.12, 0.30);
        vec3 streak = airColour * clamp(amount, 0.0, 1.0);
        colour = 1.0 - (1.0 - colour) * (1.0 - streak);
    }

    fragColor = vec4(colour, 1.0);
}
