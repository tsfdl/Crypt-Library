package com.tsfdl.cryptlibrary.mixin.common.spell.summon.sprite.spell;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.spells.storm.SpriteSpell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge 事件没有法术内部的选种位置和独立基础名额。仅修改基础值，保留调用方扩容。 */
@Mixin(value = SpriteSpell.class, remap = false)
abstract class SpriteSpellMixin {
    @ModifyReturnValue(method = "summonLimit()I", at = @At("RETURN"), remap = false, require = 1, allow = 1)
    private int cryptLibrary$directLimit(int original) {
        var rule = SummonSelectionContext.checking((ISpell) (Object) this);
        return rule == null ? original : rule.limit().orElse(original);
    }
}
