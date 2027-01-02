package com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.spells.necromancy.SkeletonSpell;
import com.Polarice3.Goety.common.magic.spells.necromancy.WraithSpell;
import com.Polarice3.Goety.common.magic.spells.necromancy.ZombieSpell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {ZombieSpell.class, SkeletonSpell.class, WraithSpell.class}, remap = false)
abstract class UndeadSpellMixin {
    // 事件中没有独立的基础名额，保留调用外层的扩容。选种由 UndeadSpellPatch 和 WraithVariantPatch 接入。
    @ModifyReturnValue(method = "summonLimit()I", at = @At("RETURN"), require = 1, allow = 1, remap = false)
    private int cryptLibrary$undeadLimit(int original) {
        var rule = SummonSelectionContext.checking((ISpell) (Object) this);
        return rule == null ? original : rule.limit().orElse(original);
    }
}
