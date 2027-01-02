package com.tsfdl.cryptlibrary.mixin.common.spell.summon.station;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(TrainingBlockEntity.class)
abstract class TrainingLimitMixin {
    // Forge 生成事件晚于扣次数。只改传感器检查与扣次数之间的读取，不动开头刷新上限的读写。
    @ModifyExpressionValue(method = "tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;)V",
            slice = @Slice(from = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;isSensorSensitive()Z"),
                    to = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, remap = false,
                            target = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;trainAmount:I")),
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, remap = false,
                    target = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;reachedLimit:Z"),
            remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$checkOutput(boolean limited, Level level, BlockPos pos, BlockState state,
                                             TrainingBlockEntity station) {
        return limited || StationSelection.missing(station);
    }
}
