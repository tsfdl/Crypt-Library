package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import com.tsfdl.cryptlibrary.api.item.equipment.compatibility.WandProxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** 注册只保存物品及查询函数，不能把某次施法的栈或玩家保存在共享代理中。 */
public final class WandRegistry {
    private static final Map<Item, Entry> ENTRIES = new ConcurrentHashMap<>();
    private static final ThreadLocal<Set<ItemStack>> RESOLVING = new ThreadLocal<>();

    private WandRegistry() {}

    private record Entry(List<Function<ItemStack, List<SpellType>>> types,
                         String owner, Function<ItemStack, SpellType> primary, WandProxy proxy) {}

    public static synchronized WandProxy register(Item item, Function<ItemStack, List<SpellType>> types,
                                                   String owner, Function<ItemStack, SpellType> primary) {
        return merge(item, types, owner, primary, true).proxy();
    }

    public static synchronized void append(Item item, Function<ItemStack, List<SpellType>> types) {
        merge(item, types, null, null, false);
    }

    private static Entry merge(Item item, Function<ItemStack, List<SpellType>> types,
                               String owner, Function<ItemStack, SpellType> primary, boolean enable) {
        Objects.requireNonNull(types);
        var id = ForgeRegistries.ITEMS.getKey(Objects.requireNonNull(item));
        if (id == null || ForgeRegistries.ITEMS.getValue(id) != item || new ItemStack(item).getMaxStackSize() != 1) {
            throw new IllegalArgumentException("魔杖代理只能用于已注册且最大堆叠数为 1 的物品：" + id);
        }
        Entry old = ENTRIES.get(item);
        if (old != null && old.primary() != null && primary != null) {
            throw new IllegalStateException("魔杖主派系重复注册：" + id + " (" + old.owner() + ", " + owner + ")");
        }
        var providers = new ArrayList<Function<ItemStack, List<SpellType>>>();
        WandProxy proxy = null;
        if (old != null) {
            providers.addAll(old.types());
            proxy = old.proxy();
            if (primary == null) {
                primary = old.primary();
                owner = old.owner();
            }
        }
        if (!providers.contains(types)) providers.add(types);
        if (enable && proxy == null) proxy = new WandDelegate(item);
        var entry = new Entry(List.copyOf(providers), owner, primary, proxy);
        ENTRIES.put(item, entry);
        return entry;
    }

    /** 已实现 IWand 的物品继续使用原生身份、数据、容器和同步。 */
    public static boolean needsProxy(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof IWand) return false;
        Entry entry = ENTRIES.get(stack.getItem());
        return entry != null && entry.proxy() != null;
    }

    public static boolean acceptFocus(boolean original, ItemStack stack) {
        return original || needsProxy(stack);
    }

    @Nullable
    static SpellType primary(ItemStack stack) {
        SpellType original = stack.getItem() instanceof IWand wand ? wand.getSpellType() : null;
        return primary(stack, original);
    }

    static List<SpellType> types(ItemStack stack) {
        List<SpellType> original = stack.getItem() instanceof IWand wand ? wand.getSpellTypes() : List.of();
        return types(stack, original);
    }

    // 由加载服务在原调用之后传入接收者、唯一来源栈和原结果。物品已更换时不能套用旧派系。
    @Nullable
    public static SpellType resolveFactionQuery(IWand wand, ItemStack stack, @Nullable SpellType original) {
        return stack.getItem() == wand ? primary(stack, original) : original;
    }

    public static List<SpellType> resolveFactionQuery(IWand wand, ItemStack stack, List<SpellType> original) {
        return stack.getItem() == wand ? types(stack, original) : original;
    }

    @Nullable
    private static SpellType primary(ItemStack stack, @Nullable SpellType original) {
        Entry entry = ENTRIES.get(stack.getItem());
        if (entry == null || entry.primary() == null || !enter(stack)) return original;
        try {
            SpellType primary = entry.primary().apply(stack);
            return primary != null ? primary : original;
        } finally {
            leave(stack);
        }
    }

    private static List<SpellType> types(ItemStack stack, List<SpellType> original) {
        Entry entry = ENTRIES.get(stack.getItem());
        if (entry == null || !enter(stack)) return original;
        try {
            var types = new LinkedHashSet<>(original);
            if (entry.primary() != null) types.add(entry.primary().apply(stack));
            for (var provider : entry.types()) types.addAll(provider.apply(stack));
            types.remove(null);
            return List.copyOf(types);
        } finally {
            leave(stack);
        }
    }

    // 提供者可能再次调用第三方查询。同一栈递归时只返回原结果，双持的另一栈仍可独立解析。
    private static boolean enter(ItemStack stack) {
        Set<ItemStack> active = RESOLVING.get();
        if (active == null) {
            active = Collections.newSetFromMap(new IdentityHashMap<>());
            RESOLVING.set(active);
        }
        return active.add(stack);
    }

    private static void leave(ItemStack stack) {
        Set<ItemStack> active = RESOLVING.get();
        active.remove(stack);
        if (active.isEmpty()) RESOLVING.remove();
    }

    // 非 IWand 在本体的 instanceof 处短路，无法进入无参查询。只为这类代理补判。
    public static boolean matchesProxy(boolean original, ItemStack stack, SpellType type) {
        return original || (type != null && needsProxy(stack) && types(stack).contains(type));
    }
}
