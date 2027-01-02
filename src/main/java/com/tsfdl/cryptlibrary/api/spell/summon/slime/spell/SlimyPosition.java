package com.tsfdl.cryptlibrary.api.spell.summon.slime.spell;

/** 黏泞聚晶原生顺序。STAFF_LAST 仅在杖分支都失败时检查，LAST 仅在环境分支都失败时检查。 */
public enum SlimyPosition {
    BEFORE_ABYSS_STAFF,
    BEFORE_NECROMANCY_STAFF,
    BEFORE_NETHER_STAFF,
    STAFF_LAST,
    BEFORE_WATER,
    BEFORE_NETHER,
    BEFORE_CRYPT,
    LAST
}
