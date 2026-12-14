package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.entities.projectiles.SwordProjectile;
import com.tsfdl.cryptlibrary.MagicSwordDamage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SwordProjectile.class)
abstract class SwordProjectileMixin {
    // Goety 2.5.61.1: the launch tag cannot supply SwordItem.getDamage() for other items.
    // Slot 3 joins both branches here, before enchantments; a hurt event is already too late.
    @ModifyVariable(method = "onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", index = 3,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"),
        require = 1, allow = 1)
    private float cryptLibrary$readBaseDamage(float original) {
        return MagicSwordDamage.readBaseDamage(((SwordProjectile) (Object) this).getItem(), original);
    }
}
