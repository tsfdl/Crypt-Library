package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.OminousCharmHooks;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class OminousCharmEffectMixin {
    private static final String CAN_BE_AFFECTED =
            "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z";

    // Forge 47.4.10 的 Applicable 也会被独立预查触发，Added 不可取消且不覆盖强制施加。
    // 只在两条写入路径内收紧资格。单参数 addEffect 委托给双参数版本，避免重复充能。
    @ModifyExpressionValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = CAN_BE_AFFECTED), require = 1, allow = 1)
    private boolean cryptLibrary$absorbOmen(boolean allowed, MobEffectInstance effect, Entity source) {
        return allowed && !OminousCharmHooks.absorbBadOmen((LivingEntity) (Object) this, effect);
    }

    @ModifyExpressionValue(method = "forceAddEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = CAN_BE_AFFECTED), require = 1, allow = 1)
    private boolean cryptLibrary$absorbForcedOmen(boolean allowed, MobEffectInstance effect, Entity source) {
        return allowed && !OminousCharmHooks.absorbBadOmen((LivingEntity) (Object) this, effect);
    }
}
