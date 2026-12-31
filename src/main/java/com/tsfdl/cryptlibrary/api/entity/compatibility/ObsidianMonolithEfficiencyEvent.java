package com.tsfdl.cryptlibrary.api.entity.compatibility;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/**
 * Goety 2.5.62.2 黑曜石巨碑通过物理攻击和主手工具检查后派发的服务端 Forge 事件。
 * 仅追加原生效率之外的词条等级，贡献可含小数。事件不可取消。
 */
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

    /** 仅在监听者读取时解析。自定义伤害来源不再返回直接攻击生物时为 null。 */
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

    /** 供内部结算读取未转为 float 的累计贡献，避免多条小数贡献提前舍入。 */
    public double getExactAddedLevel() { return addedLevel; }

    /** 仅累加有限正数，忽略零、负数及非有限值。 */
    public void addLevel(float level) {
        if (level > 0 && Float.isFinite(level)) addedLevel = Math.min(Float.MAX_VALUE, addedLevel + level);
    }
}
