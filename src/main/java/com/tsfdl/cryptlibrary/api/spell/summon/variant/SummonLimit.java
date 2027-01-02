package com.tsfdl.cryptlibrary.api.spell.summon.variant;

/** 仅用于特殊候选的非数值上限选项。 */
public enum SummonLimit {
    /**
     * 跳过通用数量检查和扩容，不占原生类别名额，也不改变潜行召回。
     * 附属须自行限制数量，可通过 require 提供资格判断，否则没有通用上限。
     */
    BYPASS
}
