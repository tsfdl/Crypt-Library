package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tsfdl.cryptlibrary.network.WandUseNetwork;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import org.jetbrains.annotations.Nullable;

/** 只在代理调用内补足丢失的实际栈。持续状态不持有玩家、世界或物品栈。 */
public final class WandUse {
    private record Call(LivingEntity caster, ItemStack stack) {}
    private record Use(InteractionHand hand, Item item) {}
    private static final ThreadLocal<Call> CALL = new ThreadLocal<>();
    private static final Map<LivingEntity, Use> ACTIVE = Collections.synchronizedMap(new WeakHashMap<>());

    private WandUse() {}

    public static void init() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(WandUse::beforeStart);
        bus.addListener(WandUse::destroyed);
        bus.addListener(WandUse::finished);
        bus.addListener(WandUse::leaving);
    }

    // Forge 47.4.10 对已空的使用栈不调用 onStopUsing。新一轮使用之前兜底清理旧标记。
    // 客户端可能在 Start 之前刚收到本次施法包，不能把它当成上一轮残留。
    private static void beforeStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isUsingItem()) {
            Use previous = ACTIVE.get(player);
            if (previous != null) stopped(player, previous.item());
        }
    }

    private static void destroyed(PlayerDestroyItemEvent event) {
        var player = event.getEntity();
        Use use = ACTIVE.get(player);
        if (use != null && event.getHand() == use.hand() && event.getOriginal().is(use.item())) {
            stopped(player, use.item());
        }
    }

    private static void finished(LivingEntityUseItemEvent.Finish event) {
        var entity = event.getEntity();
        Use use = ACTIVE.get(entity);
        if (use != null && entity.getUseItem().isEmpty() && event.getItem().is(use.item())) {
            stopped(entity, use.item());
        }
    }

    private static void leaving(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity entity) ACTIVE.remove(entity);
    }

    public interface Scope extends AutoCloseable {
        @Override void close();
    }

    public static Scope enter(@Nullable LivingEntity caster, ItemStack stack) {
        Call previous = CALL.get();
        boolean proxy = caster != null && WandRegistry.needsProxy(stack);
        if (proxy) CALL.set(new Call(caster, stack));
        else CALL.remove();
        return () -> {
            if (previous == null) CALL.remove();
            else CALL.set(previous);
            if (proxy && !caster.level().isClientSide) WandData.flush(stack);
        };
    }

    static void started(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (!(entity instanceof ServerPlayer player) || !WandRegistry.needsProxy(stack)) return;
        ACTIVE.put(player, new Use(hand, stack.getItem()));
        WandUseNetwork.broadcast(player, hand, stack.getItem(), true);
    }

    static void stopped(LivingEntity entity, Item item) {
        Use use = ACTIVE.get(entity);
        if (use == null || use.item() != item || !ACTIVE.remove(entity, use)) return;
        if (entity instanceof ServerPlayer player) {
            WandUseNetwork.broadcast(player, use.hand(), use.item(), false);
        }
    }

    public static void tracking(ServerPlayer viewer, ServerPlayer caster) {
        Use use = ACTIVE.get(caster);
        if (use != null && !active(caster).isEmpty()) {
            WandUseNetwork.send(viewer, caster, use.hand(), use.item());
        }
    }

    public static void receive(LivingEntity entity, InteractionHand hand, Item item, boolean started) {
        if (!entity.level().isClientSide) return;
        Use use = new Use(hand, item);
        if (started) ACTIVE.put(entity, use);
        else ACTIVE.remove(entity, use);
    }

    public static ItemStack active(LivingEntity entity) {
        if (!entity.isUsingItem()) return ItemStack.EMPTY;
        Use use = ACTIVE.get(entity);
        if (use == null || entity.getUsedItemHand() != use.hand()) return ItemStack.EMPTY;
        ItemStack stack = entity.getUseItem();
        return stack.is(use.item()) && entity.getItemInHand(use.hand()).is(use.item()) ? stack : ItemStack.EMPTY;
    }

    public static ItemStack current(LivingEntity entity) {
        Call call = CALL.get();
        if (call != null && entity == call.caster()) return call.stack();
        return active(entity);
    }

    // 客户端 Forge Start 在原版写入 useItem 之前触发，此时只认可服务端确认的手和物品。
    public static boolean starting(LivingEntity entity, ItemStack stack) {
        Use use = ACTIVE.get(entity);
        return use != null && stack.is(use.item()) && entity.getItemInHand(use.hand()) == stack;
    }

    /** 仅供聚晶轮盘、显示及服务端切换操作使用，按本体顺序重新检查双手。 */
    private static ItemStack managedWand(LivingEntity entity) {
        ItemStack main = entity.getMainHandItem();
        if (main.getItem() instanceof IWand || WandRegistry.needsProxy(main)) return main;
        ItemStack off = entity.getOffhandItem();
        return off.getItem() instanceof IWand || WandRegistry.needsProxy(off) ? off : ItemStack.EMPTY;
    }

    public static ItemStack selectWand(LivingEntity entity, Operation<ItemStack> original) {
        ItemStack wand = managedWand(entity);
        // 副手代理正在施法时，普通 findWand 会返回副手。聚晶管理仍应选择主手原生魔杖。
        return WandRegistry.needsProxy(wand) || !current(entity).isEmpty() ? wand : original.call(entity);
    }

    public static ItemStack selectFocus(LivingEntity entity, Operation<ItemStack> original) {
        ItemStack wand = managedWand(entity);
        if (!WandRegistry.needsProxy(wand) && current(entity).isEmpty()) return original.call(entity);
        return wand.isEmpty() ? ItemStack.EMPTY : IWand.resolveFocus(wand, entity);
    }

    /** 只替换局部判型使用的接收者，不更换栈、物品 ID 或容器。 */
    public static Item receiver(ItemStack stack, Item original) {
        return WandRegistry.needsProxy(stack) ? WandDelegate.wand() : original;
    }
}
