package com.tsfdl.cryptlibrary.common.spell.summon.variant;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Predicate;

/** 方块和材料选种只返回实体类型，不携带施法数量、名额或寿命选项。 */
public final class VariantTypeRegistry<P extends Enum<P>, C> {
    private record Rule<P, C>(P position, EntityType<?> type, Predicate<C> test) {}
    private final Map<ResourceLocation, Rule<P, C>> pending = new TreeMap<>(ResourceLocation::compareNamespaced);
    private volatile Map<P, List<Rule<P, C>>> groups = Map.of();
    private boolean frozen;

    public synchronized void register(ResourceLocation id, P position, EntityType<?> type, Predicate<C> when) {
        if (frozen) throw new IllegalStateException("Registration is closed: " + id);
        var key = ForgeRegistries.ENTITY_TYPES.getKey(Objects.requireNonNull(type));
        if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != type) {
            throw new IllegalArgumentException("Unregistered variant entity type: " + id);
        }
        var rule = new Rule<>(Objects.requireNonNull(position), type, Objects.requireNonNull(when));
        var old = pending.putIfAbsent(Objects.requireNonNull(id), rule);
        if (old != null) {
            throw new IllegalArgumentException(position.getDeclaringClass().getSimpleName() + ": duplicate " + id
                    + " (" + old.position + " " + ForgeRegistries.ENTITY_TYPES.getKey(old.type)
                    + " / " + position + " " + key + ")");
        }
    }

    public synchronized void freeze() {
        if (frozen) return;
        Map<P, List<Rule<P, C>>> byPosition = new HashMap<>();
        for (var rule : pending.values()) byPosition.computeIfAbsent(rule.position, ignored -> new ArrayList<>()).add(rule);
        byPosition.replaceAll((position, list) -> List.copyOf(list));
        groups = Map.copyOf(byPosition);
        pending.clear();
        frozen = true;
    }

    public boolean isEmpty() { return groups.isEmpty(); }

    public EntityType<?> match(P position, C context) {
        for (var rule : groups.getOrDefault(position, List.of())) {
            if (rule.test.test(context)) return rule.type;
        }
        return null;
    }

    public boolean contains(EntityType<?> type) {
        for (var group : groups.values()) {
            for (var rule : group) if (rule.type == type) return true;
        }
        return false;
    }
}
