package com.tsfdl.cryptlibrary.mixin.common.spell.casting;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
import com.tsfdl.cryptlibrary.api.spell.casting.WandCastEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Goety 2.5.62.2 的原生事件早于最终派发，蓄力连发也可能跳过 CastMagicEvent。
// 包装实际调用，保留原生门禁、法术替换及冷却顺序。
@Mixin(DarkWand.class)
abstract class WandCastMixin {
    private static final String ON_USE_TICK = "onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V";

    @WrapOperation(method = ON_USE_TICK, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;startSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castStart(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                        SpellStat stats, Operation<Void> original) {
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Start(level, caster, wand, spell, stats));
        original.call(spell, level, caster, wand, stats);
    }

    @WrapOperation(method = ON_USE_TICK, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;useSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castTick(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                       int castTime, SpellStat stats, Operation<Void> original) {
        var event = new WandCastEvent.Tick(level, caster, wand, spell, stats, castTime);
        if (!MinecraftForge.EVENT_BUS.post(event)) {
            original.call(spell, level, caster, wand, event.getCastTime(), stats);
        }
    }

    // 创造与非创造分支分别调用 SpellResult。上下文只覆盖实际调用，退出时恢复外层。
    @WrapOperation(method = "MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V",
            remap = false, require = 2, expect = 2, allow = 2,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;SpellResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castResult(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                         SpellStat stats, Operation<Void> original) {
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Result(level, caster, wand, spell, stats));
        try (var scope = CastContext.enter(level, caster, wand, spell, stats)) {
            original.call(spell, level, caster, wand, stats);
        }
    }

    @WrapOperation(method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
            require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ISpell;stopSpell(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ILcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castStop(ISpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                       ItemStack focus, int castTime, SpellStat stats, Operation<Void> original) {
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Stop(level, caster, wand, spell, stats, focus, castTime));
        original.call(spell, level, caster, wand, focus, castTime, stats);
    }
}
