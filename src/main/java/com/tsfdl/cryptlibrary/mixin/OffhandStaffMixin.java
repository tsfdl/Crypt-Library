package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.events.ItemEvents;
import com.Polarice3.Goety.config.ItemConfig;
import com.tsfdl.cryptlibrary.OffhandStaffEligibility;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(ItemEvents.class)
abstract class OffhandStaffMixin {
    // Extend only the native qualification; the player tick still owns the modifier lifecycle.
    @ModifyVariable(method = "PlayerTick", name = "staff", at = @At("STORE"), remap = false,
            slice = @Slice(from = @At(value = "FIELD", target = "Lcom/Polarice3/Goety/config/ItemConfig;StaffOffhandBuff:Lnet/minecraftforge/common/ForgeConfigSpec$ConfigValue;"),
                    to = @At(value = "FIELD", target = "Lcom/Polarice3/Goety/common/events/ItemEvents;STAFF_ATTACK_BOOST_MOD:Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;", ordinal = 0)),
            require = 1, allow = 1)
    private static boolean cryptLibrary$offhand(boolean original, TickEvent.PlayerTickEvent event) {
        return original || (ItemConfig.StaffOffhandBuff.get() && OffhandStaffEligibility.matches(event.player));
    }
}
