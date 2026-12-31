package com.tsfdl.cryptlibrary.common.entity.compatibility;

import com.tsfdl.cryptlibrary.api.entity.compatibility.PrisonerMiningEligibility;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/** 注册时发布不可变快照，查询时直接读取当前物品标签和注册规则。 */
public final class PrisonerMiningRules {
    private static final Map<ResourceLocation, Predicate<ItemStack>> REGISTERED = new LinkedHashMap<>();
    private static volatile List<Predicate<ItemStack>> rules = List.of();

    private PrisonerMiningRules() {}

    public static synchronized void register(ResourceLocation id, Predicate<ItemStack> rule) {
        if (REGISTERED.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(rule)) != null) {
            throw new IllegalArgumentException("Duplicate prisoner mining rule: " + id);
        }
        rules = List.copyOf(REGISTERED.values());
    }

    public static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ItemTags.PICKAXES) || matchesAdditional(stack));
    }

    public static boolean matchesAdditional(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(PrisonerMiningEligibility.TOOLS)) return true;
        for (var rule : rules) if (rule.test(stack)) return true;
        return false;
    }
}
