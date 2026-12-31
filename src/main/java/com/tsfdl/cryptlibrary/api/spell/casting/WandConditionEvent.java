package com.tsfdl.cryptlibrary.api.spell.casting;

import com.Polarice3.Goety.api.magic.ISpell;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Goety 2.5.62.2 在服务端检查法术自身条件后、检查冷却前依次发布 Checked 和 Gate。
 * 两者都可能在同一次施法中多次触发。原生失败或任一追加条件失败均不能放行。
 */
public abstract class WandConditionEvent extends Event {
    private final boolean nativeResult;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;

    private WandConditionEvent(boolean nativeResult, LivingEntity caster, ItemStack wand, ISpell spell) {
        this.nativeResult = nativeResult;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
    }

    public boolean getNativeResult() { return nativeResult; }
    public LivingEntity getCaster() { return caster; }
    public ItemStack getWand() { return wand; }
    public ISpell getSpell() { return spell; }

    public static boolean afterNativeCondition(boolean nativeResult, LivingEntity caster, ItemStack wand, ISpell spell) {
        MinecraftForge.EVENT_BUS.post(new Checked(nativeResult, caster, wand, spell));
        var gate = new Gate(nativeResult, caster, wand, spell);
        MinecraftForge.EVENT_BUS.post(gate);
        return nativeResult && gate.allowed;
    }

    /** 只读通知，结果不包含冷却判定。 */
    public static final class Checked extends WandConditionEvent {
        private Checked(boolean nativeResult, LivingEntity caster, ItemStack wand, ISpell spell) {
            super(nativeResult, caster, wand, spell);
        }
    }

    public static final class Gate extends WandConditionEvent {
        private boolean allowed = true;

        private Gate(boolean nativeResult, LivingEntity caster, ItemStack wand, ISpell spell) {
            super(nativeResult, caster, wand, spell);
        }

        /** 同步检查追加条件。后续监听器无法撤回已失败的条件。 */
        public void require(Predicate<? super Gate> condition) {
            if (!Objects.requireNonNull(condition).test(this)) {
                allowed = false;
            }
        }
    }
}
