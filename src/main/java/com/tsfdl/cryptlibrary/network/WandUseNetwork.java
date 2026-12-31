package com.tsfdl.cryptlibrary.network;

import com.tsfdl.cryptlibrary.CryptLibrary;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

/** 只补充原版使用标志缺少的施法身份，服务端不接收客户端施法声明。 */
public final class WandUseNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CryptLibrary.MOD_ID, "wand_use"), () -> VERSION, VERSION::equals, VERSION::equals);

    private WandUseNetwork() {}

    public static void init() {
        CHANNEL.messageBuilder(State.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(State::write).decoder(State::read)
                .consumerMainThread((state, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.tsfdl.cryptlibrary.client.item.equipment.compatibility.WandUseClient.accept(state)))
                .add();
        MinecraftForge.EVENT_BUS.addListener(WandUseNetwork::tracking);
    }

    private static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer caster) {
            WandUse.tracking(viewer, caster);
        }
    }

    public static void broadcast(ServerPlayer caster, InteractionHand hand, Item item, boolean started) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster),
                new State(caster.getUUID(), hand, ForgeRegistries.ITEMS.getKey(item), started));
    }

    public static void send(ServerPlayer viewer, ServerPlayer caster, InteractionHand hand, Item item) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new State(caster.getUUID(), hand, ForgeRegistries.ITEMS.getKey(item), true));
    }

    public record State(UUID player, InteractionHand hand, ResourceLocation item, boolean started) {
        private void write(FriendlyByteBuf buffer) {
            buffer.writeUUID(player);
            buffer.writeEnum(hand);
            buffer.writeResourceLocation(item);
            buffer.writeBoolean(started);
        }

        private static State read(FriendlyByteBuf buffer) {
            return new State(buffer.readUUID(), buffer.readEnum(InteractionHand.class),
                    buffer.readResourceLocation(), buffer.readBoolean());
        }
    }
}
