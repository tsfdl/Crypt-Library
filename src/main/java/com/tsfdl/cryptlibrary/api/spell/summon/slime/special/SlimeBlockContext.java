package com.tsfdl.cryptlibrary.api.spell.summon.slime.special;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** 仅供本次服务端转化的只读判定。自动化调用可能没有玩家，不保留引用或消耗物品。 */
public record SlimeBlockContext(ServerLevel getLevel, BlockPos getPos, BlockState getState,
                                @Nullable Player getPlayer, ItemStack getInput) {}
