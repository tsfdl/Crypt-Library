package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.block_monster.spell;

import com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.block_monster.spell.RedstonePosition;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;

/** 红石的独立候选表，不直接链接可选模组的法术类。 */
public final class RedstoneSelection {
    private RedstoneSelection() {}

    public static final DirectSelection.Route<RedstonePosition> ROUTE =
            new DirectSelection.Route<>("com.qiuyue.goetyominous.common.magic.spells.RedstoneSpell",
                    "crypt_library:redstone_independent", RedstonePosition.values());
}
