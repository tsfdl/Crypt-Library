package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.handler.SoulUsingItemHandler;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Goety 直接把 ITEM_HANDLER 强转为聚晶容器。Forge 没有区分查询用途的事件。
@Mixin(value = SoulUsingItemHandler.class, remap = false)
abstract class WandHandlerMixin {
    @Inject(method = "get(Lnet/minecraft/world/item/ItemStack;)Lcom/Polarice3/Goety/common/items/handler/SoulUsingItemHandler;",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void cryptLibrary$cache(ItemStack stack, CallbackInfoReturnable<SoulUsingItemHandler> cir) {
        if (WandRegistry.needsProxy(stack)) cir.setReturnValue(WandData.handler(stack));
    }
}
