package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class InventoryWidget extends HudWidget {

    private static final float SLOT_SIZE = 17f;
    private static final float SLOT_GAP = 2f;
    private static final float PAD = 5f;
    private static final float HEADER_H = 12f;

    private final BooleanSetting showEmptySlots = option("Отображать сетку ячеек", true);

    public InventoryWidget() {
        super("inventory", "Инвентарь", 0.5f, 0.75f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.INVENTORY_HUD != null && ModuleManager.INVENTORY_HUD.isEnabled();
    }

    @Override
    public void setVisible(boolean visible) {
        if (ModuleManager.INVENTORY_HUD != null) ModuleManager.INVENTORY_HUD.setEnabled(visible);
    }

    @Override
    protected void layout(boolean editing) {
        w = PAD * 2f + 9 * SLOT_SIZE + 8 * SLOT_GAP;
        h = PAD * 2f + HEADER_H + 3 * SLOT_SIZE + 2 * SLOT_GAP;
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        net.doxaiz.hwhelper.module.hud.InventoryHudModule mod = ModuleManager.get(net.doxaiz.hwhelper.module.hud.InventoryHudModule.class);
        float alpha = mod != null ? mod.opacity.get() : 1.0f;
        float prev = Render2D.alpha();
        Render2D.setAlpha(prev * alpha);

        String st = mod != null ? mod.style.get() : "Apple Glass Matrix";
        String sDesign = mod != null ? mod.slotDesign.get() : "Скругленные ячейки (Apple R3)";

        if ("Неоновый контур".equals(st) || "Неон".equals(st)) {
            HudDraw.glass(ctx, x, y, w, h, 6f);
            Render2D.outline(ctx, x, y, w, h, 6f, 1.2f, Theme.accent());
        } else if ("Компактный".equals(st)) {
            Render2D.rect(ctx, x, y, w, h, 4f, 0xDD0D111A);
            Render2D.outline(ctx, x, y, w, h, 4f, 0.8f, 0x22FFFFFF);
        } else if ("Минимализм".equals(st)) {
            Render2D.rect(ctx, x, y, w, h, 3.5f, 0xB00B0D14);
        } else {
            // Apple Glass Matrix
            HudDraw.glass(ctx, x, y, w, h, 6f);
        }

        // Header
        Render2D.rect(ctx, x + PAD, y + 4f, 3f, 7f, 1.5f, Theme.accent());
        Fonts.SEMIBOLD.draw(ctx, "Инвентарь", x + PAD + 6f, y + 3f, 6.2f, Theme.TEXT);

        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerEntity player = mc.player;
        PlayerInventory inv = player != null ? player.getInventory() : null;

        float startY = y + PAD + HEADER_H;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                float slotX = x + PAD + col * (SLOT_SIZE + SLOT_GAP);
                float slotY = startY + row * (SLOT_SIZE + SLOT_GAP);

                boolean empty = mod != null ? mod.showEmptySlots.get() : showEmptySlots.get();

                // Slot background
                if (empty) {
                    if ("Стеклянные плитки".equals(sDesign)) {
                        Render2D.rect(ctx, slotX, slotY, SLOT_SIZE, SLOT_SIZE, 2.5f, 0x25000000);
                        Render2D.outline(ctx, slotX, slotY, SLOT_SIZE, SLOT_SIZE, 2.5f, 0.6f, 0x20FFFFFF);
                    } else if (!"Без сетки".equals(sDesign)) {
                        Render2D.rect(ctx, slotX, slotY, SLOT_SIZE, SLOT_SIZE, 3f, 0x18FFFFFF);
                    }
                }

                int slotIndex = 9 + row * 9 + col;
                ItemStack stack = ItemStack.EMPTY;

                if (inv != null && slotIndex < inv.size()) {
                    stack = inv.getStack(slotIndex);
                } else if (editing) {
                    if (row == 0 && col == 0) stack = Items.GOLDEN_APPLE.getDefaultStack();
                    else if (row == 0 && col == 1) stack = Items.ENDER_PEARL.getDefaultStack();
                    else if (row == 0 && col == 2) stack = Items.TOTEM_OF_UNDYING.getDefaultStack();
                }

                if (!stack.isEmpty()) {
                    int ix = Math.round(slotX + 0.5f);
                    int iy = Math.round(slotY + 0.5f);
                    ctx.drawItem(stack, ix, iy);
                    if (mod != null && !mod.showItemCounts.get()) {
                        ctx.drawStackOverlay(mc.textRenderer, stack, ix, iy, "");
                    } else {
                        ctx.drawStackOverlay(mc.textRenderer, stack, ix, iy);
                    }

                    if (mod != null && mod.showDurability.get() && stack.isDamageable()) {
                        HudDraw.durability(ctx, stack, slotX + 1.5f, slotY + SLOT_SIZE - 2.0f, SLOT_SIZE - 3.0f);
                    }
                }
            }
        }
        Render2D.setAlpha(prev);
    }
}