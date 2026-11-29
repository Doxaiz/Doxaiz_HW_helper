package net.doxaiz.hwhelper.module;

import net.doxaiz.hwhelper.module.setting.Setting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    private int key = GLFW.GLFW_KEY_UNKNOWN;
    private boolean toggleable = true;

    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public Module(String name, String description, Category category, boolean defaultEnabled) {
        this(name, description, category);
        this.enabled = defaultEnabled;
    }

    protected <T extends Setting<?>> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    protected <T extends Setting<?>> T add(T setting) {
        return addSetting(setting);
    }

    @SafeVarargs
    protected final void add(Setting<?>... settings) {
        this.settings.addAll(java.util.Arrays.asList(settings));
    }

    public void enableByDefault() {
        this.enabled = true;
    }

    public void restoreEnabled(boolean enabled) {
        if (toggleable) this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            if (enabled) {
                onEnable();
            } else {
                onDisable();
            }
        }
    }

    public void toggle() {
        if (toggleable) {
            setEnabled(!enabled);
        }
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    public boolean isToggleable() {
        return toggleable;
    }

    protected void setToggleable(boolean toggleable) {
        this.toggleable = toggleable;
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick() {
    }
}
