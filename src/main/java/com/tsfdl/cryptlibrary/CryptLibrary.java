package com.tsfdl.cryptlibrary;

import com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CryptLibrary.MOD_ID)
public final class CryptLibrary {
    public static final String MOD_ID = "crypt_library";

    public CryptLibrary(FMLJavaModLoadingContext context) {
        CryptSpellAttributes.init();
    }
}
