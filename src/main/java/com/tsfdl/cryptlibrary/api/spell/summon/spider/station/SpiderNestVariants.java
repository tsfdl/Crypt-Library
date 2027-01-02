package com.tsfdl.cryptlibrary.api.spell.summon.spider.station;

import com.Polarice3.Goety.common.entities.ally.spider.SpiderServant;
import com.tsfdl.cryptlibrary.api.spell.summon.station.StationContext;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.function.Predicate;

/**
 * 蜘蛛巢（Goety 2.5.62.3）。在公共初始化期按入口唯一稳定 ID 登记。
 * 同位置按命名空间、路径顺序检查，无匹配继续原生候选。条件可能连续多刻检查，不能消费材料。
 */
public final class SpiderNestVariants {
    private SpiderNestVariants() {}

    public static void register(ResourceLocation id, SpiderNestPosition position,
                                EntityType<? extends SpiderServant> type, Predicate<StationContext> when) {
        StationSelection.NEST.register(id, position, type, when);
    }
}
