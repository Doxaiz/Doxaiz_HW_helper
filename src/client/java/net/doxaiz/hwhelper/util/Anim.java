package net.doxaiz.hwhelper.util;

public final class Anim {

    private float value;
    private float target;
    private float speed;
    private long lastTime;

    public Anim(float speed) {
        this(0f, speed);
    }

    public Anim(float initial, float speed) {
        this.value = initial;
        this.target = initial;
        this.speed = speed;
        this.lastTime = System.nanoTime();
    }

    public Anim to(float target) {
        this.target = target;
        return this;
    }

    public Anim to(boolean target) {
        this.target = target ? 1f : 0f;
        return this;
    }

    public Anim snap(float val) {
        this.value = val;
        this.target = val;
        this.lastTime = System.nanoTime();
        return this;
    }

    public float get() {
        long now = System.nanoTime();
        float delta = (now - lastTime) / 1_000_000_000.0f;
        lastTime = now;
        if (delta > 0.1f) delta = 0.1f;
        if (Math.abs(target - value) < 0.0005f) {
            value = target;
        } else {
            float factor = 1.0f - (float) Math.exp(-speed * delta);
            value += (target - value) * factor;
        }
        return value;
    }

    public float getValue() {
        return value;
    }

    public float getTarget() {
        return target;
    }

    public boolean isFinished() {
        return Math.abs(target - value) < 0.001f;
    }

    public static float easeOutCubic(float x) {
        float t = Math.max(0f, Math.min(1f, x));
        return 1.0f - (float) Math.pow(1.0 - t, 3.0);
    }

    public static float easeInOutQuad(float x) {
        float t = Math.max(0f, Math.min(1f, x));
        return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2f) / 2f;
    }
}
