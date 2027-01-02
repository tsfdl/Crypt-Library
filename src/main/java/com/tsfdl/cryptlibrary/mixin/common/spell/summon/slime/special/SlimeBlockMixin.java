package com.tsfdl.cryptlibrary.mixin.common.spell.summon.slime.special;

import com.Polarice3.Goety.common.entities.ally.SlimeServant;
import com.Polarice3.Goety.common.magic.construct.SpawnFromBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 转化前没有 Forge 选种事件。分支由 SlimeBlockPatch 接入，这里仅在通用名额比较时排除独立产物。 */
@Mixin(value = SpawnFromBlock.class, remap = false)
abstract class SlimeBlockMixin {
    @WrapOperation(method = "conditionsMet(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At(value = "INVOKE",
                    target = "Lcom/Polarice3/Goety/common/entities/ally/SlimeServant;getTrueOwner()Lnet/minecraft/world/entity/LivingEntity;"),
            remap = false, require = 1, allow = 1)
    private static LivingEntity cryptLibrary$owner(SlimeServant slime, Operation<LivingEntity> original,
                                                   Level level, LivingEntity caster) {
        var owner = original.call(slime);
        return caster != null && DirectSelection.independentSlime(slime) ? null : owner;
    }
}
