package com.tsfdl.cryptlibrary.mixin.common.spell.summon.small_beast.spell;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.spells.wild.HuntingSpell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HuntingSpell.class)
abstract class HuntingSpellMixin {
    // 只提供基础上限，外层的扩容计算仍生效。选种分支由 DirectSpellPatch 接入。
    @ModifyReturnValue(method = "summonLimit()I", at = @At("RETURN"), remap = false, require = 1, allow = 1)
    private int cryptLibrary$baseLimit(int original) {
        var rule = SummonSelectionContext.checking((ISpell) (Object) this);
        return rule == null ? original : rule.limit().orElse(original);
    }
}
