package com.tsfdl.cryptlibrary.mixin.client.item.equipment.compatibility;

import com.Polarice3.Goety.client.gui.overlay.CurrentFocusGui;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 当前聚晶的显示条件和绘制分别查询一次，必须使用同一套选择规则。
@Mixin(CurrentFocusGui.class)
abstract class WandOverlayMixin {
    @WrapOperation(method = {"shouldDisplayBar()Z",
            "drawHUD(Lnet/minecraftforge/client/gui/overlay/ForgeGui;Lnet/minecraft/client/gui/GuiGraphics;FII)V"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findFocus(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 2, allow = 2)
    private static ItemStack cryptLibrary$focusStatic(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectFocus(player, original);
    }
}
