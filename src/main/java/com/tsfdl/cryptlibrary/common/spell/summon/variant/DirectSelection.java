package com.tsfdl.cryptlibrary.common.spell.summon.variant;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.BearServant;
import com.Polarice3.Goety.common.entities.ally.spider.SpiderServant;
import com.Polarice3.Goety.common.entities.ally.SpriteMob;
import com.Polarice3.Goety.common.entities.ally.BlackWolf;
import com.Polarice3.Goety.common.entities.ally.SlimeServant;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.Polarice3.Goety.common.magic.spells.geomancy.MinistrousSpell;
import com.Polarice3.Goety.common.magic.spells.wild.SlimySpell;
import com.Polarice3.Goety.common.magic.spells.wild.HuntingSpell;
import com.Polarice3.Goety.common.magic.spells.wild.MaulingSpell;
import com.Polarice3.Goety.utils.BlockFinder;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.spider.spell.SpiderSelection;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.block_monster.spell.RedstoneSelection;
import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.creeper.spell.CreeperSelection;
import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.api.spell.summon.large_beast.spell.MaulingPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.ministrosity.spell.MinistrousPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.slime.spell.SlimyPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.small_beast.spell.HuntingPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonContext;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Ordinary;
import com.tsfdl.cryptlibrary.api.spell.summon.variant.SummonVariant.Special;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 在 SpellResult 内直接选种的法术共用批次。各入口独立登记，只有先找点的法术才保存落点。 */
public final class DirectSelection {
    /** 仅由加载补丁在全部选种接点校验通过后添加。 */
    public interface Installed {}

    public static final SummonVariantRegistry<HuntingPosition> HUNTING = new SummonVariantRegistry<>("HuntingSpell");
    public static final SummonVariantRegistry<MaulingPosition> MAULING = new SummonVariantRegistry<>("MaulingSpell");
    public static final SummonVariantRegistry<SlimyPosition> SLIMY = new SummonVariantRegistry<>("SlimySpell");
    public static final SummonVariantRegistry<MinistrousPosition> MINISTROUS = new SummonVariantRegistry<>("MinistrousSpell");
    private static final SlimyPosition[] SLIMY_POSITIONS = SlimyPosition.values();
    private static final MinistrousPosition[] MINISTROUS_POSITIONS = MinistrousPosition.values();
    private static final HuntingPosition[] HUNTING_POSITIONS = HuntingPosition.values();
    private static final MaulingPosition[] MAULING_POSITIONS = MaulingPosition.values();

    /** 可选法术只通过完整类名关联，未安装时无需加载其类。 */
    public static final class Route<P extends Enum<P>> {
        private final String name;
        private final String marker;
        private final P[] positions;
        private final SummonVariantRegistry<P> rules;

        public Route(String name, String marker, P[] positions) {
            this.name = name;
            this.marker = marker;
            this.positions = positions.clone();
            this.rules = new SummonVariantRegistry<>(name);
        }

        public SummonVariantRegistry<P> rules() { return rules; }

        private Ordinary ordinary(int index, SummonContext context) {
            return rules.ordinary(positions[index], context);
        }
    }

    public enum SpriteSlot { SPECIAL }
    public static final Route<SpriteSlot> SPRITE = new Route<>(
            "com.Polarice3.Goety.common.magic.spells.storm.SpriteSpell", "crypt_library:sprite_independent", SpriteSlot.values());
    private static final java.util.List<Route<?>> ROUTES = java.util.List.of(
            SpiderSelection.ROUTE, RedstoneSelection.ROUTE, CreeperSelection.ROUTE, SPRITE);

    public static void freezeRoutes() {
        for (var route : ROUTES) route.rules.freeze();
    }

    public static boolean hasSpecialRoute() {
        for (var route : ROUTES) if (route.rules.hasSpecial()) return true;
        return false;
    }

    private static Route<?> route(ISpell spell) {
        for (var route : ROUTES) if (spell.getClass().getName().equals(route.name)) return route;
        return null;
    }

    public static boolean noPosition(SummonVariantRegistry<?> rules) {
        return rules == MINISTROUS || rules == RedstoneSelection.ROUTE.rules || rules == SPRITE.rules;
    }

    public static boolean casterPosition(SummonVariantRegistry<?> rules) {
        return rules == CreeperSelection.ROUTE.rules;
    }

    public static boolean independentSpider(SpiderServant mob) {
        return SpiderSelection.ROUTE.rules.hasSpecial() && mob.getPersistentData().getBoolean(SpiderSelection.ROUTE.marker);
    }

    public static SummonVariantRegistry<?> rules(ISpell spell) {
        if (!(spell instanceof Installed)) return null;
        if (spell.getClass() == SlimySpell.class) return SLIMY;
        if (spell.getClass() == MinistrousSpell.class) return MINISTROUS;
        if (spell.getClass() == HuntingSpell.class) return HUNTING;
        if (spell.getClass() == MaulingSpell.class) return MAULING;
        var route = route(spell);
        return route == null ? null : route.rules;
    }

    private static final String SLIME_MARKER = "crypt_library:slimy_independent";
    private static final String MINISTROSITY_MARKER = "crypt_library:ministrous_independent";

    public static boolean independentSlime(LivingEntity mob) {
        return SLIMY.hasSpecial() && mob.getPersistentData().getBoolean(SLIME_MARKER);
    }

    public static boolean independentMinistrosity(LivingEntity mob) {
        return MINISTROUS.hasSpecial() && mob.getPersistentData().getBoolean(MINISTROSITY_MARKER);
    }

    public static String marker(ISpell spell) {
        var route = route(spell);
        if (route != null) return route.marker;
        if (spell instanceof SlimySpell) return SLIME_MARKER;
        if (spell instanceof MinistrousSpell) return MINISTROSITY_MARKER;
        return spell instanceof MaulingSpell ? "crypt_library:mauling_independent" : "crypt_library:hunting_independent";
    }

    private final ServerLevel level;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;
    private final Special special;
    private BlockPos first;
    private SummonContext context;
    private LivingEntity selected;
    private LivingEntity unlimited;
    private final Route<?> route;

    private DirectSelection(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, Plan plan) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        route = route(spell);
        first = plan == null ? null : plan.first();
        special = plan == null ? null : plan.special();
    }

    public static BlockPos position(ISpell spell, ServerLevel level, LivingEntity caster) {
        LivingEntity reference = route(spell) == SpiderSelection.ROUTE
                ? new SpiderServant(ModEntityType.SPIDER_SERVANT.get(), level)
                : spell instanceof SlimySpell ? new SlimeServant(ModEntityType.SLIME_SERVANT.get(), level)
                : spell instanceof MaulingSpell ? new BearServant(ModEntityType.BEAR_SERVANT.get(), level)
                : new BlackWolf(ModEntityType.BLACK_WOLF.get(), level);
        var pos = BlockFinder.SummonRadius(caster.blockPosition(), reference, level);
        return caster.isUnderWater() ? BlockFinder.SummonWaterRadius(caster, level) : pos;
    }

    public static DirectSelection begin(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell) {
        var rules = rules(spell);
        if (rules == null || !rules.hasOrdinary() && !rules.hasSpecial()) return null;
        var cast = CastContext.claimSelection(level, caster, wand, spell);
        if (cast == null) return null;
        var plan = cast.takeSelection();
        if (plan == null && rules.hasSpecial()) return null;
        return new DirectSelection(level, caster, wand, spell, plan);
    }

    public static int count(int original, DirectSelection selection) {
        return selection == null || selection.special == null ? original : selection.special.count().orElse(original);
    }

    public static BlockPos first(DirectSelection selection) {
        if (selection == null) return null;
        var result = selection.first;
        selection.first = null;
        return result;
    }

    private Ordinary ordinary(int index) {
        if (route != null) return route.ordinary(index, context);
        if (spell instanceof SlimySpell) return SLIMY.ordinary(SLIMY_POSITIONS[index], context);
        if (spell instanceof MinistrousSpell) return MINISTROUS.ordinary(MINISTROUS_POSITIONS[index], context);
        if (spell instanceof MaulingSpell) return MAULING.ordinary(MAULING_POSITIONS[index], context);
        return HUNTING.ordinary(HUNTING_POSITIONS[index], context);
    }

    public static BlockPos origin(LivingEntity caster) { return caster.blockPosition(); }

    public static boolean choose(DirectSelection selection, BlockPos pos, int index) {
        if (selection == null) return false;
        Ordinary chosen;
        if (selection.special != null) {
            chosen = selection.special.candidate();
        } else {
            if (index < 0 || index == 0 && !(selection.spell instanceof SlimySpell)
                    && selection.route != SpiderSelection.ROUTE) {
                selection.context = new SummonContext(selection.level, selection.caster, selection.wand,
                        IWand.getFocus(selection.wand), selection.spell, selection.caster.blockPosition(),
                        pos == null ? null : pos.immutable());
            }
            // 黏泞先检查特殊表，再由原生 specialStaffs 选择普通候选路线。
            if (index < 0) return false;
            chosen = selection.ordinary(index);
            if (chosen == null) return false;
        }
        var result = chosen.type().create(selection.level);
        if (result == null || result.getType() != chosen.type()
                || (selection.route == SpiderSelection.ROUTE ? !(result instanceof SpiderServant) : !(result instanceof Summoned))
                || selection.route == SPRITE && !(result instanceof SpriteMob)
                || selection.spell instanceof SlimySpell && !(result instanceof SlimeServant)) {
            LogUtils.getLogger().error("Crypt Library: invalid {} variant {}, skipping summon",
                    selection.spell.getClass().getSimpleName(), chosen.type());
            selection.selected = null;
            return true;
        }
        if (selection.special != null && (selection.special.bypass() || selection.special.limit().isPresent())) {
            result.getPersistentData().putBoolean(marker(selection.spell), true);
        }
        selection.unlimited = chosen.withoutLifespan() ? result : null;
        selection.selected = result;
        return true;
    }

    public static Summoned selected(DirectSelection selection) {
        return (Summoned) selection.selected;
    }

    public static LivingEntity entity(DirectSelection selection) {
        return selection.selected;
    }

    public static boolean giveLifespan(DirectSelection selection, Summoned entity) {
        return allowLife(selection, entity);
    }

    public static boolean allowLife(DirectSelection selection, LivingEntity entity) {
        return selection == null || selection.unlimited != entity;
    }
}
