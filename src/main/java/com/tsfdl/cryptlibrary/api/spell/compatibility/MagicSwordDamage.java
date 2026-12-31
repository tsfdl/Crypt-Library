package com.tsfdl.cryptlibrary.api.spell.compatibility;

import com.tsfdl.cryptlibrary.common.spell.compatibility.MagicSwordDamageHooks;
import net.minecraft.world.item.ItemStack;

/** Goety 2.5.62.2 魔力剑投射物的基础伤害查询。 */
public final class MagicSwordDamage {
    private MagicSwordDamage() {}

    /**
     * 命中时、原生附魔加成前读取投射物携带的物品栈。仅识别主手标准基础攻击力的加法修饰符，零值有效。
     * 空栈、SwordItem 及没有有效基础值的物品保留传入值。不判定发射资格，不计算持有者或附魔加成。
     *
     * @param stack 投射物携带的物品栈
     * @param original 巫法当前的基础伤害
     * @return 匹配到的基础攻击力，未匹配时返回 original
     */
    public static float readBaseDamage(ItemStack stack, float original) {
        return MagicSwordDamageHooks.readBaseDamage(stack, original);
    }
}
