package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.utils.WandUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 2.5.62.2 的附魔等查询只接收施法者。仅在代理调用和已确认的持续使用期间补回真实栈。
@Mixin(WandUtil.class)
abstract class WandLookupMixin {
    @Inject(method = "findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), remap = false, cancellable = true, require = 1, allow = 1)
    private static void cryptLibrary$casting(LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (entity == null) return;
        var stack = WandUse.current(entity);
        if (!stack.isEmpty()) cir.setReturnValue(stack);
    }

    @Inject(method = "findWandOnHand(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), remap = false, cancellable = true, require = 1, allow = 1)
    private static void cryptLibrary$hand(LivingEntity entity, InteractionHand hand, CallbackInfoReturnable<ItemStack> cir) {
        if (entity == null) return;
        var stack = WandUse.current(entity);
        if (!stack.isEmpty() && entity.getItemInHand(hand) == stack) cir.setReturnValue(stack);
    }

    // 判型后紧接 IWand 强转，必须同时提供真实的 IWand 接收者。ShotsFired 仍读取原栈。
    @WrapOperation(method = "getShots(Lnet/minecraft/world/entity/LivingEntity;)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 1, allow = 1)
    private static Item cryptLibrary$shots(ItemStack stack, Operation<Item> original, LivingEntity caster) {
        Item item = original.call(stack);
        return stack == WandUse.current(caster) ? WandUse.receiver(stack, item) : item;
    }
}
