package com.tsfdl.cryptlibrary.common.spell.summon.variant;

import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonContext;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Ordinary;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Special;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/** 每个入口独立登记。公共初始化可并行，冻结后按位置直接访问，不在施法时排序。 */
public final class SummonVariantRegistry<P extends Enum<P>> {
    private record Entry<P>(P position, Ordinary candidate, Special special) {
        String describe() {
            return (special == null ? position : "SPECIAL") + " " + ForgeRegistries.ENTITY_TYPES.getKey(candidate.type());
        }
    }
    private record Table<P>(Map<P, List<Ordinary>> ordinary, List<Special> special) {}

    private final String name;
    private final Map<ResourceLocation, Entry<P>> pending = new TreeMap<>(ResourceLocation::compareNamespaced);
    private volatile Table<P> rules;

    public SummonVariantRegistry(String name) {
        this.name = name;
    }

    public synchronized void register(ResourceLocation id, P position, Ordinary candidate) {
        add(id, new Entry<>(Objects.requireNonNull(position), Objects.requireNonNull(candidate), null));
    }

    public synchronized void register(ResourceLocation id, Special special) {
        add(id, new Entry<>(null, special.candidate(), special));
    }

    private void add(ResourceLocation id, Entry<P> entry) {
        if (rules != null) throw new IllegalStateException(name + " registration is closed");
        var key = ForgeRegistries.ENTITY_TYPES.getKey(entry.candidate.type());
        if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != entry.candidate.type()) {
            throw new IllegalArgumentException(name + " " + id + ": unregistered entity type");
        }
        var previous = pending.putIfAbsent(Objects.requireNonNull(id), entry);
        if (previous != null) {
            throw new IllegalArgumentException(name + ": duplicate variant " + id + " ("
                    + previous.describe() + " / " + entry.describe() + ")");
        }
    }

    public synchronized void freeze() {
        if (rules != null) return;
        Map<P, List<Ordinary>> ordinary = new HashMap<>();
        List<Special> special = new ArrayList<>();
        for (var entry : pending.values()) {
            if (entry.special != null) special.add(entry.special);
            else ordinary.computeIfAbsent(entry.position, ignored -> new ArrayList<>()).add(entry.candidate);
        }
        ordinary.replaceAll((position, list) -> List.copyOf(list));
        rules = new Table<>(Map.copyOf(ordinary), List.copyOf(special));
        pending.clear();
    }

    public boolean hasSpecial() {
        var table = rules;
        return table != null && !table.special.isEmpty();
    }

    public boolean hasOrdinary() {
        var table = rules;
        return table != null && !table.ordinary.isEmpty();
    }

    public Special special(SummonContext context) {
        var table = rules;
        if (table != null) {
            for (var rule : table.special) if (rule.candidate().when().test(context)) return rule;
        }
        return null;
    }

    public Ordinary ordinary(P position, SummonContext context) {
        var table = rules;
        if (table != null) {
            for (var rule : table.ordinary.getOrDefault(position, List.of())) {
                if (rule.when().test(context)) return rule;
            }
        }
        return null;
    }
}
