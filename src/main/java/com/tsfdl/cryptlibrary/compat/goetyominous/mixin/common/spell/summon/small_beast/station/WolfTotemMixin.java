package com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.small_beast.station;

import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.TotemAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** 图腾没有候选事件。由插件在环境分支前插入，名额读写直接复用图腾的公开方法。 */
@Pseudo
@Mixin(targets = "com.qiuyue.goetyominous.common.blocks.entities.WolfTotemBlockEntity", remap = false)
abstract class WolfTotemMixin implements TotemAccess {}
