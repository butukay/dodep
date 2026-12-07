package io.github.butukay.deposit.client.price;

import io.github.butukay.deposit.price.PriceChunk;
import io.github.butukay.deposit.price.PriceTable;
import java.util.BitSet;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ClientPrices {
    private static PriceTable current;
    private static long completed;
    private static Pending pending;

    private ClientPrices() {}

    public static void clear() {
        current = null;
        completed = 0;
        pending = null;
    }

    public static PriceTable current() {
        return current;
    }

    public static void accept(PriceChunk chunk) {
        int size = BuiltInRegistries.ITEM.size();
        int total = (size + PriceChunk.LIMIT - 1) / PriceChunk.LIMIT;
        if (chunk.generation() <= completed || chunk.total() != total
                || chunk.index() < 0 || chunk.index() >= total) return;
        int first = chunk.index() * PriceChunk.LIMIT;
        int length = Math.min(PriceChunk.LIMIT, size - first);
        if (chunk.entries().size() != length) return;
        if (pending == null || chunk.generation() > pending.generation) pending = new Pending(chunk.generation(), size, total);
        if (pending.generation != chunk.generation() || pending.chunks.get(chunk.index())) return;
        for (int i = 0; i < length; i++) {
            PriceChunk.Entry entry = chunk.entries().get(i);
            if (entry.rawId() != first + i || entry.baseCents() < 0 || entry.baseCents() > 100_000_000) return;
        }
        for (PriceChunk.Entry entry : chunk.entries()) {
            pending.prices[entry.rawId()] = entry.baseCents();
            pending.eligible.set(entry.rawId(), entry.eligible());
        }
        pending.chunks.set(chunk.index());
        if (--pending.remaining == 0) {
            current = new PriceTable(pending.prices, pending.eligible);
            completed = pending.generation;
            pending = null;
        }
    }

    private static final class Pending {
        final long generation;
        final long[] prices;
        final BitSet eligible;
        final BitSet chunks;
        int remaining;

        Pending(long generation, int size, int total) {
            this.generation = generation;
            prices = new long[size];
            eligible = new BitSet(size);
            chunks = new BitSet(total);
            remaining = total;
        }
    }
}
