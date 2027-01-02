package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.common.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 巧思在存取前直接判断 IWand，无 Forge 回调。只替换判型接收者，继续由巧思读写实际栈上的聚晶包。
@Pseudo
@Mixin(targets = "com.goetyfocusrevert.util.WandBagStore")
abstract class FinesseWandBagMixin {
    @WrapOperation(method = {
            "hasStoredBag(Lnet/minecraft/world/item/ItemStack;)Z",
            "writeBag(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/nbt/CompoundTag;)V",
            "removeBag(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 3, allow = 3)
    private static Item cryptLibrary$host(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }

    @WrapOperation(method = "findHeldWandWithBag(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$held(LivingEntity entity, Operation<ItemStack> original) {
        // 内置聚晶包优先于 WandFinder，两个入口必须执行相同的可写性检查。
        ItemStack wand = WandUse.selectWand(entity, original);
        return WandData.canEditFocus(wand) ? wand : ItemStack.EMPTY;
    }
}
