package com.tsfdl.cryptlibrary.api.spell.summon.skeleton.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.UndeadSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 骨质聚晶（Goety 2.5.62.3）。在 FMLCommonSetupEvent 以本入口唯一的稳定 ID 登记。
 * 特殊表先于整批选择，同位置按命名空间、路径排序，未命中继续原判定。环境选种保留季节覆盖。
 * 产物须继承 AbstractSkeletonServant。无效产物跳过该只，不退费。通用名额和召回仍按原生类别识别。
 */
public final class SkeletonVariants {
    private SkeletonVariants() {}

    public static void register(ResourceLocation id, SkeletonPosition position, SummonVariant.Ordinary variant) {
        UndeadSelection.SKELETON.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        UndeadSelection.SKELETON.register(id, variant);
    }
}
