package com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.creeper.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.creeper.spell.CreeperSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 伏临聚晶（goetyawaken 26.12.1，Goety 2.5.62.3）。在 FMLCommonSetupEvent 使用本入口唯一的稳定 ID 登记。
 * 特殊候选决定整批。普通候选逐只按位置检查，同位置按命名空间、路径排序。未命中继续原判定。
 * 产物须继承 Summoned，召回仍按原法术类别判断。
 * 无效产物跳过该只，原法术此时已扣费。
 */
public final class CreeperVariants {
    private CreeperVariants() {}

    public static void register(ResourceLocation id, CreeperPosition position, SummonVariant.Ordinary variant) {
        CreeperSelection.ROUTE.rules().register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        CreeperSelection.ROUTE.rules().register(id, variant);
    }
}
