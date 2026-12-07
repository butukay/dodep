package io.github.butukay.deposit.menu;

import net.minecraft.network.FriendlyByteBuf;

public record CasinoAction(int containerId, long sessionId, int revision, byte verb,
                           int stakeRawId, int stakeCount, int stakeDamage,
                           int targetRawId, int targetCount, int variantRawId, int variantLevel) {
    public static final byte UPGRADE = 0, START_CHICKEN = 1, CROSS = 2, CASH_OUT = 3;

    public static CasinoAction read(FriendlyByteBuf buffer) {
        return new CasinoAction(buffer.readVarInt(), buffer.readVarLong(), buffer.readVarInt(), buffer.readByte(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarLong(sessionId);
        buffer.writeVarInt(revision);
        buffer.writeByte(verb);
        buffer.writeVarInt(stakeRawId);
        buffer.writeVarInt(stakeCount);
        buffer.writeVarInt(stakeDamage);
        buffer.writeVarInt(targetRawId);
        buffer.writeVarInt(targetCount);
        buffer.writeVarInt(variantRawId);
        buffer.writeVarInt(variantLevel);
    }
}
