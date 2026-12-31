package com.tsfdl.cryptlibrary.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.tsfdl.cryptlibrary.api.entity.compatibility.ApostleSmiteEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.MinecraftForge;

/** 使徒亡灵杀手判定，直接攻击和投射物分别结算。 */
public final class ApostleSmiteHooks {
    private ApostleSmiteHooks() {}

    public static int directLevel(Apostle apostle, DamageSource source, LivingEntity attacker, int nativeLevel) {
        if (attacker.level().isClientSide()) return nativeLevel;
        var event = new ApostleSmiteEvent.Direct(apostle, source, attacker, nativeLevel);
        MinecraftForge.EVENT_BUS.post(event);
        // 直接攻击按原生等级与全部额外贡献取高，避免重复计入原生附魔。
        return Math.max(nativeLevel, event.getAddedLevel());
    }

    public static int projectileLevel(Apostle apostle, DamageSource source, Projectile projectile, LivingEntity attacker) {
        var event = new ApostleSmiteEvent.Projectile(apostle, source, attacker, projectile);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getAddedLevel();
    }
}
