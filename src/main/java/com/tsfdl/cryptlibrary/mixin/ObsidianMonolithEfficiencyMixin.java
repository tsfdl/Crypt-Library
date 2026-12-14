package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.ObsidianMonolithEfficiencyEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractObsidianMonolith.class)
abstract class ObsidianMonolithEfficiencyMixin {
    // The integer efficiency query loses fractions; later Forge events lack the tool gate.
    // Goety 2.5.61.1 keeps the original amount in slot 2 and resolved efficiency in slot 4 here.
    @Expression("@(? * (2.0 + ? / 2.0))")
    @ModifyExpressionValue(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("MIXINEXTRAS:EXPRESSION"), require = 0, allow = 1)
    private float cryptLibrary$efficiency(float result, DamageSource source, float amount,
                                           @Local(index = 4) int efficiency) {
        var event = new ObsidianMonolithEfficiencyEvent((AbstractObsidianMonolith) (Object) this,
                source, efficiency, amount);
        MinecraftForge.EVENT_BUS.post(event);
        return event.applyTo(result);
    }
}
