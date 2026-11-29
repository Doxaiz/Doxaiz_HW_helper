package net.doxaiz.hwhelper.module.setting;

import java.util.function.Supplier;

public abstract class Setting<T> {

    private final String name;
    protected T value;
    private Supplier<Boolean> visible;

    public Setting(String name, T defaultValue) {
        this.name = name;
        this.value = defaultValue;
    }

    public String getName() {
        return name;
    }

    public T get() {
        return value;
    }

    public void set(T value) {
        this.value = value;
    }

    public Setting<T> visible(Supplier<Boolean> condition) {
        this.visible = condition;
        return this;
    }

    public boolean isVisible() {
        return visible == null || visible.get();
    }
}
