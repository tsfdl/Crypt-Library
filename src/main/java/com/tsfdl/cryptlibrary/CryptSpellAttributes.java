package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.entities.ai.attributes.SpellAttribute;
import com.Polarice3.Goety.init.ModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CryptSpellAttributes {
    public static final RegistryObject<Attribute> ILL_DISCOUNT = ModAttributes.ATTRIBUTES.register("ill_discount",
            () -> SpellAttribute.discount(SpellType.ILL, 0, -1, 1).setSyncable(true));
    public static final RegistryObject<Attribute> ILL_POTENCY = ModAttributes.ATTRIBUTES.register("ill_potency",
            () -> SpellAttribute.potency(SpellType.ILL, 0, 0, 2048).setSyncable(true));
    private static final Map<SpellType, RegistryObject<Attribute>> SPEEDS = new LinkedHashMap<>();

    static {
        for (SpellType type : List.of(SpellType.ABYSS, SpellType.FROST, SpellType.GEOMANCY, SpellType.NECROMANCY,
                SpellType.NETHER, SpellType.STORM, SpellType.VOID, SpellType.WILD, SpellType.WIND, SpellType.ILL)) {
            String id = type.getBaseName() + "_casting_speed";
            SPEEDS.put(type, ModAttributes.ATTRIBUTES.register(id,
                    () -> new SpellAttribute(type, "attribute.name.goety." + id, 0, -1, 1, "casting_speed").setSyncable(true)));
        }
    }

    private CryptSpellAttributes() {}

    static void init() {}

    public static Optional<RegistryObject<Attribute>> castingSpeed(SpellType type) {
        return Optional.ofNullable(SPEEDS.get(type));
    }

    public static double resolveCastingSpeed(double original, ISpell spell, LivingEntity caster) {
        var types = spell.getSpellTypes();
        for (var entry : SPEEDS.entrySet()) {
            if (types.contains(entry.getKey())) {
                return 1.0 - caster.getAttributeValue(entry.getValue().get());
            }
        }
        return original;
    }
}
