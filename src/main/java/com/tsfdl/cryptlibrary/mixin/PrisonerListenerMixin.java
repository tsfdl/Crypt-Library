package com.tsfdl.cryptlibrary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.PrisonerMiningEligibility;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Only the prisoner's anonymous block listener, never the global game event dispatcher.
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner$1", remap = false)
abstract class PrisonerListenerMixin {
    @WrapOperation(method = {"handleGameEvent", "m_214068_"}, remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z", remap = true),
            require = 1, allow = 1)
    private boolean cryptLibrary$listen(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningEligibility.matchesAdditional(stack));
    }
}
