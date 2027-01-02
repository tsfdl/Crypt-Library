package com.tsfdl.cryptlibrary.api.spell.summon.block_monster.special;

import com.Polarice3.Goety.api.magic.IMold;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.tsfdl.cryptlibrary.common.spell.summon.block_monster.special.BlockMonsterSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** 巫法方块怪物转化（Goety 2.5.62.3）。公共初始化阶段按唯一稳定 ID 注册，与凶兆红石法术分开。 */
public final class BlockMonsterVariants {
    private BlockMonsterVariants() {}

    /** 只有原生和新增结构都不成立时才按命名空间、路径顺序检查，无匹配走原生回退。条件不可消费材料。 */
    public static void register(ResourceLocation id, Block block, EntityType<? extends Summoned> type,
                                Predicate<BlockMonsterContext> when) {
        BlockMonsterSelection.register(id, block, type, when);
    }

    /**
     * 在公共初始化的 enqueueWork 内登记完整方块状态。按巫法模具顺序参与结构检查。
     * 仅服务端调用，自动化来源的玩家可能为空。必须实现 isStructureValid，spawnServant 自行处理研究、名额、创建和成功后的消耗。
     */
    public static void registerStructure(ResourceLocation id, BlockState state, Structure mold) {
        BlockMonsterSelection.structure(id, state, mold);
    }

    public interface Structure extends IMold {
        @Override
        boolean isStructureValid(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);

        @Override
        boolean spawnServant(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack input,
                             net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos);
    }
}
