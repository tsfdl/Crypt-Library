package com.tsfdl.cryptlibrary.api.attribute.extension;

import com.Polarice3.Goety.api.magic.SpellType;
import java.util.Optional;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.RegistryObject;

/**
 * Goety 2.5.62.2 的扩展属性。这里引用已登记的属性，属性注册完成后才能调用 RegistryObject.get()。
 * 强效和减耗由 Goety 在计算法术参数及灵魂能量消耗时按注册顺序取首个匹配学派，
 * 无匹配时使用通用属性。匹配值为零时同样有效。
 */
public final class CryptSpellAttributes {
    /** goety:ill_discount，灾厄减耗，默认 0，范围 [-1, 1]。 */
    public static final RegistryObject<Attribute> ILL_DISCOUNT =
            com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes.ILL_DISCOUNT;

    /** goety:ill_potency，灾厄强效，默认 0，范围 [0, 2048]。 */
    public static final RegistryObject<Attribute> ILL_POTENCY =
            com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes.ILL_POTENCY;

    private CryptSpellAttributes() {}

    /**
     * 查询 goety:学派名_casting_speed，默认 0，范围 [-1, 1]。空值或未登记学派返回空。
     * 默认施法时长按 ABYSS、FROST、GEOMANCY、NECROMANCY、NETHER、STORM、VOID、WILD、WIND、ILL
     * 的顺序取首个匹配项，用 1 减去属性值作为时长倍率。只有全部未匹配才保留原生倍率。
     */
    public static Optional<RegistryObject<Attribute>> castingSpeed(SpellType school) {
        return com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes.castingSpeed(school);
    }
}
