package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record KamiJumpPayload() implements CustomPacketPayload {
    public static final KamiJumpPayload INSTANCE = new KamiJumpPayload();
    public static final Type<KamiJumpPayload> TYPE = new Type<>(ThaumaturgicTinkerer.id("kami_jump"));
    public static final StreamCodec<ByteBuf, KamiJumpPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KamiJumpPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            IchorArmorItem.airJump(player);
        }
    }
}
