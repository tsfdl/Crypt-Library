package com.tsfdl.cryptlibrary.common.entity.compatibility;

import com.Polarice3.Goety.common.entities.neutral.AbstractObsidianMonolith;
import com.tsfdl.cryptlibrary.api.entity.compatibility.ObsidianMonolithEfficiencyEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.MinecraftForge;

/** 由巨碑的服务端采掘伤害分支调用，保留已计算的原生倍率。 */
public final class ObsidianMonolithEfficiencyHooks {
    private ObsidianMonolithEfficiencyHooks() {}

    public static float apply(AbstractObsidianMonolith monolith, DamageSource source,
                              int efficiency, float amount, float result) {
        var event = new ObsidianMonolithEfficiencyEvent(monolith, source, efficiency, amount);
        MinecraftForge.EVENT_BUS.post(event);

        // 保留原生倍率和其他模组对结果的修改，只追加额外效率对应的伤害。
        double addedLevel = event.getExactAddedLevel();
        if (addedLevel == 0 || !Float.isFinite(result) || !Float.isFinite(amount)) return result;
        double total = result + amount * (addedLevel / 2.0);
        return (float) Math.max(-Float.MAX_VALUE, Math.min(Float.MAX_VALUE, total));
    }
}
