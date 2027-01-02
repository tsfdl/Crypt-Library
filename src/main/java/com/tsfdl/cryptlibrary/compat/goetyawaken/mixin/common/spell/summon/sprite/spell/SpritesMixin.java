package com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.sprite.spell;

import com.Polarice3.Goety.common.magic.Spell;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSchools;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 觉醒以同一数组限制整数并读取名称。仅扩展这三个读取点，保留同步字段和攻击逻辑。 */
@Pseudo
@Mixin(targets = "com.k1sak1.goetyawaken.common.entities.ally.Sprites", remap = false)
abstract class SpritesMixin implements SpriteSchools.Numbered {
    private static final String TYPES = "Lcom/k1sak1/goetyawaken/common/entities/ally/Sprites;VARIANT_TYPES:[Ljava/lang/String;";

    @Shadow public abstract int getVariant();

    @Override
    public int cryptLibrary$number() { return getVariant(); }

    @ModifyExpressionValue(method = {"setVariant(I)V", "getVariantName()Ljava/lang/String;"},
            at = @At(value = "FIELD", target = TYPES), require = 2, allow = 2, remap = false)
    private String[] cryptLibrary$names(String[] original) { return SpriteSchools.names(original); }

    @ModifyExpressionValue(method = "getVariantTypes()[Ljava/lang/String;", at = @At(value = "FIELD", target = TYPES),
            require = 1, allow = 1, remap = false)
    private static String[] cryptLibrary$types(String[] original) { return SpriteSchools.names(original); }

    @Inject(method = "getSpellByVariant()Lcom/Polarice3/Goety/common/magic/Spell;", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1, remap = false)
    private void cryptLibrary$spell(CallbackInfoReturnable<Spell> result) {
        var school = SpriteSchools.get(getVariant());
        if (school != null) result.setReturnValue(java.util.Objects.requireNonNull(school.spell().get()));
    }

    @Inject(method = "getCastingItemByVariant()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1, remap = false)
    private void cryptLibrary$item(CallbackInfoReturnable<ItemStack> result) {
        var school = SpriteSchools.get(getVariant());
        if (school != null) result.setReturnValue(school.item().get().copy());
    }

    @Inject(method = "spawnVariantParticles(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1, remap = false)
    private void cryptLibrary$particles(ServerLevel level, CallbackInfo ci) {
        var school = SpriteSchools.get(getVariant());
        if (school == null) return;
        school.particles().accept(level, (LivingEntity) (Object) this);
        ci.cancel();
    }
}
