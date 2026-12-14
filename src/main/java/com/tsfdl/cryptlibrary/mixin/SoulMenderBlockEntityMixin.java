package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.blocks.entities.SoulMenderBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.SoulMenderEligibility;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoulMenderBlockEntity.class)
abstract class SoulMenderBlockEntityMixin {
    // Both container paths reject items before placeItem, with no common eligibility hook.
    // Change only the Forge query result: sided placement has side effects and must not be replayed.
    // Container.setItem is inherited through WorldlyContainer; the AP cannot resolve that indirect owner.
    // Both names refer to the same single method in the development and production namespaces.
    @ModifyExpressionValue(method = {"setItem", "m_6836_"}, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isRepairable()Z", remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$containerRepairable(boolean original, int slot, ItemStack stack) {
        return original || SoulMenderEligibility.matchesAdditional(stack);
    }

    @ModifyExpressionValue(method = "canPlaceItemThroughFace", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isRepairable()Z", remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$sidedRepairable(boolean original, int slot, ItemStack stack, Direction side) {
        return original || SoulMenderEligibility.matchesAdditional(stack);
    }
}
