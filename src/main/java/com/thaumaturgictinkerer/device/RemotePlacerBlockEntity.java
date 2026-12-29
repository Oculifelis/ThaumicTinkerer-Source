package com.thaumaturgictinkerer.device;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Remote Placer (TT REMOTE_PLACER): holds a stack of blocks and, on each redstone pulse, places one a set number of
 * blocks in front of it (1 to 16, cycled by sneak-using it with an empty hand).
 */
public class RemotePlacerBlockEntity extends DisplayBlockEntity implements Configurable {
    private int reach = 1;
    private boolean wasPowered;
    private boolean samplePowerOnLoad;

    public RemotePlacerBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.REMOTE_PLACER_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof BlockItem;
    }

    @Override
    public int insertLimit() {
        return 64;
    }

    @Override
    public DeviceMenu.Kind menuKind() {
        return DeviceMenu.Kind.REMOTE_PLACER;
    }

    public int reach() {
        return reach;
    }

    public void setReach(int distance) {
        reach = Math.clamp(distance, 1, 16);
        setChanged();
    }

    @Override
    public Component cycle() {
        reach = reach % 16 + 1;
        setChanged();
        return Component.translatable("message.thaumaturgictinkerer.remote_placer.reach", reach);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RemotePlacerBlockEntity be) {
        boolean powered = level.hasNeighborSignal(pos);
        if (!be.samplePowerOnLoad && powered && !be.wasPowered && level instanceof ServerLevel server && !be.held.isEmpty()) {
            be.place(server, state.getValue(DeviceBlock.FACING));
        }
        if (be.wasPowered != powered || be.samplePowerOnLoad) {
            be.wasPowered = powered;
            be.samplePowerOnLoad = false;
            be.setChanged();
        }
    }

    private void place(ServerLevel level, Direction facing) {
        BlockPos at = worldPosition.relative(facing, reach);
        if (!level.getBlockState(at).canBeReplaced() || !(held.getItem() instanceof BlockItem item)) {
            return;
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack one = held.copyWithCount(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, one);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), facing.getOpposite(), at, false);
        if (item.place(new BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, one, hit)).consumesAction()) {
            ItemStack rest = held.copy();
            rest.shrink(1);
            setHeld(rest);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        reach = Math.clamp(input.getIntOr("reach", 1), 1, 16);
        var saved = input.read("powered", com.mojang.serialization.Codec.BOOL);
        samplePowerOnLoad = saved.isEmpty();
        wasPowered = saved.orElse(false);
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.putInt("reach", reach);
        if (!samplePowerOnLoad) {
            output.putBoolean("powered", wasPowered);
        }
    }
}
