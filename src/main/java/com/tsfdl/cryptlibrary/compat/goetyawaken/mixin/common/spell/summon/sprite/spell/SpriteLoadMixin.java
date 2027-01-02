package com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.sprite.spell;

import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSchools;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Forge 入世界事件晚于实体读取。仅在从存档创建觉醒精灵前处理本库登记的 ID。 */
@Mixin(EntityType.class)
abstract class SpriteLoadMixin {
    @Inject(method = "create(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void cryptLibrary$load(CompoundTag tag, Level level, CallbackInfoReturnable<Optional<Entity>> result) {
        if ("goetyawaken:sprites".equals(tag.getString("id")) && !SpriteSchools.remap(tag)) {
            result.setReturnValue(Optional.empty());
        }
    }
}
