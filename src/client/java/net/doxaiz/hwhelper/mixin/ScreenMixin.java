package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.holyworld.AuctionPriceModule;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "init", at = @At("TAIL"))
    private void appendAuctionTitle(CallbackInfo ci) {
        if (!ModuleManager.AUCTION_PRICE.shouldFormat()) return;

        ScreenTitleAccessor accessor = (ScreenTitleAccessor) (Object) this;
        Text title = accessor.hwhelper$getTitle();
        if (title != null) {
            String plain = title.getString();
            if (plain.contains("Аукцион") && !plain.contains("1 |❬|") && !plain.contains("1 |\u2758|")) {
                accessor.hwhelper$setTitle(AuctionPriceModule.appendAuctionTitle(title));
            }
        }
    }
}
