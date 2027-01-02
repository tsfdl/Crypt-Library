package com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.small_beast.special;

import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.FusionSelection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 原方法先排除其他母体与材料，须在其入口判断，不与其他 Forge 监听器争抢优先级。 */
@Pseudo
@Mixin(targets = "com.qiuyue.goetyominous.common.events.CerberusFusionEvents", remap = false)
abstract class FusionOfferingMixin {
    @Inject(method = "onHellhoundOffering(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$EntityInteract;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private static void cryptLibrary$fuse(EntityInteract event, CallbackInfo ci) {
        if (FusionSelection.handle(event)) ci.cancel();
    }
}
