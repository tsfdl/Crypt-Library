package com.tsfdl.cryptlibrary.api.spell.compatibility;

import com.Polarice3.Goety.common.entities.projectiles.Fangs;
import com.tsfdl.cryptlibrary.common.spell.compatibility.FangsHeadHooks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Goety 2.5.62.2 尖牙斩首掉落扩展。在模组初始化期间、服务端首次加载数据前注册。
 * 规则和父类各自使用唯一且稳定的命名空间 ID，同类 ID 重复注册会抛出异常。
 */
public final class FangsHeadRegistry {
    private FangsHeadRegistry() {}

    /** 仅供本次服务端结算读取，请勿保留或修改其中的实体。 */
    public record Context(LivingEntity killed, Player player, Fangs fangs, DamageSource source, ServerLevel level) {}

    /**
     * 原生斩首判定成功后，所有命中规则独立追加掉落，不排序、不去重。返回 ItemStack.EMPTY 可跳过本条。
     * 同 ID 数据包可以只替换结果、替换整条规则或禁用。无效覆盖不会退回默认规则，移除后重载恢复。
     */
    public static void register(ResourceLocation id, Predicate<Context> condition,
                                Function<Context, ItemStack> resultFactory) {
        FangsHeadHooks.register(id, condition, resultFactory);
    }

    /** 为数据包的 parent 选择器注册父类 ID，匹配该类及其所有子类。 */
    public static void registerParent(ResourceLocation id, Class<? extends LivingEntity> parent) {
        FangsHeadHooks.registerParent(id, parent);
    }
}
