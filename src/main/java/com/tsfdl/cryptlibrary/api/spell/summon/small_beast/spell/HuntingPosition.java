package com.tsfdl.cryptlibrary.api.spell.summon.small_beast.spell;

/** 按巫法狩猎聚晶原生分支排序，LAST 仅在所有条件失败、即将使用黑狼时执行。 */
public enum HuntingPosition {
    BEFORE_SKELETON_WOLF,
    BEFORE_STORMHOUND,
    BEFORE_TWILIGHT_GOAT,
    BEFORE_SNAPPER,
    BEFORE_WINTER_WOLF,
    BEFORE_HELLHOUND,
    LAST
}
