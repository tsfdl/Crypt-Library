package com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.special;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.WargSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * 凶兆 3.1.4 坐狼升级。公共初始化期按唯一稳定 ID 登记，原生资格通过后按命名空间、路径顺序匹配。
 * 产物必须继承 Warg。没有命中时照常升级。特效为 null 时保留原生粒子和声音。
 * 自定义产物未能入世界时保留原狼，凶兆仍可能继续普通图腾绑定。
 */
public final class WargUpgrades {
    private WargUpgrades() {}

    public record Context(ServerLevel level, Player owner, LivingEntity source, TrainingBlockEntity totem) {}

    public static void register(ResourceLocation id, EntityType<? extends LivingEntity> type, Predicate<Context> when,
                                BiConsumer<ServerLevel, LivingEntity> effect) {
        WargSelection.register(id, type, when, effect);
    }
}
