package com.thaumaturgictinkerer.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.kami.KamiData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record Expedition(GlobalPos departure, long deadline, Vec3 point) {
    public static final Expedition EMPTY = new Expedition(GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO), 0);
    public Expedition(GlobalPos block, long deadline) {
        this(block, deadline, Vec3.atBottomCenterOf(block.pos()));
    }

    public static final MapCodec<Expedition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            GlobalPos.CODEC.fieldOf("departure").forGetter(Expedition::departure),
            Codec.LONG.fieldOf("deadline").forGetter(Expedition::deadline),
            Vec3.CODEC.fieldOf("point").forGetter(Expedition::point)).apply(i, Expedition::new));

    static void start(Player player, ServerLevel level) {
        if (player.hasData(KamiData.EXPEDITION.get())) {
            var active = player.getData(KamiData.EXPEDITION.get());
            countdown(player, Math.max(0, active.deadline - level.getGameTime()));
            return;
        }
        if (!safe(level, player, player.position())) {
            message(player, Component.translatable("message.thaumaturgictinkerer.expedition.unsafe"));
            return;
        }
        player.setData(KamiData.EXPEDITION.get(), new Expedition(GlobalPos.of(level.dimension(), player.blockPosition()),
                level.getGameTime() + 1200, player.position()));
        countdown(player, 1200);
    }

    public static void tick(Player player, ServerLevel level) {
        if (!player.hasData(KamiData.EXPEDITION.get())) return;
        var trip = player.getData(KamiData.EXPEDITION.get());
        if (!player.isAlive() || !level.dimension().equals(trip.departure.dimension())) {
            player.removeData(KamiData.EXPEDITION.get());
            return;
        }
        long left = trip.deadline - level.getGameTime();
        if (left > 0) {
            if (left % 20 == 0) countdown(player, left);
            return;
        }
        player.removeData(KamiData.EXPEDITION.get());
        if (land(level, player, trip.point)) return;
        for (BlockPos pos : BlockPos.withinManhattan(trip.departure.pos(), 2, 2, 2)) {
            if (land(level, player, Vec3.atBottomCenterOf(pos))) return;
        }
        message(player, Component.translatable("message.thaumaturgictinkerer.expedition.unsafe"));
    }

    private static boolean land(ServerLevel level, Player player, Vec3 point) {
        if (!safe(level, player, point)) return false;
        player.stopRiding();
        player.teleportTo(point.x, point.y, point.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        message(player, Component.translatable("message.thaumaturgictinkerer.expedition.return"));
        return true;
    }

    public static boolean safe(ServerLevel level, Player player, Vec3 point) {
        var box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(point);
        if (!level.getWorldBorder().isWithinBounds(box) || level.isOutsideBuildHeight(BlockPos.containing(point))
                || level.isOutsideBuildHeight(BlockPos.containing(point.x, box.maxY, point.z))) return false;
        // An expedition can outlast the departure chunk's unload delay.
        for (int x = net.minecraft.util.Mth.floor(box.minX) >> 4; x <= net.minecraft.util.Mth.floor(box.maxX) >> 4; x++) {
            for (int z = net.minecraft.util.Mth.floor(box.minZ) >> 4; z <= net.minecraft.util.Mth.floor(box.maxZ) >> 4; z++) {
                level.getChunk(x, z);
            }
        }
        if (!level.noCollision(player, box)
                || !level.getBlockCollisions(player, box.move(0, -0.0625, 0)).iterator().hasNext()) return false;
        // Check feet, head and the supporting surface, including hazards touching the edge of the standing player.
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 0.0625, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK)
                    || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) return false;
        }
        return true;
    }

    private static void countdown(Player player, long ticks) {
        message(player, Component.translatable("message.thaumaturgictinkerer.expedition.time", (ticks + 19) / 20));
    }

    private static void message(Player player, Component text) {
        player.displayClientMessage(text, true);
    }
}
