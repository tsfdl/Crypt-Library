package com.tsfdl.cryptlibrary.mixin.common.spell.summon.spider.station;

import com.Polarice3.Goety.common.blocks.entities.SpiderNestBlockEntity;
import com.Polarice3.Goety.common.entities.ally.spider.SpiderServant;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 蜘蛛巢通用名额不统计垂丝的独立产物，仅影响这一次主人比较。 */
@Mixin(value = SpiderNestBlockEntity.class, remap = false)
abstract class SpiderNestLimitMixin {
    @WrapOperation(method = "summonLimit()Z", at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/entities/ally/spider/SpiderServant;getTrueOwner()Lnet/minecraft/world/entity/LivingEntity;"),
            remap = false, require = 1, allow = 1)
    private LivingEntity cryptLibrary$owner(SpiderServant mob, Operation<LivingEntity> original) {
        var owner = original.call(mob);
        return DirectSelection.independentSpider(mob) ? null : owner;
    }
}
