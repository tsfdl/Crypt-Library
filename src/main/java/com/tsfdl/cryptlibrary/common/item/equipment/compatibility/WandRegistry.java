package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import com.tsfdl.cryptlibrary.api.item.equipment.compatibility.WandProxy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** 注册只保存物品及查询函数，不能把某次施法的栈或玩家保存在共享代理中。 */
public final class WandRegistry {
    private static final Map<Item, Entry> ENTRIES = new ConcurrentHashMap<>();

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

    public static boolean hasEntry(ItemStack stack) {
        return ENTRIES.containsKey(stack.getItem());
    }

    @Nullable
    static SpellType primary(ItemStack stack) {
        Entry entry = ENTRIES.get(stack.getItem());
        if (entry != null && entry.primary() != null) return entry.primary().apply(stack);
        return stack.getItem() instanceof IWand wand ? wand.getSpellType() : null;
    }

    static List<SpellType> types(ItemStack stack) {
        var types = new LinkedHashSet<SpellType>();
        if (stack.getItem() instanceof IWand wand) types.addAll(wand.getSpellTypes());
        Entry entry = ENTRIES.get(stack.getItem());
        if (entry != null) {
            if (entry.primary() != null) types.add(entry.primary().apply(stack));
            for (var provider : entry.types()) types.addAll(provider.apply(stack));
        }
        types.remove(null);
        return List.copyOf(types);
    }

    // 本体已命中的派系及启示录的提前成功结果无需二次查询。
    public static boolean matches(boolean original, ItemStack stack, SpellType type) {
        if (original) return true;
        Entry entry = ENTRIES.get(stack.getItem());
        if (entry == null || (entry.proxy() == null && !(stack.getItem() instanceof IWand))) return false;
        if (type == null) return false;
        if (entry.primary() != null && type == entry.primary().apply(stack)) return true;
        for (var provider : entry.types()) {
            if (provider.apply(stack).contains(type)) return true;
        }
        return false;
    }
}
