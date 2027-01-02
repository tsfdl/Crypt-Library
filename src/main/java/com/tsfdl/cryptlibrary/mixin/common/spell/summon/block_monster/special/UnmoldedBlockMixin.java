package com.tsfdl.cryptlibrary.mixin.common.spell.summon.block_monster.special;

import com.Polarice3.Goety.common.magic.construct.SpawnFromBlock;
import com.tsfdl.cryptlibrary.common.spell.summon.block_monster.special.BlockMonsterSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 手持核心与赋魂器的无模具入口。已有模具的方块禁止再次匹配。 */
@Mixin(value = SpawnFromBlock.class, remap = false)
abstract class UnmoldedBlockMixin {
    @Inject(method = "spawnServant(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private static void cryptLibrary$single(Player player, ItemStack input, Level level, BlockPos pos,
                                             CallbackInfoReturnable<Boolean> result) {
        var converted = BlockMonsterSelection.convert(player, input, level, pos, false);
        if (converted != null) result.setReturnValue(converted);
    }
}
