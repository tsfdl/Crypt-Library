package com.tsfdl.cryptlibrary.mixin.common.item.equipment.compatibility;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.Spell;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Forge 没有 rightStaff 回调。真实 IWand 已在无参查询处处理，仅补未进入该分支的代理装备。
@Mixin(Spell.class)
abstract class WandSpellMixin {
    private static final String ITEM = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;";

    @ModifyReturnValue(method = "rightStaff(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("TAIL"), remap = false, require = 1, allow = 1)
    private boolean cryptLibrary$school(boolean original, ItemStack stack) {
        if (original || !WandRegistry.needsProxy(stack)) return original;
        return WandRegistry.matchesProxy(false, stack, ((ISpell) this).getSpellType());
    }

    // 五处只使用接收者取得魔杖视觉高度。跳过第 5 次取物品的 NamelessStaff 专属判断。
    @WrapOperation(method = "useParticle(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = {
                    @At(value = "INVOKE", target = ITEM, ordinal = 0, remap = true),
                    @At(value = "INVOKE", target = ITEM, ordinal = 1, remap = true),
                    @At(value = "INVOKE", target = ITEM, ordinal = 2, remap = true),
                    @At(value = "INVOKE", target = ITEM, ordinal = 3, remap = true),
                    @At(value = "INVOKE", target = ITEM, ordinal = 5, remap = true)
            }, remap = false, require = 5, allow = 5)
    private Item cryptLibrary$particle(ItemStack stack, Operation<Item> original) {
        return WandUse.receiver(stack, original.call(stack));
    }
}
