package com.tsfdl.cryptlibrary.mixin.common.block.compatibility;

import com.Polarice3.Goety.common.blocks.entities.SoulMenderBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tsfdl.cryptlibrary.common.block.compatibility.SoulMenderRules;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 2.5.62.2 的两个输入入口在 placeItem 前各自检查资格，没有统一的 Forge 事件。
// 侧面输入会直接取走物品并放入修补器，只修改查询结果，不重复执行放入操作。
@Mixin(SoulMenderBlockEntity.class)
abstract class SoulMenderBlockEntityMixin {
    private static final String REPAIRABLE = "Lnet/minecraft/world/item/ItemStack;isRepairable()Z";

    // setItem 由 WorldlyContainer 间接继承自 Container，现用注解处理器无法解析该层映射。
    // 开发名和发行名指向同一方法，关闭此处重映射，两个完整签名合计只允许命中一次。
    @ModifyExpressionValue(method = {
            "setItem(ILnet/minecraft/world/item/ItemStack;)V",
            "m_6836_(ILnet/minecraft/world/item/ItemStack;)V"
    }, remap = false, at = @At(value = "INVOKE", target = REPAIRABLE, remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$containerRepairable(boolean original, int slot, ItemStack stack) {
        return original || SoulMenderRules.matchesAdditional(stack);
    }

    @ModifyExpressionValue(method = "canPlaceItemThroughFace(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Z",
            at = @At(value = "INVOKE", target = REPAIRABLE, remap = false), require = 1, allow = 1)
    private boolean cryptLibrary$sidedRepairable(boolean original, int slot, ItemStack stack, Direction side) {
        return original || SoulMenderRules.matchesAdditional(stack);
    }
}
