package com.tsfdl.cryptlibrary.api.spell.summon.slime.special;

import com.Polarice3.Goety.common.entities.ally.SlimeServant;
import com.tsfdl.cryptlibrary.common.spell.summon.slime.special.SlimeBlockSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

import java.util.function.Predicate;

/**
 * 黏液类方块转化（Goety 2.5.62.3）。在 FMLCommonSetupEvent 登记，方块与环境候选分开管理。
 * 每项使用稳定的唯一 ID。同位置按命名空间、路径匹配。未命中环境条件时保留方块默认产物。
 */
public final class SlimeBlockVariants {
    private SlimeBlockVariants() {}

    /** 新方块登记默认产物，每种方块只登记一次。原生黏液块、岩浆块及有傀儡模具的路径不被替换。 */
    public static void registerBlock(ResourceLocation id, Block block, EntityType<? extends SlimeServant> type) {
        SlimeBlockSelection.registerBlock(id, block, type);
    }

    /** 只读判定，可通过 getState() 限定特定方块。原生岩浆块仍直接转化为岩浆怪。 */
    public static void register(ResourceLocation id, SlimeBlockPosition position, EntityType<? extends SlimeServant> type,
                                Predicate<SlimeBlockContext> when) {
        SlimeBlockSelection.ENVIRONMENT.register(id, position, type, when);
    }
}
