package com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.silverfish.spell;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** 虫卵孵化构造接点。Forge 事件拿不到原生构造前的局部参数，交由加载插件定位。 */
@Pseudo
@Mixin(targets = {"com.k1sak1.goetyawaken.common.entities.projectiles.EndermiteEggEntity",
        "com.k1sak1.goetyawaken.common.entities.projectiles.SilverfishEggEntity"}, remap = false)
abstract class InfestationEggMixin {}
