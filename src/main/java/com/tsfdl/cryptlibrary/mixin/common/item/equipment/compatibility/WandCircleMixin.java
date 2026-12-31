package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.utils.TotemFinder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 仅轮盘的已绑定聚晶检查需要扩展，保留聚晶袋和背包内可用聚晶的原生判断。
@Mixin(TotemFinder.class)
abstract class WandCircleMixin {
    @WrapOperation(method = {"canOpenWandCircle(Lnet/minecraft/world/entity/player/Player;)Z"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findFocus(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$focusStatic(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectFocus(player, original);
    }
}
