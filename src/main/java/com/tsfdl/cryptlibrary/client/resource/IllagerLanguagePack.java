package com.tsfdl.cryptlibrary.client.resource;

import com.tsfdl.cryptlibrary.CryptLibrary;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** 独立加载灾厄学派英文修正，避免受模组资源合并顺序影响。 */
@Mod.EventBusSubscriber(modid = CryptLibrary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class IllagerLanguagePack {
    private IllagerLanguagePack() {}

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        var root = ModList.get().getModFileById(CryptLibrary.MOD_ID).getFile()
                .findResource("resourcepacks", "illager_language");
        var pack = Pack.readMetaAndCreate(CryptLibrary.MOD_ID + ":illager_language",
                Component.literal("Crypt Library Illager Language"), true,
                id -> new PathPackResources(id, root, true), PackType.CLIENT_RESOURCES,
                Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }
}
