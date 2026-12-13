package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Scope for the actual result invocation, including nested synchronous casts. */
public final class CastContext {
    private static final ThreadLocal<CastContext> CURRENT = new ThreadLocal<>();
    final ServerLevel level;
    final LivingEntity caster;
    final ItemStack wand;
    final ISpell spell;
    final SpellStat stats;

    private CastContext(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
    }

    public static Scope enter(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        var previous = CURRENT.get();
        CURRENT.set(new CastContext(level, caster, wand, spell, stats));
        return () -> {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        };
    }

    static CastContext match(ServerLevel level, LivingEntity caster, ISpell spell) {
        var active = CURRENT.get();
        return active != null && active.level == level && active.caster == caster && active.spell == spell ? active : null;
    }

    public interface Scope extends AutoCloseable {
        @Override void close();
    }
}
