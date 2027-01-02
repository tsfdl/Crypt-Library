package com.tsfdl.cryptlibrary.mixin.common.spell.summon.station;

import com.Polarice3.Goety.common.blocks.entities.GravestoneBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.OssuaryBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.SpiderNestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** 原生 setVariant 内部不发布选种事件。由 StationVariantPatch 在每个环境候选之前接入。 */
@Mixin(value = {GravestoneBlockEntity.class, OssuaryBlockEntity.class, SpiderNestBlockEntity.class}, remap = false)
abstract class StationVariantMixin {}
