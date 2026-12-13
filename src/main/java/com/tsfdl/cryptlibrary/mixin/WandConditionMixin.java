package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = IWand.class, remap = false)
interface WandConditionMixin {
    @Shadow SpellType getSpellType();
}
