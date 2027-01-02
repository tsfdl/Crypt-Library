package com.tsfdl.cryptlibrary.api.spell.summon.block_monster.special;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 单方块转化条件，只在当前检查内读取，自动化来源的 owner 可能为空。 */
public record BlockMonsterContext(ServerLevel level, BlockPos pos, BlockState state, Player owner, ItemStack input) {}
