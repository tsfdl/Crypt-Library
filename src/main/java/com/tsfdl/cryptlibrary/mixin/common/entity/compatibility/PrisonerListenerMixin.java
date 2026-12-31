package com.tsfdl.cryptlibrary.mixin.common.entity.compatibility;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.entity.compatibility.PrisonerMiningRules;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 全局方块事件无法改变囚徒监听器自身的工具检查。只扩展 Goety 2.5.62.2 中负责刷新矿物列表的匿名监听器。
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner$1", remap = false)
abstract class PrisonerListenerMixin {
    private static final String EVENT = "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/gameevent/GameEvent;"
            + "Lnet/minecraft/world/level/gameevent/GameEvent$Context;Lnet/minecraft/world/phys/Vec3;)Z";

    @WrapOperation(method = {"handleGameEvent" + EVENT, "m_214068_" + EVENT}, remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z", remap = true),
            require = 1, allow = 1)
    private boolean cryptLibrary$listen(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || (tag == ItemTags.PICKAXES && PrisonerMiningRules.matchesAdditional(stack));
    }
}
