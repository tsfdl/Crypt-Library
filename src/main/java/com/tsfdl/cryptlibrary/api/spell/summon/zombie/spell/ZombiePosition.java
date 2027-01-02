package com.tsfdl.cryptlibrary.api.spell.summon.zombie.spell;

/**
 * 腐烂聚晶。特殊杖和环境为互斥的两条原生路线。
 * STAFF_LAST 仅在特殊杖分支全部失败时检查，LAST 仅在环境分支全部失败时检查。
 * BEFORE_ZPIGLIN_BRUTE 位于下界分支内部，先于原生随机及结构判定。
 */
public enum ZombiePosition {
    BEFORE_FROST_STAFF,
    BEFORE_STORM_STAFF,
    BEFORE_WILD_STAFF,
    BEFORE_NETHER_STAFF,
    BEFORE_ABYSS_STAFF,
    BEFORE_OMINOUS_STAFF,
    STAFF_LAST,

    BEFORE_DROWNED,
    BEFORE_HUSK,
    BEFORE_ZPIGLIN,
    BEFORE_ZPIGLIN_BRUTE,
    BEFORE_ZOMBIE_VINDICATOR,
    BEFORE_ZOMBIE_VILLAGER,
    BEFORE_FROZEN_ZOMBIE,
    BEFORE_JUNGLE_ZOMBIE,
    BEFORE_FRAYED,
    LAST
}
