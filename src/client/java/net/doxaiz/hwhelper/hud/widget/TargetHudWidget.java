package net.doxaiz.hwhelper.hud.widget;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.hud.HudDraw;
import net.doxaiz.hwhelper.hud.HudWidget;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.render.Render2D;
import net.doxaiz.hwhelper.render.font.Fonts;
import net.doxaiz.hwhelper.render.icon.Icons;
import net.doxaiz.hwhelper.util.Anim;
import net.doxaiz.hwhelper.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import java.util.Locale;

public class TargetHudWidget extends HudWidget {

    private static final float W = 150f, HEAD = 30f, PAD = 7f;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final long LINGER = 1500L;

    private final BooleanSetting items = option("Предметы и броня", true);
    private final BooleanSetting distance = option("Дистанция", true);
    private final BooleanSetting combatStatus = option("Статус боя (Победа/Опасно)", true);

    private final Anim show = new Anim(0f, 10f);
    private final Anim health = new Anim(0f, 8f);
    private final Anim absorption = new Anim(0f, 8f);
    private final Anim hurt = new Anim(0f, 14f);
    private float ghostHpFraction = 1.0f;
    private LivingEntity target;
    private long lastSeen;

    private static LivingEntity lockedTarget;
    private static long lockedTime;

    public static void setAttackTarget(LivingEntity entity) {
        if (entity != null && entity.isAlive()) {
            lockedTarget = entity;
            lockedTime = System.currentTimeMillis();
        }
    }

    public TargetHudWidget() {
        super("target", "Таргет HUD", 0.5f, 0.66f);
    }

    @Override
    public boolean isVisible() {
        return ModuleManager.HUD.targetHud.get();
    }

    @Override
    public void setVisible(boolean v) {
        ModuleManager.HUD.targetHud.set(v);
    }

    private void updateTarget(boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        Entity looked = client.targetedEntity;
        long now = System.currentTimeMillis();

        if (lockedTarget != null && (now - lockedTime > 3500L || !lockedTarget.isAlive() || lockedTarget.isRemoved())) {
            lockedTarget = null;
        }

        LivingEntity candidate = (looked instanceof LivingEntity living && living.isAlive()) ? living : lockedTarget;

        if (candidate != null) {
            if (target != candidate) {
                float f = candidate.getHealth() / Math.max(1f, candidate.getMaxHealth());
                health.snap(f);
                ghostHpFraction = f;
                absorption.snap(0f);
            }
            target = candidate;
            lastSeen = now;
        }
        boolean alive = target != null && target.isAlive() && !target.isRemoved();
        boolean active = alive && (now - lastSeen < LINGER || (target == lockedTarget && now - lockedTime < 3500L));
        if (!active && editing && client.player != null) {
            if (target != client.player) {
                float f = client.player.getHealth() / Math.max(1f, client.player.getMaxHealth());
                health.snap(f);
                ghostHpFraction = f;
            }
            target = client.player;
            active = true;
        }
        show.to(active);
        if (!active && show.get() < 0.01f) target = null;
    }

    @Override
    protected boolean hasContent(boolean editing) {
        return target != null;
    }

    @Override
    protected void layout(boolean editing) {
        updateTarget(editing);
        w = W;
        h = PAD * 2f + HEAD;
    }

    @Override
    protected void draw(DrawContext ctx, boolean editing) {
        if (target == null) return;
        float a = Anim.easeOutCubic(show.get());
        if (a <= 0.01f) return;

        float prev = Render2D.alpha();
        Render2D.setAlpha(prev * a);
        float cx = x + w / 2f, cy = y + h / 2f, s = 0.92f + 0.08f * a;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-cx, -cy);

        HudDraw.glass(ctx, x, y, w, h, 8f);

        float hx = x + PAD, hy = y + PAD;
        float hurtT = hurt.to(target.hurtTime > 0).get();
        Render2D.shadow(ctx, hx, hy, HEAD, HEAD, 6f, 8f, Colors.lerp(Theme.accent(0.30f), 0x80FF3B3B, hurtT));
        Render2D.rect(ctx, hx, hy, HEAD, HEAD, 6f, 0x30000000);
        HudDraw.head(ctx, target, hx + 2f, hy + 2f, HEAD - 4f);
        if (hurtT > 0.01f) Render2D.rect(ctx, hx + 2f, hy + 2f, HEAD - 4f, HEAD - 4f, 2f, Colors.withAlpha(0xFFFF3030, 0.45f * hurtT));
        Render2D.outline(ctx, hx, hy, HEAD, HEAD, 6f, 0.8f, Theme.accent(0.5f));

        float tx = hx + HEAD + 7f, right = x + w - PAD, rowW = right - tx;
        String name = net.doxaiz.hwhelper.module.client.StreamerModeModule.filter(target.getName().getString());
        String dist = "";
        MinecraftClient client = MinecraftClient.getInstance();
        if (distance.get() && client.player != null && target != client.player) {
            dist = String.format(Locale.ROOT, "%.1fm", client.player.distanceTo(target));
        }

        // Combat Advantage / Status Badge
        String badge = "";
        int badgeCol = 0xFF2ED573;
        if (combatStatus.get() && client.player != null && target != client.player) {
            float myHp = client.player.getHealth() + client.player.getAbsorptionAmount();
            float targetTotalHp = target.getHealth() + target.getAbsorptionAmount();
            if (myHp > targetTotalHp + 3f) {
                badge = "Победа";
                badgeCol = 0xFF2ED573;
            } else if (targetTotalHp > myHp + 3f) {
                badge = "Опасно";
                badgeCol = 0xFFFF4757;
            } else {
                badge = "Равно";
                badgeCol = 0xFFFFA502;
            }
        }

        float extraW = 0f;
        if (!dist.isEmpty()) extraW += Fonts.REGULAR.width(dist, 5.6f) + 4f;
        if (!badge.isEmpty()) extraW += Fonts.SEMIBOLD.width(badge, 5.0f) + 10f;

        Fonts.SEMIBOLD.drawCentered(ctx, Fonts.SEMIBOLD.trim(name, 7.2f, rowW - extraW), tx, hy + 4.5f, 7.2f, Theme.TEXT);

        float rx = right;
        if (!dist.isEmpty()) {
            float dw = Fonts.REGULAR.width(dist, 5.6f);
            rx -= dw;
            Fonts.REGULAR.drawCentered(ctx, dist, rx, hy + 4.5f, 5.6f, Theme.TEXT_MUTE);
            rx -= 5f;
        }

        if (!badge.isEmpty()) {
            float bw = Fonts.SEMIBOLD.width(badge, 5.0f) + 6f;
            rx -= bw;
            Render2D.rect(ctx, rx, hy + 1f, bw, 8.5f, 2.5f, Colors.withAlpha(badgeCol, 0.20f));
            Render2D.outline(ctx, rx, hy + 1f, bw, 8.5f, 2.5f, 0.6f, Colors.withAlpha(badgeCol, 0.70f));
            Fonts.SEMIBOLD.drawCentered(ctx, badge, rx + 3f, hy + 4.7f, 5.0f, badgeCol);
        }

        float max = Math.max(1f, target.getMaxHealth());
        float targetHpFraction = Math.min(1f, target.getHealth() / max);
        float hp = health.to(targetHpFraction).get();
        if (ghostHpFraction > hp) {
            ghostHpFraction = Math.max(hp, ghostHpFraction - 0.012f);
        } else {
            ghostHpFraction = hp;
        }

        float abs = absorption.to(Math.min(1f, target.getAbsorptionAmount() / max)).get();
        float barY = hy + 11.5f, barH = 3.5f;
        float bw = rowW - 26f;
        Render2D.rect(ctx, tx, barY, bw, barH, barH / 2f, 0x30FFFFFF);

        // Ghost trailing damage bar
        if (ghostHpFraction > hp + 0.008f) {
            Render2D.rect(ctx, tx, barY, Math.max(barH, bw * ghostHpFraction), barH, barH / 2f, 0xCCFF3B3B);
        }

        if (hp > 0.001f) {
            Render2D.shadow(ctx, tx, barY, bw * hp, barH, barH / 2f, 5f, Theme.accent(0.35f));
            Render2D.gradientH(ctx, tx, barY, Math.max(barH, bw * hp), barH, barH / 2f, Theme.accent2(), Theme.accent());
        }
        if (abs > 0.001f) Render2D.rect(ctx, tx, barY, Math.max(barH, bw * abs), barH, barH / 2f, 0xD0F5C542);
        String hpText = String.format(Locale.ROOT, "%.1f", target.getHealth() + target.getAbsorptionAmount());
        Icons.get("heart").drawCentered(ctx, right - 22f, barY + barH / 2f, 6f, 0xFFFF5A6A);
        Fonts.SEMIBOLD.drawCentered(ctx, hpText, right - 17.5f, barY + barH / 2f, 5.8f, Theme.TEXT);

        if (items.get()) {
            float iy = hy + 18f, size = 10f, step = 13f;
            float ix = tx;
            ix = slot(ctx, target.getMainHandStack(), ix, iy, size) + step;
            ix = slot(ctx, target.getOffHandStack(), ix, iy, size) + step + 3f;
            for (EquipmentSlot slot : ARMOR) {
                ix = slot(ctx, target.getEquippedStack(slot), ix, iy, size) + step;
            }
        }

        ctx.getMatrices().popMatrix();
        Render2D.setAlpha(prev);
    }

    private static float slot(DrawContext ctx, ItemStack stack, float x, float y, float size) {
        Render2D.rect(ctx, x - 1f, y - 1f, size + 2f, size + 2f, 2.5f, 0x14FFFFFF);
        HudDraw.item(ctx, stack, x, y, size);
        HudDraw.durability(ctx, stack, x, y + size + 1.2f, size);
        return x;
    }
}
