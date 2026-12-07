package io.github.butukay.deposit.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class CasinoProtocolTest {
    @Test
    void encodesMenuIdentityAndSignedSentinelsWithoutTruncation() {
        long session = Integer.MAX_VALUE + 27L;
        CasinoAction action = new CasinoAction(19, session, 18, CasinoAction.CROSS, -1, 0, 0, -1, 0, -1, 0);
        CasinoState state = new CasinoState(19, session, 20, CasinoState.Phase.ANIMATING, 9000, -1, 70, CasinoState.Error.NONE);
        try (var buffer = new OwnedBuffer()) {
            action.write(buffer.value);
            state.write(buffer.value);
            assertEquals(action, CasinoAction.read(buffer.value));
            assertEquals(state, CasinoState.read(buffer.value));
            assertEquals(0, buffer.value.readableBytes());
        }
    }

    private static final class OwnedBuffer implements AutoCloseable {
        final FriendlyByteBuf value = new FriendlyByteBuf(Unpooled.buffer());

        @Override
        public void close() {
            value.release();
        }
    }
}
