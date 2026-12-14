package com.tsfdl.cryptlibrary;

import net.minecraftforge.fml.common.Mod;

@Mod(CryptLibrary.MOD_ID)
public final class CryptLibrary {
    public static final String MOD_ID = "crypt_library";

    public CryptLibrary(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext context) {
        CryptSpellAttributes.init();
        CryptResistances.init(context.getModEventBus());
        FangsHeadRegistry.init(context);
    }
}
