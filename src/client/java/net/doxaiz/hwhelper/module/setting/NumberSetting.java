package net.doxaiz.hwhelper.module.setting;

public class NumberSetting extends Setting<Float> {

    private final float min;
    private final float max;
    private final float step;

    public NumberSetting(String name, float defaultValue, float min, float max, float step) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        this(name, (float) defaultValue, (float) min, (float) max, (float) step);
    }

    public float getMin() {
        return min;
    }

    public float getMax() {
        return max;
    }

    public float getStep() {
        return step;
    }

    public float getFloat() {
        return value != null ? value : 0.0f;
    }

    public double getDouble() {
        return value != null ? value.doubleValue() : 0.0;
    }

    public int getInt() {
        return value != null ? Math.round(value) : 0;
    }

    public float progress() {
        if (max <= min) return 0.0f;
        return (getFloat() - min) / (max - min);
    }

    public void setProgress(float t) {
        set(min + (max - min) * t);
    }

    public void set(float value) {
        float clamped = Math.clamp(value, min, max);
        if (step > 0) {
            clamped = Math.round(clamped / step) * step;
        }
        super.set(clamped);
    }

    public void set(double value) {
        set((float) value);
    }

    @Override
    public void set(Float value) {
        if (value == null) return;
        set(value.floatValue());
    }

    public String format(float v) {
        if (step >= 1f) return String.valueOf(Math.round(v));
        int decimals = step >= 0.1f ? 1 : 2;
        return String.format(java.util.Locale.ROOT, "%." + decimals + "f", v);
    }
}
