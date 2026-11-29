package net.doxaiz.hwhelper.module.hud;

import net.doxaiz.hwhelper.gui.Theme;
import net.doxaiz.hwhelper.module.Category;
import net.doxaiz.hwhelper.module.Module;
import net.doxaiz.hwhelper.module.setting.BooleanSetting;
import net.doxaiz.hwhelper.module.setting.ModeSetting;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;

public class AppleSkinModule extends Module {

    public final ModeSetting displayStyle = addSetting(new ModeSetting("Стиль отображения",
            "Классический AppleSkin", "Неоновые акценты", "Минималистичный"));
    public final BooleanSetting foodTooltip = addSetting(new BooleanSetting("Подсказка еды", true));
    public final BooleanSetting healthPreview = addSetting(new BooleanSetting("Мигание здоровья", true));
    public final BooleanSetting hungerPreview = addSetting(new BooleanSetting("Превью сытости", true));
    public final BooleanSetting saturationOverlay = addSetting(new BooleanSetting("Индикатор насыщения", true));

    public static final Identifier APPLESKIN_ICONS = Identifier.of("doxaiz_hw_helper", "textures/gui/appleskin_icons.png");
    private static final Identifier FOOD_FULL = Identifier.ofVanilla("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.ofVanilla("hud/food_half");
    private static final Identifier FOOD_FULL_HUNGER = Identifier.ofVanilla("hud/food_full_hunger");
    private static final Identifier FOOD_HALF_HUNGER = Identifier.ofVanilla("hud/food_half_hunger");

    public AppleSkinModule() {
        super("Показ насыщения", "Отображает подсказки еды, золотой контур насыщения в стиле AppleSkin и плавную индикацию здоровья при удержании еды.", Category.HUD, true);
    }

    public static boolean isFood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.contains(DataComponentTypes.FOOD);
    }

    public static ItemStack getHeldFood(PlayerEntity player) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack main = player.getMainHandStack();
        if (isFood(main)) return main;
        ItemStack off = player.getOffHandStack();
        if (isFood(off)) return off;
        return ItemStack.EMPTY;
    }

    public static float getEstimatedHealth(PlayerEntity player, ItemStack foodStack) {
        if (!isFood(foodStack) || player == null) return 0f;
        FoodComponent food = foodStack.get(DataComponentTypes.FOOD);
        if (food == null) return 0f;

        HungerManager hunger = player.getHungerManager();
        if (hunger == null) return 0f;

        float healed = 0f;

        // 1. Check for Regeneration effect from food (e.g. Golden Apples, Stews)
        int regenDuration = 0;
        int regenAmp = 0;
        if (foodStack.isOf(net.minecraft.item.Items.GOLDEN_APPLE)) {
            regenDuration = 100;
            regenAmp = 1;
        } else if (foodStack.isOf(net.minecraft.item.Items.ENCHANTED_GOLDEN_APPLE)) {
            regenDuration = 600;
            regenAmp = 1;
        }

        if (regenDuration > 0) {
            int ticksPerHeal = Math.max(1, 50 >> regenAmp);
            healed += (float) Math.floor((double) regenDuration / ticksPerHeal);
        }

        // 2. Natural health regeneration from saturation & hunger
        int currentFood = hunger.getFoodLevel();
        float currentSat = hunger.getSaturationLevel();
        int newFood = Math.min(20, currentFood + food.nutrition());
        float newSat = Math.min((float) newFood, currentSat + food.saturation());

        if (newFood >= 18) {
            float simSat = newSat;
            int simFood = newFood;
            float maxHeal = player.getMaxHealth() - player.getHealth();

            while (simFood >= 18 && healed < maxHeal) {
                if (simFood >= 20 && simSat > 0f) {
                    float satCost = Math.min(simSat, 6.0f);
                    healed += satCost / 6.0f;
                    simSat -= satCost;
                } else if (simFood >= 18) {
                    if (simSat > 0f) {
                        float satCost = Math.min(simSat, 1.5f);
                        simSat -= satCost;
                    } else {
                        simFood -= 1;
                    }
                    healed += 1.0f;
                } else {
                    break;
                }
            }
        }

        return healed;
    }

    public void renderHealthOverlay(DrawContext context, PlayerEntity player, int x, int y, int lines, int regeneratingHeartIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking) {
        if (!isEnabled() || !healthPreview.get() || player == null) return;
        ItemStack held = getHeldFood(player);
        if (held.isEmpty()) return;

        float estimated = getEstimatedHealth(player, held);
        if (estimated <= 0.05f) return;

        float currentHp = (float) health;
        float modifiedHealth = Math.min(maxHealth, currentHp + estimated);
        if (modifiedHealth <= currentHp) return;

        float cycle = (System.currentTimeMillis() % 1200L) / 1200.0f;
        float breath = (float) Math.pow(Math.sin(cycle * Math.PI), 2.0);
        float flash = 0.32f + 0.68f * breath;
        int alphaInt = Math.clamp((int) (flash * 255.0f), 25, 255);

        String style = displayStyle.get();
        int tint = "Неоновые акценты".equals(style) ? ((alphaInt << 24) | (Theme.accent() & 0x00FFFFFF)) : ((alphaInt << 24) | 0x00FFFFFF);

        boolean isHardcore = player.getEntityWorld() != null && player.getEntityWorld().getLevelProperties().isHardcore();

        int startHeart = (int) Math.max(0, Math.ceil(currentHp / 2.0f));
        int endHeart = (int) Math.max(0, Math.ceil(modifiedHealth / 2.0f));
        int ceilModified = (int) Math.ceil(modifiedHealth);

        for (int i = startHeart; i < endHeart; i++) {
            int col = i % 10;
            int row = i / 10;
            int hx = x + col * 8;
            int hy = y - row * lines;

            boolean isHalf = (i * 2 + 1 == ceilModified);
            Identifier sprite;
            if (isHardcore) {
                sprite = isHalf ? Identifier.ofVanilla("hud/heart/hardcore_half_blinking") : Identifier.ofVanilla("hud/heart/hardcore_full_blinking");
            } else {
                sprite = isHalf ? Identifier.ofVanilla("hud/heart/half_blinking") : Identifier.ofVanilla("hud/heart/full_blinking");
            }

            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, sprite, hx, hy, 9, 9, tint);
        }
    }

    public void renderFoodOverlay(DrawContext context, PlayerEntity player, int top, int right) {
        if (!isEnabled() || player == null) return;
        HungerManager hunger = player.getHungerManager();
        if (hunger == null) return;

        float sat = hunger.getSaturationLevel();

        // 1. Current saturation outline (authentic AppleSkin style using icons.png)
        if (saturationOverlay.get() && sat > 0f) {
            int maxShank = (int) Math.ceil(sat / 2.0f);
            for (int i = 0; i < Math.min(10, maxShank); i++) {
                int sx = right - i * 8 - 9;
                float rem = (sat / 2.0f) - i;
                float u;
                if (rem >= 1.0f) {
                    u = 27f;
                } else if (rem > 0.5f) {
                    u = 18f;
                } else if (rem > 0.25f) {
                    u = 9f;
                } else if (rem > 0f) {
                    u = 0f;
                } else {
                    continue;
                }
                context.drawTexture(RenderPipelines.GUI_TEXTURED, APPLESKIN_ICONS, sx, top, u, 0f, 9, 9, 256, 256);
            }
        }

        // 2. Food preview (ghost hunger and ghost saturation when holding food)
        if (hungerPreview.get()) {
            ItemStack held = getHeldFood(player);
            if (!held.isEmpty()) {
                FoodComponent food = held.get(DataComponentTypes.FOOD);
                if (food != null) {
                    int currentFood = hunger.getFoodLevel();
                    int newFood = Math.min(20, currentFood + food.nutrition());
                    float newSat = Math.min((float) newFood, sat + food.saturation());

                    float cycle = (System.currentTimeMillis() % 1200L) / 1200.0f;
                    float breath = (float) Math.pow(Math.sin(cycle * Math.PI), 2.0);
                    float flash = 0.32f + 0.68f * breath;
                    int alphaInt = Math.clamp((int) (flash * 255.0f), 25, 255);

                    String style = displayStyle.get();
                    int tint = "Неоновые акценты".equals(style) ? ((alphaInt << 24) | (Theme.accent() & 0x00FFFFFF)) : ((alphaInt << 24) | 0x00FFFFFF);

                    boolean hasHungerEffect = player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.HUNGER);

                    // Ghost hunger shanks
                    if (newFood > currentFood) {
                        int startBar = currentFood / 2;
                        int endBar = (int) Math.ceil(newFood / 2.0);
                        for (int i = startBar; i < Math.min(10, endBar); i++) {
                            int fx = right - i * 8 - 9;
                            boolean half = (i * 2 + 1 == newFood);
                            Identifier sprite;
                            if (hasHungerEffect) {
                                sprite = half ? FOOD_HALF_HUNGER : FOOD_FULL_HUNGER;
                            } else {
                                sprite = half ? FOOD_HALF : FOOD_FULL;
                            }
                            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, sprite, fx, top, 9, 9, tint);
                        }
                    }

                    // Ghost saturation outline
                    if (saturationOverlay.get() && newSat > sat) {
                        int startShank = (int) Math.max(0, Math.floor(sat / 2.0f));
                        int endShank = (int) Math.min(10, Math.ceil(newSat / 2.0f));
                        for (int i = startShank; i < endShank; i++) {
                            int sx = right - i * 8 - 9;
                            float rem = (newSat / 2.0f) - i;
                            float u;
                            if (rem >= 1.0f) {
                                u = 27f;
                            } else if (rem > 0.5f) {
                                u = 18f;
                            } else if (rem > 0.25f) {
                                u = 9f;
                            } else if (rem > 0f) {
                                u = 0f;
                            } else {
                                continue;
                            }
                            context.drawTexture(RenderPipelines.GUI_TEXTURED, APPLESKIN_ICONS, sx, top, u, 0f, 9, 9, 256, 256, tint);
                        }
                    }
                }
            }
        }
    }

    public static Text getFoodStatsText(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        if (food == null) return null;

        int hunger = food.nutrition();
        float saturation = food.saturation();

        MutableText text = Text.literal("🍗 +").fillStyle(Style.EMPTY.withColor(0xFF9F43));
        text.append(Text.literal(String.valueOf(hunger)).fillStyle(Style.EMPTY.withColor(0xFFD572)));
        text.append(Text.literal("  ⚡ +").fillStyle(Style.EMPTY.withColor(0xEEAA00)));
        text.append(Text.literal(String.format(Locale.US, "%.1f", saturation)).fillStyle(Style.EMPTY.withColor(0xFFEAA7)));

        if (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
            text.append(Text.literal("  ❤ +Heal").fillStyle(Style.EMPTY.withColor(0xFFFF5252)));
        }
        return text;
    }
}
