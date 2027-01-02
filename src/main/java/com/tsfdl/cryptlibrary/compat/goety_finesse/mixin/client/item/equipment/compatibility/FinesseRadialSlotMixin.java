package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.client.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 巧思按当前杖决定空槽能否点击。只改变局部查询，保留槽号和两个原生交换包。
@Pseudo
@Mixin(targets = "com.goetyfocusrevert.client.FocusSlotRadialItem", remap = false)
abstract class FinesseRadialSlotMixin {
    @WrapOperation(method = "onClick()Z",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private ItemStack cryptLibrary$held(LivingEntity entity, Operation<ItemStack> original) {
        return WandUse.selectWand(entity, original);
    }
}
