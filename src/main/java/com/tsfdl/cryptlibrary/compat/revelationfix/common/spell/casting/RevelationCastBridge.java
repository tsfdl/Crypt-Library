package com.tsfdl.cryptlibrary.compat.revelationfix.common.spell.casting;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.tsfdl.cryptlibrary.api.spell.casting.WandCastEvent;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.LoadingModList;

/** 由 coremods/revelation_cast.js 在启示录通过各阶段自身检查后调用。 */
public final class RevelationCastBridge {
    private static final boolean SUPPORTED = supportedVersion();
    private static final StackWalker WALKER = StackWalker.getInstance(Set.of(
            StackWalker.Option.RETAIN_CLASS_REFERENCE, StackWalker.Option.SHOW_HIDDEN_FRAMES));

    // RevelationFix 4.9 也会改写其他类中直接调用 ISpell 的指令。使用未绑定的方法引用，
    // 避免再次进入 EventUtil，同时保留具体法术的覆写，不缓存任何施法实例。
    private static final SpellCall START = ISpell::startSpell;
    private static final TickCall TICK = ISpell::useSpell;
    private static final SpellCall RESULT = ISpell::SpellResult;
    private static final StopCall STOP = ISpell::stopSpell;

    private RevelationCastBridge() {}

    private static boolean supportedVersion() {
        // Forge 脚本只能检查字节码结构，实际派发前再核对 FML 选中的内嵌或独立版本。
        var fix = LoadingModList.get().getModFileById("revelationfix");
        return fix != null && fix.getMods().stream().anyMatch(mod -> "revelationfix".equals(mod.getModId())
                && "4.9".equals(mod.getVersion().toString()));
    }

    private static boolean fromWand(String relay, String method, String srg) {
        // 反应堆可嵌套在魔杖施法中。只认最近的中转方法及其直接调用者，不能继续向外寻找魔杖。
        return SUPPORTED && WALKER.walk(frames -> {
            var stack = frames.iterator();
            while (stack.hasNext()) {
                var frame = stack.next();
                if (!relay.equals(frame.getMethodName())
                        || !"com.mega.revelationfix.util.EventUtil".equals(frame.getClassName())) continue;
                if (!stack.hasNext()) return false;
                var caller = stack.next();
                return caller.getDeclaringClass() == DarkWand.class
                        && (method.equals(caller.getMethodName()) || srg.equals(caller.getMethodName()));
            }
            return false;
        });
    }

    public static void startSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats) {
        if (fromWand("redirectStartSpell", "onUseTick", "m_5929_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Start(level, caster, wand, spell, stats));
        }
        START.call(spell, level, caster, wand, stats);
    }

    public static void useSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                int castTime, SpellStat stats) {
        if (fromWand("redirectUseSpell", "onUseTick", "m_5929_")) {
            var event = new WandCastEvent.Tick(level, caster, wand, spell, stats, castTime);
            if (MinecraftForge.EVENT_BUS.post(event)) return;
            castTime = event.getCastTime();
        }
        TICK.call(spell, level, caster, wand, castTime, stats);
    }

    public static void SpellResult(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats) {
        if (!SUPPORTED) {
            RESULT.call(spell, level, caster, wand, stats);
            return;
        }
        boolean wandCast = fromWand("redirectSpellResult", "MagicResults", "MagicResults");
        if (wandCast) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Result(level, caster, wand, spell, stats));
        }
        try (var scope = wandCast ? CastContext.enter(level, caster, wand, spell, stats) : CastContext.suspend()) {
            RESULT.call(spell, level, caster, wand, stats);
        }
    }

    public static void stopSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                 ItemStack focus, int castTime, SpellStat stats) {
        if (fromWand("redirectStopSpell", "releaseUsing", "m_5551_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Stop(level, caster, wand, spell, stats, focus, castTime));
        }
        STOP.call(spell, level, caster, wand, focus, castTime, stats);
    }

    @FunctionalInterface
    private interface SpellCall {
        void call(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats);
    }

    @FunctionalInterface
    private interface TickCall {
        void call(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, int castTime, SpellStat stats);
    }

    @FunctionalInterface
    private interface StopCall {
        void call(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, ItemStack focus,
                  int castTime, SpellStat stats);
    }
}
