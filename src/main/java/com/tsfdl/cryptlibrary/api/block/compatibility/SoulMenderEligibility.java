package com.tsfdl.cryptlibrary.api.block.compatibility;

import com.tsfdl.cryptlibrary.common.block.compatibility.SoulMenderRules;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Goety 2.5.62.2 灵魂修补器的额外准入规则。保留本体的损坏检查、图腾分支及实际修补流程。
 * 仅应放行支持标准耐久读写的物品，规则本身不执行修复。
 */
public final class SoulMenderEligibility {
    /** 物品标签 crypt_library:soul_mender_repairable，允许其他数据包追加物品。 */
    public static final TagKey<Item> REPAIRABLE = SoulMenderRules.REPAIRABLE;

    private SoulMenderEligibility() {}

    /**
     * 在两端公共初始化阶段登记一次。规则应在两端返回相同结果，不修改或持有传入的物品栈。
     * 同一规则对象重复登记只保留一份。返回 false 继续检查其余规则，不能否决已有资格。
     */
    public static void register(Predicate<ItemStack> rule) {
        SoulMenderRules.register(rule);
    }

    /**
     * 仅查询额外资格，先查物品标签，再按登记顺序查规则，任一命中即返回 true。
     * 不检查物品是否损坏，也不包含本体已允许的物品和图腾的特殊判定。
     */
    public static boolean matchesAdditional(ItemStack stack) {
        return SoulMenderRules.matchesAdditional(stack);
    }
}
