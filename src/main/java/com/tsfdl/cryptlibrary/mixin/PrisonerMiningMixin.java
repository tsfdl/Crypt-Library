package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.PrisonerMiningEligibility;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Prisoner.class)
abstract class PrisonerMiningMixin {
    // Only extend Goety's pickaxe test. mobInteract also tests grimoires first.
    private static final String TEST = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z";

    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE", target = TEST, ordinal = 1), require = 0, allow = 1)
    private boolean cryptLibrary$offer(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningEligibility.matchesAdditional(stack));
    }

    @WrapOperation(method = "wantsToPickUp", at = @At(value = "INVOKE", target = TEST), require = 0, allow = 1)
    private boolean cryptLibrary$pickup(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningEligibility.matchesAdditional(stack));
    }
}
