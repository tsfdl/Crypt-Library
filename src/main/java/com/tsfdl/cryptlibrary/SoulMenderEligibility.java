package com.tsfdl.cryptlibrary;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/** Extra admission rules for Goety's Soul Mender only. Does not provide a repair implementation. */
public final class SoulMenderEligibility {
    public static final TagKey<Item> REPAIRABLE = TagKey.create(Registries.ITEM,
            Objects.requireNonNull(ResourceLocation.tryBuild(CryptLibrary.MOD_ID, "soul_mender_repairable")));
    private static final CopyOnWriteArrayList<Predicate<ItemStack>> RULES = new CopyOnWriteArrayList<>();

    private SoulMenderEligibility() {}

    /** Register once during common initialization on both sides. Rules must be deterministic,
     * must not mutate or retain stacks, and should only admit items supporting normal damage writes.
     * For damaged stacks rejected by vanilla repairability, the item tag wins first, then any true rule.
     * False never vetoes another rule. Goety retains its separate totem handling. */
    public static void register(Predicate<ItemStack> rule) {
        RULES.addIfAbsent(Objects.requireNonNull(rule));
    }

    /** Only the additional permission; the caller retains the original damage check. */
    public static boolean matchesAdditional(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(REPAIRABLE)) return true;
        for (var rule : RULES) if (rule.test(stack)) return true;
        return false;
    }
}
