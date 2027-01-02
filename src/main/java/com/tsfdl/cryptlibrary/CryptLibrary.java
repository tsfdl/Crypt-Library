package com.tsfdl.cryptlibrary;

import com.tsfdl.cryptlibrary.common.attribute.extension.CryptSpellAttributes;
import com.tsfdl.cryptlibrary.common.attribute.extension.RobeResistances;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import com.tsfdl.cryptlibrary.common.spell.compatibility.FangsHeadHooks;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.DirectSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.SummonSelectionContext;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.UndeadSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.ministrosity.station.FieryCrucibleSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.block_monster.special.BlockMonsterSelection;
import com.tsfdl.cryptlibrary.common.spell.summon.slime.special.SlimeBlockSelection;
import com.tsfdl.cryptlibrary.config.FangsHeadConfig;
import com.tsfdl.cryptlibrary.network.WandUseNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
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
        SummonSelectionContext.init();
        com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.TotemSlots.init();
        context.getModEventBus().addListener((FMLLoadCompleteEvent event) -> {
            com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.silverfish.spell.EggSelection.freeze();
            event.enqueueWork(com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSchools::freeze);
            DirectSelection.freezeRoutes();
            DirectSelection.HUNTING.freeze();
            DirectSelection.MAULING.freeze();
            DirectSelection.SLIMY.freeze();
            DirectSelection.MINISTROUS.freeze();
            SlimeBlockSelection.freeze();
            BlockMonsterSelection.freeze();
            FieryCrucibleSelection.MATERIALS.freeze();
            UndeadSelection.ZOMBIE.freeze();
            UndeadSelection.SKELETON.freeze();
            UndeadSelection.WRAITH.freeze();
            StationSelection.GRAVESTONE.freeze();
            StationSelection.OSSUARY.freeze();
            StationSelection.NEST.freeze();
            com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.station.WolfTotemSelection.RULES.freeze();
            com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.WargSelection.freeze();
            com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.FusionSelection.freeze();
        });
    }
}
