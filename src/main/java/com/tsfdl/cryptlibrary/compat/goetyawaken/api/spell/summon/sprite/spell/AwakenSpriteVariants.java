package com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.sprite.spell;

import com.Polarice3.Goety.common.magic.Spell;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSchools;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.*;

/**
 * 图书馆提供的觉醒 26.12.1 精灵流派入口。公共初始化阶段在双端以相同稳定 ID 登记。
 * 流派类变种推荐使用此入口，不建议与独立精灵混用。独立特殊表优先，随后保留风暴放行和七个原生流派。
 * 仅未命中时按命名空间、路径检查实际魔杖，仍未命中则照常召唤。共用觉醒实体、数量与名额。
 * 变种 ID 写入存档，移除注册会在下次加载时跳过该变种。不要重用已经发布的 ID。
 */
public final class AwakenSpriteVariants {
    private AwakenSpriteVariants() {}

    public record School(Predicate<ItemStack> matches, Supplier<? extends Spell> spell, Supplier<ItemStack> item,
                         BiConsumer<ServerLevel, LivingEntity> particles, ResourceLocation texture) {
        public School {
            Objects.requireNonNull(matches);
            Objects.requireNonNull(spell);
            Objects.requireNonNull(item);
            Objects.requireNonNull(particles);
            Objects.requireNonNull(texture);
        }
    }

    public static void register(ResourceLocation id, School school) {
        SpriteSchools.register(id, school);
    }
}
