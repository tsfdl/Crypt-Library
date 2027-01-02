package com.tsfdl.cryptlibrary.api.spell.summon.skeleton.station;

import com.Polarice3.Goety.common.entities.ally.undead.skeleton.AbstractSkeletonServant;
import com.tsfdl.cryptlibrary.api.spell.summon.station.StationContext;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.function.Predicate;

/**
 * 暗影骨灰盒（Goety 2.5.62.3）。在 FMLCommonSetupEvent 以本兵站唯一的稳定 ID 登记。
 * 同位置按命名空间、路径依次测试，无匹配继续原生逻辑。仅选择类型，不扩展材料、名额和特效。
 */
public final class OssuaryVariants {
    private OssuaryVariants() {}

    public static void register(ResourceLocation id, OssuaryPosition position, EntityType<? extends AbstractSkeletonServant> type,
                                Predicate<StationContext> when) {
        StationSelection.OSSUARY.register(id, position, type, when);
    }
}
