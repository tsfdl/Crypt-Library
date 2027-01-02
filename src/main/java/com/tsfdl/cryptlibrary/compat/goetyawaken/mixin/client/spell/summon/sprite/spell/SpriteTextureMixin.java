package com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.client.spell.summon.sprite.spell;

import com.tsfdl.cryptlibrary.compat.goetyawaken.client.spell.summon.sprite.spell.SpriteTextures;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 在觉醒拼接资源路径前提供扩展流派的完整贴图路径。 */
@Pseudo
@Mixin(targets = "com.k1sak1.goetyawaken.client.renderer.SpritesRenderer", remap = false)
abstract class SpriteTextureMixin {
    @Inject(method = "getTextureLocationByVariant(Lcom/k1sak1/goetyawaken/common/entities/ally/Sprites;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void cryptLibrary$texture(@Coerce Object sprite, CallbackInfoReturnable<ResourceLocation> result) {
        var texture = SpriteTextures.texture(sprite);
        if (texture != null) result.setReturnValue(texture);
    }
}
