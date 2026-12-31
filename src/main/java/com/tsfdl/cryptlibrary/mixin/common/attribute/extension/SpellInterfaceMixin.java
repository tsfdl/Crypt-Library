package com.tsfdl.cryptlibrary.mixin.common.attribute.extension;

import com.Polarice3.Goety.api.magic.ISpell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// Goety 2.5.62.2 的通用加速计算没有法术参数，施法事件也无法调整已写入魔杖的时长。
// Mixin 0.8.5 不能常规注入接口默认方法，由 CryptMixinPlugin 在 castDuration 内接入。
@Mixin(value = ISpell.class, remap = false)
interface SpellInterfaceMixin {
    @Shadow int defaultCastDuration();
}
