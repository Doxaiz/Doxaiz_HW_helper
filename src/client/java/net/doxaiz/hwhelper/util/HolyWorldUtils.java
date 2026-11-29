package net.doxaiz.hwhelper.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

public final class HolyWorldUtils {

    private HolyWorldUtils() {
    }

    public static boolean isHolyWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return false;
        ServerInfo entry = mc.getCurrentServerEntry();
        if (entry != null && entry.address != null) {
            String addr = entry.address.toLowerCase();
            if (addr.contains("holyworld") || addr.contains("hlw") || addr.contains("hw-")) {
                return true;
            }
        }
        if (mc.player != null && mc.player.networkHandler != null) {
            String brand = mc.player.networkHandler.getBrand();
            if (brand != null && brand.toLowerCase().contains("holyworld")) {
                return true;
            }
        }
        return false;
    }
}
