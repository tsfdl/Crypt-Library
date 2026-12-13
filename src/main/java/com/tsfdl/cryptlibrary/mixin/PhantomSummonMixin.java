package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.ally.undead.PhantomServant;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.Polarice3.Goety.common.magic.spells.necromancy.PhantomSpell;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.WandSummonEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PhantomSpell.class)
abstract class PhantomSummonMixin {
    // All newly created phantoms pass this call. Recall has no insertion and never fires the callback.
    @WrapOperation(method = "SpellResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"), require = 1, allow = 1)
    private void cryptLibrary$beforeInsertion(ServerLevel world, Entity entity, Operation<Void> original,
                                              ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats,
                                              @Local(index = 5) int potency) {
        if (entity instanceof PhantomServant phantom) {
            WandSummonEvent.fire(level, caster, (PhantomSpell) (Object) this, phantom, potency);
        }
        original.call(world, entity);
    }
}
