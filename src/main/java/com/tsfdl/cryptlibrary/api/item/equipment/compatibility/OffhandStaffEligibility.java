package com.tsfdl.cryptlibrary.api.item.equipment.compatibility;

import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.OffhandStaffRules;
import java.util.function.BiPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Goety 2.5.62.2 的副手近战增伤资格，与魔杖代理注册和派系加成相互独立。
 * 在两端公共初始化阶段用带命名空间的稳定 ID 登记。同类规则的 ID 重复时抛出异常。
 * 规则接收玩家和实际副手栈，在巫法原有玩家刻中、配置检查前运行。配置关闭时仍可能调用规则。
 * 巫法自行检查配置及挂载或移除加成。规则在两端应得出一致结果，
 * 不得修改或持有玩家、物品栈，也不要在回调中增删属性。
 */
public final class OffhandStaffEligibility {
    private OffhandStaffEligibility() {}

    /**
     * 添加补充资格。仅在原生 DarkStaff 判定未通过且副手非空时查询。
     * 按登记顺序取首个 true，返回 false 不否决其他规则。
     */
    public static void register(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
        OffhandStaffRules.register(id, rule);
    }

    /**
     * 原生或补充资格通过后，统一按登记顺序检查一次禁用规则。首个 true 否决本次资格。
     * 条件解除后由巫法下一次判定恢复，不影响施法或其他攻击伤害修饰符。
     */
    public static void registerDisable(ResourceLocation id, BiPredicate<Player, ItemStack> rule) {
        OffhandStaffRules.registerDisable(id, rule);
    }

    /** 仅查询未被禁用的补充资格，不包含原生 DarkStaff 判断或配置开关。 */
    public static boolean matches(Player player) {
        return OffhandStaffRules.matchesAdditional(player);
    }
}
