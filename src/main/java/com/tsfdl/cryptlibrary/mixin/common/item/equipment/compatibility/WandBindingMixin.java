package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.utils.FocusReservation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 聚晶绑定没有 Forge 回调。保留原版包、锁定校验、令牌轮换及丢弃处理。 */
@Mixin(FocusReservation.class)
abstract class WandBindingMixin {
    private static final String ITEM = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;";
    private static final String ID = "getWandId(Lnet/minecraft/world/item/ItemStack;)Ljava/util/UUID;";
    private static final String TOKEN = "addWandToken(Ljava/util/Map;Lnet/minecraft/world/item/ItemStack;)V";
    private static final String UPDATE = "updateDisplayFocus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V";
    private static final String DISPLAY = "getDisplayFocus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;";

    @WrapOperation(method = {ID, UPDATE, DISPLAY}, remap = false, require = 3, allow = 3,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getTag()Lnet/minecraft/nbt/CompoundTag;", remap = true))
    private static CompoundTag cryptLibrary$read(ItemStack stack, Operation<CompoundTag> original) {
        return WandData.read(stack, original.call(stack));
    }

    @WrapOperation(method = {UPDATE, "getOrCreateWandId(Lnet/minecraft/world/item/ItemStack;)Ljava/util/UUID;",
            "renewBindToken(Lnet/minecraft/world/item/ItemStack;)Ljava/util/UUID;"}, remap = false, require = 3, allow = 3,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;", remap = true))
    private static CompoundTag cryptLibrary$write(ItemStack stack, Operation<CompoundTag> original) {
        return WandData.write(stack, original.call(stack));
    }

    // getBindToken 同时用于杖和聚晶。只改四个读取杖令牌的调用，聚晶根标签保持原样。
    @WrapOperation(method = {TOKEN, DISPLAY,
            "isReservedBy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
            "findReservedSlot(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Lcom/Polarice3/Goety/utils/FocusReservation$FocusSlot;"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/FocusReservation;getBindToken(Lnet/minecraft/world/item/ItemStack;)Ljava/util/UUID;"),
            remap = false, require = 4, allow = 4)
    private static UUID cryptLibrary$token(ItemStack stack, Operation<UUID> original) {
        if (!WandRegistry.needsProxy(stack)) return original.call(stack);
        var tag = WandData.read(stack, stack.getTag());
        return tag != null && tag.hasUUID("BindToken") ? tag.getUUID("BindToken") : null;
    }

    // 不放宽 migrateLegacyFocus，避免把原装备容器的第 0 槽当作旧聚晶。
    @WrapOperation(method = {TOKEN, "addWandId(Ljava/util/Set;Lnet/minecraft/world/item/ItemStack;)V",
            "onTossed(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"},
            at = @At(value = "INVOKE", target = ITEM, ordinal = 0, remap = true),
            remap = false, require = 3, allow = 3)
    private static Item cryptLibrary$boundItem(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }

    @WrapOperation(method = {"toggle(Lnet/minecraft/world/entity/player/Player;Lcom/Polarice3/Goety/utils/FocusReservation$Source;I)V",
            "releaseHeld(Lnet/minecraft/world/entity/player/Player;)V"},
            at = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/WandUtil;findWand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 2, allow = 2)
    private static ItemStack cryptLibrary$selection(LivingEntity player, Operation<ItemStack> original) {
        return WandUse.selectWand(player, original);
    }
}
