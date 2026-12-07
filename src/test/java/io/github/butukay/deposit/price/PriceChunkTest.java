package io.github.butukay.deposit.price;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.stream.IntStream;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class PriceChunkTest {
    @Test
    void roundTripsFullChunkAndRejectsAnOversizedOne() {
        var entries = IntStream.range(512, 1024).mapToObj(id -> new PriceChunk.Entry(id, 100_000_000L - id, id % 2 == 0)).toList();
        var packet = new PriceChunk(7, 1, 3, entries);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buffer);
            assertEquals(packet, PriceChunk.read(buffer));
            buffer.clear();
            buffer.writeVarLong(7);
            buffer.writeVarInt(1);
            buffer.writeVarInt(3);
            buffer.writeVarInt(513);
            assertThrows(DecoderException.class, () -> PriceChunk.read(buffer));
        } finally {
            buffer.release();
        }
    }
}
