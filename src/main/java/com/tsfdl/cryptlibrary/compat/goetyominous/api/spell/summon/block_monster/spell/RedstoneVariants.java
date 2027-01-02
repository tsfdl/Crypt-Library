package com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.block_monster.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.block_monster.spell.RedstoneSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 红石聚晶（goetyominous 3.1.4，Goety 2.5.62.3）。在 FMLCommonSetupEvent 使用本入口唯一的稳定 ID 登记。
 * 特殊候选决定整批。普通候选逐只按位置检查，同位置按命名空间、路径排序。未命中继续原判定。
 * 产物须继承 Summoned，召回仍按原法术类别判断。
 * 无效产物跳过该只，原法术此时已扣费。
 */
public final class RedstoneVariants {
    private RedstoneVariants() {}

    public static void register(ResourceLocation id, RedstonePosition position, SummonVariant.Ordinary variant) {
        RedstoneSelection.ROUTE.rules().register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        RedstoneSelection.ROUTE.rules().register(id, variant);
    }
}
