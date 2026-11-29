package net.doxaiz.hwhelper.module.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModeSetting extends Setting<String> {

    private final List<String> modes;

    public ModeSetting(String name, String defaultValue, String... modes) {
        super(name, defaultValue);
        List<String> list = new ArrayList<>();
        if (defaultValue != null) {
            list.add(defaultValue);
        }
        for (String m : modes) {
            if (!list.contains(m)) list.add(m);
        }
        this.modes = Collections.unmodifiableList(list);
    }

    public List<String> getModes() {
        return modes;
    }

    @Override
    public void set(String val) {
        if (val != null) {
            for (String m : modes) {
                if (m.equalsIgnoreCase(val)) {
                    this.value = m;
                    return;
                }
            }
        }
        if (!modes.isEmpty()) {
            this.value = modes.getFirst();
        }
    }

    public void cycle() {
        int index = modes.indexOf(value);
        if (index == -1 || index >= modes.size() - 1) {
            set(modes.getFirst());
        } else {
            set(modes.get(index + 1));
        }
    }

    public boolean is(String mode) {
        return value != null && value.equalsIgnoreCase(mode);
    }
}
