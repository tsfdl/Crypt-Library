package com.tsfdl.cryptlibrary.mixin.client.item.equipment.compatibility;

import com.Polarice3.Goety.client.gui.screen.inventory.FocusRadialMenuScreen;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 轮盘经 IWand 读取代理的独立实体槽或预约聚晶，保留原生菜单、锁定提示和切换包。
@Mixin(FocusRadialMenuScreen.class)
abstract class WandMenuMixin {
    @WrapOperation(method = {"hasNoFocus(Lnet/minecraft/world/entity/player/Player;)Z"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findFocus(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$focusStatic(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectFocus(player, original);
    }

    // hasNoFocus 已先通过 findFocus 检查独立槽。禁止把装备自己的 ITEM_HANDLER 当作聚晶槽。
    @WrapOperation(method = "hasSocketedItem(Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$socket(LivingEntity player, Operation<ItemStack> original) {
        var selected = WandUse.selectWand(player, original);
        return WandRegistry.needsProxy(selected) ? ItemStack.EMPTY : selected;
    }

    @WrapOperation(method = {"trySelect(Lcom/Polarice3/Goety/utils/FocusReservation$Source;IZ)Z"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 1, allow = 1)
    private ItemStack cryptLibrary$wand(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectWand(player, original);
    }

    @WrapOperation(method = {"render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = true, require = 1, allow = 1)
    private ItemStack cryptLibrary$displayWand(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectWand(player, original);
    }

    @WrapOperation(method = {"render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findFocus(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = true, require = 1, allow = 1)
    private ItemStack cryptLibrary$focus(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectFocus(player, original);
    }
}
