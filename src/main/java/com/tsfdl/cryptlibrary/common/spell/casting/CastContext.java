package com.tsfdl.cryptlibrary.common.spell.casting;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import java.util.IdentityHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 仅在服务端同步调用 SpellResult 期间保留真实杖栈和该次法术参数。 */
public final class CastContext {
    private static final ThreadLocal<CastContext> CURRENT = new ThreadLocal<>();

    private final ServerLevel level;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;
    private final SpellStat stats;
    private IdentityHashMap<LivingEntity, Boolean> notified;
    private boolean selectingGhast;
    private LivingEntity ghastCandidate;

    private CastContext(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
    }

    public static Scope enter(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        return replace(new CastContext(level, caster, wand, spell, stats));
    }

    /** 非魔杖施法可能复用外层的施法者和法术，暂时隐藏外层杖栈。 */
    public static Scope suspend() {
        return replace(null);
    }

    private static Scope replace(CastContext next) {
        var previous = CURRENT.get();
        if (next == null) CURRENT.remove();
        else CURRENT.set(next);
        // 嵌套施法恢复外层，最外层退出时移除引用。调用方用 try-with-resources 覆盖异常路径。
        return () -> {
            if (next != null) {
                next.notified = null;
                next.clearGhastSelection();
            }
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        };
    }

    /** 每只新恶魂单独开始选择。上一次若被短路，丢弃未提交的候选。 */
    public static void beginGhastSelection(ISpell spell) {
        var active = CURRENT.get();
        if (active == null || active.spell != spell) return;
        active.ghastCandidate = null;
        active.selectingGhast = true;
    }

    /** 只有本次魔杖召唤的恶魂才暂缓通知，替换实体经过 SummonSap 时更新候选。 */
    public static boolean deferGhast(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summoned) {
        var active = CURRENT.get();
        if (active == null || !active.selectingGhast || active.spell != spell
                || active.level != level || active.caster != caster) return false;
        active.ghastCandidate = summoned;
        return true;
    }

    /** 只接受原调用实际提交的同一实体，在进入事件监听器前结束选择。 */
    public static LivingEntity finishGhastSelection(ISpell spell, ServerLevel level, LivingEntity selected) {
        var active = CURRENT.get();
        if (active == null || !active.selectingGhast || active.spell != spell) return null;
        boolean matches = active.level == level && selected != null && active.ghastCandidate == selected;
        active.clearGhastSelection();
        return matches ? active.caster : null;
    }

    private void clearGhastSelection() {
        selectingGhast = false;
        ghastCandidate = null;
    }

    /** 同一施法内多个接点可以经过同一实体。派发前按对象身份去重，嵌套施法各自记录。 */
    public static CastContext claimSummon(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summoned) {
        var active = CURRENT.get();
        if (active == null || active.level != level || active.caster != caster || active.spell != spell
                || summoned.level() != level) return null;
        if (active.notified == null) active.notified = new IdentityHashMap<>();
        return active.notified.put(summoned, Boolean.TRUE) == null ? active : null;
    }

    public ItemStack wand() { return wand; }
    public SpellStat stats() { return stats; }

    public interface Scope extends AutoCloseable {
        @Override void close();
    }
}
