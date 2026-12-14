package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.magic.ISummonSpell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// Marker for the shared default method patched by CryptMixinPlugin.
@Mixin(value = ISummonSpell.class, remap = false)
interface MinionSummonMixin {
    @Shadow int SummonDownDuration();
}
