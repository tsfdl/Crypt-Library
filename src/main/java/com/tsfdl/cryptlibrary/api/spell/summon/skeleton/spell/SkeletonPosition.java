package com.tsfdl.cryptlibrary.api.spell.summon.skeleton.spell;

/**
 * 骨质聚晶。特殊杖和环境为互斥的两条原生路线。
 * STAFF_LAST 仅在特殊杖分支全部失败时检查，LAST 仅在环境分支全部失败时检查。
 * 凋灵骷髅前的位置在原生结构和研究判定之前。
 */
public enum SkeletonPosition {
    BEFORE_FROST_STAFF,
    BEFORE_STORM_STAFF,
    BEFORE_WILD_STAFF,
    BEFORE_NETHER_STAFF,
    BEFORE_ABYSS_STAFF,
    BEFORE_OMINOUS_STAFF,
    STAFF_LAST,

    BEFORE_STRAY,
    BEFORE_SKELETON_PILLAGER,
    BEFORE_WITHER_SKELETON,
    BEFORE_MOSSY_SKELETON,
    BEFORE_SUNKEN_SKELETON,
    BEFORE_RATTLED,
    LAST
}
