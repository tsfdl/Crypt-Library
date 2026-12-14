package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.common.magic.SpellStat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.LoadingModList;

import java.util.Set;

/** Internal targets for revelation_cast.js, resolved only when a relay actually dispatches. */
public final class RevelationCastBridge {
    private RevelationCastBridge() {}

    // The Forge script can inspect ASM nodes, not FML's mod list. Unknown versions pass through.
    private static final boolean SUPPORTED = supportedVersion();
    private static final StackWalker WALKER = StackWalker.getInstance(Set.of(
            StackWalker.Option.RETAIN_CLASS_REFERENCE, StackWalker.Option.SHOW_HIDDEN_FRAMES));

    private static boolean supportedVersion() {
        var fix = LoadingModList.get().getModFileById("revelationfix");
        return fix != null && fix.getMods().stream().anyMatch(mod -> mod.getModId().equals("revelationfix")
                && mod.getVersion().toString().equals("4.9"));
    }

    // Reactor casts can be nested inside wand casts. Only the nearest relay's direct caller counts.
    private static boolean fromWand(String relay, String method, String srg) {
        return SUPPORTED && WALKER.walk(frames -> {
            var stack = frames.iterator();
            while (stack.hasNext()) {
                var frame = stack.next();
                if (!frame.getMethodName().equals(relay)
                        || !frame.getClassName().equals("com.mega.revelationfix.util.EventUtil")) continue;
                if (!stack.hasNext()) return false;
                var caller = stack.next();
                return caller.getDeclaringClass() == DarkWand.class
                        && (caller.getMethodName().equals(method) || caller.getMethodName().equals(srg));
            }
            return false;
        });
    }

    public static void startSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats) {
        if (fromWand("redirectStartSpell", "onUseTick", "m_5929_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Start(level, caster, wand, spell, stats));
        }
        spell.startSpell(level, caster, wand, stats);
    }

    public static void useSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                int castTime, SpellStat stats) {
        if (fromWand("redirectUseSpell", "onUseTick", "m_5929_")) {
            var event = new WandCastEvent.Tick(level, caster, wand, spell, stats, castTime);
            if (MinecraftForge.EVENT_BUS.post(event)) return;
            castTime = event.getCastTime();
        }
        spell.useSpell(level, caster, wand, castTime, stats);
    }

    public static void SpellResult(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand, SpellStat stats) {
        if (!SUPPORTED) {
            spell.SpellResult(level, caster, wand, stats);
            return;
        }
        if (!fromWand("redirectSpellResult", "MagicResults", "MagicResults")) {
            try (var ignored = CastContext.suspend()) {
                spell.SpellResult(level, caster, wand, stats);
            }
            return;
        }
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Result(level, caster, wand, spell, stats));
        try (var scope = CastContext.enter(level, caster, wand, spell, stats)) {
            spell.SpellResult(level, caster, wand, stats);
        }
    }

    public static void stopSpell(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                 ItemStack focus, int castTime, SpellStat stats) {
        if (fromWand("redirectStopSpell", "releaseUsing", "m_5551_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Stop(level, caster, wand, spell, stats, focus, castTime));
        }
        spell.stopSpell(level, caster, wand, focus, castTime, stats);
    }
}
