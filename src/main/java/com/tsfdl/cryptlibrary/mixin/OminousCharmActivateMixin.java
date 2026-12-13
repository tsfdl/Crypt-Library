package com.tsfdl.cryptlibrary.mixin;

import com.Polarice3.Goety.common.items.curios.OminousCharmItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.GlobalBadOmenEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(OminousCharmItem.class)
abstract class OminousCharmActivateMixin {
    // Applicable has no source. Scope only the two actual returns, not the whole interaction.
    private static final String ADD_EFFECT = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z";

    @WrapOperation(method = "activate(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = ADD_EFFECT, remap = true), remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$curioReturn(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return GlobalBadOmenEvents.withCharmReturn(player, effect, () -> original.call(player, effect));
    }

    @WrapOperation(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
            at = @At(value = "INVOKE", target = ADD_EFFECT), require = 1, allow = 1)
    private boolean cryptLibrary$handReturn(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return GlobalBadOmenEvents.withCharmReturn(player, effect, () -> original.call(player, effect));
    }
}
