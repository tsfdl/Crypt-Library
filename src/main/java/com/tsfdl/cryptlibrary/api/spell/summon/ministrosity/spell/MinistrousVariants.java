package com.tsfdl.cryptlibrary.api.spell.summon.ministrosity.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 小兽聚晶（Goety 2.5.62.3）。在 FMLCommonSetupEvent 使用本入口唯一的稳定 ID 登记。
 * 特殊候选决定整批。普通候选逐只按位置检查，同位置按命名空间、路径排序。未命中继续原判定。
 * 选种时尚未计算落点，getSelectionPos() 返回 null。原生名额和召回按 StoneMinistrosity 识别，产物须继承 Summoned。
 * 无效产物跳过该只，原法术此时已扣费。
 */
public final class MinistrousVariants {
    private MinistrousVariants() {}

    public static void register(ResourceLocation id, MinistrousPosition position, SummonVariant.Ordinary variant) {
        DirectSelection.MINISTROUS.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        DirectSelection.MINISTROUS.register(id, variant);
    }
}
