package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.CompassCooldownModule;
import net.doxaiz.hwhelper.module.hud.CooldownsHudModule;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.util.ICooldownTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CooldownsWidget extends HudWidget {

    private static final float SIZE = 5.6f, LINE_H = 22f, PAD = 5f;
    private static final float TILE_SIZE = 28f, TILE_GAP = 4f;

    public record CooldownEntry(ItemStack stack, String name, float progress, String text, int color) {}
    private final List<CooldownEntry> entries = new ArrayList<>();
    private final Set<String> previousCooldownNames = new HashSet<>();

    public CooldownsWidget() {
        super("cooldowns", "Кулдауны", 0f, 0.4f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.COOLDOWNS_HUD != null && ModuleManager.COOLDOWNS_HUD.isEnabled();
    }

    @Override
    public void setVisible(boolean visible) {
        if (ModuleManager.COOLDOWNS_HUD != null) ModuleManager.COOLDOWNS_HUD.setEnabled(visible);
    }

    private static String getRussianName(Item item) {
        if (item == Items.ENDER_PEARL) return "Пёрка";
        if (item == Items.ENCHANTED_GOLDEN_APPLE) return "Чарка";
        if (item == Items.GOLDEN_APPLE) return "Золотое яблоко";
        if (item == Items.CHORUS_FRUIT) return "Хорус";
        if (item == Items.WIND_CHARGE) return "Заряд ветра";
        if (item == Items.SHIELD) return "Щит";
        if (item == Items.MACE) return "Булава";
        if (item == Items.FIRE_CHARGE) return "Взрывная трапка";
        if (item == Items.CARVED_PUMPKIN) return "Тыква Джейка";
        if (item == Items.EXPERIENCE_BOTTLE) return "Бутылек опыта";
        return item.getName().getString();
    }

    @Override
    protected void layout(boolean editing) {
        entries.clear();
        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerEntity player = mc.player;
        CooldownsHudModule chm = ModuleManager.get(CooldownsHudModule.class);

        if (player != null) {
            String setMode = chm != null ? chm.trackedSet.get() : "HolyWorld + PvP (Все)";
            int cdColor = Theme.accent();
            if (chm != null) {
                String cm = chm.colorMode.get();
                if ("Золотой".equals(cm)) {
                    cdColor = 0xFFFFD700;
                } else if ("Градиент".equals(cm)) {
                    float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
                    cdColor = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f);
                } else if ("Свой цвет".equals(cm)) {
                    cdColor = chm.customColor.getEffectiveColor();
                }
            }

            ItemCooldownManager mgr = player.getItemCooldownManager();
            Item[] itemsToCheck = "Только Перл и Яблоки".equals(setMode)
                    ? new Item[]{Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE}
                    : new Item[]{
                            Items.ENDER_PEARL,
                            Items.ENCHANTED_GOLDEN_APPLE,
                            Items.GOLDEN_APPLE,
                            Items.CHORUS_FRUIT,
                            Items.WIND_CHARGE,
                            Items.SHIELD,
                            Items.MACE,
                            Items.FIRE_CHARGE,
                            Items.CARVED_PUMPKIN,
                            Items.EXPERIENCE_BOTTLE
                    };

            for (Item item : itemsToCheck) {
                ItemStack stack = item.getDefaultStack();
                if (mgr.isCoolingDown(stack)) {
                    float progress = mgr.getCooldownProgress(stack, 0f); // 1.0 -> 0.0
                    float remainingSec = 0f;
                    if (mgr instanceof ICooldownTracker tracker) {
                        remainingSec = tracker.hwhelper$getRemainingSeconds(stack);
                    }
                    if (remainingSec <= 0f) {
                        remainingSec = progress * 15f; // fallback
                    }
                    String sec = String.format(java.util.Locale.US, "%.1fs", remainingSec);
                    entries.add(new CooldownEntry(stack, getRussianName(item), progress, sec, cdColor));
                }
            }

            // HolyWorld Compass Cooldown
            if (ModuleManager.COMPASS_COOLDOWN.isEnabled()) {
                long maxRemaining = 0;
                ItemStack compassStack = null;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (s == null || !s.isOf(Items.COMPASS)) continue;
                    var res = CompassCooldownModule.checkCooldown(s);
                    if (res.active() && res.remainingMs() > maxRemaining) {
                        maxRemaining = res.remainingMs();
                        compassStack = s;
                    }
                }
                if (maxRemaining > 0) {
                    float sec = maxRemaining / 1000.0f;
                    ItemStack iconStack = compassStack != null ? compassStack : Items.COMPASS.getDefaultStack();
                    entries.add(new CooldownEntry(iconStack, "Компас", Math.min(1.0f, sec / 30.0f), String.format(java.util.Locale.US, "%.1fs", sec), 0xFF00CEC9));
                }
            }

            // Sound check on ready
            if (chm != null) {
                Set<String> currentNames = new HashSet<>();
                for (CooldownEntry ce : entries) currentNames.add(ce.name());
                for (String prev : previousCooldownNames) {
                    if (!currentNames.contains(prev)) {
                        chm.playReadySound();
                        break;
                    }
                }
                previousCooldownNames.clear();
                previousCooldownNames.addAll(currentNames);
            }
        }

        if (entries.isEmpty() && editing) {
            entries.add(new CooldownEntry(Items.ENDER_PEARL.getDefaultStack(), "Пёрка", 0.65f, "9.8s", 0xFF00D2D3));
            entries.add(new CooldownEntry(Items.ENCHANTED_GOLDEN_APPLE.getDefaultStack(), "Чарка", 0.85f, "120s", 0xFFFFD700));
            entries.add(new CooldownEntry(Items.GOLDEN_APPLE.getDefaultStack(), "Золотое яблоко", 0.40f, "1.8s", 0xFFFFAA00));
        }

        String st = chm != null ? chm.style.get() : "Сетка иконок (Topka Icons)";
        if ("Сетка иконок (Topka Icons)".equals(st)) {
            int count = Math.max(1, entries.size());
            w = count * TILE_SIZE + (count - 1) * TILE_GAP;
            h = TILE_SIZE;
        } else {
            // Apple Glass Bars (Список)
            float maxW = 100f;
            for (CooldownEntry ce : entries) {
                float lineW = PAD * 2f + 18f + Fonts.SEMIBOLD.width(ce.name, SIZE) + 16f + Fonts.SEMIBOLD.width(ce.text, SIZE);
                if (lineW > maxW) maxW = lineW;
            }
            w = maxW;
            h = Math.max(LINE_H + PAD, entries.size() * LINE_H + PAD + 12f);
        }
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        if (entries.isEmpty() && !editing) return;
        CooldownsHudModule chm = ModuleManager.get(CooldownsHudModule.class);
        String st = chm != null ? chm.style.get() : "Сетка иконок (Topka Icons)";

        if ("Сетка иконок (Topka Icons)".equals(st)) {
            float curX = x;
            for (CooldownEntry ce : entries) {
                // Glass tile (28x28)
                HudDraw.glass(ctx, curX, y, TILE_SIZE, TILE_SIZE, 5f);

                // 3D Item icon
                ctx.drawItem(ce.stack(), (int) (curX + 6f), (int) (y + 3f));

                // Cooldown progress overlay (dark sweep from bottom to top)
                float sweepH = (TILE_SIZE - 2f) * ce.progress();
                if (sweepH > 1f) {
                    Render2D.rect(ctx, curX + 1f, y + TILE_SIZE - 1f - sweepH, TILE_SIZE - 2f, sweepH, 4f, 0x77000000);
                }

                // Thin bottom progress indicator
                float fillW = (TILE_SIZE - 4f) * (1.0f - ce.progress());
                Render2D.rect(ctx, curX + 2f, y + TILE_SIZE - 2.5f, TILE_SIZE - 4f, 1.5f, 0.75f, 0x33000000);
                Render2D.rect(ctx, curX + 2f, y + TILE_SIZE - 2.5f, fillW, 1.5f, 0.75f, ce.color());

                // Countdown text (crisp numbers at bottom)
                Fonts.SEMIBOLD.drawCentered(ctx, ce.text(), curX + TILE_SIZE / 2.0f, y + 19.5f, 4.8f, 0xFFFFFFFF);

                curX += TILE_SIZE + TILE_GAP;
            }
        } else {
            // Apple Glass Bars (Список)
            if ("Неоновый контур".equals(st)) {
                HudDraw.glass(ctx, x, y, w, h, 6f);
                Render2D.outline(ctx, x, y, w, h, 6f, 1.2f, Theme.accent());
            } else if ("Компактный".equals(st)) {
                Render2D.rect(ctx, x, y, w, h, 4f, 0xDD0D111A);
                Render2D.outline(ctx, x, y, w, h, 4f, 0.8f, 0x22FFFFFF);
            } else {
                HudDraw.glass(ctx, x, y, w, h, 6f);
            }

            // Header
            float curY = y + 4f;
            Render2D.rect(ctx, x + PAD, curY + 2f, 3f, 7f, 1.5f, Theme.accent());
            Fonts.SEMIBOLD.draw(ctx, "Кулдауны", x + PAD + 6f, curY + 1f, SIZE + 0.4f, Theme.TEXT);
            curY += 13f;

            boolean usePbar = chm != null ? chm.showProgressBar.get() : true;

            for (CooldownEntry ce : entries) {
                // Item icon
                ctx.drawItem(ce.stack(), (int) (x + PAD), (int) (curY + 1f));

                // Item Name
                Fonts.SEMIBOLD.draw(ctx, ce.name(), x + PAD + 19f, curY + 4f, SIZE, Theme.TEXT);

                // Time text
                float txtW = Fonts.SEMIBOLD.width(ce.text(), SIZE);
                Fonts.SEMIBOLD.draw(ctx, ce.text(), x + w - PAD - txtW, curY + 4f, SIZE, ce.color());

                // Progress bar along bottom
                if (usePbar) {
                    float barW = w - PAD * 2f;
                    float fillW = Math.max(1f, barW * (1.0f - ce.progress()));
                    Render2D.rect(ctx, x + PAD, curY + 18.5f, barW, 1.6f, 0.8f, 0x25FFFFFF);
                    Render2D.rect(ctx, x + PAD, curY + 18.5f, fillW, 1.6f, 0.8f, ce.color());
                }
                curY += LINE_H;
            }
        }
    }
}