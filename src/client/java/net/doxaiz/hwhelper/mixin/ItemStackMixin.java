package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.AuctionPriceModule;
import net.doxaiz.hwhelper.module.holyworld.CompassCooldownModule;
import net.doxaiz.hwhelper.module.holyworld.SpawnerTooltipModule;
import net.doxaiz.hwhelper.module.hud.AppleSkinModule;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "getTooltip", at = @At("RETURN"))
    private void appendHwHelperTooltips(Item.TooltipContext context, PlayerEntity player, TooltipType type, CallbackInfoReturnable<List<Text>> cir) {
        List<Text> lines = cir.getReturnValue();
        if (lines == null) return;
        ItemStack stack = (ItemStack) (Object) this;

        // 1. Auction Price in coins
        if (ModuleManager.AUCTION_PRICE.shouldFormat()) {
            for (int i = 0; i < lines.size(); i++) {
                Text line = lines.get(i);
                String str = line.getString();
                if (str.indexOf('¤') >= 0) {
                    String amount = AuctionPriceModule.computeCoins(str);
                    if (amount != null) {
                        Text suffix = AuctionPriceModule.createCoinSuffix(amount);
                        MutableText copy = Text.empty().append(line).append(suffix);
                        lines.set(i, copy);
                    }
                }
            }
        }

        // 2. Golden Spawner details (ЗСП)
        if (stack.isOf(net.minecraft.item.Items.SPAWNER) && ModuleManager.SPAWNER_TOOLTIP.isEnabled()) {
            SpawnerTooltipModule.SpawnerInfo spawner = SpawnerTooltipModule.parseSpawner(stack);
            if (spawner != null) {
                lines.addAll(SpawnerTooltipModule.buildTooltip(spawner));
            }
        }

        // 3. Compass cooldown
        if (stack.isOf(net.minecraft.item.Items.COMPASS) && ModuleManager.COMPASS_COOLDOWN.isEnabled()) {
            CompassCooldownModule.CooldownResult res = CompassCooldownModule.checkCooldown(stack);
            if (res.relevant()) {
                Text cdText = CompassCooldownModule.formatCooldownText(res);
                if (cdText != null && !lines.isEmpty()) {
                    Text first = lines.get(0);
                    lines.set(0, Text.empty().append(first).append(cdText));
                }
            }
        }

        // 4. AppleSkin food stats
        if (ModuleManager.APPLE_SKIN.isEnabled() && ModuleManager.APPLE_SKIN.foodTooltip.get()) {
            Text foodStats = AppleSkinModule.getFoodStatsText(stack);
            if (foodStats != null) {
                lines.add(foodStats);
            }
        }
    }
}
