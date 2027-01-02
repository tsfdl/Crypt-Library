package com.tsfdl.cryptlibrary.api.spell.summon.small_beast.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 狩猎聚晶变种。实体注册后在 FMLCommonSetupEvent 阶段登记，产物须继承巫法 Summoned。
 * 同一入口的 ID 必须唯一，同位置按命名空间、路径依次匹配。未命中时沿用巫法选择。
 * 通用名额与召回只认原生狩猎类别，独立实体不会自动加入该类别。特殊上限按实体类型统计。
 * 实体工厂返回空或类型不符会跳过该只，原生此时已完成扣费。接点按 Goety 2.5.62.3 核对。
 */
public final class HuntingVariants {
    private HuntingVariants() {}

    public static void register(ResourceLocation id, HuntingPosition position, SummonVariant.Ordinary variant) {
        DirectSelection.HUNTING.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        DirectSelection.HUNTING.register(id, variant);
    }
}
