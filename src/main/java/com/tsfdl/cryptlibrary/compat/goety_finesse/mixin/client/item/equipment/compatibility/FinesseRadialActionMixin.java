package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.client.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 存入和取出按钮各自查询聚晶，服务端处理不变。巧思没有按钮查询事件。
@Pseudo
@Mixin(targets = "com.goetyfocusrevert.client.FocusBagActionItem", remap = false)
abstract class FinesseRadialActionMixin {
    @WrapOperation(method = "onClick()Z",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private ItemStack cryptLibrary$held(LivingEntity entity, Operation<ItemStack> original) {
        return WandUse.selectWand(entity, original);
    }

    @WrapOperation(method = "onClick()Z",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findFocus(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 2, allow = 2)
    private ItemStack cryptLibrary$focus(LivingEntity entity, Operation<ItemStack> original) {
        return WandUse.selectFocus(entity, original);
    }
}
