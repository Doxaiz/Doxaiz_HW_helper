package net.doxaiz.hwhelper.module.holyworld;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;

public class SpawnerTooltipModule extends Module {

    public final net.doxaiz.hwhelper.module.setting.ModeSetting cardStyle = addSetting(
            new net.doxaiz.hwhelper.module.setting.ModeSetting("Стиль карточки",
                    "Apple Glass Карточка", "Компактный тултип", "Минимализм"));
    public final BooleanSetting showProfit = addSetting(new BooleanSetting("Оценка доходности (монет/час)", true));
    public final BooleanSetting cleanVanilla = addSetting(new BooleanSetting("Очищать ванильный мусор", true));
    public final BooleanSetting highlightSlots = addSetting(new BooleanSetting("Подсветка слотов", true));

    private static final Map<String, String> MOBS = new HashMap<>();
    private static final Map<String, String> ENCHANTS = new HashMap<>();
    private static final Map<String, String> SWORDS = new HashMap<>();
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    static {
        MOBS.put("zombie", "Зомби");
        MOBS.put("skeleton", "Скелет");
        MOBS.put("spider", "Паук");
        MOBS.put("cave_spider", "Пещерный паук");
        MOBS.put("blaze", "Ифрит");
        MOBS.put("creeper", "Крипер");
        MOBS.put("enderman", "Эндермен");
        MOBS.put("piglin", "Пиглин");
        MOBS.put("wither_skeleton", "Скелет-иссушитель");

        ENCHANTS.put("sharpness", "Острота");
        ENCHANTS.put("looting", "Добыча");
        ENCHANTS.put("unbreaking", "Прочность");
        ENCHANTS.put("fire_aspect", "Заговор огня");
        ENCHANTS.put("smite", "Небесная кара");
        ENCHANTS.put("bane_of_arthropods", "Бич членистоногих");
        ENCHANTS.put("mending", "Починка");

        SWORDS.put("netherite_sword", "Незеритовый меч");
        SWORDS.put("diamond_sword", "Алмазный меч");
        SWORDS.put("iron_sword", "Железный меч");
        SWORDS.put("golden_sword", "Золотой меч");
        SWORDS.put("stone_sword", "Каменный меч");
        SWORDS.put("wooden_sword", "Деревянный меч");
    }

    public SpawnerTooltipModule() {
        super("Показ ЗСП", "[Аукцион HolyWorld] Показывает детальную информацию о Зачарованных Спавнерах (ЗСП) на аукционе: меч, чары, счетчик мобов и подсветка слотов.", Category.HOLYWORLD, true);
    }

    public boolean isHighlightEnabled() {
        return isEnabled() && highlightSlots.get();
    }

    public record SpawnerInfo(String swordName, boolean broken, List<EnchantInfo> enchants, long kills, long totalKills, String mob, Integer eggs) {
    }

    public record EnchantInfo(String name, int level, boolean farmer) {
    }

    public static SpawnerInfo parseSpawner(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) return null;
        NbtCompound nbt = custom.copyNbt();
        if (!nbt.contains("gs_marker") && !nbt.contains("gs_mob_type")) {
            return null;
        }

        String mob = nbt.getString("gs_mob_type").orElse(null);
        Integer eggs = nbt.getInt("gs_total_eggs").orElse(null);
        long totalKills = nbt.getLong("gs_kills_total", 0L);
        long remaining = nbt.getLong("gs_kills_remaining", 0L);
        long killed = totalKills > remaining ? totalKills - remaining : 0L;

        String rawSword = nbt.getString("gs_sword_item").orElse(null);
        String swordName = null;
        boolean broken = false;
        List<EnchantInfo> enchants = new ArrayList<>();

        if (rawSword != null && !rawSword.trim().isEmpty()) {
            try {
                JsonElement elem = JsonParser.parseString(rawSword);
                if (elem.isJsonObject()) {
                    JsonObject obj = elem.getAsJsonObject();
                    if (obj.has("name")) swordName = obj.get("name").getAsString();
                    else if (obj.has("type")) swordName = SWORDS.getOrDefault(obj.get("type").getAsString(), obj.get("type").getAsString());
                    if (obj.has("enchants") && obj.get("enchants").isJsonObject()) {
                        JsonObject enchObj = obj.getAsJsonObject("enchants");
                        for (Map.Entry<String, JsonElement> e : enchObj.entrySet()) {
                            String enchKey = e.getKey();
                            int lvl = e.getValue().getAsInt();
                            boolean isFarmer = enchKey.toLowerCase(Locale.ROOT).contains("looting") || enchKey.toLowerCase(Locale.ROOT).contains("farmer");
                            String translated = ENCHANTS.getOrDefault(enchKey, enchKey);
                            enchants.add(new EnchantInfo(translated, lvl, isFarmer));
                        }
                    }
                } else {
                    broken = true;
                }
            } catch (Exception e) {
                broken = true;
            }
        }

        return new SpawnerInfo(swordName, broken, enchants, killed, totalKills, mob, eggs);
    }

    private static final int CACHE_SIZE = 256;
    private static final Map<String, Integer> HIGHLIGHT_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, Integer>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
                    return size() > CACHE_SIZE;
                }
            }
    );

    public static List<Text> buildTooltip(SpawnerInfo info) {
        List<Text> lines = new ArrayList<>();
        if (info == null) return lines;

        lines.add(Text.literal("                                ").fillStyle(Style.EMPTY.withColor(0x555555).withStrikethrough(true)));
        lines.add(Text.literal("⚙ Данные спавнера").fillStyle(Style.EMPTY.withColor(0x55FFFF).withBold(true)));

        if (info.broken) {
            lines.add(Text.empty());
            lines.add(Text.literal("Ошибка чтения данных меча").fillStyle(Style.EMPTY.withColor(0xFF5555)));
        } else if (info.swordName != null) {
            lines.add(Text.empty());
            MutableText swordLine = Text.literal("⚔ Меч: ").fillStyle(Style.EMPTY.withColor(0x555555));
            swordLine.append(Text.literal(info.swordName).fillStyle(Style.EMPTY.withColor(0x55FFFF)));
            lines.add(swordLine);

            if (!info.enchants.isEmpty()) {
                lines.add(Text.literal("  Чары:").fillStyle(Style.EMPTY.withColor(0xAAAAAA)));
                for (EnchantInfo ench : info.enchants) {
                    int nameColor = ench.farmer ? 0x55FF55 : 0xD580FF;
                    String roman = (ench.level >= 1 && ench.level < ROMAN.length) ? ROMAN[ench.level] : String.valueOf(ench.level);
                    MutableText eLine = Text.literal("   • ").fillStyle(Style.EMPTY.withColor(0x555555));
                    eLine.append(Text.literal(ench.name).fillStyle(Style.EMPTY.withColor(nameColor)));
                    eLine.append(Text.literal(" " + roman).fillStyle(Style.EMPTY.withColor(0xB266FF)));
                    lines.add(eLine);
                }
            }
        }

        if (info.totalKills > 0) {
            double pct = (double) info.kills / (double) info.totalKills * 100.0;
            String stat = String.format(Locale.US, "%,d / %,d  (%.1f%%)", info.kills, info.totalKills, pct);
            lines.add(Text.empty());
            lines.add(Text.literal("▍ Убито мобов: ").fillStyle(Style.EMPTY.withColor(0xAAAAAA))
                    .append(Text.literal(stat).fillStyle(Style.EMPTY.withColor(0xFFA826))));
        }

        if (info.mob != null) {
            String mobName = MOBS.getOrDefault(info.mob, info.mob);
            lines.add(Text.literal("▍ Тип моба: ").fillStyle(Style.EMPTY.withColor(0xAAAAAA))
                    .append(Text.literal(mobName).fillStyle(Style.EMPTY.withColor(0xFFA826))));
        }

        if (info.eggs != null) {
            lines.add(Text.literal("▍ Вставлено яиц: ").fillStyle(Style.EMPTY.withColor(0xAAAAAA))
                    .append(Text.literal(String.valueOf(info.eggs)).fillStyle(Style.EMPTY.withColor(0xFFA826))));
        }

        lines.add(Text.literal("                                ").fillStyle(Style.EMPTY.withColor(0x555555).withStrikethrough(true)));
        return lines;
    }

    public static int getSlotHighlightColor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) return 0;
        NbtCompound nbt = custom.copyNbt();
        if (!nbt.contains("gs_marker") || !nbt.contains("gs_sword_item")) {
            return 0;
        }

        String rawJson = nbt.getString("gs_sword_item", "");
        if (rawJson.trim().isEmpty()) return 0;

        Integer cached = HIGHLIGHT_CACHE.get(rawJson);
        if (cached != null) return cached;

        int color = computeHighlight(rawJson);
        HIGHLIGHT_CACHE.put(rawJson, color);
        return color;
    }

    private static int computeHighlight(String rawJson) {
        try {
            JsonElement elem = JsonParser.parseString(rawJson);
            if (!elem.isJsonObject()) return 0x66FF3333;
            JsonObject obj = elem.getAsJsonObject();
            if (obj.has("enchants") && obj.get("enchants").isJsonObject()) {
                JsonObject enchants = obj.getAsJsonObject("enchants");
                for (String key : enchants.keySet()) {
                    String lower = key.toLowerCase(Locale.ROOT);
                    if (lower.contains("looting") || lower.contains("farmer") || lower.contains("добыча")) {
                        return 1714683733; // 0x6633FF55 Green
                    }
                }
            }
            return 0x66FF3333; // Red
        } catch (Exception e) {
            return 0x66FF3333;
        }
    }
}
