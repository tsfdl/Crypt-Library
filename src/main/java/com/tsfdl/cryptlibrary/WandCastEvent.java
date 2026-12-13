package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Actual server-side wand calls. Treat referenced game objects as read-only and do not retain them. */
public abstract class WandCastEvent extends Event {
    private final ServerLevel level;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;
    private final SpellStat stats;

    protected WandCastEvent(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
    }

    public ServerLevel getLevel() { return level; }
    public LivingEntity getCaster() { return caster; }
    public ItemStack getWand() { return wand; }
    public ISpell getSpell() { return spell; }
    public SpellStat getStats() { return stats; }

    public static final class Start extends WandCastEvent {
        public Start(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
            super(level, caster, wand, spell, stats);
        }
    }

    /** Cancellation skips the single useSpell invocation. */
    @Cancelable
    public static final class Tick extends WandCastEvent {
        private int castTime;

        public Tick(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats, int castTime) {
            super(level, caster, wand, spell, stats);
            this.castTime = castTime;
        }

        public int getCastTime() { return castTime; }
        public void setCastTime(int castTime) { this.castTime = castTime; }
    }

    public static final class Result extends WandCastEvent {
        public Result(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats) {
            super(level, caster, wand, spell, stats);
        }
    }

    public static final class Stop extends WandCastEvent {
        private final ItemStack focus;
        private final int castTime;

        public Stop(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats,
                    ItemStack focus, int castTime) {
            super(level, caster, wand, spell, stats);
            this.focus = focus;
            this.castTime = castTime;
        }

        public ItemStack getFocus() { return focus; }
        public int getCastTime() { return castTime; }
    }

    public static final class Touch extends WandCastEvent {
        private final LivingEntity target;

        public Touch(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats,
                     LivingEntity target) {
            super(level, caster, wand, spell, stats);
            this.target = target;
        }

        public LivingEntity getTarget() { return target; }
    }

    public static final class Block extends WandCastEvent {
        private final BlockPos pos;
        private final Direction face;

        public Block(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell, SpellStat stats,
                     BlockPos pos, Direction face) {
            super(level, caster, wand, spell, stats);
            this.pos = pos;
            this.face = face;
        }

        public BlockPos getPos() { return pos; }
        public Direction getFace() { return face; }
    }
}
