package com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.block_monster.spell;

import com.Polarice3.Goety.api.magic.ISpell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge 事件没有法术内部的选种位置和独立基础名额。仅修改基础值，保留调用方扩容。 */
@org.spongepowered.asm.mixin.Pseudo
@Mixin(targets = "com.qiuyue.goetyominous.common.magic.spells.RedstoneSpell", remap = false)
abstract class RedstoneSpellMixin {
    @ModifyReturnValue(method = "summonLimit()I", at = @At("RETURN"), remap = false, require = 1, allow = 1)
    private int cryptLibrary$redstoneLimit(int original) {
        var rule = SummonSelectionContext.checking((ISpell) (Object) this);
        return rule == null ? original : rule.limit().orElse(original);
    }
}
