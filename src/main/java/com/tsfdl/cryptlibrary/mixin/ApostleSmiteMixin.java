package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.tsfdl.cryptlibrary.ApostleSmiteEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Apostle.class)
abstract class ApostleSmiteMixin {
    private static final String HURT = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z";

    // Forge hurt events cannot enter Goety's earlier living-only Smite branch. Never substitute
    // the projectile in the later self-arrow or meteor guards, or mutate the DamageSource.
    @ModifyExpressionValue(method = HURT,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;getDirectEntity()Lnet/minecraft/world/entity/Entity;"),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/MathHelper;secondsToTicks(I)I", ordinal = 0, remap = false)),
            require = 1, allow = 1)
    private Entity cryptLibrary$projectile(Entity direct, DamageSource source, float amount,
                                           @Share("projectileSmite") LocalIntRef level) {
        if (!(direct instanceof Projectile projectile) || projectile.level().isClientSide()
                || !(source.getEntity() instanceof LivingEntity attacker)) return direct;
        var event = new ApostleSmiteEvent.Projectile((Apostle) (Object) this, source, attacker, projectile);
        MinecraftForge.EVENT_BUS.post(event);
        level.set(event.getAddedLevel());
        return level.get() > 0 ? attacker : direct;
    }

    // Share is scoped to this hurt invocation, even when a listener causes nested damage.
    @WrapOperation(method = HURT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/entity/LivingEntity;)I"),
            require = 1, allow = 1)
    private int cryptLibrary$smite(Enchantment enchantment, LivingEntity attacker, Operation<Integer> original,
                                   DamageSource source, float amount, @Share("projectileSmite") LocalIntRef level) {
        if (level.get() > 0) return level.get();
        int nativeLevel = original.call(enchantment, attacker);
        if (attacker.level().isClientSide() || enchantment != Enchantments.SMITE) return nativeLevel;
        var event = new ApostleSmiteEvent.Direct((Apostle) (Object) this, source, attacker, nativeLevel);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getEffectiveLevel();
    }
}
