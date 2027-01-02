package com.tsfdl.cryptlibrary.api.spell.summon.variant;

import com.Polarice3.Goety.api.magic.ISpell;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * 仅供服务端同步选种。不得保留上下文、修改输入或在条件中生成实体、消耗物品。
 * getSelectionPos 是原生判定坐标。小兽等先选种后找点的法术返回 null，可另读 getCasterPos。
 */
public record SummonContext(ServerLevel getLevel, LivingEntity getCaster, ItemStack getWand,
                            ItemStack getFocus, ISpell getSpell, BlockPos getCasterPos, @Nullable BlockPos getSelectionPos) {
}
