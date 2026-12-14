package com.tsfdl.cryptlibrary;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

/** A balance comparison on the current logical side. This callback does not change the actual charge. */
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

    /** 代理供能: posted only after a failed native check. Approval does not transfer or spend energy. */
    public static final class ProxySupply extends WandBalanceEvent {
        private boolean allowed;

        private ProxySupply(Player player, LivingEntity caster, ItemStack wand, int required) {
            super(player, caster, wand, required, false);
        }

        public void allow() { allowed = true; }
        public boolean isAllowed() { return allowed; }
    }

    /** 禁止供能: always posted last, even when neither source passed. A veto cannot be withdrawn. */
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
