package com.tsfdl.cryptlibrary.common.attribute.extension;

import com.tsfdl.cryptlibrary.CryptLibrary;
import com.tsfdl.cryptlibrary.api.attribute.extension.CryptRobeAttributes.Group;
import com.tsfdl.cryptlibrary.api.attribute.extension.ResistanceMode;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** 共用数值范围和原生属性同步，显示名称由注册 ID 唯一确定。 */
final class RobeResistanceAttribute extends RangedAttribute {
    private RobeResistanceAttribute(String id) {
        super("attribute.name." + CryptLibrary.MOD_ID + "." + id, 0.0, 0.0, Double.MAX_VALUE);
        setSyncable(true);
    }

    static RegistryObject<Attribute> register(DeferredRegister<Attribute> attributes, Group group, ResistanceMode mode) {
        String prefix = switch (mode) {
            case INDEPENDENT -> "unbound_";
            case REQUIRE_ROBE -> "robe_";
        };
        String id = prefix + group.path() + "_resistance";
        return attributes.register(id, () -> new RobeResistanceAttribute(id));
    }
}
