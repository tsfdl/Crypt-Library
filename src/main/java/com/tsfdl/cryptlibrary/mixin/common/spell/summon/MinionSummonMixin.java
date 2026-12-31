package com.tsfdl.cryptlibrary.mixin.common.spell.summon;

import com.Polarice3.Goety.api.magic.ISummonSpell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// 恼鬼与恶魂跳过 buffSummon，入世界事件无法证明直接召唤来源。
// Mixin 0.8.5 无法常规注入接口默认方法，由 CryptMixinPlugin 接入 SummonSap 入口。
@Mixin(value = ISummonSpell.class, remap = false)
interface MinionSummonMixin {
    @Shadow int SummonDownDuration();
}
