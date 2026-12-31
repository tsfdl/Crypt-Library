package com.tsfdl.cryptlibrary.mixin.client.item.equipment.compatibility;

import com.Polarice3.Goety.client.render.BurrowingLaserRenderer;
import com.Polarice3.Goety.client.render.PrismaBeamRenderer;
import com.Polarice3.Goety.client.render.WaterJetRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 每个渲染方法只有这一处取物品用于 IWand 强转及高度查询，外层没有可修改高度的事件。
@Mixin({BurrowingLaserRenderer.class, PrismaBeamRenderer.class, WaterJetRenderer.class})
abstract class WandBeamMixin {
    @WrapOperation(method = {
            "renderLaser(Lnet/minecraftforge/client/event/RenderLevelStageEvent;Lnet/minecraft/world/entity/player/Player;F)V",
            "render(Lnet/minecraft/world/entity/player/Player;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V",
            "renderWaterJet(Lnet/minecraftforge/client/event/RenderLevelStageEvent;Lnet/minecraft/world/entity/player/Player;F)V"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 1, allow = 1)
    private static Item cryptLibrary$height(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }
}
