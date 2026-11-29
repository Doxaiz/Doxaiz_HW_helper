package net.doxaiz.hwhelper.gui;

import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.gui.DrawContext;

public final class Widgets {

    public static final float SWITCH_W = 22f;
    public static final float SWITCH_H = 12f;

    private Widgets() {
    }

    /**
     * Authentic Apple iOS / macOS Fluid Toggle Switch
     * Features: continuous capsule track, physical drop shadow, pristine white thumb, zero jitter.
     */
    public static void toggle(DrawContext ctx, float x, float y, float t, float hover) {
        float r = SWITCH_H / 2f;

        // Apple System Inactive Track (Dark Gray Fill #39393D)
        int offTrack = Colors.lerp(0x45787880, 0x55787880, hover);
        int onTrack = Theme.accent();
        int trackColor = Colors.lerp(offTrack, onTrack, t);

        // Soft ambient bloom when active
        if (t > 0.01f) {
            Render2D.shadow(ctx, x, y, SWITCH_W, SWITCH_H, r, 6f, Theme.accent(0.35f * t));
        }

        // Capsule Track Fill
        Render2D.rect(ctx, x, y, SWITCH_W, SWITCH_H, r, trackColor);

        // Hairline boundary stroke
        Render2D.outline(ctx, x, y, SWITCH_W, SWITCH_H, r, 0.6f, Colors.lerp(0x18FFFFFF, 0x30FFFFFF, t));

        // Tactile Physical Thumb (White Knob with directional soft drop shadow)
        float knob = SWITCH_H - 3f; // 9px diameter
        float kx = x + 1.5f + (SWITCH_W - 3f - knob) * t;
        float ky = y + 1.5f;

        Render2D.shadow(ctx, kx, ky + 0.5f, knob, knob, knob / 2f, 3.5f, 0x50000000);
        Render2D.circle(ctx, kx + knob / 2f, ky + knob / 2f, knob / 2f, 0xFFFFFFFF);
    }

    /**
     * Authentic Apple macOS Traffic Lights (Window Control Buttons)
     * Red (Close), Yellow (Minimize), Green (Zoom/Fullscreen)
     */
    public static void trafficLights(DrawContext ctx, float x, float y, float mx, float my, boolean hoveredArea) {
        float r = 3.6f;
        float gap = 9f;

        // Red Close Dot (#FF5F56)
        boolean overRed = hoveredArea && inside(mx, my, x - 5f, y - 5f, 10f, 10f);
        Render2D.circle(ctx, x, y, r, 0xFFFF5F56);
        Render2D.circleOutline(ctx, x, y, r, 0.6f, 0x40E0443E);
        if (hoveredArea) {
            Fonts.SEMIBOLD.drawCentered(ctx, "×", x, y, 4.5f, overRed ? 0xFF500000 : 0x884D0000);
        }

        // Yellow Minimize Dot (#FFBD2E)
        boolean overYellow = hoveredArea && inside(mx, my, x + gap - 5f, y - 5f, 10f, 10f);
        Render2D.circle(ctx, x + gap, y, r, 0xFFFFBD2E);
        Render2D.circleOutline(ctx, x + gap, y, r, 0.6f, 0x40DEA123);
        if (hoveredArea) {
            Fonts.SEMIBOLD.drawCentered(ctx, "−", x + gap, y, 4.5f, overYellow ? 0xFF603800 : 0x885A3500);
        }

        // Green Zoom Dot (#27C93F)
        boolean overGreen = hoveredArea && inside(mx, my, x + gap * 2f - 5f, y - 5f, 10f, 10f);
        Render2D.circle(ctx, x + gap * 2f, y, r, 0xFF27C93F);
        Render2D.circleOutline(ctx, x + gap * 2f, y, r, 0.6f, 0x401AAB29);
        if (hoveredArea) {
            Fonts.SEMIBOLD.drawCentered(ctx, "+", x + gap * 2f, y, 4.5f, overGreen ? 0xFF0A4010 : 0x880A4010);
        }
    }

    public static void trafficLights(DrawContext ctx, float x, float y, float mx, float my) {
        boolean hovered = inside(mx, my, x - 6f, y - 6f, 32f, 12f);
        trafficLights(ctx, x, y, mx, my, hovered);
    }

    public static int trafficLightsAction(float mx, float my, float x, float y) {
        float gap = 9f;
        if (inside(mx, my, x - 5f, y - 5f, 10f, 10f)) return 1; // Red / Close
        if (inside(mx, my, x + gap - 5f, y - 5f, 10f, 10f)) return 2; // Yellow / Minimize
        if (inside(mx, my, x + gap * 2f - 5f, y - 5f, 10f, 10f)) return 3; // Green / Zoom
        return 0;
    }

    public static boolean inside(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
