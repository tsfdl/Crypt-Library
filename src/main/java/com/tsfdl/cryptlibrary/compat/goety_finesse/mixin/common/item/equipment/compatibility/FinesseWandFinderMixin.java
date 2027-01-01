package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.common.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 三次取物品均仅用于 instanceof IWand。没有对应事件，保留主手、副手、背包顺序及排除槽。
@Pseudo
@Mixin(targets = "com.goetyfocusrevert.util.WandFinder")
abstract class FinesseWandFinderMixin {
    private static final String FIND = "find(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;";

    @WrapOperation(method = FIND,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 3, allow = 3)
    private static Item cryptLibrary$wand(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }

    // 巧思先改背包再写杖。缺少原聚晶时必须先终止交换，不能改选另一把杖。
    @ModifyReturnValue(method = FIND, at = @At("RETURN"), remap = false, require = 5, allow = 5)
    private static ItemStack cryptLibrary$editable(ItemStack wand) {
        return WandData.canEditFocus(wand) ? wand : ItemStack.EMPTY;
    }
}
