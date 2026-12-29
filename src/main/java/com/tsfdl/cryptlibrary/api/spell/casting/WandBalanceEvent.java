package com.tsfdl.cryptlibrary.api.spell.casting;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

/**
 * Goety 2.5.62.2 每次检查魔杖所需的灵魂能量时在当前逻辑侧发布。
 * 客户端也会检查余额以决定表现。事件只改变本次判定，扣费由原生流程完成。
 */
public abstract class WandBalanceEvent extends Event {
    private final Player player;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final int required;
    private final boolean nativeResult;

    private WandBalanceEvent(Player player, LivingEntity caster, ItemStack wand, int required, boolean nativeResult) {
        this.player = player;
        this.caster = caster;
        this.wand = wand;
        this.required = required;
        this.nativeResult = nativeResult;
    }

    public Player getPlayer() { return player; }
    public LivingEntity getCaster() { return caster; }
    public ItemStack getWand() { return wand; }
    public int getRequired() { return required; }
    public boolean getNativeResult() { return nativeResult; }

    /** 仅在原生余额不足时发布。允许代理供能不会转移或消耗灵魂能量。 */
    public static final class ProxySupply extends WandBalanceEvent {
        private boolean allowed;

        private ProxySupply(Player player, LivingEntity caster, ItemStack wand, int required) {
            super(player, caster, wand, required, false);
        }

        public void allow() { allowed = true; }
        public boolean isAllowed() { return allowed; }
    }

    /** 每次检查最后发布，即使没有任何供能来源通过。否决不可撤回。 */
    public static final class DenySupply extends WandBalanceEvent {
        private final boolean proxySupplied;
        private boolean denied;

        private DenySupply(Player player, LivingEntity caster, ItemStack wand, int required,
                           boolean nativeResult, boolean proxySupplied) {
            super(player, caster, wand, required, nativeResult);
            this.proxySupplied = proxySupplied;
        }

        public boolean isProxySupplied() { return proxySupplied; }
        public boolean getPreviousResult() { return getNativeResult() || proxySupplied; }
        public void deny() { denied = true; }
        public boolean isDenied() { return denied; }
    }

    public static boolean decide(Player player, LivingEntity caster, ItemStack wand, int required, boolean nativeResult) {
        boolean proxySupplied = false;
        if (!nativeResult) {
            var proxy = new ProxySupply(player, caster, wand, required);
            MinecraftForge.EVENT_BUS.post(proxy);
            proxySupplied = proxy.isAllowed();
        }
        var veto = new DenySupply(player, caster, wand, required, nativeResult, proxySupplied);
        MinecraftForge.EVENT_BUS.post(veto);
        return veto.getPreviousResult() && !veto.isDenied();
    }
}
