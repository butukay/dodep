package io.github.butukay.deposit.network;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.client.DepositClient;
import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoState;
import io.github.butukay.deposit.price.PriceChunk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class DepositNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DepositMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private DepositNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(PriceChunk.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PriceChunk::write)
                .decoder(PriceChunk::read)
                .consumerMainThread((chunk, ctx) ->
                        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DepositClient.onPriceChunk(chunk)))
                .add();

        CHANNEL.messageBuilder(CasinoState.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CasinoState::write)
                .decoder(CasinoState::read)
                .consumerMainThread((state, ctx) ->
                        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DepositClient.onCasinoState(state)))
                .add();

        CHANNEL.messageBuilder(CasinoAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CasinoAction::write)
                .decoder(CasinoAction::read)
                .consumerMainThread((action, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null && player.containerMenu instanceof CasinoMenu menu) {
                        menu.handleAction(player, action);
                    }
                })
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
