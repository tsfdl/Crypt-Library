package com.tsfdl.cryptlibrary.mixin.common.spell.summon;

import com.Polarice3.Goety.api.entities.IOwned;
import org.spongepowered.asm.mixin.Mixin;

/** Forge 没有单独的寿命倒计时事件，插件只处理接口默认方法 ownedTick()V。 */
@Mixin(value = IOwned.class, remap = false)
interface OwnedLifespanMixin {}
