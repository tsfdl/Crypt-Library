package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.init.ModTags.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CryptLibrary.MOD_ID)
public final class ResistanceEvents {
    private ResistanceEvents() {}

    // Use the current pre-armor amount at default priority, independently of Goety's robe handler.
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        float amount = event.getAmount();
        if (target.level().isClientSide || amount <= 0) return;

        var source = event.getSource();
        double reduction = 0;
        // Parent and child tags both contribute; membership is resolved against live datapack tags.
        if (source.is(DamageTypes.ELEMENTAL)) reduction += value(target, CryptResistances.ELEMENTAL.get());
        if (source.is(DamageTypes.FIRE_ATTACKS)) reduction += value(target, CryptResistances.FIRE.get());
        if (source.is(DamageTypes.MAGIC_FIRE)) reduction += value(target, CryptResistances.MAGIC_FIRE.get());
        if (source.is(DamageTypes.HELLFIRE)) reduction += value(target, CryptResistances.HELLFIRE.get());
        if (source.is(DamageTypes.FROST_ATTACKS)) reduction += value(target, CryptResistances.FROST.get());
        if (source.is(DamageTypes.SHOCK_ATTACKS)) reduction += value(target, CryptResistances.SHOCK.get());
        if (source.is(DamageTypes.WATER_ATTACKS)) reduction += value(target, CryptResistances.WATER.get());
        if (source.is(DamageTypes.SOUL)) reduction += value(target, CryptResistances.SOUL.get());

        // Floor only the remaining damage, not the attributes. Do not cancel the event.
        if (reduction > 0) event.setAmount((float) (amount * Math.max(0.0, 1.0 - reduction)));
    }

    private static double value(LivingEntity target, Attribute attribute) {
        var instance = target.getAttribute(attribute);
        return instance == null ? 0 : instance.getValue();
    }
}
