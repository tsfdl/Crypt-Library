package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.station;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.station.WolfTotemVariants.Position;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** 只在 setVariant 的原生分支间选择产物，不改变图腾的训练过程。 */
public final class WolfTotemSelection {
    private WolfTotemSelection() {}

    public static final StationSelection<Position> RULES = new StationSelection<>(Position.values());

    public static boolean select(TrainingBlockEntity station, ItemStack input, ServerLevel level, BlockPos pos, int index) {
        return RULES.match(station, input, level, pos, index);
    }
}
