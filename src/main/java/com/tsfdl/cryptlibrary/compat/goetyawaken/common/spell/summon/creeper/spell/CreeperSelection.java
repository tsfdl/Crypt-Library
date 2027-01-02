package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.creeper.spell;

import com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.creeper.spell.CreeperPosition;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;

/** 伏临的独立候选表，不直接链接可选模组的法术类。 */
public final class CreeperSelection {
    private CreeperSelection() {}

    public static final DirectSelection.Route<CreeperPosition> ROUTE =
            new DirectSelection.Route<>("com.k1sak1.goetyawaken.common.magic.spells.wild.CreeperSpell",
                    "crypt_library:creeper_independent", CreeperPosition.values());
}
