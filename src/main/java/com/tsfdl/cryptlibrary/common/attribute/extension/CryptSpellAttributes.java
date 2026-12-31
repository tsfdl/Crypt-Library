package com.tsfdl.cryptlibrary.common.attribute.extension;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.entities.ai.attributes.SpellAttribute;
import com.Polarice3.Goety.init.ModAttributes;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.RegistryObject;

/** Goety 2.5.62.2 统一挂载属性。这里只声明扩展项，不重复注册其事件总线。 */
public final class CryptSpellAttributes {
    private static final List<SpellType> PRIORITY = List.of(
            SpellType.ABYSS, SpellType.FROST, SpellType.GEOMANCY, SpellType.NECROMANCY,
            SpellType.NETHER, SpellType.STORM, SpellType.VOID, SpellType.WILD, SpellType.WIND, SpellType.ILL);

    public static final RegistryObject<Attribute> ILL_DISCOUNT = ModAttributes.ATTRIBUTES.register(
            "ill_discount", () -> SpellAttribute.discount(SpellType.ILL, 0, -1, 1).setSyncable(true));
    public static final RegistryObject<Attribute> ILL_POTENCY = ModAttributes.ATTRIBUTES.register(
            "ill_potency", () -> SpellAttribute.potency(SpellType.ILL, 0, 0, 2048).setSyncable(true));

    private static final Map<SpellType, RegistryObject<Attribute>> SPEEDS = registerSpeeds();

    private CryptSpellAttributes() {}

    /** 在模组构造阶段触发静态注册，早于 Forge 的属性注册事件。 */
    public static void init() {}

    private static Map<SpellType, RegistryObject<Attribute>> registerSpeeds() {
        var entries = new LinkedHashMap<SpellType, RegistryObject<Attribute>>();
        for (SpellType school : PRIORITY) {
            String id = school.getBaseName() + "_casting_speed";
            entries.put(school, ModAttributes.ATTRIBUTES.register(id, () ->
                    new SpellAttribute(school, "attribute.name.goety." + id, 0, -1, 1, "casting_speed")
                            .setSyncable(true)));
        }
        return Map.copyOf(entries);
    }

    public static Optional<RegistryObject<Attribute>> castingSpeed(SpellType school) {
        return school == null ? Optional.empty() : Optional.ofNullable(SPEEDS.get(school));
    }

    public static double resolveCastingSpeed(double original, ISpell spell, LivingEntity caster) {
        var schools = spell.getSpellTypes();
        // 多学派只取固定顺序中的首个匹配项。显式零值也覆盖原生通用加速。
        for (SpellType school : PRIORITY) {
            if (schools.contains(school)) {
                return 1.0D - caster.getAttributeValue(SPEEDS.get(school).get());
            }
        }
        return original;
    }
}
