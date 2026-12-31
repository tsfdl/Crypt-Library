package com.tsfdl.cryptlibrary.mixin.client.item.equipment.compatibility;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.client.events.ClientEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 轮盘按键只查找本体魔杖，声音回调又早于 useItem 写入。两者均无可替代的后置事件。
@Mixin(ClientEvents.class)
abstract class WandInputMixin {
    private static final String START = "onItemUse(Lnet/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Start;)V";

    @WrapOperation(method = {"handleKeys(Lnet/minecraftforge/event/TickEvent$ClientTickEvent;)V"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 1, allow = 1)
    private static ItemStack cryptLibrary$wandStatic(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectWand(player, original);
    }

    @WrapOperation(method = START, at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/utils/WandUtil;getSpell(Lnet/minecraft/world/entity/LivingEntity;)Lcom/Polarice3/Goety/api/magic/ISpell;"),
            remap = false, require = 2, allow = 2)
    private static ISpell cryptLibrary$soundSpell(
            LivingEntity caster, Operation<ISpell> original, LivingEntityUseItemEvent.Start event) {
        if (!WandUse.starting(caster, event.getItem())) return original.call(caster);
        try (var ignored = WandUse.enter(caster, event.getItem())) {
            return original.call(caster);
        }
    }

    @WrapOperation(method = START, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", remap = true),
            remap = false, require = 1, allow = 1)
    private static Item cryptLibrary$sound(ItemStack stack, Operation<Item> original, LivingEntityUseItemEvent.Start event) {
        Item item = original.call(stack);
        return WandUse.starting(event.getEntity(), stack) ? WandUse.receiver(stack, item) : item;
    }
}
