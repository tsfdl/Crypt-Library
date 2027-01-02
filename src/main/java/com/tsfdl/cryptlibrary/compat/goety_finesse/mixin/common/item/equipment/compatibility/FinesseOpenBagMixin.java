package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.common.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Z 键的服务端处理器另查了一次持有物。保留原包、编辑权限和菜单的宿主校验。
@Pseudo
@Mixin(targets = "com.goetyfocusrevert.network.C2SOpenWandBag", remap = false)
abstract class FinesseOpenBagMixin {
    @WrapOperation(method = "handle(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$held(LivingEntity entity, Operation<ItemStack> original) {
        return WandUse.selectWand(entity, original);
    }
}
