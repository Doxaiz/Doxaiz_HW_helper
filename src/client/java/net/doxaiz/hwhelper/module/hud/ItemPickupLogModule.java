package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.TickListener;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.doxaiz.hwhelper.module.setting.NumberSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.SoundPreview;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;

import java.util.*;

public final class ItemPickupLogModule extends Module implements TickListener {

    public final ModeSetting style = add(new ModeSetting("Стиль карточек",
            "Apple Floating Glass", "Компактный бейдж", "Неоновый контур", "Минимализм"));
    public final ModeSetting animation = add(new ModeSetting("Анимация появления",
            "Apple Spring Slide", "Плавное появление (Fade)", "Мгновенно"));
    public final ModeSetting position = add(new ModeSetting("Позиция на экране",
            "Справа внизу", "Слева по центру", "Справа вверху", "Снизу по центру"));
    public final ModeSetting soundMode = add(new ModeSetting("Звук подбора",
            "Поп", "Bonk", "Клик", "8-бит", "Пузырь", "Выкл"));
    public final NumberSetting duration = add(new NumberSetting("Время показа (сек)", 3.5f, 1.0f, 8.0f, 0.5f));

    public static final class PickupEntry {
        public final ItemStack stack;
        public final int count;
        public final long spawnTime;

        public PickupEntry(ItemStack stack, int count) {
            this.stack = stack.copy();
            this.count = count;
            this.spawnTime = System.currentTimeMillis();
        }
    }

    private final List<PickupEntry> entries = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final Map<Item, Integer> lastCounts = new HashMap<>();
    private boolean initialized = false;

    public ItemPickupLogModule() {
        super("Лог поднятых предметов", "Отображение карточек поднятых предметов на экране", Category.HUD);
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            lastCounts.clear();
            initialized = false;
            return;
        }

        Map<Item, Integer> currentCounts = new HashMap<>();
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                currentCounts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }

        if (initialized) {
            for (Map.Entry<Item, Integer> entry : currentCounts.entrySet()) {
                int prev = lastCounts.getOrDefault(entry.getKey(), 0);
                if (entry.getValue() > prev) {
                    int gained = entry.getValue() - prev;
                    onPickup(new ItemStack(entry.getKey()), gained);
                }
            }
        }

        lastCounts.clear();
        lastCounts.putAll(currentCounts);
        initialized = true;
    }

    public void onPickup(ItemStack stack, int count) {
        if (!isEnabled() || stack == null || stack.isEmpty()) return;

        // Group with recent entry if same item
        long now = System.currentTimeMillis();
        boolean merged = false;
        for (int i = entries.size() - 1; i >= 0; i--) {
            PickupEntry e = entries.get(i);
            if (now - e.spawnTime < 1500L && ItemStack.areItemsEqual(e.stack, stack)) {
                entries.set(i, new PickupEntry(e.stack, e.count + count));
                merged = true;
                break;
            }
        }
        if (!merged) {
            entries.add(new PickupEntry(stack, count));
            if (entries.size() > 6) entries.remove(0);
        }

        SoundPreview.playPreview(soundMode.get(), 1.0f);
    }

    public void render(DrawContext ctx, float screenW, float screenH) {
        if (!isEnabled() || entries.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        long maxLife = (long) (duration.get() * 1000.0f);

        entries.removeIf(e -> now - e.spawnTime > maxLife);

        if (entries.isEmpty()) return;

        float cardW = 125.0f;
        float cardH = 20.0f;
        float gap = 3.0f;

        float startX;
        float startY;
        String pos = position.get();
        if ("Слева по центру".equals(pos)) {
            startX = 10.0f;
            startY = screenH * 0.45f;
        } else if ("Справа вверху".equals(pos)) {
            startX = screenW - cardW - 10.0f;
            startY = 35.0f;
        } else if ("Снизу по центру".equals(pos)) {
            startX = (screenW - cardW) / 2.0f;
            startY = screenH - 65.0f - (entries.size() * (cardH + gap));
        } else {
            // Справа внизу
            startX = screenW - cardW - 10.0f;
            startY = screenH - 50.0f - (entries.size() * (cardH + gap));
        }

        String st = style.get();
        String anim = animation.get();

        for (int i = 0; i < entries.size(); i++) {
            PickupEntry e = entries.get(i);
            float age = (float) (now - e.spawnTime);
            float progress = age / maxLife;

            // Slide & fade animation with Apple Spring
            float slide = 1.0f;
            if ("Apple Spring Slide".equals(anim)) {
                if (age < 260.0f) {
                    float t = age / 260.0f;
                    slide = (float) (1.0 + Math.sin(t * Math.PI) * 0.18 * (1.0f - t));
                } else if (progress > 0.85f) {
                    slide = (1.0f - progress) / 0.15f;
                }
            } else if ("Плавное появление (Fade)".equals(anim)) {
                if (age < 200.0f) {
                    slide = age / 200.0f;
                } else if (progress > 0.85f) {
                    slide = (1.0f - progress) / 0.15f;
                }
            }
            slide = Math.clamp(slide, 0.0f, 1.25f);

            float curY = startY + i * (cardH + gap);
            float xOffset = "Снизу по центру".equals(pos) ? 0f : (1.0f - Math.min(1.0f, slide)) * (startX < screenW / 2 ? -35f : 35f);
            float curX = startX + xOffset;

            ctx.getMatrices().pushMatrix();

            if ("Неоновый контур".equals(st)) {
                HudDraw.glass(ctx, curX, curY, cardW, cardH, 5.0f);
                Render2D.outline(ctx, curX, curY, cardW, cardH, 5.0f, 1.0f, Theme.accent());
            } else if ("Компактный бейдж".equals(st) || "Компактный".equals(st)) {
                Render2D.rect(ctx, curX, curY, cardW, cardH, 4.0f, 0xDD0D111A);
                Render2D.outline(ctx, curX, curY, cardW, cardH, 4.0f, 0.8f, 0x22FFFFFF);
            } else if ("Минимализм".equals(st)) {
                Render2D.rect(ctx, curX, curY, cardW, cardH, 3.5f, 0x990B0D14);
            } else {
                // Apple Floating Glass
                HudDraw.glass(ctx, curX, curY, cardW, cardH, 5.0f);
            }

            // Draw item stack icon
            ctx.drawItem(e.stack, (int) (curX + 2f), (int) (curY + 2f));

            // Name + count
            String name = e.stack.getName().getString();
            if (name.length() > 14) name = name.substring(0, 13) + "…";
            String countText = "+" + e.count;

            Fonts.SEMIBOLD.draw(ctx, countText, curX + 22.0f, curY + 4.0f, 5.6f, Theme.accent());
            Fonts.REGULAR.draw(ctx, name, curX + 22.0f + Fonts.SEMIBOLD.width(countText, 5.6f) + 4.0f, curY + 4.0f, 5.2f, Theme.TEXT);

            ctx.getMatrices().popMatrix();
        }
    }
}