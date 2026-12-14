package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.events.ModEvents;
import com.tsfdl.cryptlibrary.FangsHeadRegistry;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModEvents.class, remap = false)
abstract class FangsHeadMixin {
    // Forge death listeners cannot see Goety's roll. This field read is inside the
    // successful branch, before the tall-skull toggle and outside the player-head path.
    @Inject(method = "SpecialDeath(Lnet/minecraftforge/event/entity/living/LivingDeathEvent;)V",
            at = @At(value = "FIELD", target = "Lcom/Polarice3/Goety/config/MobsConfig;TallSkullDrops:Lnet/minecraftforge/common/ForgeConfigSpec$ConfigValue;", opcode = 178),
            require = 1, allow = 1)
    private static void cryptLibrary$fangHeads(LivingDeathEvent event, CallbackInfo ci) {
        FangsHeadRegistry.onSuccessfulRoll(event);
    }
}
