package com.tsfdl.cryptlibrary.api.entity.compatibility;

import com.tsfdl.cryptlibrary.CryptLibrary;
import com.tsfdl.cryptlibrary.common.entity.compatibility.PrisonerMiningRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Goety 2.5.62.2 囚徒采矿工具准入。通过资格检查后，出矿仍取决于真实主手物品栈对目标方块的判断。
 */
public final class PrisonerMiningEligibility {
    /** 数据包可在此物品标签中追加单个物品或整组标签。 */
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM,
            Objects.requireNonNull(ResourceLocation.tryBuild(CryptLibrary.MOD_ID, "prisoner_mining_tools")));

    private PrisonerMiningEligibility() {}

    /**
     * 在模组初始化期间于两端注册，使用唯一且稳定的命名空间 ID，重复 ID 抛出异常。
     * 规则按注册顺序短路，返回 false 不能否决其他来源。请勿修改或保留收到的物品栈。
     */
    public static void register(ResourceLocation id, Predicate<ItemStack> rule) {
        PrisonerMiningRules.register(id, rule);
    }

    /** 非空栈满足原版镐标签、专用标签或任一注册规则即可。 */
    public static boolean matches(ItemStack stack) {
        return PrisonerMiningRules.matches(stack);
    }

    /** 只检查专用标签和注册规则，供已有原生工具判断的调用方追加资格。 */
    public static boolean matchesAdditional(ItemStack stack) {
        return PrisonerMiningRules.matchesAdditional(stack);
    }
}
