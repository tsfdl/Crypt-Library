package com.tsfdl.cryptlibrary.compat.goety_finesse.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.tsfdl.cryptlibrary.compat.goety_finesse.common.item.equipment.compatibility.FinesseFocus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 巧思会取消 migrateLegacyFocus。必须在委托进入原生解析之前完成解约，不能依赖两个 HEAD 的顺序。
@Mixin(DarkWand.class)
abstract class FinesseReservationMixin {
    @Inject(method = "inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V",
            at = @At("HEAD"), require = 1, allow = 1)
    private void cryptLibrary$release(ItemStack stack, Level level, Entity entity, int slot, boolean selected, CallbackInfo ci) {
        if (entity instanceof Player player) FinesseFocus.releaseReservation(player, stack);
    }
}
