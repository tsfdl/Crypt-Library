package com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.silverfish.spell;

import com.Polarice3.Goety.common.magic.SpellStat;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.silverfish.spell.EggSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * 觉醒 26.12.1 虫蚀。公共初始化期按稳定 ID 登记，按命名空间、路径顺序匹配原生分支。
 * 卵与产物分别继承对应的觉醒虫卵和仆从类。须提供独立虫卵类型，不能登记觉醒原生卵。同一虫卵类型只有一个孵化产物。
 * 未命中走原生构造，孵化概率、批量、寿命和存档均由觉醒处理。
 */
public final class InfestationVariants {
    private InfestationVariants() {}

    public enum Branch { SILVERFISH, ENDERMITE }

    /** 发射时只读，不能在条件里生成实体或修改法术数据。 */
    public record Shot(ServerLevel level, LivingEntity caster, Vec3 direction, SpellStat stats) {}

    public static void register(ResourceLocation id, Branch branch, EntityType<? extends ThrowableProjectile> egg,
                                EntityType<? extends LivingEntity> servant, Predicate<Shot> when) {
        EggSelection.register(id, branch, egg, servant, when);
    }
}
