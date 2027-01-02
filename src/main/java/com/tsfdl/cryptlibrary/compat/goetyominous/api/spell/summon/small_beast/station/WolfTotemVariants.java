package com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.station;

import com.tsfdl.cryptlibrary.api.spell.summon.station.StationContext;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.station.WolfTotemSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Predicate;

/**
 * 凶兆 3.1.4 狼性图腾。公共初始化期用唯一稳定 ID 登记，同位置按命名空间、路径顺序检查。
 * 多方块条件可在 BEFORE_HELLHOUND 读取图腾及周围方块。禁止在条件中消耗方块或材料。
 * 未命中走原生选种，LAST 位于黑狼之前。产物须符合图腾的认主和复活要求。
 */
public final class WolfTotemVariants {
    private WolfTotemVariants() {}

    public enum Position { BEFORE_HELLHOUND, BEFORE_SKELETON, BEFORE_WINTER, BEFORE_SWAMP, BEFORE_STORM, LAST }

    public static void register(ResourceLocation id, Position position, EntityType<? extends LivingEntity> type,
                                Predicate<StationContext> when) {
        WolfTotemSelection.RULES.register(id, position, type, when);
    }
}
