package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.handler.SoulUsingItemHandler;
import com.tsfdl.cryptlibrary.CryptLibrary;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

/** 实体聚晶随装备标签保存和同步。预约的解析结果只在内存中，不占用装备的 ITEM_HANDLER。 */
public final class WandData {
    private static final String STORED_FOCUS = "StoredFocus";
    private static final ResourceLocation KEY = new ResourceLocation(CryptLibrary.MOD_ID, "wand");
    private static final Capability<Cache> CACHE = CapabilityManager.get(new CapabilityToken<>() {});
    private static final Map<ItemStack, Cache> EARLY = new WeakHashMap<>();

    private WandData() {}

    public static void init(IEventBus bus) {
        bus.addListener(WandData::register);
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, WandData::attach);
    }

    private static void register(RegisterCapabilitiesEvent event) {
        event.register(Cache.class);
    }

    private static void attach(AttachCapabilitiesEvent<ItemStack> event) {
        if (!WandRegistry.needsProxy(event.getObject())) return;
        Provider provider = new Provider();
        event.addCapability(KEY, provider);
        event.addListener(provider.cache::invalidate);
    }

    private static final class Provider implements ICapabilityProvider {
        private final LazyOptional<Cache> cache = LazyOptional.of(Cache::new);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return CACHE.orEmpty(cap, cache);
        }
    }

    private static final class Cache {
        private FocusSlot slot;

        FocusSlot handler(ItemStack stack) {
            if (slot == null) slot = new FocusSlot(stack);
            slot.refresh(stack);
            return slot;
        }
    }

    // EARLY 使用弱键，处理器也不能反向持有宿主。聚晶槽与原装备的物品容器始终分离。
    private static final class FocusSlot extends SoulUsingItemHandler {
        private final WeakReference<ItemStack> owner;
        @Nullable
        private CompoundTag snapshot;
        private boolean unreadable;

        FocusSlot(ItemStack owner) {
            super(ItemStack.EMPTY);
            this.owner = new WeakReference<>(owner);
        }

        void refresh(ItemStack stack) {
            CompoundTag saved = storedFocus(stack);
            if (saved == snapshot) return;
            // 同一物品栈收到新的同步标签时，从该标签重建。反序列化不能触发回写。
            ItemStack focus = saved == null ? ItemStack.EMPTY : ItemStack.of(saved.copy());
            // 缺少聚晶所属模组时保留原始数据，不把加载失败当成取出操作。
            unreadable = saved != null && (focus.isEmpty() || !isItemValid(0, focus));
            stacks.set(0, unreadable ? ItemStack.EMPTY : focus);
            snapshot = saved;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ItemStack stack = owner.get();
            if (stack != null && WandRegistry.needsProxy(stack)) save(stack);
        }

        void save(ItemStack stack) {
            // 旧的处理器不得覆盖已经由服务器同步或被另一操作替换的标签。
            if (unreadable || snapshot != storedFocus(stack)) return;
            ItemStack focus = getSlot();
            if (focus.isEmpty()) {
                if (snapshot != null) {
                    write(stack, stack.getOrCreateTag()).remove(STORED_FOCUS);
                    snapshot = null;
                }
                return;
            }
            CompoundTag saved = focus.save(new CompoundTag());
            if (saved.equals(snapshot)) return;
            write(stack, stack.getOrCreateTag()).put(STORED_FOCUS, saved);
            snapshot = saved;
        }
    }

    public static SoulUsingItemHandler handler(ItemStack stack) {
        return cache(stack).handler(stack);
    }

    // 某些附属取消 setResolvedFocus，不能靠设置空栈清除旧引用。实体槽仍由装备标签重建。
    public static void clearReservationCache(ItemStack stack) {
        Cache cache = cache(stack);
        if (cache.slot != null && cache.slot.getSlot().isEmpty()) cache.slot = null;
    }

    private static Cache cache(ItemStack stack) {
        Cache cache = stack.getCapability(CACHE).orElse(null);
        if (cache != null) return cache;
        // 物品注册前已构造的栈无法补挂 Capability。只为实际使用的早期栈保留弱键缓存。
        synchronized (EARLY) {
            return EARLY.computeIfAbsent(stack, ignored -> new Cache());
        }
    }

    @Nullable
    private static CompoundTag storedFocus(ItemStack stack) {
        CompoundTag data = read(stack, stack.getTag());
        return data != null && data.get(STORED_FOCUS) instanceof CompoundTag saved ? saved : null;
    }

    public static boolean hasStoredFocus(ItemStack stack) {
        return WandRegistry.needsProxy(stack) && storedFocus(stack) != null;
    }

    public static boolean canEditFocus(ItemStack stack) {
        return !hasStoredFocus(stack) || !cache(stack).handler(stack).unreadable;
    }

    // 聚晶自身的 tick 和法术能直接修改 NBT，此时 ItemStackHandler 不会收到换槽通知。
    static void flush(ItemStack stack) {
        if (!hasStoredFocus(stack)) return;
        FocusSlot slot = cache(stack).slot;
        if (slot != null) slot.save(stack);
    }

    @Nullable
    public static CompoundTag read(ItemStack stack, @Nullable CompoundTag root) {
        if (!WandRegistry.needsProxy(stack) || root == null) return root;
        CompoundTag library = root.getCompound(CryptLibrary.MOD_ID);
        return library.contains("wand", Tag.TAG_COMPOUND) ? library.getCompound("wand") : null;
    }

    public static CompoundTag write(ItemStack stack, CompoundTag root) {
        if (!WandRegistry.needsProxy(stack)) return root;
        return child(child(root, CryptLibrary.MOD_ID), "wand");
    }

    private static CompoundTag child(CompoundTag parent, String key) {
        if (!parent.contains(key)) parent.put(key, new CompoundTag());
        if (!parent.contains(key, Tag.TAG_COMPOUND)) {
            throw new IllegalStateException("魔杖数据节点类型冲突：" + key);
        }
        return parent.getCompound(key);
    }
}
