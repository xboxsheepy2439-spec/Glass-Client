package com.glass.client.render;

public final class AnimationUtil {
    /** Seconds since the previous frame, clamped. */
    public static float dt = 0.016f;
    private static long last = 0;

    private AnimationUtil() {}

    public static void update() {
        long n = System.nanoTime();
        if (last == 0) last = n;
        dt = Math.min(0.1f, (n - last) / 1_000_000_000f);
        last = n;
    }

    /** Frame-rate independent exponential approach. */
    public static float lerp(float cur, float target, float speed, float dt) {
        return cur + (target - cur) * (1f - (float) Math.exp(-speed * dt));
    }

    public static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    public static final class Anim {
        public float value, target, speed;
        public Anim(float init, float speed) { this.value = init; this.target = init; this.speed = speed; }
        public float tick(float dt) {
            value = lerp(value, target, speed, dt);
            if (Math.abs(target - value) < 0.002f) value = target;
            return value;
        }
    }
}
