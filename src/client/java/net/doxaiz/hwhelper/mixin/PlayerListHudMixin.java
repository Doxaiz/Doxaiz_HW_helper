package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.ModuleManager;
import net.doxaiz.hwhelper.module.client.StreamerModeModule;
import net.doxaiz.hwhelper.module.hud.TabPingModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void svintus$formatPlayerName(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (entry == null || entry.getProfile() == null) return;

        Text original = cir.getReturnValue();
        String name = entry.getProfile().name();
        if (name == null) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        MutableText result = Text.empty();

        // 1. Имя игрока (с учетом StreamerMode)
        Text nameText = original != null ? original : Text.literal(name);
        StreamerModeModule sm = ModuleManager.get(StreamerModeModule.class);
        if (sm != null && sm.isEnabled()) {
            nameText = Text.literal(sm.replaceName(nameText.getString()));
        }

        result.append(nameText);

        // 3. Пинг в Tab (TabPingModule)
        TabPingModule tpm = ModuleManager.get(TabPingModule.class);
        if (tpm != null && tpm.isEnabled() && tpm.showNumber.get()) {
            int latency = entry.getLatency();
            String fmt = tpm.format.get();
            String text;
            if (fmt.contains("Компактный")) {
                text = " [" + latency + "ms]";
            } else if (fmt.contains("Минимал")) {
                text = " " + latency;
            } else {
                text = " " + latency + " ms";
            }

            // Dynamic traffic light always based on latency:
            // < 60 ms: Green
            // 60 - 149 ms: Yellow
            // 150 - 299 ms: Gold / Orange
            // 300 - 699 ms: Red
            // 700+ / 1000+ ms: Dark Red
            Formatting f;
            if (latency < 60) {
                f = Formatting.GREEN;
            } else if (latency < 150) {
                f = Formatting.YELLOW;
            } else if (latency < 300) {
                f = Formatting.GOLD;
            } else if (latency < 700) {
                f = Formatting.RED;
            } else {
                f = Formatting.DARK_RED;
            }
            MutableText pingText = Text.literal(text).styled(s -> s.withColor(f));
            result.append(pingText);
        }

        cir.setReturnValue(result);
    }

    @Inject(method = "renderLatencyIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void svintus$hideLatencyBars(net.minecraft.client.gui.DrawContext context, int width, int x, int y, PlayerListEntry entry, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        TabPingModule tpm = ModuleManager.get(TabPingModule.class);
        if (tpm != null && tpm.isEnabled() && tpm.hideBars.get()) {
            ci.cancel();
        }
    }
}
