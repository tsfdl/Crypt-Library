package com.tsfdl.cryptlibrary.mixin.common.spell.compatibility;

import com.Polarice3.Goety.common.entities.projectiles.SwordProjectile;
import com.tsfdl.cryptlibrary.common.spell.compatibility.MagicSwordDamageHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SwordProjectile.class)
abstract class SwordProjectileMixin {
    // Goety 2.5.62.2 的发射标签允许非剑物品，但只有 SwordItem 提供原生剑伤害。
    // 两条分支在唯一的 isEmpty 调用前汇合，槽 3 此时仍是基础伤害。Forge 伤害事件发生在附魔加成后。
    @ModifyVariable(method = "onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", index = 3,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"),
            require = 1, allow = 1)
    private float cryptLibrary$readBaseDamage(float original) {
        return MagicSwordDamageHooks.readBaseDamage(((SwordProjectile) (Object) this).getItem(), original);
    }
}
