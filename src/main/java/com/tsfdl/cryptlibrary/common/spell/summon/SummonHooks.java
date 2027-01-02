package com.tsfdl.cryptlibrary.common.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.hostile.servants.Malghast;
import com.Polarice3.Goety.common.entities.neutral.Minion;
import com.Polarice3.Goety.common.entities.neutral.Owned;
import com.tsfdl.cryptlibrary.api.spell.summon.WandSummonEvent;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;

/** 只沿当前魔杖 SpellResult 的同步召唤路径派发，不从手持物或实体入世界事件推断来源。 */
public final class SummonHooks {
    private SummonHooks() {}

    /** 各接点共用当前施法的去重记录。工厂只负责创建公开事件，不持有施法上下文。 */
    public static void dispatch(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summoned,
                                Integer potency, Function<SummonData, WandSummonEvent> factory) {
        var cast = CastContext.claimSummon(level, caster, spell, summoned);
        if (cast == null) return;
        // 显式零强效同样有效，只有未提供实际强效的路径才读取 SpellStat。
        var data = new SummonData(level, caster, cast.wand(), spell, cast.stats(), summoned,
                potency != null ? potency : cast.stats().getPotency());
        try {
            MinecraftForge.EVENT_BUS.post(factory.apply(data));
        } finally {
            data.close();
        }
    }

    public static void afterBuff(ISpell spell, LivingEntity caster, LivingEntity summoned, int potency) {
        if (summoned != null && summoned.level() instanceof ServerLevel level) {
            WandSummonEvent.fire(level, caster, spell, summoned, potency);
        }
    }

    public static void onSummonSap(ISpell spell, LivingEntity caster, LivingEntity summoned) {
        // 只补 Minion 和恶魂家族。幻翼在入世界前另取实际强效，不能在此抢先派发。
        if (!(summoned instanceof Owned owned) || !(owned instanceof Minion || owned instanceof Malghast)
                || caster == null
                || summoned.isAddedToWorld() || summoned.isRemoved()
                || !(summoned.level() instanceof ServerLevel level)
                || !caster.getUUID().equals(owned.getOwnerId())) return;
        if (owned instanceof Malghast && CastContext.deferGhast(level, caster, spell, summoned)) return;
        // SummonSap 没有最终强效参数，不重算聚晶附魔，也不修改原生法术参数。
        WandSummonEvent.fire(level, caster, spell, summoned, null);
    }
}
