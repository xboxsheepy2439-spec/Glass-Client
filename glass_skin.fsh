#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
in vec3 viewNormal;
in vec3 viewPos;

out vec4 fragColor;

// Baked in per pipeline by GlassSkinLayers (shader defines).
#ifndef MODE
#define MODE 0
#endif
#ifndef OPACITY
#define OPACITY 0.35
#endif
#ifndef FRESNEL
#define FRESNEL 1.2
#endif
#ifndef TINT_R
#define TINT_R 0.647
#endif
#ifndef TINT_G
#define TINT_G 0.953
#endif
#ifndef TINT_B
#define TINT_B 0.988
#endif

vec3 hsv2rgb(vec3 c) {
    vec3 p = abs(fract(c.xxx + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y);
}

void main() {
    vec3 tint = vec3(TINT_R, TINT_G, TINT_B);

    vec3 N = normalize(viewNormal);
    if (!gl_FrontFacing) N = -N;
    vec3 V = normalize(-viewPos);

    // view-space Fresnel rim: 1 - max(dot(N, V), 0)
    float rim = 1.0 - max(dot(N, V), 0.0);
    float fres = pow(rim, 3.0) * FRESNEL;

    // normal-based refraction (offsets the skin lookup; the entity pass cannot sample the scene)
    float refrStrength = (MODE == 1) ? 0.035 : 0.018;
    vec2 refr = N.xy * refrStrength;
    vec4 skinTex = texture(Sampler0, texCoord0 + refr);
    if (skinTex.a < 0.1) discard;

    // specular highlight (Blinn-Phong, fixed view-space key light)
    vec3 L = normalize(vec3(0.35, 0.8, 0.5));
    vec3 H = normalize(L + V);
    float specPow = (MODE == 1) ? 18.0 : 64.0;
    float spec = pow(max(dot(N, H), 0.0), specPow) * ((MODE == 1) ? 0.35 : 0.9);

    // faint underlying skin (15% - 30%)
    float skinMix = (MODE == 1) ? 0.30 : ((MODE == 2) ? 0.15 : 0.20);

    vec3 base = mix(tint, skinTex.rgb, skinMix);
    vec3 env = mix(vec3(0.45, 0.62, 0.80), vec3(0.95), N.y * 0.5 + 0.5) * 0.30;
    vec3 color = base + env * 0.5;
    float alpha = OPACITY;

    if (MODE == 1) {
        // Frosted: milky diffusion
        color = mix(color, vec3(0.92, 0.96, 1.0), 0.35);
        alpha = OPACITY + 0.10;
    } else if (MODE == 2) {
        // Holographic: animated-free scanlines + hue-shifted rim
        float scan = 0.85 + 0.15 * sin(viewPos.y * 90.0);
        vec3 hue = hsv2rgb(vec3(fract(rim * 0.9 + viewPos.y * 0.6), 0.55, 1.0));
        color = mix(color * scan, hue, clamp(fres, 0.0, 1.0) * 0.7);
    }

    color += tint * fres * 0.85 + vec3(spec);
    alpha = clamp(alpha + fres * 0.45 + spec * 0.5, 0.0, 1.0) * vertexColor.a;

    // vanilla-style lighting and hurt flash so the model still reads as lit
    color *= mix(vec3(1.0), lightMapColor.rgb, 0.45);
    color = mix(color, overlayColor.rgb, overlayColor.a * 0.6);

    fragColor = vec4(color, alpha) * ColorModulator;
}
