package com.tsfdl.cryptlibrary.common.spell.compatibility;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

import java.util.UUID;

/** 补充巫法对非 SwordItem 飞剑基础攻击力的读取。 */
public final class MagicSwordDamageHooks {
    // Minecraft 1.20.1 的 Item.BASE_ATTACK_DAMAGE_UUID 为 protected，仅匹配该标准修饰符。
    private static final UUID BASE_ATTACK_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

    private MagicSwordDamageHooks() {}

    public static float readBaseDamage(ItemStack stack, float original) {
        if (stack.isEmpty() || stack.getItem() instanceof SwordItem) return original;
        for (AttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (BASE_ATTACK_DAMAGE.equals(modifier.getId())
                    && modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                float damage = (float) modifier.getAmount();
                if (Float.isFinite(damage)) return damage;
            }
        }
        return original;
    }
}
