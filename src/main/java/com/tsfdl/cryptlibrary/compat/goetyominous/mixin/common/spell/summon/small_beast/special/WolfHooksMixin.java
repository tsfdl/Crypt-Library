package com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.small_beast.special;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** 原生坐狼资格、变种设置与绑定次序不可用外部交互事件替代，插件检查后接入。 */
@Pseudo
@Mixin(targets = "com.qiuyue.goetyominous.common.blocks.entities.WolfTotemHooks", remap = false)
abstract class WolfHooksMixin {}
