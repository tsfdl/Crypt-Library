package com.tsfdl.cryptlibrary;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/** Additional prisoner tools. A data pack can include entire item tags in TOOLS.
 * Eligibility never grants drops: Goety still checks the actual stack against the block. */
public final class PrisonerMiningEligibility {
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM,
            Objects.requireNonNull(ResourceLocation.tryBuild(CryptLibrary.MOD_ID, "prisoner_mining_tools")));
    private static final Map<ResourceLocation, Predicate<ItemStack>> REGISTERED = new LinkedHashMap<>();
    private static volatile List<Predicate<ItemStack>> rules = List.of();

    private PrisonerMiningEligibility() {}

    /** Register during initialization on both sides. Rules must not mutate or retain stacks.
     * The first true result extends eligibility. False never vetoes a tag or another rule. */
    public static synchronized void register(ResourceLocation id, Predicate<ItemStack> rule) {
        if (REGISTERED.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(rule)) != null) {
            throw new IllegalArgumentException("Duplicate prisoner mining rule: " + id);
        }
        rules = List.copyOf(REGISTERED.values());
    }

    public static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(net.minecraft.tags.ItemTags.PICKAXES) || matchesAdditional(stack));
    }

    public static boolean matchesAdditional(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(TOOLS)) return true;
        for (var rule : rules) if (rule.test(stack)) return true;
        return false;
    }
}
