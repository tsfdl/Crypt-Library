package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.magic.ISpell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ISpell.class, remap = false)
interface SpellInterfaceMixin {
    @Shadow int defaultCastDuration();
}
