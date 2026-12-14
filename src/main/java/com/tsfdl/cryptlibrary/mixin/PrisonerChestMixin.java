package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner;
import com.tsfdl.cryptlibrary.PrisonerMiningEligibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Prisoner.PrisonerGetPickChestGoal.class)
abstract class PrisonerChestMixin {
    // Goety 2.5.61.1 installs its own filter in this constructor. Extend it once
    // after initialization without targeting a compiler-generated lambda name.
    @Inject(method = "<init>(Lcom/Polarice3/Goety/common/entities/ally/illager/raider/Prisoner;)V",
            at = @At("RETURN"), remap = false, require = 0, allow = 1)
    private void cryptLibrary$extendChestFilter(CallbackInfo ci) {
        var goal = (Prisoner.PrisonerGetPickChestGoal<?>) (Object) this;
        goal.chestPredicate = goal.chestPredicate.or(PrisonerMiningEligibility::matchesAdditional);
    }
}
