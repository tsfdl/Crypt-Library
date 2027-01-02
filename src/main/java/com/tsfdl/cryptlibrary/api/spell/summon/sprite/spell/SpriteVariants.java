package com.tsfdl.cryptlibrary.api.spell.summon.sprite.spell;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

/**
 * 轻灵（Goety 2.5.62.3）。公共初始化期按唯一稳定 ID 登记独立 SpriteMob 子类。
 * 特殊表按命名空间、路径顺序先于觉醒检查，无匹配走原生逻辑。命中后资格失败直接禁止施法。
 * 流派变种推荐使用图书馆提供的觉醒流派入口，不建议混用。已有流派替代时可指定安装觉醒后停用。
 */
public final class SpriteVariants {
    private SpriteVariants() {}

    public static void register(ResourceLocation id, SummonVariant.Special variant, boolean disableWithAwaken) {
        if (!disableWithAwaken || !ModList.get().isLoaded("goetyawaken")) {
            DirectSelection.SPRITE.rules().register(id, variant);
        }
    }
}
