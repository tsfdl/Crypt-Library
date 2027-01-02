package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.silverfish.spell;

import com.Polarice3.Goety.common.magic.SpellStat;
import com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.silverfish.spell.InfestationVariants.Branch;
import com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.silverfish.spell.InfestationVariants.Shot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Predicate;

/** 孵化时只查实际弹体类型，不保留发射者或跨刻施法状态。 */
public final class EggSelection {
    private EggSelection() {}

    private record Rule(Branch branch, EntityType<? extends ThrowableProjectile> egg,
                        EntityType<? extends LivingEntity> servant, Predicate<Shot> when) {}
    private static final Map<ResourceLocation, Rule> PENDING = new TreeMap<>(ResourceLocation::compareNamespaced);
    private static volatile List<Rule> rules;
    private static volatile Map<EntityType<?>, Rule> hatch = Map.of();

    public static synchronized void register(ResourceLocation id, Branch branch, EntityType<? extends ThrowableProjectile> egg,
                                             EntityType<? extends LivingEntity> servant, Predicate<Shot> when) {
        if (rules != null) throw new IllegalStateException("Infestation registration is closed: " + id);
        for (var type : List.of(egg, servant)) {
            var key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != type) {
                throw new IllegalArgumentException("Unregistered infestation type: " + id);
            }
        }
        var key = ForgeRegistries.ENTITY_TYPES.getKey(egg);
        if (key != null && key.getNamespace().equals("goetyawaken")
                && (key.getPath().equals("silverfish_egg") || key.getPath().equals("endermite_egg"))) {
            throw new IllegalArgumentException("Infestation requires a separate egg type: " + id + " / " + key);
        }
        for (var pair : PENDING.entrySet()) {
            var old = pair.getValue();
            if (pair.getKey().equals(id) || old.egg == egg && (old.servant != servant || old.branch != branch)) {
                throw new IllegalArgumentException("Infestation conflict: " + pair.getKey() + " " + old.egg + " / " + id + " " + egg);
            }
        }
        PENDING.put(Objects.requireNonNull(id), new Rule(Objects.requireNonNull(branch), egg, servant, Objects.requireNonNull(when)));
    }

    public static synchronized void freeze() {
        if (rules != null) return;
        Map<EntityType<?>, Rule> byType = new HashMap<>();
        for (var rule : PENDING.values()) byType.put(rule.egg, rule);
        hatch = Map.copyOf(byType);
        rules = List.copyOf(PENDING.values());
        PENDING.clear();
    }

    public static ThrowableProjectile shoot(ServerLevel level, LivingEntity caster, Vec3 direction,
                                             boolean end, SpellStat stats, Class<?> expected) {
        var table = rules;
        if (table == null || table.isEmpty()) return null;
        var context = new Shot(level, caster, direction, stats);
        for (var rule : table) {
            if (rule.branch != (end ? Branch.ENDERMITE : Branch.SILVERFISH) || !rule.when.test(context)) continue;
            var egg = rule.egg.create(level);
            if (!expected.isInstance(egg) || egg.getType() != rule.egg) return null;
            egg.setOwner(caster);
            egg.setPos(caster.getX(), caster.getEyeY() - 0.1, caster.getZ());
            return egg;
        }
        return null;
    }

    public static LivingEntity hatch(ThrowableProjectile egg, Class<?> expected) {
        var rule = hatch.get(egg.getType());
        if (rule == null) return null;
        var mob = rule.servant.create(egg.level());
        return expected.isInstance(mob) && mob.getType() == rule.servant ? mob : null;
    }
}
