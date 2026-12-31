package com.tsfdl.cryptlibrary.api.entity.compatibility;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/**
 * Goety 2.5.62.2 使徒检查亡灵杀手时的服务端 Forge 事件。此时后续伤害仍可能被拒绝。
 * 按来源监听 Direct 或 Projectile，仅提交原生尚未计入的词条等级。事件不可取消。
 */
public abstract class ApostleSmiteEvent extends Event {
    private final Apostle apostle;
    private final DamageSource source;
    private final LivingEntity attacker;
    private int addedLevel;

    private ApostleSmiteEvent(Apostle apostle, DamageSource source, LivingEntity attacker) {
        this.apostle = apostle;
        this.source = source;
        this.attacker = attacker;
    }

    public Apostle getApostle() { return apostle; }
    public DamageSource getSource() { return source; }
    public LivingEntity getAttacker() { return attacker; }
    public int getAddedLevel() { return addedLevel; }

    /** 累加所有正整数贡献，溢出时取整数上限。 */
    public void addLevel(int level) {
        if (level > 0) addedLevel = (int) Math.min(Integer.MAX_VALUE, (long) addedLevel + level);
    }

    /** 直接生物攻击取原生等级和附属贡献总和中的较高值，计时和减伤仍由使徒处理。 */
    public static final class Direct extends ApostleSmiteEvent {
        private final int nativeLevel;

        public Direct(Apostle apostle, DamageSource source, LivingEntity attacker, int nativeLevel) {
            super(apostle, source, attacker);
            this.nativeLevel = nativeLevel;
        }

        public int getNativeLevel() { return nativeLevel; }
    }

    /** 按实际投射物提供等级，不读取射手当前装备。无正数贡献时保留原生判定。 */
    public static final class Projectile extends ApostleSmiteEvent {
        private final net.minecraft.world.entity.projectile.Projectile projectile;

        public Projectile(Apostle apostle, DamageSource source, LivingEntity attacker,
                          net.minecraft.world.entity.projectile.Projectile projectile) {
            super(apostle, source, attacker);
            this.projectile = projectile;
        }

        public net.minecraft.world.entity.projectile.Projectile getProjectile() { return projectile; }
    }
}
