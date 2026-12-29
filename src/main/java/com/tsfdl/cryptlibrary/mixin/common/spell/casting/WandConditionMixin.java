package com.tsfdl.cryptlibrary.mixin.common.spell.casting;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// Mixin 0.8.5 不支持在接口默认方法中常规注入。由 CryptMixinPlugin 处理原生条件返回值。
@Mixin(value = IWand.class, remap = false)
interface WandConditionMixin {
    @Shadow SpellType getSpellType();
}
