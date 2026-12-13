package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.CastContext;
import com.tsfdl.cryptlibrary.WandCastEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

// Fix 4.9 replaces DarkWand's calls. Wrapping the relay entry would also report casts vetoed by Fix.
@Pseudo
@Mixin(targets = "com.mega.revelationfix.util.EventUtil", remap = false)
abstract class RevelationCastMixin {
    @Unique
    private static final StackWalker cryptLibrary$walker = StackWalker.getInstance(Set.of(
            StackWalker.Option.RETAIN_CLASS_REFERENCE, StackWalker.Option.SHOW_HIDDEN_FRAMES));

    // The reactor shares these relays. Check only the nearest relay's immediate caller, never an
    // outer wand cast. Keep reflection and method-handle frames visible so they cannot mask a caller.
    @Unique
    private static boolean cryptLibrary$fromWand(String relay, String method, String srg) {
        return cryptLibrary$walker.walk(frames -> {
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

    @WrapOperation(method = "redirectStartSpell(Lcom/Polarice3/Goety/api/magic/ISpell;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V",
            remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;startSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private static void cryptLibrary$relayStart(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                               SpellStat stats, Operation<Void> original) {
        if (cryptLibrary$fromWand("redirectStartSpell", "onUseTick", "m_5929_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Start(level, caster, wand, spell, stats));
        }
        original.call(spell, level, caster, wand, stats);
    }

    @WrapOperation(method = "redirectUseSpell(Lcom/Polarice3/Goety/api/magic/ISpell;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V",
            remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;useSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private static void cryptLibrary$relayTick(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                              int castTime, SpellStat stats, Operation<Void> original) {
        if (cryptLibrary$fromWand("redirectUseSpell", "onUseTick", "m_5929_")) {
            var event = new WandCastEvent.Tick(level, caster, wand, spell, stats, castTime);
            if (MinecraftForge.EVENT_BUS.post(event)) return;
            castTime = event.getCastTime();
        }
        original.call(spell, level, caster, wand, castTime, stats);
    }

    @WrapOperation(method = "redirectSpellResult(Lcom/Polarice3/Goety/api/magic/ISpell;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V",
            remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;SpellResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private static void cryptLibrary$relayResult(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                                SpellStat stats, Operation<Void> original) {
        if (!cryptLibrary$fromWand("redirectSpellResult", "MagicResults", "MagicResults")) {
            original.call(spell, level, caster, wand, stats);
            return;
        }
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Result(level, caster, wand, spell, stats));
        try (var scope = CastContext.enter(level, caster, wand, spell, stats)) {
            original.call(spell, level, caster, wand, stats);
        }
    }

    @WrapOperation(method = "redirectStopSpell(Lcom/Polarice3/Goety/api/magic/ISpell;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V",
            remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;stopSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private static void cryptLibrary$relayStop(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                              ItemStack focus, int castTime, SpellStat stats, Operation<Void> original) {
        if (cryptLibrary$fromWand("redirectStopSpell", "releaseUsing", "m_5551_")) {
            MinecraftForge.EVENT_BUS.post(new WandCastEvent.Stop(level, caster, wand, spell, stats, focus, castTime));
        }
        original.call(spell, level, caster, wand, focus, castTime, stats);
    }
}
