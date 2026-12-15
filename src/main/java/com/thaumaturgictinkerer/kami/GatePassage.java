package com.thaumaturgictinkerer.kami;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.spell.Expedition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public record GatePassage(GlobalPos gate, GlobalPos origin, Vec3 point) {
    private static final GlobalPos ZERO = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
    static final GatePassage EMPTY = new GatePassage(ZERO, ZERO, Vec3.ZERO);
    static final MapCodec<GatePassage> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            GlobalPos.CODEC.fieldOf("gate").forGetter(GatePassage::gate),
            GlobalPos.CODEC.fieldOf("origin").forGetter(GatePassage::origin),
            Vec3.CODEC.fieldOf("point").forGetter(GatePassage::point)).apply(i, GatePassage::new));

    public static boolean enter(ServerPlayer player, GlobalPos gate) {
        ServerLevel from = (ServerLevel) player.level();
        ServerLevel to = from.getServer().getLevel(gate.dimension());
        Vec3 landing = Vec3.atBottomCenterOf(gate.pos().above());
        if (to == null || !to.getWorldBorder().isWithinBounds(gate.pos()) || !WarpGateBlockEntity.acceptsArrival(to, gate)
                || !Expedition.safe(to, player, landing)) return refused(player);
        GatePassage passage = new GatePassage(gate, GlobalPos.of(from.dimension(), player.blockPosition()), player.position());
        if (!move(player, to, landing)) return refused(player);
        player.setData(KamiData.GATE_PASSAGE.get(), passage);
        return true;
    }

    static boolean tryReturn(ServerPlayer player, GlobalPos gate) {
        if (!player.hasData(KamiData.GATE_PASSAGE.get())) return false;
        GatePassage route = player.getData(KamiData.GATE_PASSAGE.get());
        if (!route.gate.equals(gate)) return false;
        ServerLevel from = (ServerLevel) player.level();
        ServerLevel to = from.getServer().getLevel(route.origin.dimension());
        if (!WarpGateBlockEntity.acceptsArrival(from, gate) || to == null || !Expedition.safe(to, player, route.point)
                || !move(player, to, route.point)) refused(player);
        else player.removeData(KamiData.GATE_PASSAGE.get());
        return true;
    }

    private static boolean refused(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.warp_gate.refused"), true);
        return false;
    }

    private static boolean move(ServerPlayer player, ServerLevel to, Vec3 point) {
        if (!player.isAlive() || player.isPassenger() || player.isVehicle()) return false;
        player.closeContainer();
        if (player.level() == to) player.teleportTo(point.x, point.y, point.z);
        else if (player.changeDimension(new DimensionTransition(to, point, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET)) == null) return false;
        player.fallDistance = 0;
        return true;
    }
}
