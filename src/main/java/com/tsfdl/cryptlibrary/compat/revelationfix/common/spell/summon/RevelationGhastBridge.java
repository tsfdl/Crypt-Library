package com.tsfdl.cryptlibrary.compat.revelationfix.common.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.hostile.servants.Malghast;
import com.tsfdl.cryptlibrary.api.spell.summon.WandSummonEvent;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import net.minecraft.server.level.ServerLevel;

public final class RevelationGhastBridge {
    private RevelationGhastBridge() {}

    // 4.9 的两个分支在此共用 Operation.call(world, entity)。只读原参数，不判断光环或魔杖。
    public static void beforeCall(Object[] args, ISpell spell) {
        ServerLevel level = args.length == 2 && args[0] instanceof ServerLevel world ? world : null;
        Malghast selected = args.length == 2 && args[1] instanceof Malghast ghast ? ghast : null;
        var caster = CastContext.finishGhastSelection(spell, level, selected);
        if (caster == null || selected == null || selected.isAddedToWorld() || selected.isRemoved()
                || !caster.getUUID().equals(selected.getOwnerId())) return;
        WandSummonEvent.fire(level, caster, spell, selected, null);
    }
}
