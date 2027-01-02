package com.tsfdl.cryptlibrary.common.spell.summon.ministrosity.station;

import com.tsfdl.cryptlibrary.api.spell.summon.ministrosity.station.FieryCruciblePosition;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.VariantTypeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** 准入与队列选种共用材料表。训练中的当前产物仍由巫法保护。 */
public final class FieryCrucibleSelection {
    private FieryCrucibleSelection() {}

    public static final VariantTypeRegistry<FieryCruciblePosition, ItemStack> MATERIALS = new VariantTypeRegistry<>();
    private static final FieryCruciblePosition[] ORDER = FieryCruciblePosition.values();

    public static EntityType<?> match(FieryCruciblePosition position, ItemStack stack) {
        return stack.isEmpty() ? null : MATERIALS.match(position, stack);
    }

    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || MATERIALS.isEmpty()) return false;
        for (var position : ORDER) if (MATERIALS.match(position, stack) != null) return true;
        return false;
    }
}
