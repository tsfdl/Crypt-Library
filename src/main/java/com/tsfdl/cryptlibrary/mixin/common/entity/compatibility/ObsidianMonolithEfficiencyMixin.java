package com.tsfdl.cryptlibrary.mixin.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.common.entity.compatibility.ObsidianMonolithEfficiencyHooks;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractObsidianMonolith.class)
abstract class ObsidianMonolithEfficiencyMixin {
    // 原生效率查询只能返回整数，Forge 伤害事件又无法区分工具检查结果。只在服务端倍率表达式追加小数贡献。
    // Goety 2.5.62.2 的槽 2 仍为原始伤害，槽 4 为原生效率。表达式缺失时保留原生伤害。
    @Expression("@(? * (2.0 + ? / 2.0))")
    @ModifyExpressionValue(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("MIXINEXTRAS:EXPRESSION"), require = 0, allow = 1)
    private float cryptLibrary$efficiency(float result, DamageSource source, float amount,
                                           @Local(index = 4) int efficiency) {
        return ObsidianMonolithEfficiencyHooks.apply((AbstractObsidianMonolith) (Object) this,
                source, efficiency, amount, result);
    }
}
