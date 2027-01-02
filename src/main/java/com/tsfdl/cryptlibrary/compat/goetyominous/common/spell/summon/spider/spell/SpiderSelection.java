package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.spider.spell;

import com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.spider.spell.SpiderPosition;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;

/** 垂丝的独立候选表，不直接链接可选模组的法术类。 */
public final class SpiderSelection {
    private SpiderSelection() {}

    public static final DirectSelection.Route<SpiderPosition> ROUTE =
            new DirectSelection.Route<>("com.qiuyue.goetyominous.common.magic.spells.SpiderSpell",
                    "crypt_library:spider_independent", SpiderPosition.values());
}
