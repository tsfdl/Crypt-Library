package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 只决定巫法此次是否采用副手加成，不自行挂载属性或监听玩家刻。 */
public final class OffhandStaffRules {
    private static final Rules ADDITIONAL = new Rules();
    private static final Rules DISABLED = new Rules();

    private OffhandStaffRules() {}

    public static void register(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
        ADDITIONAL.register(id, rule);
    }

    public static void registerDisable(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
        DISABLED.register(id, rule);
    }

    public static boolean matchesAdditional(Player player) {
        return resolve(player, false);
    }

    public static boolean resolve(Player player, boolean original) {
        // 未登记会改变原生判定的规则时，直接沿用本体结果。
        if (original && DISABLED.isEmpty()) return true;
        if (!original && ADDITIONAL.isEmpty()) return false;

        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty()) return false;
        boolean eligible = original || ADDITIONAL.anyMatch(player, offhand);
        return eligible && !DISABLED.anyMatch(player, offhand);
    }

    private static final class Rules {
        private final Map<ResourceLocation, BiPredicate<Player, ItemStack>> registered = new LinkedHashMap<>();
        private volatile List<BiPredicate<Player, ItemStack>> snapshot = List.of();

        // 只在登记时复制列表，玩家刻中读取有序快照，不持锁执行附属回调。
        synchronized void register(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
            if (registered.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(rule)) != null) {
                throw new IllegalArgumentException("副手魔杖规则 ID 重复：" + id);
            }
            snapshot = List.copyOf(registered.values());
        }

        boolean isEmpty() {
            return snapshot.isEmpty();
        }

        boolean anyMatch(Player player, ItemStack offhand) {
            for (var rule : snapshot) {
                if (rule.test(player, offhand)) return true;
            }
            return false;
        }
    }
}
