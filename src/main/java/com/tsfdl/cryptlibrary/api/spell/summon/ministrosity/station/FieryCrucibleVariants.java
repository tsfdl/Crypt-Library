package com.tsfdl.cryptlibrary.api.spell.summon.ministrosity.station;

import com.Polarice3.Goety.common.entities.ally.golem.StoneMinistrosity;
import com.tsfdl.cryptlibrary.common.spell.summon.ministrosity.station.FieryCrucibleSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * 烈焰坩埚（Goety 2.5.62.3）。在 FMLCommonSetupEvent 以本入口唯一的稳定 ID 登记材料与产物。
 * 原生材料优先级由插入位置决定，同位置按命名空间、路径排序，无匹配时保留巫法结果。
 * 材料条件同时用于准入与选种，可能在双端多次执行。只读物品，不能消耗材料或使用随机数。
 * 失效保护仅检查当前启用的库产物。尚在队列中的失效类型读档时仍按巫法回退为石料小兽。
 */
public final class FieryCrucibleVariants {
    private FieryCrucibleVariants() {}

    public static void register(ResourceLocation id, FieryCruciblePosition position,
                                EntityType<? extends StoneMinistrosity> type, Predicate<ItemStack> material) {
        FieryCrucibleSelection.MATERIALS.register(id, position, type, material);
    }
}
