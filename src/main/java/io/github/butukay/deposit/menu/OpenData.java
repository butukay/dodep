package io.github.butukay.deposit.menu;

import net.minecraft.network.FriendlyByteBuf;

public record OpenData(long sessionId) {
    public static OpenData read(FriendlyByteBuf buf) {
        return new OpenData(buf.readVarLong());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarLong(sessionId);
    }
}
