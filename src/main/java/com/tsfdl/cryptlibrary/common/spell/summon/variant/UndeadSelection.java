package com.tsfdl.cryptlibrary.common.spell.summon.variant;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.Polarice3.Goety.common.entities.ally.undead.skeleton.AbstractSkeletonServant;
import com.Polarice3.Goety.common.entities.ally.undead.skeleton.SkeletonServant;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractWraith;
import com.Polarice3.Goety.common.magic.spells.necromancy.SkeletonSpell;
import com.Polarice3.Goety.common.magic.spells.necromancy.WraithSpell;
import com.Polarice3.Goety.common.magic.spells.necromancy.ZombieSpell;
import com.Polarice3.Goety.utils.BlockFinder;
import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.api.spell.summon.skeleton.spell.SkeletonPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonContext;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Ordinary;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Special;
import com.tsfdl.cryptlibrary.api.spell.summon.wraith.spell.WraithPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.zombie.spell.ZombiePosition;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 腐烂、骨质和骇人共享派发流程，各自保留独立的登记表、位置序列和名额标记。 */
public final class UndeadSelection {
    public interface Installed {}
    public static final SummonVariantRegistry<ZombiePosition> ZOMBIE = new SummonVariantRegistry<>("ZombieSpell");
    public static final SummonVariantRegistry<SkeletonPosition> SKELETON = new SummonVariantRegistry<>("SkeletonSpell");
    public static final SummonVariantRegistry<WraithPosition> WRAITH = new SummonVariantRegistry<>("WraithSpell");
    private static final ZombiePosition[] ZOMBIE_POSITIONS = ZombiePosition.values();
    private static final SkeletonPosition[] SKELETON_POSITIONS = SkeletonPosition.values();
    private static final WraithPosition[] WRAITH_POSITIONS = WraithPosition.values();

    private final ServerLevel level;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;
    private final Special special;
    private final boolean skeleton;
    private final boolean wraith;
    private BlockPos first;
    private SummonContext context;
    private Ordinary chosen;
    private Summoned reference;
    private Summoned unlimited;

    private UndeadSelection(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell,
                            SummonSelectionContext.Plan plan) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        skeleton = spell instanceof SkeletonSpell;
        wraith = spell instanceof WraithSpell;
        first = plan == null || wraith ? null : plan.first();
        special = plan == null ? null : plan.special();
    }

    public static SummonVariantRegistry<?> rules(ISpell spell) {
        if (!(spell instanceof Installed)) return null;
        if (spell.getClass() == ZombieSpell.class) return ZOMBIE;
        if (spell.getClass() == SkeletonSpell.class) return SKELETON;
        if (spell.getClass() == WraithSpell.class) return WRAITH;
        return null;
    }

    public static String marker(ISpell spell) {
        if (spell instanceof WraithSpell) return "crypt_library:wraith_independent";
        return spell instanceof SkeletonSpell ? "crypt_library:skeleton_independent" : "crypt_library:zombie_independent";
    }

    public static BlockPos position(ISpell spell, ServerLevel level, LivingEntity caster) {
        Summoned base = spell instanceof SkeletonSpell ? new SkeletonServant(ModEntityType.SKELETON_SERVANT.get(), level)
                : new ZombieServant(ModEntityType.ZOMBIE_SERVANT.get(), level);
        var pos = BlockFinder.SummonRadius(caster.blockPosition(), base, level);
        return caster.isUnderWater() ? BlockFinder.SummonWaterRadius(caster, level) : pos;
    }

    public static UndeadSelection begin(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell) {
        var rules = rules(spell);
        if (rules == null || !rules.hasOrdinary() && !rules.hasSpecial()) return null;
        var cast = CastContext.claimSelection(level, caster, wand, spell);
        if (cast == null) return null;
        var plan = cast.takeSelection();
        if (plan == null && rules.hasSpecial()) return null;
        var selection = new UndeadSelection(level, caster, wand, spell, plan);
        cast.bindUndead(selection);
        return selection;
    }

    public static int count(int original, UndeadSelection selection) {
        return selection == null || selection.special == null ? original : selection.special.count().orElse(original);
    }

    public static BlockPos first(UndeadSelection selection) {
        if (selection == null) return null;
        var pos = selection.first;
        selection.first = null;
        return pos;
    }

    private Ordinary ordinary(int index) {
        if (wraith) return WRAITH.ordinary(WRAITH_POSITIONS[index], context);
        return skeleton ? SKELETON.ordinary(SKELETON_POSITIONS[index], context)
                : ZOMBIE.ordinary(ZOMBIE_POSITIONS[index], context);
    }

    /** 骇人的荒野分支先于所有环境判断，选种坐标始终是施法者所在格。 */
    public static boolean chooseWraith(UndeadSelection selection, AbstractWraith reference) {
        if (selection == null) return false;
        var pos = selection.caster.blockPosition();
        return choose(selection, reference, pos, -1) || choose(selection, reference, pos, 0);
    }

    /** 每只先进入批次分支，再按原生顺序选择杖分支或环境分支。 */
    public static boolean choose(UndeadSelection selection, Summoned reference, BlockPos pos, int index) {
        if (selection == null) return false;
        if (index < 0) {
            selection.unlimited = null;
            selection.reference = reference;
            selection.context = new SummonContext(selection.level, selection.caster, selection.wand,
                    IWand.getFocus(selection.wand), selection.spell, selection.caster.blockPosition(), pos.immutable());
            selection.chosen = selection.special == null ? null : selection.special.candidate();
        } else {
            selection.chosen = selection.ordinary(index);
        }
        return selection.chosen != null;
    }

    /** 只让当前魔杖法术的参考实体在原生 getVariant 内选种。其他来源及嵌套施法不借用本次结果。 */
    public static EntityType<?> environment(Summoned entity, Level level, BlockPos pos, int index) {
        var selection = CastContext.undead();
        if (selection == null || selection.level != level || selection.reference != entity
                || !selection.context.getSelectionPos().equals(pos) || selection.chosen != null) return null;
        selection.chosen = selection.ordinary(index);
        return selection.chosen == null ? null : selection.chosen.type();
    }

    /** 原生季节联动或其他模组可接管 getVariant 的结果。不同类型不继承库候选的寿命选项。 */
    public static void resolved(UndeadSelection selection, EntityType<?> type) {
        if (selection != null && selection.chosen != null && selection.chosen.type() != type) selection.chosen = null;
    }

    public static Summoned create(UndeadSelection selection) {
        var entity = selection.chosen.type().create(selection.level);
        if (selection.skeleton && !(entity instanceof AbstractSkeletonServant)
                || selection.wraith && !(entity instanceof AbstractWraith)) return null;
        return entity instanceof Summoned result ? result : null;
    }

    /** 只验证本库选中的产物，绝不在汇合点替换原生选种。 */
    public static boolean accept(UndeadSelection selection, Summoned entity) {
        if (selection == null) return true;
        var reference = selection.reference;
        selection.reference = null;
        if (selection.chosen == null) return true;
        if (entity == null || entity == reference || entity.getType() != selection.chosen.type()
                || selection.skeleton && !(entity instanceof AbstractSkeletonServant)
                || selection.wraith && !(entity instanceof AbstractWraith)) {
            LogUtils.getLogger().error("Crypt Library: invalid {} variant {}, skipping summon",
                    selection.spell.getClass().getSimpleName(), selection.chosen.type());
            return false;
        }
        if (selection.special != null && (selection.special.bypass() || selection.special.limit().isPresent())) {
            entity.getPersistentData().putBoolean(marker(selection.spell), true);
        }
        if (selection.chosen.withoutLifespan()) selection.unlimited = entity;
        return true;
    }

    public static boolean giveLifespan(UndeadSelection selection, Summoned entity) {
        return selection == null || selection.unlimited != entity;
    }
}
