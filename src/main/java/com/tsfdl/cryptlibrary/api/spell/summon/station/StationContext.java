package com.tsfdl.cryptlibrary.api.spell.summon.station;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** 兵站可能连续多刻重查。只读本次原生输入，不持有引用、不生成实体或消耗材料。 */
public record StationContext(ServerLevel getLevel, TrainingBlockEntity getStation, BlockPos getPos, ItemStack getInput) {}
