package io.github.butukay.deposit.price;

import io.github.butukay.deposit.network.DepositNetwork;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

public final class ServerPrices {
    private static final Map<MinecraftServer, Snapshot> SNAPSHOTS = new IdentityHashMap<>();

    private ServerPrices() {}

    public static void register(Consumer<ServerPlayer> beforeReload) {
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> publish(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> SNAPSHOTS.remove(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> {
            ServerPlayer target = e.getPlayer();
            if (target != null) {
                MinecraftServer server = target.getServer();
                if (server != null) {
                    if (!SNAPSHOTS.containsKey(server)) publish(server);
                    send(server, target);
                }
            } else {
                // Reload for all online players
                List<ServerPlayer> players = e.getPlayerList().getPlayers();
                MinecraftServer server = e.getPlayerList().getServer();
                players.forEach(beforeReload);
                publish(server);
            }
        });
    }

    public static void reloadAll() {
        for (MinecraftServer server : List.copyOf(SNAPSHOTS.keySet())) {
            server.execute(() -> publish(server));
        }
    }

    public static PriceTable current(MinecraftServer server) {
        Snapshot snap = SNAPSHOTS.get(server);
        if (snap == null) {
            publish(server);
            snap = SNAPSHOTS.get(server);
        }
        return snap.table;
    }

    private static void publish(MinecraftServer server) {
        Snapshot previous = SNAPSHOTS.get(server);
        long generation = previous == null ? 1 : previous.generation + 1;
        PriceTable table = RecipePrices.build(server);
        var registry = BuiltInRegistries.ITEM;
        int size = registry.size();
        int total = (size + PriceChunk.LIMIT - 1) / PriceChunk.LIMIT;
        List<PriceChunk> packets = new ArrayList<>(total);
        for (int index = 0; index < total; index++) {
            int first = index * PriceChunk.LIMIT;
            int end = Math.min(first + PriceChunk.LIMIT, size);
            List<PriceChunk.Entry> entries = new ArrayList<>(end - first);
            for (int id = first; id < end; id++) {
                var item = registry.byId(id);
                entries.add(new PriceChunk.Entry(id, table.baseCents(item), table.eligible(item)));
            }
            packets.add(new PriceChunk(generation, index, total, entries));
        }
        SNAPSHOTS.put(server, new Snapshot(generation, table, packets));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(server, player);
        }
    }

    private static void send(MinecraftServer server, ServerPlayer player) {
        Snapshot snapshot = SNAPSHOTS.get(server);
        if (snapshot == null || player.hasDisconnected()) return;
        for (PriceChunk packet : snapshot.packets) {
            DepositNetwork.sendToPlayer(player, packet);
        }
    }

    private static final class Snapshot {
        final long generation;
        final PriceTable table;
        final List<PriceChunk> packets;

        Snapshot(long generation, PriceTable table, List<PriceChunk> packets) {
            this.generation = generation;
            this.table = table;
            this.packets = packets;
        }
    }
}
