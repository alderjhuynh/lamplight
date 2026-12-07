#version 330

uniform sampler2D InSampler;
uniform sampler2D InDepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 InDepthSize;
};

// Layout must match rift_grade.json and RiftGradePass.java (std140, 144 bytes).
layout(std140) uniform RiftConfig {
    mat4 InvViewProj; // inverse(projection * viewRotation)
    vec4 CameraPos;   // w = 1 if clip-space z is [0,1], 0 if [-1,1]
    vec4 Tint;        // rgb = signature colour (#d1b9eb), a = how far the world is graded toward it
    vec4 Glow;        // x haze strength, y haze exponent, z core strength
    vec4 Dir;         // xyz = unit direction to the rift, w = its half angle in radians
    vec4 Flash;       // x = white flash amount (the sun exploding)
};

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 scene = texture(InSampler, texCoord);
    float depth = texture(InDepthSampler, texCoord).r;
    float ndcZ = CameraPos.w > 0.5 ? depth : depth * 2.0 - 1.0;
    vec4 clip = vec4(texCoord * 2.0 - 1.0, ndcZ, 1.0);
    vec4 rel = InvViewProj * clip;
    vec3 dir = normalize(rel.xyz / rel.w);

    // Luminance-preserving duotone: keep the scene's light and dark, replace its hue with the signature colour.
    float luma = dot(scene.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 duotone = Tint.rgb * (luma * 1.35 + 0.04);
    vec3 color = mix(scene.rgb, duotone, clamp(Tint.a, 0.0, 1.0));

    // Haze that gathers toward the rift, and a brighter core right around it.
    float facing = dot(dir, Dir.xyz);
    float haze = pow(clamp(facing * 0.5 + 0.5, 0.0, 1.0), max(Glow.y, 1.0)) * Glow.x;
    float core = smoothstep(cos(Dir.w * 4.0), 1.0, facing) * Glow.z;
    color += Tint.rgb * (haze + core);

    color = mix(color, vec3(1.0), clamp(Flash.x, 0.0, 1.0));
    fragColor = vec4(color, scene.a);
}
