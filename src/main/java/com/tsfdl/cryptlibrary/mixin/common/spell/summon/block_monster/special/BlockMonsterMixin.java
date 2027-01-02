package com.tsfdl.cryptlibrary.mixin.common.spell.summon.block_monster.special;

import com.Polarice3.Goety.api.magic.GolemType;
import com.Polarice3.Goety.api.magic.IMold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.spell.summon.block_monster.special.BlockMonsterSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 两个入口的签名相同，按方法所属类分开处理。Forge 事件无法区分结构失败和模具未命中。 */
@Mixin(value = GolemType.class, remap = false)
abstract class BlockMonsterMixin {
    @WrapOperation(method = "spawnServant(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lcom/Polarice3/Goety/api/magic/IMold;spawnServant(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"),
            remap = false, require = 1, allow = 1)
    private static boolean cryptLibrary$fallback(IMold first, Player player, ItemStack input, Level level, BlockPos pos,
                                                 Operation<Boolean> original) {
        var result = BlockMonsterSelection.convert(player, input, level, pos, true);
        if (result != null) return result;
        return !(first instanceof BlockMonsterSelection.RegisteredMold) && original.call(first, player, input, level, pos);
    }
}
