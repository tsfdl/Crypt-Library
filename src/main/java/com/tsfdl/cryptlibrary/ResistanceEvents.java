package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.config.MainConfig;
import com.Polarice3.Goety.utils.LichdomHelper;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.tsfdl.cryptlibrary.CryptResistances.Reduction;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Called only from the corresponding Goety robe branch, never as a second Forge listener. */
public final class ResistanceEvents {
    private ResistanceEvents() {}

    private static double value(LivingEntity target, Attribute attribute) {
        var instance = target.getAttribute(attribute);
        return instance == null ? 0 : instance.getValue();
    }

    public static float worn(LivingHurtEvent event, Reduction group, float remaining) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return remaining;
        double extra = value(target, group.robe().get()) + value(target, group.unbound().get());
        if (!(extra > 0)) return remaining;
        // Goety subtracts integer percentages in float. Recover only exact native forms
        // so 90% + 10% leaves no positive hit, without rounding arbitrary modded factors.
        int percent = Math.round((1F - remaining) * 100F);
        double base = remaining;
        if (percent >= 0 && percent <= 100 && remaining == 1F - percent / 100F) {
            base = (100 - percent) / 100.0;
        }
        return (float) remainingFraction(base, extra);
    }

    // Allow one ULP for accumulated attribute modifiers, with or without a robe.
    private static double remainingFraction(double base, double extra) {
        double result = base - extra;
        return result <= Math.ulp(base) ? 0.0 : result;
    }

    // Mirror only the damage conditions from RobeEvents.HurtEvent, never its equipment side effects.
    public static float withoutRobe(LivingHurtEvent event, Reduction group, float damage) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || damage <= 0) return damage;
        double extra = value(target, group.unbound().get());
        if (!(extra > 0)) return damage;
        var source = event.getSource();
        boolean applies;
        if (group == CryptResistances.FROST) {
            applies = ModDamageSource.freezeAttacks(source) || source.is(DamageTypeTags.IS_FREEZING);
        } else if (group == CryptResistances.DROWNING) {
            applies = source.is(DamageTypeTags.IS_DROWNING);
        } else if (group == CryptResistances.FIRE) {
            applies = source.is(DamageTypeTags.IS_FIRE) || ModDamageSource.isMagicFire(source);
        } else if (group == CryptResistances.HELLFIRE) {
            // The caller has already selected this branch using hellfireAttacks.
            applies = true;
        } else if (group == CryptResistances.CASTING) {
            applies = MobUtil.isSpellCasting(target);
        } else if (group == CryptResistances.SHOCK) {
            applies = ModDamageSource.shockAttacks(source) || source.is(DamageTypes.LIGHTNING_BOLT);
        } else {
            applies = group == CryptResistances.MAGIC && source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                    && !(LichdomHelper.isLich(target) && MainConfig.LichMagicResist.get());
        }
        return applies ? (float) (damage * remainingFraction(1.0, extra)) : damage;
    }
}
