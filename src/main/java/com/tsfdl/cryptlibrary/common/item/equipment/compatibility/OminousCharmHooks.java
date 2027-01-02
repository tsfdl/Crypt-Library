package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.common.items.curios.OminousCharmItem;
import com.Polarice3.Goety.utils.CuriosFinder;
import java.util.function.BooleanSupplier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 只补充巫法未直接存入不祥护符、仍尝试施加给玩家的不祥之兆。 */
public final class OminousCharmHooks {
    private record CharmReturn(Player player, MobEffectInstance effect, CharmReturn previous) {}

    private static final ThreadLocal<CharmReturn> ACTIVE = new ThreadLocal<>();

    private OminousCharmHooks() {}

    /** 仅放行原护符返还给该玩家的同一效果实例，嵌套调用结束或异常时恢复外层记录。 */
    public static boolean withCharmReturn(Player player, MobEffectInstance effect, BooleanSupplier original) {
        if (player.level().isClientSide) return original.getAsBoolean();
        CharmReturn previous = ACTIVE.get();
        ACTIVE.set(new CharmReturn(player, effect, previous));
        try {
            return original.getAsBoolean();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    /** 仅在原生资格通过后调用。返回 true 表示护符已接管本次施加。 */
    public static boolean absorbBadOmen(LivingEntity target, MobEffectInstance effect) {
        if (!(target instanceof Player player) || player.level().isClientSide) return false;
        if (effect.getEffect() != MobEffects.BAD_OMEN) return false;
        for (CharmReturn frame = ACTIVE.get(); frame != null; frame = frame.previous()) {
            if (frame.player() == player && frame.effect() == effect) return false;
        }

        var charm = CuriosFinder.findCurioInAll(player, ModItems.OMINOUS_CHARM.get());
        if (charm.isEmpty()) return false;
        // 沿用巫法的查找顺序和 5 级上限。每次外部施加只充 1 级，满级仍拦截。
        OminousCharmItem.increaseOmenLevel(charm, 1);
        return true;
    }
}
