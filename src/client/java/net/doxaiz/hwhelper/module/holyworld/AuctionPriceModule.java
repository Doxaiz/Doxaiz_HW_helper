package net.doxaiz.hwhelper.module.holyworld;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.util.HolyWorldUtils;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AuctionPriceModule extends Module {

    private static final String ENDPOINT = "https://api.holyworld.me/v1/coins-trades?limit=30";
    private static final Pattern PATTERN = Pattern.compile("([\\d][\\d.,\\s]*)\\D*\\u00a4");
    private static final int GOLD_COLOR = 0xEFE260;
    private static final int DIM_COLOR = 0xBEC9C0;

    public final net.doxaiz.hwhelper.module.setting.ModeSetting displayStyle = addSetting(
            new net.doxaiz.hwhelper.module.setting.ModeSetting("Стиль отображения",
                    "Золотой бейдж (🪙 1.5k)", "Компактный (1.5k HC)", "Классический"));
    public final BooleanSetting highlightBargains = addSetting(new BooleanSetting("Подсветка выгодных цен", true));
    private final BooleanSetting onlyHolyWorld = addSetting(new BooleanSetting("Только на HolyWorld", true));

    private static long currentRate = 100_000L;
    private static ScheduledExecutorService executor;

    public AuctionPriceModule() {
        super("Цена в коинах", "Конвертирует стоимость лотов на аукционе в коины по текущему биржевому курсу HolyWorld.", Category.HOLYWORLD, true);
        startRateFetcher();
    }

    private static void startRateFetcher() {
        if (executor != null && !executor.isShutdown()) return;
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "hwhelper-auction-rate");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(AuctionPriceModule::fetchRate, 0L, 60L, TimeUnit.SECONDS);
    }

    private static void fetchRate() {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create(ENDPOINT).toURL().openConnection();
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }
            JsonArray trades = JsonParser.parseString(body.toString()).getAsJsonArray();
            List<Long> rates = new ArrayList<>();
            for (int i = 0; i < trades.size(); i++) {
                rates.add(trades.get(i).getAsJsonObject().get("rate").getAsLong());
            }
            if (!rates.isEmpty()) {
                rates.sort(Comparator.reverseOrder());
                long median = rates.get(rates.size() / 2);
                List<Long> filtered = rates.stream().filter(r -> (double) r <= (double) median * 1.5).toList();
                if (filtered.isEmpty()) filtered = rates;
                double avg = filtered.stream().mapToLong(Long::longValue).average().orElse(median);
                currentRate = (long) ((avg + 999.0) / 1000.0) * 1000L;
            }
        } catch (Exception ignored) {
        }
    }

    public boolean shouldFormat() {
        if (!isEnabled()) return false;
        if (onlyHolyWorld.get() && !HolyWorldUtils.isHolyWorld()) return false;
        return true;
    }

    public static String computeCoins(String line) {
        Matcher matcher = PATTERN.matcher(line);
        if (!matcher.find()) return null;
        String digits = matcher.group(1).replaceAll("[^\\d]", "");
        if (digits.isEmpty()) return null;
        long price;
        try {
            price = Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return null;
        }
        if (currentRate <= 0) return null;
        double coins = (double) price / (double) currentRate;
        double rounded = (double) Math.round(coins * 10.0) / 10.0;
        long whole = (long) rounded;
        long tenth = Math.round((rounded - (double) whole) * 10.0);
        String wholeFormatted = String.format(Locale.US, "%,d", whole);
        return tenth == 0L ? wholeFormatted : wholeFormatted + "." + tenth;
    }

    public static final net.minecraft.util.Identifier COIN_FONT = net.minecraft.util.Identifier.of("doxaiz_hw_helper", "coin");
    private static final StyleSpriteSource.Font COIN_FONT_SOURCE = new StyleSpriteSource.Font(COIN_FONT);

    public static Text createCoinSuffix(String amount) {
        MutableText suffix = Text.literal(" (").formatted(Formatting.GRAY);
        suffix.append(Text.literal(amount).fillStyle(Style.EMPTY.withColor(GOLD_COLOR)));
        suffix.append(Text.literal(" "));
        suffix.append(Text.literal("\uE001").setStyle(Style.EMPTY.withFont(COIN_FONT_SOURCE).withColor(0xFFFFFF)));
        suffix.append(Text.literal(")").formatted(Formatting.GRAY));
        return suffix;
    }

    public static long getCurrentRate() {
        return currentRate;
    }

    public static Text appendAuctionTitle(Text original) {
        String amount = compact(currentRate);
        MutableText suffix = Text.literal(" | " + amount + " \u2014 1 ").fillStyle(Style.EMPTY.withColor(0xFFE854));
        suffix.append(Text.literal("\uE001").setStyle(Style.EMPTY.withFont(COIN_FONT_SOURCE).withColor(0xFFFFFF)));
        return Text.empty().append(original).append(suffix);
    }

    private static String compact(long value) {
        if (value >= 1_000_000_000_000L) {
            return num((double) value / 1.0E12) + "T";
        }
        if (value >= 1_000_000_000L) {
            return num((double) value / 1.0E9) + "B";
        }
        if (value >= 1_000_000L) {
            return num((double) value / 1_000_000.0) + "M";
        }
        if (value >= 1_000L) {
            return num((double) value / 1_000.0) + "K";
        }
        return String.valueOf(value);
    }

    private static String num(double v) {
        if (v >= 100.0) return String.format(Locale.US, "%.0f", v);
        if (v >= 10.0) return String.format(Locale.US, "%.1f", v);
        return String.format(Locale.US, "%.2f", v);
    }
}
