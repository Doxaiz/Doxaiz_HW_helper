package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.AuctionPriceModule;
import net.doxaiz.hwhelper.module.holyworld.CompassCooldownModule;
import net.doxaiz.hwhelper.module.holyworld.SpawnerTooltipModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Shadow @Nullable protected Slot focusedSlot;

    @ModifyArg(
            method = "drawForeground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)V", ordinal = 0),
            index = 1
    )
    private Text modifyAuctionForegroundTitle(Text original) {
        if (ModuleManager.AUCTION_PRICE.shouldFormat() && original != null) {
            String plain = original.getString();
            if (plain.contains("Аукцион") && !plain.contains("1 |❬|") && !plain.contains("1 |\u2758|")) {
                return AuctionPriceModule.appendAuctionTitle(original);
            }
        }
        return original;
    }

    @Inject(method = "drawSlot", at = @At("TAIL"))
    private void drawCustomSlotHighlights(DrawContext context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (slot == null) return;
        ItemStack stack = slot.getStack();
        if (stack == null || stack.isEmpty()) return;

        // 1. Spawner slot highlight
        if (stack.isOf(net.minecraft.item.Items.SPAWNER) && ModuleManager.SPAWNER_TOOLTIP.isHighlightEnabled()) {
            int color = SpawnerTooltipModule.getSlotHighlightColor(stack);
            if (color != 0) {
                context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color);
            }
        }

        // 2. Ready compass green highlight (1714683733 = 0x6633FF55)
        if (stack.isOf(net.minecraft.item.Items.COMPASS) && ModuleManager.COMPASS_COOLDOWN.isGreenHighlightEnabled()) {
            CompassCooldownModule.CooldownResult res = CompassCooldownModule.checkCooldown(stack);
            if (res.relevant() && !res.active()) {
                context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 1714683733);
            }
        }

        // 3. ItemHighlightModule (PvP items & HolyWorld spheres)
        net.doxaiz.hwhelper.module.render.ItemHighlightModule ihm = ModuleManager.ITEM_HIGHLIGHT;
        if (ihm != null && ihm.isEnabled()) {
            int c = ihm.getHighlightColor(stack);
            if (c != 0) {
                context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, c);
            }
            if (focusedSlot != null && focusedSlot.hasStack() && focusedSlot != slot) {
                ihm.renderMatchingHighlight(context, stack, focusedSlot.getStack(), slot.x, slot.y);
            }
        }

        // 4. ItemDurabilityOverlayModule (durability % and enchant count in containers)
        net.doxaiz.hwhelper.module.render.ItemDurabilityOverlayModule idom = ModuleManager.ITEM_DURABILITY_OVERLAY;
        if (idom != null && idom.isEnabled()) {
            idom.renderSlotOverlay(context, stack, slot.x, slot.y, true);
        }

        // 5. LockSlotModule (locked hotbar slot indicator)
        net.doxaiz.hwhelper.module.misc.LockSlotModule lsm = ModuleManager.LOCK_SLOT;
        if (lsm != null && lsm.isEnabled() && lsm.lockIcon.get()) {
            if (slot.inventory instanceof net.minecraft.entity.player.PlayerInventory) {
                int slotIndex = slot.getIndex();
                if (slotIndex >= 0 && slotIndex < 9 && lsm.isSlotLocked(slotIndex)) {
                    context.fill(slot.x, slot.y + 13, slot.x + 3, slot.y + 16, 0xCCFF4757);
                }
            }
        }
    }

    @Inject(method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$preventLockedSlotDrop(Slot slot, int slotId, int button, net.minecraft.screen.slot.SlotActionType actionType, CallbackInfo ci) {
        net.doxaiz.hwhelper.module.misc.LockSlotModule lsm = ModuleManager.LOCK_SLOT;
        if (lsm != null && lsm.isEnabled() && slot != null) {
            if (slot.inventory instanceof net.minecraft.entity.player.PlayerInventory) {
                int index = slot.getIndex();
                if (index >= 0 && index < 9 && lsm.isSlotLocked(index)) {
                    if (actionType == net.minecraft.screen.slot.SlotActionType.THROW) {
                        ci.cancel();
                        if (lsm.soundAlert.get()) {
                            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
                            if (mc.player != null) {
                                mc.player.playSound(net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
                                mc.player.sendMessage(net.minecraft.text.Text.literal("§c🔒 Слот " + (index + 1) + " защищен от выброса!"), true);
                            }
                        }
                    }
                }
            }
        }
    }
}
