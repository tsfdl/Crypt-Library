package com.tsfdl.cryptlibrary;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;

/** Supplemental eligibility for Goety's native offhand staff bonus. Register during mod initialization. */
public final class OffhandStaffEligibility {
    private static final Map<ResourceLocation, BiPredicate<Player, ItemStack>> REGISTERED = new LinkedHashMap<>();
    private static volatile List<BiPredicate<Player, ItemStack>> rules = List.of();

    private OffhandStaffEligibility() {}

    public static synchronized void register(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
        if (REGISTERED.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(rule)) != null) {
            throw new IllegalArgumentException("Duplicate offhand staff rule: " + id);
        }
        rules = List.copyOf(REGISTERED.values());
    }

    public static boolean matches(Player player) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty()) return false;
        for (var rule : rules) {
            if (rule.test(player, offhand)) return true;
        }
        return false;
    }
}
