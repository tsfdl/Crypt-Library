package com.tsfdl.cryptlibrary.compat.revelationfix.mixin.common.spell.summon;

import com.Polarice3.Goety.common.magic.spells.nether.GhastSpell;
import org.spongepowered.asm.mixin.Mixin;

// 仅供 RevelationFix 4.9 的 postApply 定位。原生 SummonSap 早于替换，
// 再包装 addFreshEntity 会依赖两次包装的顺序，故由插件接入合并后的处理方法。
@Mixin(value = GhastSpell.class, remap = false)
abstract class RevelationGhastMixin {}
