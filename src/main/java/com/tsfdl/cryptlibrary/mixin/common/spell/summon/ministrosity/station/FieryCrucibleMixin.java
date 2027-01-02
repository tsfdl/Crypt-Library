package com.tsfdl.cryptlibrary.mixin.common.spell.summon.ministrosity.station;

import com.Polarice3.Goety.common.blocks.entities.FieryCrucibleBlockEntity;
import com.Polarice3.Goety.common.entities.ally.golem.StoneMinistrosity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.api.spell.summon.ministrosity.station.FieryCruciblePosition;
import com.tsfdl.cryptlibrary.common.spell.summon.ministrosity.station.FieryCrucibleSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge 无材料入队前的选种事件。只接准入、原生分支及出兵名额，训练中禁止切换的判断仍由巫法执行。 */
@Mixin(value = FieryCrucibleBlockEntity.class, remap = false)
abstract class FieryCrucibleMixin {
    private static final String VARIANT = "getVariant(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/EntityType;";

    @ModifyReturnValue(method = "isFuel(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"),
            remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$fuel(boolean original, ItemStack stack) {
        return original || FieryCrucibleSelection.accepts(stack);
    }

    @Inject(method = VARIANT, at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void cryptLibrary$redstone(ItemStack stack, CallbackInfoReturnable<EntityType<?>> result) {
        var type = FieryCrucibleSelection.match(FieryCruciblePosition.BEFORE_REDSTONE, stack);
        if (type != null) result.setReturnValue(type);
    }

    @Inject(method = VARIANT, at = @At(value = "FIELD",
            target = "Lnet/minecraftforge/common/Tags$Items;STORAGE_BLOCKS_COPPER:Lnet/minecraft/tags/TagKey;"),
            cancellable = true, remap = false, require = 1, allow = 1)
    private void cryptLibrary$copper(ItemStack stack, CallbackInfoReturnable<EntityType<?>> result) {
        var type = FieryCrucibleSelection.match(FieryCruciblePosition.BEFORE_COPPER, stack);
        if (type != null) result.setReturnValue(type);
    }

    @Inject(method = VARIANT, at = @At(value = "FIELD",
            target = "Lcom/Polarice3/Goety/common/entities/ModEntityType;STONE_MINISTROSITY:Lnet/minecraftforge/registries/RegistryObject;"),
            cancellable = true, remap = false, require = 1, allow = 1)
    private void cryptLibrary$stone(ItemStack stack, CallbackInfoReturnable<EntityType<?>> result) {
        var type = FieryCrucibleSelection.match(FieryCruciblePosition.LAST, stack);
        if (type != null) result.setReturnValue(type);
    }

    // 原生先设当前产物再通知同步。只标记实际启用的类型，不重新选种或改变排队顺序。
    @WrapOperation(method = {"setVariant(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            "nextInQueue()V"}, at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/blocks/entities/FieryCrucibleBlockEntity;setEntityType(Lnet/minecraft/world/entity/EntityType;)V"),
            remap = false, require = 2, allow = 2)
    private void cryptLibrary$active(FieryCrucibleBlockEntity station, EntityType<?> type, Operation<Void> original) {
        original.call(station, type);
        StationSelection.trackCrucible(station, type);
    }

    // 这里仅做主人比较，独立名额的小兽不占坩埚通用名额，不改实体的真实主人。
    @WrapOperation(method = "summonLimit()Z", at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/entities/ally/golem/StoneMinistrosity;getTrueOwner()Lnet/minecraft/world/entity/LivingEntity;"),
            remap = false, require = 1, allow = 1)
    private LivingEntity cryptLibrary$owner(StoneMinistrosity mob, Operation<LivingEntity> original) {
        var owner = original.call(mob);
        return DirectSelection.independentMinistrosity(mob) ? null : owner;
    }
}
