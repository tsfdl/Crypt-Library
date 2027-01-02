package com.tsfdl.cryptlibrary.api.spell.summon.slime.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 黏泞聚晶（Goety 2.5.62.3）。在 FMLCommonSetupEvent 使用本入口唯一的稳定 ID 登记。
 * 特殊候选决定整批。普通候选逐只按位置检查，同位置按命名空间、路径排序。未命中继续原判定。
 * 特殊杖与环境序列互斥。产物须继承 SlimeServant，保留巫法的尺寸设置和召回。
 * 无效产物跳过该只，原法术此时已扣费。
 */
public final class SlimyVariants {
    private SlimyVariants() {}

    public static void register(ResourceLocation id, SlimyPosition position, SummonVariant.Ordinary variant) {
        DirectSelection.SLIMY.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        DirectSelection.SLIMY.register(id, variant);
    }
}
