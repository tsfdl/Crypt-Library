package com.tsfdl.cryptlibrary.mixin.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.ally.illager.raider.Prisoner;
import com.tsfdl.cryptlibrary.common.entity.compatibility.PrisonerMiningRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Prisoner.PrisonerGetPickChestGoal.class)
abstract class PrisonerChestMixin {
    // Goety 2.5.62.2 在构造时设置取工具过滤器，没有公开的追加事件。保留原生短路顺序，
    // 避免定位编译器生成的 lambda；不改箱子绑定、取食物及存放矿物的行为。
    @Inject(method = "<init>(Lcom/Polarice3/Goety/common/entities/ally/illager/raider/Prisoner;)V",
            at = @At("RETURN"), remap = false, require = 0, allow = 1)
    private void cryptLibrary$extendChestFilter(CallbackInfo ci) {
        var goal = (Prisoner.PrisonerGetPickChestGoal<?>) (Object) this;
        goal.chestPredicate = goal.chestPredicate.or(PrisonerMiningRules::matchesAdditional);
    }
}
