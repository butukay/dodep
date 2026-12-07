package io.github.butukay.deposit.menu;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

public record CasinoState(int containerId, long sessionId, int revision, Phase phase,
                          int gameValue, int detail, int animationTicks, Error error) {
    public enum Phase {
        READY, ANIMATING, BETWEEN_LANES, WON, LOST, CASHED;

        public boolean stakeUnlocked() {
            return this == READY || this == WON || this == LOST || this == CASHED;
        }
    }

    public enum Error { NONE, INVALID_STAKE, INVALID_TARGET }

    public static CasinoState ready(int containerId, long sessionId, int detail) {
        return new CasinoState(containerId, sessionId, 0, Phase.READY, 0, detail, 0, Error.NONE);
    }

    public static CasinoState read(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        long sessionId = buffer.readVarLong();
        int revision = buffer.readVarInt();
        Phase phase = buffer.readEnum(Phase.class);
        int value = buffer.readVarInt();
        int detail = buffer.readVarInt();
        int ticks = buffer.readVarInt();
        Error error = buffer.readEnum(Error.class);
        if (revision < 0 || ticks < 0) throw new DecoderException("Invalid Deposit state");
        return new CasinoState(containerId, sessionId, revision, phase, value, detail, ticks, error);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarLong(sessionId);
        buffer.writeVarInt(revision);
        buffer.writeEnum(phase);
        buffer.writeVarInt(gameValue);
        buffer.writeVarInt(detail);
        buffer.writeVarInt(animationTicks);
        buffer.writeEnum(error);
    }
}
