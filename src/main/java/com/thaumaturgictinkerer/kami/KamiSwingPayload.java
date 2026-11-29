package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent by the client when the player swings at nothing. It carries no target: the server works out what a
 * Thousand-Yard or Sharp Eye swing hits from the player's own position and look, so a client cannot pick targets.
 */
public record KamiSwingPayload() implements CustomPacketPayload {
    public static final KamiSwingPayload INSTANCE = new KamiSwingPayload();
    public static final Type<KamiSwingPayload> TYPE = new Type<>(ThaumaturgicTinkerer.id("kami_swing"));
    public static final StreamCodec<ByteBuf, KamiSwingPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KamiSwingPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            KamiCombat.swingAtAir(player);
        }
    }
}
