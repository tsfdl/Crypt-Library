package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.curios.OminousCharmItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.OminousCharmEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Forge 的 Applicable 不提供效果来源。仅包装 Goety 2.5.62.2 两处实际返还调用，
// 不屏蔽同一次交互中其他来源的效果，也不改变本体已持有效果的回收分支。
@Mixin(OminousCharmItem.class)
abstract class OminousCharmActivateMixin {
    private static final String ADD_EFFECT =
            "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z";

    @WrapOperation(method = "activate(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = ADD_EFFECT, remap = true), remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$curioReturn(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return OminousCharmEvents.withCharmReturn(player, effect, () -> original.call(player, effect));
    }

    @WrapOperation(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
            at = @At(value = "INVOKE", target = ADD_EFFECT), require = 1, allow = 1)
    private boolean cryptLibrary$handReturn(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return OminousCharmEvents.withCharmReturn(player, effect, () -> original.call(player, effect));
    }
}
