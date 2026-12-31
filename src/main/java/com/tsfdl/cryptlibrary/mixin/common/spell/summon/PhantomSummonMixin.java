package com.tsfdl.cryptlibrary.mixin.common.spell.summon;

import com.Polarice3.Goety.common.entities.ally.undead.PhantomServant;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.Polarice3.Goety.common.magic.spells.necromancy.PhantomSpell;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.api.spell.summon.WandSummonEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PhantomSpell.class)
abstract class PhantomSummonMixin {
    // 幻翼跳过 buffSummon，入世界事件拿不到槽位 5 的实际强效。召回路径不经过此处。
    @WrapOperation(method = "SpellResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"), require = 1, allow = 1)
    private void cryptLibrary$beforeInsertion(ServerLevel world, Entity entity, Operation<Void> original,
                                              ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats,
                                              @Local(index = 5) int potency) {
        if (world == level && entity instanceof PhantomServant phantom) {
            WandSummonEvent.fire(level, caster, (PhantomSpell) (Object) this, phantom, potency);
        }
        original.call(world, entity);
    }
}
