package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/** Server-side Forge event at Goety's Smite check, before later damage rejection.
 * Subscribe to Direct or Projectile. Only submit levels not already handled by Goety. */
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

    /** Positive contributions stack; saturate rather than wrapping into a negative level. */
    public void addLevel(int level) {
        if (level > 0) addedLevel = (int) Math.min(Integer.MAX_VALUE, (long) addedLevel + level);
    }

    public static final class Direct extends ApostleSmiteEvent {
        private final int nativeLevel;

        public Direct(Apostle apostle, DamageSource source, LivingEntity attacker, int nativeLevel) {
            super(apostle, source, attacker);
            this.nativeLevel = nativeLevel;
        }

        public int getNativeLevel() { return nativeLevel; }
        public int getEffectiveLevel() { return Math.max(nativeLevel, getAddedLevel()); }
    }

    /** Only the actual projectile contributes; the shooter's current enchantments are not queried. */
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
