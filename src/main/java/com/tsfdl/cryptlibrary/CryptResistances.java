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

    /** Both entries share one native multiplier. Only unbound works without the robe. */
    public record Reduction(RegistryObject<Attribute> robe, RegistryObject<Attribute> unbound) {}

    public static final Reduction FROST = pair("frost");
    public static final Reduction DROWNING = pair("drowning");
    public static final Reduction FIRE = pair("fire");
    public static final Reduction HELLFIRE = pair("hellfire");
    public static final Reduction SHOCK = pair("shock");
    public static final Reduction MAGIC = pair("magic");
    public static final Reduction CASTING = pair("casting");

    private static Reduction pair(String group) {
        return new Reduction(register("robe_" + group + "_resistance"),
                register("unbound_" + group + "_resistance"));
    }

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
