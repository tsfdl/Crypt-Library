package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.handler.SoulUsingItemHandler;
import com.tsfdl.cryptlibrary.CryptLibrary;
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

/** 杖侧持久数据随原栈同步，临时解析缓存既不序列化也不占用装备的 ITEM_HANDLER。 */
public final class WandData {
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

    // 代理只保存解析结果，不存实体聚晶。不能让缓存通过 handler 反向强引用早期栈。
    private static final class Cache extends SoulUsingItemHandler {
        Cache() {
            super(ItemStack.EMPTY);
        }

        @Override
        protected void onContentsChanged(int slot) {
            // 原实现会向宿主根标签写 goety-dirty，缓存没有需要同步的实体槽。
        }
    }

    public static SoulUsingItemHandler handler(ItemStack stack) {
        Cache cache = stack.getCapability(CACHE).orElse(null);
        if (cache != null) return cache;
        // 物品注册前已构造的栈无法补挂 Capability。只为实际使用的早期栈保留弱键缓存。
        synchronized (EARLY) {
            return EARLY.computeIfAbsent(stack, ignored -> new Cache());
        }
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
