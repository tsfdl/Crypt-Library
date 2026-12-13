package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.common.items.curios.OminousCharmItem;
import com.Polarice3.Goety.utils.CuriosFinder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.BooleanSupplier;

@Mod.EventBusSubscriber(modid = CryptLibrary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GlobalBadOmenEvents {
    private record CharmReturn(Player player, MobEffectInstance effect, CharmReturn previous) {}
    private static final ThreadLocal<CharmReturn> ACTIVE = new ThreadLocal<>();

    private GlobalBadOmenEvents() {}

    /** Only the exact returned instance is exempt; another effect in the same tick is not. */
    public static boolean withCharmReturn(Player player, MobEffectInstance effect, BooleanSupplier original) {
        if (player.level().isClientSide()) return original.getAsBoolean();
        CharmReturn previous = ACTIVE.get();
        ACTIVE.set(new CharmReturn(player, effect, previous));
        try {
            return original.getAsBoolean();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    @SubscribeEvent
    public static void absorbBadOmen(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect.getEffect() != MobEffects.BAD_OMEN) return;
        for (CharmReturn frame = ACTIVE.get(); frame != null; frame = frame.previous()) {
            if (frame.player() == player && frame.effect() == effect) return;
        }

        var charm = CuriosFinder.findCurioInAll(player, ModItems.OMINOUS_CHARM.get());
        if (charm.isEmpty()) return;
        // Goety caps storage; a full charm still blocks the incoming effect.
        OminousCharmItem.increaseOmenLevel(charm, 1);
        event.setResult(Event.Result.DENY);
    }
}
