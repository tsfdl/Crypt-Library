package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 2.5.62.2 没有杖数据访问事件。只包装以实际杖栈为接收者的调用。
 * use、useOn 和 onLeftClickEntity 内访问的是聚晶标签，不能一起改写。
 */
@Mixin(DarkWand.class)
abstract class WandTagMixin {
    private static final String READ = "Lnet/minecraft/world/item/ItemStack;getTag()Lnet/minecraft/nbt/CompoundTag;";
    private static final String CREATE = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;";

    @WrapOperation(method = {
            "inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V",
            "onCraftedBy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V"
    }, at = @At(value = "INVOKE", target = CREATE), require = 2, allow = 2)
    private CompoundTag cryptLibrary$create(ItemStack stack, Operation<CompoundTag> original) {
        return WandData.write(stack, original.call(stack));
    }

    // inventoryTick 先创建子节点再检查 hasTag，因此根标签存在性与子节点一致。
    @WrapOperation(method = {
            "onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",
            "getUseDuration(Lnet/minecraft/world/item/ItemStack;)I",
            "finishUsingItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;",
            "appendHoverText(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/item/TooltipFlag;)V"
    }, at = @At(value = "INVOKE", target = READ), require = 15, allow = 15)
    private CompoundTag cryptLibrary$useData(ItemStack stack, Operation<CompoundTag> original) {
        return WandData.read(stack, original.call(stack));
    }

    @WrapOperation(method = {
            "setSpellConditions(Lcom/Polarice3/Goety/api/magic/ISpell;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V",
            "SoulCost(Lnet/minecraft/world/item/ItemStack;)I",
            "CastDuration(Lnet/minecraft/world/item/ItemStack;)I",
            "Cooldown(Lnet/minecraft/world/item/ItemStack;)I",
            "ShotsFired(Lnet/minecraft/world/item/ItemStack;)I",
            "increaseShots(Lnet/minecraft/world/item/ItemStack;)V",
            "setShots(Lnet/minecraft/world/item/ItemStack;I)V",
            "canCastTouch(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
            "MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V"
    }, at = @At(value = "INVOKE", target = READ, remap = true), remap = false, require = 23, allow = 23)
    private CompoundTag cryptLibrary$spellData(ItemStack stack, Operation<CompoundTag> original) {
        return WandData.read(stack, original.call(stack));
    }

    // 只有接入方主动委托 useOn 后才进入此分支。前三次取物品均用于聚晶判断。
    @WrapOperation(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 3),
            require = 1, allow = 1)
    private Item cryptLibrary$useOn(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }
}
