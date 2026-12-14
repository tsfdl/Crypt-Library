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

@Mixin(Prisoner.PrisonerGetPickChestGoal.class)
abstract class PrisonerChestMixin {
    // Goety 2.5.61.1 uses a static stack predicate for chest candidates.
    @WrapOperation(method = "lambda$new$0(Lnet/minecraft/world/item/ItemStack;)Z", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z", remap = true),
            require = 1, allow = 1)
    private static boolean cryptLibrary$take(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningEligibility.matchesAdditional(stack));
    }
}
