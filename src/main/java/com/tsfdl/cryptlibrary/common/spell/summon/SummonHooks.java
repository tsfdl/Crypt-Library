package com.tsfdl.cryptlibrary.common.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.hostile.servants.Malghast;
import com.Polarice3.Goety.common.entities.neutral.Minion;
import com.Polarice3.Goety.common.entities.neutral.Owned;
import com.tsfdl.cryptlibrary.api.spell.summon.WandSummonEvent;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** 只沿当前魔杖 SpellResult 的同步召唤路径派发，不从手持物或实体入世界事件推断来源。 */
public final class SummonHooks {
    private SummonHooks() {}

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
