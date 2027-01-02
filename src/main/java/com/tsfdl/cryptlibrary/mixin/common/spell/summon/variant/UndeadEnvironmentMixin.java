package com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant;

import com.Polarice3.Goety.common.entities.ally.undead.skeleton.AbstractSkeletonServant;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractWraith;
import org.spongepowered.asm.mixin.Mixin;

/** 环境分支没有 Forge 事件。僵尸、骷髅保留季节判定，幽灵由 WraithVariantPatch 接入结构和沼泽分支。 */
@Mixin(value = {ZombieServant.class, AbstractSkeletonServant.class, AbstractWraith.class}, remap = false)
abstract class UndeadEnvironmentMixin {}
