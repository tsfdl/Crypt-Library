package com.tsfdl.cryptlibrary;

import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

/** Reads the projectile stack's base damage before Goety applies its own bonuses. */
public final class MagicSwordDamage {
    // Item.BASE_ATTACK_DAMAGE_UUID is protected in Minecraft 1.20.1.
    private static final UUID BASE_ATTACK_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

    private MagicSwordDamage() {}

    /** Keep Goety's value for native swords and stacks without a standard main-hand base modifier. */
    public static float readBaseDamage(ItemStack stack, float original) {
        if (stack.isEmpty() || stack.getItem() instanceof SwordItem) return original;
        for (AttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (BASE_ATTACK_DAMAGE.equals(modifier.getId()) && modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                float damage = (float) modifier.getAmount();
                if (Float.isFinite(damage)) return damage;
            }
        }
        return original;
    }
}
