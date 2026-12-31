package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.utils.MobUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Forge 使用事件不能改变 MobUtil 内部的类型判定。保留原生使用状态和聚晶非空检查。
@Mixin(MobUtil.class)
abstract class WandCastingMixin {
    @WrapOperation(method = "isSpellCasting(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 1, allow = 1)
    private static Item cryptLibrary$casting(ItemStack stack, Operation<Item> original, LivingEntity caster) {
        Item item = original.call(stack);
        return stack == WandUse.active(caster) ? WandUse.receiver(stack, item) : item;
    }
}
