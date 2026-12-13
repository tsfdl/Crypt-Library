package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.magic.IBlockSpell;
import com.Polarice3.Goety.api.magic.ITouchSpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.WandCastEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Forge interaction events precede spell selection. Both target calls stay in DarkWand even with Fix 4.9.
@Mixin(DarkWand.class)
abstract class WandTargetMixin {
    @WrapOperation(method = "interactLivingEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/ITouchSpell;touchResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castTouch(ITouchSpell spell, ServerLevel level, LivingEntity caster, LivingEntity target,
                                        ItemStack wand, SpellStat stats, Operation<Void> original) {
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Touch(level, caster, wand, spell, stats, target));
        original.call(spell, level, caster, target, wand, stats);
    }

    @WrapOperation(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
            require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/Polarice3/Goety/api/magic/IBlockSpell;blockResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lcom/Polarice3/Goety/common/magic/SpellStat;)V"))
    private void cryptLibrary$castBlock(IBlockSpell spell, ServerLevel level, LivingEntity caster, ItemStack wand,
                                        BlockPos pos, Direction face, SpellStat stats, Operation<Void> original) {
        MinecraftForge.EVENT_BUS.post(new WandCastEvent.Block(level, caster, wand, spell, stats, pos, face));
        original.call(spell, level, caster, wand, pos, face, stats);
    }
}
