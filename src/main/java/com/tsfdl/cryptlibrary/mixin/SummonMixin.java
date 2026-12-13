package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.magic.SummonSpell;
import com.tsfdl.cryptlibrary.WandSummonEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SummonSpell.class)
abstract class SummonMixin {
    // Goety has no event at the shared buff step. Keep all later native initialization intact.
    @Inject(method = "buffSummon", at = @At("RETURN"), remap = false, require = 1)
    private void cryptLibrary$afterBuff(LivingEntity caster, LivingEntity summoned, int potency, CallbackInfo ci) {
        if (summoned.level() instanceof ServerLevel level) {
            WandSummonEvent.fire(level, caster, (SummonSpell) (Object) this, summoned, potency);
        }
    }
}
