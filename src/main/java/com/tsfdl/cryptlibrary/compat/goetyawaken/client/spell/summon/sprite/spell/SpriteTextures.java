package com.tsfdl.cryptlibrary.compat.goetyawaken.client.spell.summon.sprite.spell;

import com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSchools;
import net.minecraft.resources.ResourceLocation;

/** 原生精灵继续使用觉醒贴图解析。 */
public final class SpriteTextures {
    private SpriteTextures() {}

    public static ResourceLocation texture(Object sprite) {
        if (!(sprite instanceof SpriteSchools.Numbered numbered)) return null;
        var school = SpriteSchools.get(numbered.cryptLibrary$number());
        return school == null ? null : school.texture();
    }
}
