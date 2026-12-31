package com.tsfdl.cryptlibrary.client.item.equipment.compatibility;

import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import com.tsfdl.cryptlibrary.network.WandUseNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.registries.ForgeRegistries;

/** 在客户端主线程处理，服务端类不引用 Minecraft 客户端类型。 */
public final class WandUseClient {
    private WandUseClient() {}

    public static void accept(WandUseNetwork.State state) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var player = level.getPlayerByUUID(state.player());
        var item = ForgeRegistries.ITEMS.getValue(state.item());
        if (player != null && item != null) WandUse.receive(player, state.hand(), item, state.started());
    }
}
