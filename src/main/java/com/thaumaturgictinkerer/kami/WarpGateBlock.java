package com.thaumaturgictinkerer.kami;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import javax.annotation.Nullable;

/** Warp Gate (TT BlockWarpGate): use it to manage its pearls, sneak while standing on it to travel. */
public class WarpGateBlock extends BaseEntityBlock {
    public static final MapCodec<WarpGateBlock> CODEC = simpleCodec(WarpGateBlock::new);

    public WarpGateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarpGateBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            if (!sp.isShiftKeyDown() || !GatePassage.tryReturn(sp, net.minecraft.core.GlobalPos.of(level.dimension(), pos)))
                open(sp, server, pos, false);
        }
        return InteractionResult.SUCCESS;
    }

    static void open(ServerPlayer player, ServerLevel level, BlockPos pos, boolean travel) {
        if (!(level.getBlockEntity(pos) instanceof WarpGateBlockEntity gate)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new WarpGateMenu(id, inv, gate.pearls, gate, pos, travel),
                Component.translatable(travel ? "container.thaumaturgictinkerer.warp_gate.travel" : "block.thaumaturgictinkerer.warp_gate")),
                buf -> {
                    buf.writeBlockPos(pos);
                    buf.writeBoolean(travel);
                });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WarpGateBlockEntity be) {
            be.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
