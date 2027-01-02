package com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant;

import com.Polarice3.Goety.common.magic.Spell;
import com.Polarice3.Goety.common.magic.SummonSpell;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.UndeadSelection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(SummonSpell.class)
abstract class SummonLimitMixin extends Spell {
    private static final String CHECK = "conditionsMet(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)Z";

    // BYPASS 跳过 SummonSpell 的计数和提示，仍执行其末尾相同的父类条件。
    @Inject(method = CHECK, at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void cryptLibrary$bypass(ServerLevel level, LivingEntity caster, CallbackInfoReturnable<Boolean> result) {
        var rule = SummonSelectionContext.checking(this);
        if (rule != null && rule.bypass()) result.setReturnValue(super.conditionsMet(level, caster));
    }

    // 仅修改上限检查里的类别匹配。当前世界、存活、主人判定和潜行召回仍走原逻辑。
    @WrapOperation(method = CHECK, remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private boolean cryptLibrary$count(Predicate<?> predicate, Object entity, Operation<Boolean> original) {
        var direct = DirectSelection.rules(this);
        var rules = direct != null ? direct : UndeadSelection.rules(this);
        if (rules != null && rules.hasSpecial() && entity instanceof LivingEntity living) {
            var rule = SummonSelectionContext.checking(this);
            if (rule != null && rule.limit().isPresent()) return living.getType() == rule.candidate().type();
            String marker = direct != null ? DirectSelection.marker(this) : UndeadSelection.marker(this);
            return original.call(predicate, entity) && !living.getPersistentData().getBoolean(marker);
        }
        return original.call(predicate, entity);
    }
}
