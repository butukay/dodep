package io.github.butukay.deposit.price;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record PriceChunk(long generation, int index, int total, List<Entry> entries) {
    public static final int LIMIT = 512;

    public PriceChunk {
        entries = List.copyOf(entries);
    }

    public static PriceChunk read(FriendlyByteBuf buffer) {
        long generation = buffer.readVarLong();
        int index = buffer.readVarInt();
        int total = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > LIMIT) throw new DecoderException("Invalid Deposit price chunk size: " + size);
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buffer.readVarInt(), buffer.readVarLong(), buffer.readBoolean()));
        }
        return new PriceChunk(generation, index, total, entries);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarLong(generation);
        buffer.writeVarInt(index);
        buffer.writeVarInt(total);
        buffer.writeVarInt(entries.size());
        for (Entry entry : entries) {
            buffer.writeVarInt(entry.rawId);
            buffer.writeVarLong(entry.baseCents);
            buffer.writeBoolean(entry.eligible);
        }
    }

    public record Entry(int rawId, long baseCents, boolean eligible) {}
}
