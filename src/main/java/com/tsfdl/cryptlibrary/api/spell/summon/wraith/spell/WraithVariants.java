package com.tsfdl.cryptlibrary.api.spell.summon.wraith.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.UndeadSelection;
import net.minecraft.resources.ResourceLocation;

/**
 * 骇人聚晶（Goety 2.5.62.3）。在 FMLCommonSetupEvent 用本入口唯一的稳定 ID 登记。
 * 特殊表决定整批，普通表逐只插入。同位置按命名空间、路径排序，未命中继续原生判断。
 * 选种坐标为施法者所在格，生成位置由原法术根据实际产物计算。产物须继承 AbstractWraith。
 * 无效产物跳过该只，不退费。召回沿用原生幽灵类别。
 */
public final class WraithVariants {
    private WraithVariants() {}

    public static void register(ResourceLocation id, WraithPosition position, SummonVariant.Ordinary variant) {
        UndeadSelection.WRAITH.register(id, position, variant);
    }

    public static void register(ResourceLocation id, SummonVariant.Special variant) {
        UndeadSelection.WRAITH.register(id, variant);
    }
}
