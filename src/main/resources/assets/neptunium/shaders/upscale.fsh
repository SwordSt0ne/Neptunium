#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
#ifdef SHARPEN
    // Contrast adaptive sharpening on top of bilinear filtering. Flat areas get sharpened the most and strong edges
    // the least, which brings back texture detail without halos. Five samples, so it stays cheap on weak GPUs.
    vec2 texel = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 c = texture(InSampler, texCoord).rgb;
    vec3 n = texture(InSampler, texCoord + vec2(0.0, texel.y)).rgb;
    vec3 s = texture(InSampler, texCoord - vec2(0.0, texel.y)).rgb;
    vec3 e = texture(InSampler, texCoord + vec2(texel.x, 0.0)).rgb;
    vec3 w = texture(InSampler, texCoord - vec2(texel.x, 0.0)).rgb;

    vec3 low = min(c, min(min(n, s), min(e, w)));
    vec3 high = max(c, max(max(n, s), max(e, w)));
    vec3 amount = sqrt(clamp(min(low, 1.0 - high) / max(high, 1.0 / 255.0), 0.0, 1.0));
    vec3 weight = amount * (-1.0 / SHARPEN);

    fragColor = vec4(clamp((c + (n + s + e + w) * weight) / (1.0 + 4.0 * weight), 0.0, 1.0), 1.0);
#else
    fragColor = vec4(texture(InSampler, texCoord).rgb, 1.0);
#endif
}
