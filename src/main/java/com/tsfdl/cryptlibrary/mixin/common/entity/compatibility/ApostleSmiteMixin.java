package com.tsfdl.cryptlibrary.mixin.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.tsfdl.cryptlibrary.common.entity.compatibility.ApostleSmiteHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Apostle.class)
abstract class ApostleSmiteMixin {
    private static final String HURT = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z";

    // Forge 伤害事件无法进入 Goety 2.5.62.2 使徒早期的亡灵杀手分支。仅替换首次计时前的查询结果，
    // 不改 DamageSource，后续自身箭矢和陨石判定仍读取原投射物。
    @ModifyExpressionValue(method = HURT,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;getDirectEntity()Lnet/minecraft/world/entity/Entity;"),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/MathHelper;secondsToTicks(I)I", ordinal = 0, remap = false)),
            require = 1, allow = 1)
    private Entity cryptLibrary$projectile(Entity direct, DamageSource source, float amount,
                                           @Share("projectileSmite") LocalIntRef level) {
        if (!(direct instanceof Projectile projectile) || projectile.level().isClientSide()
                || !(source.getEntity() instanceof LivingEntity attacker)) return direct;
        level.set(ApostleSmiteHooks.projectileLevel((Apostle) (Object) this, source, projectile, attacker));
        return level.get() > 0 ? attacker : direct;
    }

    // 两处接点必须同时命中。共享等级仅属于当前 hurt 调用，嵌套伤害单独计算，投射物不查射手附魔。
    @WrapOperation(method = HURT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/entity/LivingEntity;)I"),
            require = 1, allow = 1)
    private int cryptLibrary$smite(Enchantment enchantment, LivingEntity attacker, Operation<Integer> original,
                                   DamageSource source, float amount, @Share("projectileSmite") LocalIntRef level) {
        if (level.get() > 0) return level.get();
        int nativeLevel = original.call(enchantment, attacker);
        if (enchantment != Enchantments.SMITE) return nativeLevel;
        return ApostleSmiteHooks.directLevel((Apostle) (Object) this, source, attacker, nativeLevel);
    }
}
