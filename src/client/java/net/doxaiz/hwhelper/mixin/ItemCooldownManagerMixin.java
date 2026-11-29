package net.doxaiz.hwhelper.mixin;

import net.doxaiz.hwhelper.util.ICooldownTracker;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Map;

@Mixin(ItemCooldownManager.class)
public abstract class ItemCooldownManagerMixin implements ICooldownTracker {

    @Shadow private int tick;
    @Shadow @Final private Map<Identifier, ?> entries;
    @Shadow public abstract Identifier getGroup(ItemStack stack);

    @Override
    public float hwhelper$getRemainingSeconds(ItemStack stack) {
        if (entries == null || stack == null) return 0.0f;
        Identifier id = getGroup(stack);
        Object raw = entries.get(id);
        if (raw instanceof ItemCooldownEntryAccessor entry) {
            if (entry.getEndTick() > this.tick) {
                return (entry.getEndTick() - this.tick) / 20.0f;
            }
        }
        return 0.0f;
    }
}
