package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.events.ItemEvents;
import com.Polarice3.Goety.common.items.magic.DarkStaff;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.OffhandStaffRules;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEvents.class)
abstract class OffhandStaffMixin {
    // Goety 2.5.62.2 没有副手资格事件。仅修改唯一的 DarkStaff 类型判断，
    // 保留后续配置短路以及原生修饰符的挂载、移除。接点缺失时沿用本体资格。
    @Definition(id = "DarkStaff", type = DarkStaff.class)
    @Expression("? instanceof DarkStaff")
    @ModifyExpressionValue(method = "PlayerTick(Lnet/minecraftforge/event/TickEvent$PlayerTickEvent;)V",
            at = @At("MIXINEXTRAS:EXPRESSION"), remap = false, require = 0, allow = 1)
    private static boolean cryptLibrary$offhand(boolean original, TickEvent.PlayerTickEvent event) {
        return OffhandStaffRules.resolve(event.player, original);
    }
}
