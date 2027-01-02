package com.tsfdl.cryptlibrary.api.spell.summon.large_beast.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 猛击聚晶（Goety 2.5.62.3）。实体注册后在 FMLCommonSetupEvent 使用本入口唯一的稳定 ID 登记。
 * 特殊表按首个原生落点决定整批。普通表逐只选种，同位置按命名空间、路径排序，未命中继续原判定。
 * 产物须继承 Summoned，工厂返回空或类型不符时跳过该只，不退费。
 * 通用名额与召回沿用 BearServant、Gnasher、HoglinServant 类别，噬咬鲨仍要求水下召回。
 */
public final class MaulingVariants {
    private MaulingVariants() {}

    public static void register(ResourceLocation id, MaulingPosition position, SummonVariant.Ordinary variant) {
        DirectSelection.MAULING.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        DirectSelection.MAULING.register(id, variant);
    }
}
