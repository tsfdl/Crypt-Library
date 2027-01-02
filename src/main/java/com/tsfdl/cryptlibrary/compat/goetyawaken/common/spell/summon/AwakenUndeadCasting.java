package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/** 觉醒 26.12.1 的马铃薯杖在两种亡灵 SpellResult 起点取消并自行召唤。不能替它预扣特殊名额。 */
public final class AwakenUndeadCasting {
    private AwakenUndeadCasting() {}

    private static final ResourceLocation POTATO_STAFF = new ResourceLocation("goetyawaken", "potato_staff");

    public static boolean takesOver(ItemStack wand) {
        return ModList.get().isLoaded("goetyawaken") && POTATO_STAFF.equals(ForgeRegistries.ITEMS.getKey(wand.getItem()));
    }
}
