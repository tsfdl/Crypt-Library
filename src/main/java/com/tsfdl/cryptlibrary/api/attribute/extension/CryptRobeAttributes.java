package com.tsfdl.cryptlibrary.api.attribute.extension;

import com.tsfdl.cryptlibrary.common.attribute.extension.RobeResistances;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.RegistryObject;

/**
 * Goety 2.5.62.2 长袍抗性。默认值为 0，0.1 表示增加 10 个百分点。
 * 同组两项与原生抗性加算，伤害最低为 0，各组保留本体结算顺序。
 * 注册阶段可取得句柄，Forge 属性注册完成后才能调用 RegistryObject.get()。
 */
public final class CryptRobeAttributes {
    /** 注册路径片段固定，不依赖枚举序号。 */
    public enum Group {
        FROST("frost"),
        DROWNING("drowning"),
        FIRE("fire"),
        HELLFIRE("hellfire"),
        SHOCK("shock"),
        MAGIC("magic"),
        CASTING("casting");

        private final String path;

        Group(String path) {
            this.path = path;
        }

        public String path() {
            return path;
        }
    }

    private CryptRobeAttributes() {}

    /** 默认选择无需长袍的属性。 */
    public static RegistryObject<Attribute> get(Group group) {
        return get(group, ResistanceMode.INDEPENDENT);
    }

    /**
     * INDEPENDENT 对应 crypt_library:unbound_组名_resistance，
     * REQUIRE_ROBE 对应 crypt_library:robe_组名_resistance。
     * 例如 get(Group.FROST, ResistanceMode.REQUIRE_ROBE) 取得冰霜长袍额外抗性。
     */
    public static RegistryObject<Attribute> get(Group group, ResistanceMode mode) {
        return RobeResistances.get(group, mode);
    }
}
