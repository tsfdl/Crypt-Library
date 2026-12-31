package com.tsfdl.cryptlibrary.mixin.common.spell.compatibility;

import com.Polarice3.Goety.common.events.ModEvents;
import com.tsfdl.cryptlibrary.common.spell.compatibility.FangsHeadHooks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModEvents.class, remap = false)
abstract class FangsHeadMixin {
    // Forge 死亡事件无法读取 Goety 内部的随机结果。在斩首成功分支读取高头骨开关前追加一次，
    // 不受开关影响，不进入后续独立的玩家头颅分支，也不重新掷骰。
    @Inject(method = "SpecialDeath(Lnet/minecraftforge/event/entity/living/LivingDeathEvent;)V",
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Lcom/Polarice3/Goety/config/MobsConfig;TallSkullDrops:Lnet/minecraftforge/common/ForgeConfigSpec$ConfigValue;"),
            require = 1, allow = 1)
    private static void cryptLibrary$fangHeads(LivingDeathEvent event, CallbackInfo ci) {
        FangsHeadHooks.onSuccessfulRoll(event);
    }
}
