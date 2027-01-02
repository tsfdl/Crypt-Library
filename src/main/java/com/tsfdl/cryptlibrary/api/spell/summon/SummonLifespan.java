package com.tsfdl.cryptlibrary.api.spell.summon;

import com.tsfdl.cryptlibrary.common.spell.summon.LifespanControl;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

/**
 * Goety 2.5.62.3 服务端仆从的寿命操作。仅适用于实现了 IOwned 寿命存取的实体。
 * 暂停只作用于 ownedTick 的倒计时，恢复后仍受原生饰品等条件约束。
 * 回调取得的操作对象在回调结束后失效。独立调用时不要将其跨刻保存。
 */
public final class SummonLifespan {
    private final LifespanControl control;

    SummonLifespan(Supplier<LivingEntity> target) {
        control = new LifespanControl(target);
    }

    /** 供兵站、方块转化等非施法来源使用。 */
    public static SummonLifespan of(LivingEntity entity) {
        return new SummonLifespan(() -> entity);
    }

    public int remaining() { return control.remaining(); }
    public boolean limited() { return control.limited(); }
    public boolean paused() { return control.paused(); }

    /** 按正整数刻设置寿命，保留手动暂停状态。 */
    public void set(int ticks) { control.set(ticks); }
    public void pause() { control.pause(); }
    public void resume() { control.resume(); }

    /** 解除限制、清零剩余刻数并取消手动暂停。 */
    public void clear() { control.clear(); }
}
