package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/** Server-side Forge event after Goety accepts a physical hit with a suitable tool.
 * Submit only extra efficiency, not the native level. Contributions keep fractional levels. */
public final class ObsidianMonolithEfficiencyEvent extends Event {
    private final AbstractObsidianMonolith monolith;
    private final DamageSource source;
    private LivingEntity attacker;
    private boolean resolvedAttacker;
    private final int nativeLevel;
    private final float originalDamage;
    private double addedLevel;

    public ObsidianMonolithEfficiencyEvent(AbstractObsidianMonolith monolith, DamageSource source,
                                            int nativeLevel, float originalDamage) {
        this.monolith = monolith;
        this.source = source;
        this.nativeLevel = nativeLevel;
        this.originalDamage = originalDamage;
    }

    public AbstractObsidianMonolith getMonolith() { return monolith; }
    public DamageSource getSource() { return source; }
    /** The native living local has expired here. Resolve only on listener request.
     * Returns null if a custom damage source no longer reports a living direct entity. */
    public LivingEntity getAttacker() {
        if (!resolvedAttacker) {
            attacker = source.getDirectEntity() instanceof LivingEntity living ? living : null;
            resolvedAttacker = true;
        }
        return attacker;
    }
    public int getNativeLevel() { return nativeLevel; }
    public float getOriginalDamage() { return originalDamage; }
    public float getAddedLevel() { return (float) addedLevel; }

    public void addLevel(float level) {
        if (level > 0 && Float.isFinite(level)) addedLevel = Math.min(Float.MAX_VALUE, addedLevel + level);
    }

    /** Preserve the original expression (including other mods' changes) and add only the delta. */
    public float applyTo(float result) {
        if (addedLevel == 0 || !Float.isFinite(result) || !Float.isFinite(originalDamage)) return result;
        double total = result + originalDamage * (addedLevel / 2.0);
        return (float) Math.max(-Float.MAX_VALUE, Math.min(Float.MAX_VALUE, total));
    }
}
