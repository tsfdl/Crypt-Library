package com.tsfdl.cryptlibrary.common.spell.summon.variant;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SummonSpell;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.AwakenUndeadCasting;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonContext;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Special;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** 只传递一次原生操作内的选种结果。资格与冷却仍由巫法逐次检查。 */
public final class SummonSelectionContext {
    private SummonSelectionContext() {}

    public record Plan(ISpell spell, BlockPos first, Special special) {}

    private static final class Frame implements Scope {
        final LivingEntity caster;
        final ItemStack wand;
        final Frame previous;
        Plan plan;
        boolean checking;
        boolean keepPoint;

        Frame(LivingEntity caster, ItemStack wand, Frame previous) {
            this.caster = caster;
            this.wand = wand;
            this.previous = previous;
        }

        @Override
        public Plan continued() {
            keepPoint = true;
            return plan;
        }

        @Override
        public void close() {
            if (previous != null) {
                CURRENT.set(previous);
                return;
            }
            CURRENT.remove();
            // 异常、拒绝施法和完成使用都不保留跨刻坐标。
            if (!keepPoint || caster.getUseItem() != wand || !caster.isAlive()) POINTS.remove(caster);
        }
    }

    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();

    // 跨刻只保留首个坐标和比较所需的弱引用。反向引用不能把玩家、物品或世界留在表中。
    private record Point(WeakReference<ItemStack> wand, WeakReference<ItemStack> focus,
                         WeakReference<ISpell> spell, BlockPos origin, boolean underwater, BlockPos first) {}

    private static final Map<LivingEntity, Point> POINTS = new WeakHashMap<>();

    public static void init() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(SummonSelectionContext::stop);
        bus.addListener(SummonSelectionContext::finish);
        bus.addListener((LivingDeathEvent event) -> clear(event.getEntity()));
        bus.addListener(SummonSelectionContext::leave);
        bus.addListener(SummonSelectionContext::shutdown);
    }

    private static void stop(LivingEntityUseItemEvent.Stop event) { clear(event.getEntity()); }
    private static void finish(LivingEntityUseItemEvent.Finish event) { clear(event.getEntity()); }
    private static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity entity) clear(entity);
    }
    private static void shutdown(ServerStoppedEvent event) { POINTS.clear(); }

    private static void clear(LivingEntity caster) {
        if (caster.level() instanceof ServerLevel) POINTS.remove(caster);
    }

    public static Scope enter(LivingEntity caster, ItemStack wand, boolean start) {
        if (!(caster.level() instanceof ServerLevel) || !(DirectSelection.HUNTING.hasSpecial() || DirectSelection.MAULING.hasSpecial()
                || DirectSelection.hasSpecialRoute() || DirectSelection.SLIMY.hasSpecial() || DirectSelection.MINISTROUS.hasSpecial()
                || UndeadSelection.ZOMBIE.hasSpecial() || UndeadSelection.SKELETON.hasSpecial()
                || UndeadSelection.WRAITH.hasSpecial())) return NONE;
        var previous = CURRENT.get();
        if (start && previous == null) POINTS.remove(caster);
        var frame = new Frame(caster, wand, previous);
        CURRENT.set(frame);
        return frame;
    }

    /** 持续施法的检查与派发之间仅在原方法局部变量中保存批次。 */
    public static Scope dispatch(LivingEntity caster, ItemStack wand, Plan plan) {
        var scope = enter(caster, wand, false);
        if (scope instanceof Frame frame) frame.plan = plan;
        return scope;
    }

    /** 同一轮蓄力复用原生落点，施法者移动到另一格或进出水面时重新计算。 */
    private static BlockPos first(Frame frame, ItemStack focus, ISpell spell, Supplier<BlockPos> compute) {
        if (frame.previous != null) return compute.get().immutable();
        var caster = frame.caster;
        var origin = caster.blockPosition().immutable();
        boolean water = caster.isUnderWater();
        var point = POINTS.get(caster);
        if (point != null && point.wand.get() == frame.wand && point.focus.get() == focus
                && point.spell.get() == spell && point.origin.equals(origin) && point.underwater == water) {
            return point.first;
        }
        var pos = compute.get().immutable();
        POINTS.put(caster, new Point(new WeakReference<>(frame.wand), new WeakReference<>(focus),
                new WeakReference<>(spell), origin, water, pos));
        return pos;
    }

    /** 仅包住 IWand.cannotCast 的原生条件调用，后面的事件、余额和冷却照常执行。 */
    public static boolean check(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand) {
        var frame = CURRENT.get();
        if (frame == null || frame.caster != caster || frame.wand != wand || caster.level() != level
                || frame.checking) return spell.conditionsMet(level, caster);

        frame.plan = null;
        var direct = DirectSelection.rules(spell);
        var rules = direct != null ? direct : UndeadSelection.rules(spell);
        if (rules == null || !rules.hasSpecial() || !(spell instanceof SummonSpell summon) || summon.isShifting(caster)
                || (rules == UndeadSelection.ZOMBIE || rules == UndeadSelection.SKELETON)
                && AwakenUndeadCasting.takesOver(wand)) {
            return spell.conditionsMet(level, caster);
        }
        frame.checking = true;
        try {
            var focus = IWand.getFocus(frame.wand);
            // 骇人先按施法者位置选种，生成点由实际幽灵决定，不能提前抽取或缓存。
            // 小兽到选种结束才产生落点，不能拿施法者坐标代填。
            BlockPos pos = DirectSelection.noPosition(rules) ? null
                    : rules == UndeadSelection.WRAITH || DirectSelection.casterPosition(rules) ? caster.blockPosition().immutable()
                    : first(frame, focus, spell, () -> direct != null ? DirectSelection.position(spell, level, caster)
                    : UndeadSelection.position(spell, level, caster));
            var context = new SummonContext(level, caster, frame.wand, focus, spell, caster.blockPosition(), pos);
            var special = rules.special(context);
            if (special != null && !special.require().test(context)) return false;
            frame.plan = new Plan(spell, pos, special);
            boolean allowed = spell.conditionsMet(level, caster);
            if (!allowed) frame.plan = null;
            return allowed;
        } finally {
            frame.checking = false;
        }
    }

    public static Special checking(ISpell spell) {
        var frame = CURRENT.get();
        return frame != null && frame.checking && frame.plan != null && frame.plan.spell == spell
                ? frame.plan.special : null;
    }

    public static Plan take(LivingEntity caster, ItemStack wand, ISpell spell) {
        var frame = CURRENT.get();
        if (frame == null || frame.checking || frame.caster != caster || frame.wand != wand
                || frame.plan == null || frame.plan.spell != spell) return null;
        var plan = frame.plan;
        frame.plan = null;
        return plan;
    }

    private static final Scope NONE = () -> {};

    public interface Scope extends AutoCloseable {
        default Plan continued() { return null; }
        @Override void close();
    }
}
