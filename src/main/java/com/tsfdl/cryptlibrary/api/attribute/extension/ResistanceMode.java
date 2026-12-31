package com.tsfdl.cryptlibrary.api.attribute.extension;

/** 同组中两种模式各自注册，允许同时提供，不改变实体或其他修饰符的设置。 */
public enum ResistanceMode {
    /** 无需对应长袍，仍须满足伤害类型、施法状态等原生条件。 */
    INDEPENDENT,
    /** 仅在巫法实际进入对应长袍的减伤分支时生效。 */
    REQUIRE_ROBE
}
