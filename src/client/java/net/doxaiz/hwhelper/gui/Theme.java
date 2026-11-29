package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;

public final class Theme {

    public enum Accent {
        // Apple System Design Palette (WWDC SF Pro)
        APPLE_BLUE("Apple Синий", 0xFF0A84FF, 0xFF007AFF),
        APPLE_PURPLE("Apple Фиолетовый", 0xFFBF5AF2, 0xFFAF52DE),
        APPLE_INDIGO("Apple Индиго", 0xFF5E5CE6, 0xFF5856D6),
        APPLE_PINK("Apple Розовый", 0xFFFF375F, 0xFFFF2D55),
        APPLE_ORANGE("Apple Оранжевый", 0xFFFF9F0A, 0xFFFF9500),
        APPLE_MINT("Apple Мята", 0xFF63E6E2, 0xFF30B0C7),
        APPLE_CYAN("Apple Циан", 0xFF64D2FF, 0xFF32ADE6),
        APPLE_GREEN("Apple Зеленый", 0xFF30D158, 0xFF34C759),

        // Legacy compatibility aliases
        CYBER_CYAN("Apple Синий", 0xFF0A84FF, 0xFF007AFF),
        SAKURA_PINK("Apple Розовый", 0xFFFF375F, 0xFFFF2D55),
        EVA_PURPLE("Apple Фиолетовый", 0xFFBF5AF2, 0xFFAF52DE),
        ACID_LIME("Apple Зеленый", 0xFF30D158, 0xFF34C759),
        SOLAR_AMBER("Apple Оранжевый", 0xFFFF9F0A, 0xFFFF9500);

        public final String title;
        public final int primary;
        public final int secondary;

        Accent(String title, int primary, int secondary) {
            this.title = title;
            this.primary = primary;
            this.secondary = secondary;
        }

        public static Accent[] userAccents() {
            return new Accent[]{
                APPLE_BLUE, APPLE_PURPLE, APPLE_INDIGO, APPLE_PINK, APPLE_ORANGE, APPLE_MINT, APPLE_CYAN, APPLE_GREEN
            };
        }
    }

    // Apple Liquid Glass Palette (macOS Sequoia / iOS 18 / visionOS)
    public static final int BG_PANEL = 0xD8121520;       // Translucent obsidian glass
    public static final int BG_CARD = 0xC01A1E2C;        // Elevated glass slab
    public static final int SURFACE_RAISED = 0xD0242838; // Interactive control glass
    public static final int TRACK = 0x48787880;          // Apple System Fill (neutral dark track)
    public static final int TEXT = 0xFFFFFFFF;           // Crisp SF Pro text
    public static final int TEXT_DIM = 0x99EBEBF5;       // Apple Secondary Label (~60% white)
    public static final int TEXT_MUTE = 0x4DEBEBF5;      // Apple Tertiary Label (~30% white)
    public static final int SPECULAR = 0x35FFFFFF;       // Apple 1px top specular catch-light
    public static final int BORDER = 0x1EFFFFFF;         // Apple hairline glass border

    private static Accent current = Accent.APPLE_BLUE;
    private static int fromPrimary = current.primary;
    private static int fromSecondary = current.secondary;
    private static final Anim BLEND = new Anim(1f, 8f);

    private Theme() {
    }

    public static Accent current() {
        return current;
    }

    public static void setInstant(Accent accent) {
        current = accent;
        fromPrimary = accent.primary;
        fromSecondary = accent.secondary;
        BLEND.snap(1f);
    }

    public static void set(Accent accent) {
        if (accent == current) return;
        fromPrimary = accent();
        fromSecondary = accent2();
        current = accent;
        BLEND.snap(0f).to(1f);
    }

    public static int accent() {
        return Colors.lerp(fromPrimary, current.primary, BLEND.get());
    }

    public static int accent2() {
        return Colors.lerp(fromSecondary, current.secondary, BLEND.get());
    }

    public static int accent(float alpha) {
        return Colors.withAlpha(accent(), alpha);
    }

    public static int tint(int base, float amount) {
        return Colors.lerp(base, accent() | 0xFF000000, amount) & 0x00FFFFFF | (base & 0xFF000000);
    }
}
