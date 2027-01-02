package com.tsfdl.cryptlibrary.common.spell.casting;

import com.tsfdl.cryptlibrary.api.spell.casting.WandBalanceEvent.DenySupply;
import com.tsfdl.cryptlibrary.api.spell.casting.WandBalanceEvent.ProxySupply;
import com.tsfdl.cryptlibrary.api.spell.casting.WandConditionEvent.Checked;
import com.tsfdl.cryptlibrary.api.spell.casting.WandConditionEvent.Gate;
import net.minecraftforge.common.MinecraftForge;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** 同步派发魔杖检查事件。事件及其工厂只在当前检查中使用。 */
public final class WandChecks {
    private WandChecks() {}

    public static boolean condition(Checked checked, Gate gate, Predicate<Gate> allowed) {
        // 即使原生条件失败，也依次通知两个阶段，追加条件只能收紧结果。
        MinecraftForge.EVENT_BUS.post(checked);
        MinecraftForge.EVENT_BUS.post(gate);
        return checked.getNativeResult() && allowed.test(gate);
    }

    public static boolean balance(boolean nativeResult, Supplier<ProxySupply> proxyFactory,
                                  Function<Boolean, DenySupply> vetoFactory) {
        boolean proxySupplied = false;
        if (!nativeResult) {
            var proxy = proxyFactory.get();
            MinecraftForge.EVENT_BUS.post(proxy);
            proxySupplied = proxy.isAllowed();
        }
        // 无论供能是否通过，最终否决阶段都只执行一次。
        var veto = vetoFactory.apply(proxySupplied);
        MinecraftForge.EVENT_BUS.post(veto);
        return veto.getPreviousResult() && !veto.isDenied();
    }
}
