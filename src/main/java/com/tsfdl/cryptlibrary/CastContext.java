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
    private java.util.IdentityHashMap<LivingEntity, Boolean> notifiedMinions;

    // Shared by buffSummon and SummonSap, never shared across nested casts.
    boolean claimMinion(LivingEntity entity) {
        if (notifiedMinions == null) notifiedMinions = new java.util.IdentityHashMap<>();
        return notifiedMinions.put(entity, Boolean.TRUE) == null;
    }

    void finish() {
        notifiedMinions = null;
    }

    private CastContext(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
    }

    public static Scope enter(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        var previous = CURRENT.get();
        var active = new CastContext(level, caster, wand, spell, stats);
        CURRENT.set(active);
        return () -> {
            active.finish();
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        };
    }

    // A non-wand relay may reuse the outer spell and caster. Hide, but do not finish, that cast.
    static Scope suspend() {
        var previous = CURRENT.get();
        CURRENT.remove();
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
