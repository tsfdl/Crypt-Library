package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tsfdl.cryptlibrary.WandBalanceEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DarkWand.class)
abstract class WandBalanceMixin {
    private static final String BALANCE = "Lcom/Polarice3/Goety/utils/SEHelper;getSoulsAmount(Lnet/minecraft/world/entity/player/Player;I)Z";

    // These local comparisons have no equivalent Forge cost event.
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target = BALANCE, remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$use(Player player, int required, Operation<Boolean> original,
                                     Level level, Player caster, InteractionHand hand,
                                     @Local(index = 4) ItemStack wand) {
        return WandBalanceEvent.decide(player, caster, wand, required, original.call(player, required));
    }

    @WrapOperation(method = "onUseTick", at = @At(value = "INVOKE", target = BALANCE, remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$tick(Player player, int required, Operation<Boolean> original,
                                      Level level, LivingEntity caster, ItemStack wand, int remaining) {
        return WandBalanceEvent.decide(player, caster, wand, required, original.call(player, required));
    }

    @WrapOperation(method = "MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V",
            at = @At(value = "INVOKE", target = BALANCE, remap = false), remap = false, require = 2, allow = 2)
    private boolean cryptLibrary$result(Player player, int required, Operation<Boolean> original,
                                        ItemStack wand, Level level, LivingEntity caster, ISpell spell) {
        return WandBalanceEvent.decide(player, caster, wand, required, original.call(player, required));
    }

    @WrapOperation(method = "canCastTouch", at = @At(value = "INVOKE", target = BALANCE, remap = false),
            remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$touch(Player player, int required, Operation<Boolean> original,
                                       ItemStack wand, Level level, LivingEntity caster, LivingEntity target) {
        return WandBalanceEvent.decide(player, caster, wand, required, original.call(player, required));
    }
}
