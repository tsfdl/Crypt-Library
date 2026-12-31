package com.tsfdl.cryptlibrary.mixin.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.entity.compatibility.PrisonerMiningRules;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Prisoner.MiningGoal.class)
abstract class PrisonerMiningGoalMixin {
    // 没有单独的采矿 AI 工具事件。只扩展主手镐检查，保留采矿配置、饥饿和守卫范围等条件。
    @WrapOperation(method = "canUse()Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"), require = 1, allow = 1)
    private boolean cryptLibrary$mine(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningRules.matchesAdditional(stack));
    }
}
