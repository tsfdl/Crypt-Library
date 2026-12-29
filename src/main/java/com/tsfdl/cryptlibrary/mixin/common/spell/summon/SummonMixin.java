package com.tsfdl.cryptlibrary.mixin.common.spell.summon;

import com.Polarice3.Goety.common.magic.SummonSpell;
import com.tsfdl.cryptlibrary.common.spell.summon.SummonHooks;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SummonSpell.class)
abstract class SummonMixin {
    // 原生施法事件不含新仆从。在强化方法返回时接入，原生未施加 BUFF 也能通知。
    @Inject(method = "buffSummon(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;I)V",
            at = @At("RETURN"), remap = false, require = 1, allow = 1)
    private void cryptLibrary$afterBuff(LivingEntity caster, LivingEntity summoned, int potency, CallbackInfo ci) {
        SummonHooks.afterBuff((SummonSpell) (Object) this, caster, summoned, potency);
    }
}
