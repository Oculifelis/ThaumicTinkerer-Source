package com.thaumaturgictinkerer.device;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.mojang.authlib.GameProfile;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Dynamism Tablet (TT ANIMATION_TABLET): a fake player holding the tablet's item swings it at the block or creature
 * in front, once a second, or only on a redstone pulse. Left-click mode attacks and breaks; right-click mode uses the
 * item. Sneak-use with an empty hand cycles the four modes.
 */
public class AnimationTabletBlockEntity extends DisplayBlockEntity implements Configurable {
    /** The four swing modes, in cycle order. Saved by name; the name is also the lang key suffix. */
    public enum Mode {
        LEFT_ALWAYS("left_always", false, false),
        RIGHT_ALWAYS("right_always", true, false),
        LEFT_REDSTONE("left_redstone", false, true),
        RIGHT_REDSTONE("right_redstone", true, true);

        private final String serialName;
        private final boolean right;
        private final boolean redstoneOnly;

        Mode(String serialName, boolean right, boolean redstoneOnly) {
            this.serialName = serialName;
            this.right = right;
            this.redstoneOnly = redstoneOnly;
        }

        public String serialName() {
            return serialName;
        }

        public boolean right() {
            return right;
        }

        public boolean redstoneOnly() {
            return redstoneOnly;
        }

        static Mode of(boolean right, boolean redstoneOnly) {
            return values()[(right ? 1 : 0) + (redstoneOnly ? 2 : 0)];
        }

        Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        static Mode byName(String name) {
            for (Mode m : values()) {
                if (m.serialName.equals(name)) {
                    return m;
                }
            }
            return LEFT_ALWAYS;
        }
    }

    private static final GameProfile TABLET_PROFILE =
            new GameProfile(UUID.fromString("4b7e2f40-3a61-4d8e-9b22-7c9f4e1a8d55"), "[DynamismTablet]");

    private Mode mode = Mode.LEFT_ALWAYS;
    /** Last redstone level seen; saved so a reload under a held signal is not taken as a new pulse. */
    private boolean wasPowered;
    private int ticks;
    private long lastSwing = Long.MIN_VALUE;

    public AnimationTabletBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.ANIMATION_TABLET_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return true;
    }

    @Override
    public Vec3 displayOffset() {
        Direction f = getBlockState().getValue(DeviceBlock.FACING);
        return new Vec3(0.5 + f.getStepX() * 0.6, 0.5 + f.getStepY() * 0.6, 0.5 + f.getStepZ() * 0.6);
    }

    @Override
    public DeviceMenu.Kind menuKind() {
        return DeviceMenu.Kind.ANIMATION_TABLET;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(boolean right, boolean redstoneOnly) {
        mode = Mode.of(right, redstoneOnly);
        setChanged();
    }

    @Override
    public Component cycle() {
        mode = mode.next();
        setChanged();
        return Component.translatable("message.thaumaturgictinkerer.tablet." + mode.serialName());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AnimationTabletBlockEntity be) {
        boolean powered = level.hasNeighborSignal(pos);
        boolean pulse = powered && !be.wasPowered;
        if (be.wasPowered != powered) {
            be.wasPowered = powered;
            be.setChanged();
        }
        boolean redstoneOnly = be.mode.redstoneOnly;
        if (be.held.isEmpty() || !(level instanceof ServerLevel server) || (redstoneOnly ? !pulse : ++be.ticks % 20 != 0)) {
            return;
        }
        be.swing(server, state.getValue(DeviceBlock.FACING));
    }

    /** Swings once now, as TT's ComputerCraft {@code trigger}; false with nothing held or after a swing this tick. */
    public boolean trigger() {
        if (held.isEmpty() || !(level instanceof ServerLevel server) || lastSwing == level.getGameTime()) {
            return false;
        }
        swing(server, getBlockState().getValue(DeviceBlock.FACING));
        return true;
    }

    private void swing(ServerLevel level, Direction facing) {
        lastSwing = level.getGameTime();
        BlockPos front = worldPosition.relative(facing);
        FakePlayer player = FakePlayerFactory.get(level, TABLET_PROFILE);
        player.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5 - player.getEyeHeight(), worldPosition.getZ() + 0.5);
        player.setYRot(facing.toYRot());
        player.setXRot(facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
        boolean right = mode.right;
        ItemStack after = held;
        try {
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(front), e -> e.isAlive() && !(e instanceof FakePlayer));
            Entity target = targets.isEmpty() ? null : targets.getFirst();
            if (target != null) {
                if (right) {
                    player.interactOn(target, InteractionHand.MAIN_HAND);
                } else {
                    player.attack(target);
                }
            } else if (right) {
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(front).relative(facing.getOpposite(), 0.5), facing.getOpposite(), front, false);
                player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            } else if (!level.getBlockState(front).isAir() && level.getBlockState(front).getDestroySpeed(level, front) >= 0) {
                player.gameMode.destroyBlock(front);
            }
            after = player.getMainHandItem();
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            // Anything the fake player picked up or was handed (a bucket of milk, a sheared wool) drops at the tablet.
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack extra = player.getInventory().removeItemNoUpdate(i);
                if (!extra.isEmpty()) {
                    net.minecraft.world.Containers.dropItemStack(level, front.getX() + 0.5, front.getY() + 0.5, front.getZ() + 0.5, extra);
                }
            }
            setHeld(after);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        mode = Mode.byName(input.getStringOr("mode", Mode.LEFT_ALWAYS.serialName()));
        wasPowered = input.getBooleanOr("powered", false);
    }

    /** Saved fields in one line, for the save/load round-trip self-test. */
    public String snapshot() {
        return "mode=" + mode.serialName() + " powered=" + wasPowered;
    }

    public void selfTestSet(Mode m, boolean powered) {
        mode = m;
        wasPowered = powered;
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.putString("mode", mode.serialName());
        output.putBoolean("powered", wasPowered);
    }
}
