package com.tsfdl.cryptlibrary.mixin.common.spell.summon.large_beast.spell;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.spells.wild.MaulingSpell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MaulingSpell.class)
abstract class MaulingSpellMixin {
    // Forge 事件不提供基础名额。只改本次检查的返回值，保留外层的扩容计算。
    @ModifyReturnValue(method = "summonLimit()I", at = @At("RETURN"), remap = false, require = 1, allow = 1)
    private int cryptLibrary$maulingLimit(int original) {
        var rule = SummonSelectionContext.checking((ISpell) (Object) this);
        return rule == null ? original : rule.limit().orElse(original);
    }
}
