package com.tsfdl.cryptlibrary;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Synced damage reductions expressed as fractions (0.1 = 10%). */
public final class CryptResistances {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, CryptLibrary.MOD_ID);

    public static final RegistryObject<Attribute> ELEMENTAL = register("elemental_resistance");
    public static final RegistryObject<Attribute> FIRE = register("fire_resistance");
    public static final RegistryObject<Attribute> MAGIC_FIRE = register("magic_fire_resistance");
    public static final RegistryObject<Attribute> HELLFIRE = register("hellfire_resistance");
    public static final RegistryObject<Attribute> FROST = register("frost_resistance");
    public static final RegistryObject<Attribute> SHOCK = register("shock_resistance");
    public static final RegistryObject<Attribute> WATER = register("water_resistance");
    public static final RegistryObject<Attribute> SOUL = register("soul_resistance");

    private CryptResistances() {}

    private static RegistryObject<Attribute> register(String id) {
        return ATTRIBUTES.register(id, () -> new RangedAttribute(
                "attribute.name." + CryptLibrary.MOD_ID + "." + id, 0, 0, Double.MAX_VALUE).setSyncable(true));
    }

    static void init(IEventBus bus) {
        ATTRIBUTES.register(bus);
        bus.addListener(CryptResistances::attach);
    }

    private static void attach(EntityAttributeModificationEvent event) {
        for (var type : event.getTypes()) {
            for (var entry : ATTRIBUTES.getEntries()) {
                Attribute attribute = entry.get();
                if (!event.has(type, attribute)) event.add(type, attribute);
            }
        }
    }
}
