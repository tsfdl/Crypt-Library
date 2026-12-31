package com.tsfdl.cryptlibrary.common.block.compatibility;

import com.tsfdl.cryptlibrary.CryptLibrary;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 仅保存初始化期间登记的规则，每次从实际栈查询标签，保留数据包重载后的结果。 */
public final class SoulMenderRules {
    public static final TagKey<Item> REPAIRABLE = TagKey.create(Registries.ITEM,
            new ResourceLocation(CryptLibrary.MOD_ID, "soul_mender_repairable"));
    private static final CopyOnWriteArrayList<Predicate<ItemStack>> RULES = new CopyOnWriteArrayList<>();

    private SoulMenderRules() {}

    public static void register(Predicate<ItemStack> rule) {
        RULES.addIfAbsent(Objects.requireNonNull(rule));
    }

    public static boolean matchesAdditional(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(REPAIRABLE)) return true;
        for (var rule : RULES) {
            if (rule.test(stack)) return true;
        }
        return false;
    }
}
