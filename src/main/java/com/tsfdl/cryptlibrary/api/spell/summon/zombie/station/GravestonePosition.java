package com.tsfdl.cryptlibrary.api.spell.summon.zombie.station;

/** 暗影墓碑的原生判定顺序。LAST 在默认僵尸之前执行。 */
public enum GravestonePosition {
    BEFORE_DROWNED,
    BEFORE_HUSK,
    BEFORE_FROZEN_ZOMBIE,
    BEFORE_JUNGLE_ZOMBIE,
    BEFORE_FRAYED,
    BEFORE_ZOMBIE_VINDICATOR,
    BEFORE_ZPIGLIN_BRUTE,
    BEFORE_ZPIGLIN,
    BEFORE_ZOMBIE_VILLAGER,
    LAST
}
