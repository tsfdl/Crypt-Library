package com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext.Plan;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 在扣费前检查、实际派发时消费。三个入口均须在提前返回或异常时恢复外层操作。 */
@Mixin(DarkWand.class)
abstract class SummonSelectionMixin {
    private static final String TICK = "onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V";

    @WrapMethod(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
            require = 1, allow = 1)
    private InteractionResultHolder<ItemStack> cryptLibrary$use(Level level, Player player, InteractionHand hand,
                                                               Operation<InteractionResultHolder<ItemStack>> original) {
        try (var scope = SummonSelectionContext.enter(player, player.getItemInHand(hand), true)) {
            var result = original.call(level, player, hand);
            scope.continued();
            return result;
        }
    }

    // 启示录按直接调用方识别 onUseTick，不能移动整个方法体。Forge 事件也不能传递实际检查结果。
    @WrapOperation(method = TICK, require = 1, allow = 1, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/Polarice3/Goety/common/items/magic/DarkWand;cannotCast(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/api/magic/ISpell;)Z"))
    private boolean cryptLibrary$checkTick(DarkWand item, LivingEntity caster, ItemStack wand, ISpell spell,
                                           Operation<Boolean> original, @Share("batch") LocalRef<Plan> batch) {
        try (var scope = SummonSelectionContext.enter(caster, wand, false)) {
            boolean denied = original.call(item, caster, wand, spell);
            batch.set(denied ? null : scope.continued());
            return denied;
        }
    }

    @WrapOperation(method = TICK, require = 1, allow = 1, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/Polarice3/Goety/common/items/magic/DarkWand;MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V"))
    private void cryptLibrary$dispatchTick(DarkWand item, ItemStack wand, Level level, LivingEntity caster, ISpell spell,
                                           Operation<Void> original, @Share("batch") LocalRef<Plan> batch) {
        try (var scope = SummonSelectionContext.dispatch(caster, wand, batch.get())) {
            original.call(item, wand, level, caster, spell);
            scope.continued();
        }
    }

    @WrapMethod(method = "finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",
            require = 1, allow = 1)
    private ItemStack cryptLibrary$finish(ItemStack wand, Level level, LivingEntity caster, Operation<ItemStack> original) {
        try (var scope = SummonSelectionContext.enter(caster, wand, false)) {
            return original.call(wand, level, caster);
        }
    }
}
