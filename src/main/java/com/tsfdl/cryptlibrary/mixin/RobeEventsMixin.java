package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.events.RobeEvents;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.tsfdl.cryptlibrary.CryptResistances;
import com.tsfdl.cryptlibrary.ResistanceEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

// Goety 2.5.61.1 writes one combined amount. A separate Forge event cannot adjust each robe's factor.
@Mixin(value = RobeEvents.class, remap = false)
abstract class RobeEventsMixin {
    private static final String HURT = "HurtEvent(Lnet/minecraftforge/event/entity/living/LivingHurtEvent;)V";
    private static final String FIND = "Lcom/Polarice3/Goety/utils/CuriosFinder;";
    private static final String CHECK = "(Lnet/minecraft/world/entity/LivingEntity;)Z";
    private static final String CURIO = FIND + "hasCurio(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/Item;)Z";

    // Keep the real equipment result. Only a failed check can modify the running damage in slot 2.
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasFrostRobes" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$frost(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(ResistanceEvents.withoutRobe(event, CryptResistances.FROST, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasAbyssRobes" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$abyss(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(ResistanceEvents.withoutRobe(event, CryptResistances.DROWNING, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasNetherRobe" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$nether(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                               @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) {
            // Goety checks hellfire first, even when a datapack also tags it as fire.
            var group = ModDamageSource.hellfireAttacks(event.getSource()) ? CryptResistances.HELLFIRE : CryptResistances.FIRE;
            damage.set(ResistanceEvents.withoutRobe(event, group, damage.get()));
        }
        return worn;
    }

    // hasCurio calls: turban (untouched), grand robe, storm robe.
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = CURIO, ordinal = 1), require = 1, allow = 1)
    private static boolean cryptLibrary$grand(LivingEntity target, Item item, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target, item);
        if (!worn) damage.set(ResistanceEvents.withoutRobe(event, CryptResistances.CASTING, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = CURIO, ordinal = 2), require = 1, allow = 1)
    private static boolean cryptLibrary$storm(LivingEntity target, Item item, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target, item);
        if (!worn) damage.set(ResistanceEvents.withoutRobe(event, CryptResistances.SHOCK, damage.get()));
        return worn;
    }

    // Only the right operand of witch || warlock. Leave the second (config selection) call alone.
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasWarlockRobe" + CHECK, ordinal = 0), require = 1, allow = 1)
    private static boolean cryptLibrary$magic(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(ResistanceEvents.withoutRobe(event, CryptResistances.MAGIC, damage.get()));
        return worn;
    }

    // Slot 3 holds the remaining fraction. Loads 1 and 2 are the native cancellation check and
    // the input to Math.max, not damage multipliers. Only adjust loads consumed by FMUL.
    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 0), require = 1, allow = 1)
    private static float cryptLibrary$frostFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.FROST, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 3), require = 1, allow = 1)
    private static float cryptLibrary$hellfireFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.HELLFIRE, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 4), require = 1, allow = 1)
    private static float cryptLibrary$fireFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.FIRE, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 5), require = 1, allow = 1)
    private static float cryptLibrary$shockFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.SHOCK, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 6), require = 1, allow = 1)
    private static float cryptLibrary$magicFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.MAGIC, factor);
    }

    @ModifyConstant(method = HURT, constant = @Constant(floatValue = 0.5F), require = 1, allow = 1)
    private static float cryptLibrary$drowningFactor(float factor, LivingHurtEvent event) {
        return ResistanceEvents.worn(event, CryptResistances.DROWNING, factor);
    }

    // Only adjust the grand robe's damage / 2, not the turban's health check.
    // Scale that half back to the adjusted fraction without dividing by zero at full resistance.
    @ModifyVariable(method = HURT, index = 2, at = @At("STORE"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/MobUtil;isSpellCasting" + CHECK),
                    to = @At(value = "INVOKE", target = CURIO, ordinal = 2)), require = 1, allow = 1)
    private static float cryptLibrary$castingDamage(float halfDamage, LivingHurtEvent event) {
        return halfDamage * (2F * ResistanceEvents.worn(event, CryptResistances.CASTING, 0.5F));
    }
}
