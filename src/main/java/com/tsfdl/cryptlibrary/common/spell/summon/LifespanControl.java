package com.tsfdl.cryptlibrary.common.spell.summon;

import com.Polarice3.Goety.api.entities.IOwned;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

/**
 * Goety 2.5.62.3 服务端仆从的寿命操作。仅适用于实现了 IOwned 寿命存取的实体。
 * 暂停只作用于 ownedTick 的倒计时，恢复后仍受原生饰品等条件约束。
 * 回调取得的操作对象在回调结束后失效。独立调用时不要将其跨刻保存。
 */
public final class LifespanControl {
    private static final String PAUSED = "crypt_library:lifespan_paused";
    private final Supplier<LivingEntity> target;

    public LifespanControl(Supplier<LivingEntity> target) {
        this.target = target;
    }

    private LivingEntity entity() {
        var mob = target.get();
        if (!(mob instanceof IOwned) || !(mob.level() instanceof ServerLevel)) {
            throw new IllegalArgumentException("Expected a server-side Goety owned entity");
        }
        return mob;
    }

    public int remaining() { return ((IOwned) entity()).getLifespan(); }

    public boolean limited() { return ((IOwned) entity()).hasLifespan(); }

    /** 按刻设置寿命，保留手动暂停状态。 */
    public void set(int ticks) {
        if (ticks <= 0) throw new IllegalArgumentException("Expected positive lifespan ticks");
        ((IOwned) entity()).setLimitedLife(ticks);
    }

    public boolean paused() { return entity().getPersistentData().getBoolean(PAUSED); }

    public void pause() { entity().getPersistentData().putBoolean(PAUSED, true); }

    public void resume() { entity().getPersistentData().remove(PAUSED); }

    public void clear() {
        var mob = entity();
        var owned = (IOwned) mob;
        owned.setHasLifespan(false);
        owned.setLifespan(0);
        mob.getPersistentData().remove(PAUSED);
    }

    /** 供 ownedTick 的唯一倒计时判断使用，不改变其他 hasLifespan 调用。 */
    public static boolean shouldTick(boolean original, IOwned owner) {
        return original && (!(owner instanceof LivingEntity mob) || !mob.getPersistentData().getBoolean(PAUSED));
    }
}
