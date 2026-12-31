package com.tsfdl.cryptlibrary;

import com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes;
import com.tsfdl.cryptlibrary.common.attribute.extension.RobeResistances;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import com.tsfdl.cryptlibrary.common.spell.compatibility.FangsHeadHooks;
import com.tsfdl.cryptlibrary.config.FangsHeadConfig;
import com.tsfdl.cryptlibrary.network.WandUseNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CryptLibrary.MOD_ID)
public final class CryptLibrary {
    public static final String MOD_ID = "crypt_library";

    public CryptLibrary(FMLJavaModLoadingContext context) {
        CryptSpellAttributes.init();
        RobeResistances.init(context.getModEventBus());
        WandData.init(context.getModEventBus());
        WandUseNetwork.init();
        WandUse.init();
        FangsHeadConfig.init(context);
        FangsHeadHooks.init();
    }
}
