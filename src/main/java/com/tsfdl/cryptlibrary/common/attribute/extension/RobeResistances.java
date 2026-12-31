package com.tsfdl.cryptlibrary.common.attribute.extension;

import com.Polarice3.Goety.config.MainConfig;
import com.Polarice3.Goety.utils.LichdomHelper;
import com.Polarice3.Goety.utils.MobUtil;
import com.Polarice3.Goety.utils.ModDamageSource;
import com.tsfdl.cryptlibrary.CryptLibrary;
import com.tsfdl.cryptlibrary.api.attribute.extension.CryptRobeAttributes.Group;
import com.tsfdl.cryptlibrary.api.attribute.extension.ResistanceMode;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 沿用巫法的受伤结算顺序，不额外监听 LivingHurtEvent。 */
public final class RobeResistances {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, CryptLibrary.MOD_ID);
    private static final Map<Group, Map<ResistanceMode, RegistryObject<Attribute>>> GROUPS = registerGroups();

    private RobeResistances() {}

    private static Map<Group, Map<ResistanceMode, RegistryObject<Attribute>>> registerGroups() {
        var groups = new EnumMap<Group, Map<ResistanceMode, RegistryObject<Attribute>>>(Group.class);
        for (Group group : Group.values()) {
            var modes = new EnumMap<ResistanceMode, RegistryObject<Attribute>>(ResistanceMode.class);
            for (ResistanceMode mode : ResistanceMode.values()) {
                modes.put(mode, RobeResistanceAttribute.register(ATTRIBUTES, group, mode));
            }
            groups.put(group, Map.copyOf(modes));
        }
        return Map.copyOf(groups);
    }

    public static void init(IEventBus bus) {
        ATTRIBUTES.register(bus);
        bus.addListener(RobeResistances::attach);
    }

    private static void attach(EntityAttributeModificationEvent event) {
        for (var type : event.getTypes()) {
            for (var entry : ATTRIBUTES.getEntries()) {
                Attribute attribute = entry.get();
                if (!event.has(type, attribute)) event.add(type, attribute);
            }
        }
    }

    public static RegistryObject<Attribute> get(Group group, ResistanceMode mode) {
        return GROUPS.get(group).get(mode);
    }

    private static double value(LivingEntity target, Group group, ResistanceMode mode) {
        var instance = target.getAttribute(get(group, mode).get());
        return instance == null ? 0.0 : instance.getValue();
    }

    /** 有袍时只修正本体最终使用的剩余倍率，原生配置上限和取消判定已先行完成。 */
    public static float worn(LivingHurtEvent event, Group group, float remaining) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return remaining;
        double extra = value(target, group, ResistanceMode.REQUIRE_ROBE)
                + value(target, group, ResistanceMode.INDEPENDENT);
        if (!(extra > 0)) return remaining;

        // 只还原本体整数百分比产生的精确 float 形式，保留其他模组传入的非整数倍率。
        int percent = Math.round((1F - remaining) * 100F);
        double base = remaining;
        if (percent >= 0 && percent <= 100 && remaining == 1F - percent / 100F) {
            base = (100 - percent) / 100.0;
        }
        return (float) remainingFraction(base, extra);
    }

    // 容许属性叠加产生的一个 ULP 残差，避免满减后仍造成极小伤害。
    private static double remainingFraction(double base, double extra) {
        double result = base - extra;
        return result <= Math.ulp(base) ? 0.0 : result;
    }

    /** 狱火即使同时带有火焰标签，也只占用下界长袍的一个乘区。 */
    public static float withoutNetherRobe(LivingHurtEvent event, float damage) {
        Group group = ModDamageSource.hellfireAttacks(event.getSource()) ? Group.HELLFIRE : Group.FIRE;
        return withoutRobe(event, group, damage);
    }

    /** 穿戴查询失败时只复用伤害条件，不伪造穿戴资格或触发长袍的附带效果。 */
    public static float withoutRobe(LivingHurtEvent event, Group group, float damage) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || damage <= 0) return damage;
        double extra = value(target, group, ResistanceMode.INDEPENDENT);
        if (!(extra > 0)) return damage;

        var source = event.getSource();
        boolean applies = switch (group) {
            case FROST -> ModDamageSource.freezeAttacks(source) || source.is(DamageTypeTags.IS_FREEZING);
            case DROWNING -> source.is(DamageTypeTags.IS_DROWNING);
            case FIRE -> source.is(DamageTypeTags.IS_FIRE) || ModDamageSource.isMagicFire(source);
            case HELLFIRE -> true; // 已由 withoutNetherRobe 判定。
            case CASTING -> MobUtil.isSpellCasting(target);
            case SHOCK -> ModDamageSource.shockAttacks(source) || source.is(DamageTypes.LIGHTNING_BOLT);
            case MAGIC -> source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                    && !(LichdomHelper.isLich(target) && MainConfig.LichMagicResist.get());
        };
        return applies ? (float) (damage * remainingFraction(1.0, extra)) : damage;
    }
}
