package com.tsfdl.cryptlibrary.api.spell.summon.wraith.spell;

/** 骇人聚晶按原生判定顺序逐只选种。荒野命中时不会进入后面的环境路线。 */
public enum WraithPosition {
    BEFORE_WILD_STAFF,
    BEFORE_BORDER_WRAITH,
    BEFORE_MUCK_WRAITH,
    /** 边境结构和沼泽判定都失败，即将使用默认幽灵。 */
    LAST
}
