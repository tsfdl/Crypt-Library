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

@Mixin(Prisoner.MiningGoal.class)
abstract class PrisonerMiningGoalMixin {
    // Extend the hand check without bypassing any other AI condition.
    @WrapOperation(method = "canUse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"), require = 1, allow = 1)
    private boolean cryptLibrary$mine(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningEligibility.matchesAdditional(stack));
    }
}
