package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.blocks.SoulMenderBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.SoulMenderEligibility;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoulMenderBlock.class)
abstract class SoulMenderBlockMixin {
    // Goety checks the held stack before placeItem; there is no shared admission event.
    // Keep its damage check, totem path and creative copy on both sides of the interaction.
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isRepairable()Z", remap = false), require = 0, allow = 1)
    private boolean cryptLibrary$heldRepairable(boolean original, @Local(ordinal = 0) ItemStack held) {
        return original || SoulMenderEligibility.matchesAdditional(held);
    }
}
