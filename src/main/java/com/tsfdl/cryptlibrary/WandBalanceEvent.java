package com.tsfdl.cryptlibrary;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

/** A balance comparison on the current logical side. This callback does not change the actual charge. */
public final class WandBalanceEvent extends Event {
    private final Player player;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final int required;
    private final boolean nativeResult;
    private boolean allow;
    private boolean deny;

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
    public void allow() { allow = true; }
    public void deny() { deny = true; }

    public static boolean decide(Player player, LivingEntity caster, ItemStack wand, int required, boolean nativeResult) {
        var event = new WandBalanceEvent(player, caster, wand, required, nativeResult);
        MinecraftForge.EVENT_BUS.post(event);
        return event.allow || (!event.deny && nativeResult);
    }
}
