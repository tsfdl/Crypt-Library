package com.tsfdl.cryptlibrary.mixin.common.block.compatibility;

import com.Polarice3.Goety.common.blocks.SoulMenderBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.common.block.compatibility.SoulMenderRules;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoulMenderBlock.class)
abstract class SoulMenderBlockMixin {
    // Goety 2.5.62.2 在放入前判断手持栈，没有共用准入事件。只补可修复判断，
    // 保留原生损坏检查、图腾分支和创造模式复制。手动接点缺失时回退到原生交互。
    @ModifyExpressionValue(method = "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isRepairable()Z", remap = false),
            require = 0, allow = 1)
    private boolean cryptLibrary$heldRepairable(boolean original, @Local(ordinal = 0) ItemStack held) {
        return original || SoulMenderRules.matchesAdditional(held);
    }
}
