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

@Mixin(Prisoner.class)
abstract class PrisonerMiningMixin {
    // Forge 的交互和拾取事件无法只放宽囚徒内部的工具判断。保留原生通过条件和其他交互分支。
    // Goety 2.5.62.2 中第一次标签查询检查魔典，第二次才检查镐。两个入口可独立回退。
    private static final String TEST = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z";

    @WrapOperation(method = "mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE", target = TEST, ordinal = 1), require = 0, allow = 1)
    private boolean cryptLibrary$offer(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningRules.matchesAdditional(stack));
    }

    // 只补充拾取意愿，是否能换装仍由原生装备逻辑判定。
    @WrapOperation(method = "wantsToPickUp(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = TEST), require = 0, allow = 1)
    private boolean cryptLibrary$pickup(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningRules.matchesAdditional(stack));
    }
}
