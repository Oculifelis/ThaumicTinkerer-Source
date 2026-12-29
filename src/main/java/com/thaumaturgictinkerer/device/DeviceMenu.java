package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.magnet.MagnetBlock;
import com.thaumaturgictinkerer.magnet.MagnetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/**
 * TT's device GUIs (GuiAnimationTablet, GuiRemotePlacer, GuiAspectAnalyzer, GuiMobMagnet) in one menu: the device's
 * item slot, the player inventory, and the device's radio buttons.
 * <ul>
 * <li>Animation Tablet: button 0 toggles redstone control, 1 sets left click, 2 sets right click.</li>
 * <li>Remote Placer: buttons 0-3 set the distance to 1-4 blocks.</li>
 * <li>Mob Magnet: button 0 targets adults, 1 targets children.</li>
 * </ul>
 */
public class DeviceMenu extends AbstractContainerMenu {
    public enum Kind {
        ANIMATION_TABLET(80, 15, 1),
        REMOTE_PLACER(20, 30, 64),
        ASPECT_ANALYZER(20, 30, 1),
        MOB_MAGNET(53, 37, 1);

        final int slotX, slotY, limit;

        Kind(int slotX, int slotY, int limit) {
            this.slotX = slotX;
            this.slotY = slotY;
            this.limit = limit;
        }

        public boolean accepts(ItemStack stack) {
            return switch (this) {
                case ANIMATION_TABLET -> true;
                case REMOTE_PLACER -> stack.getItem() instanceof BlockItem;
                case ASPECT_ANALYZER -> !AspectIndexAccess.of(stack).isEmpty();
                case MOB_MAGNET -> stack.has(TTComponents.SOUL_PATTERN.get());
            };
        }
    }

    private final Kind kind;
    @Nullable private final DisplayBlockEntity device;
    private final BlockPos pos;
    private final DataSlot setting;

    public static DeviceMenu client(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Kind kind = Kind.values()[Math.floorMod(buf.readByte(), Kind.values().length)];
        return new DeviceMenu(id, inventory, kind, null, pos);
    }

    /** Opens the device's GUI for a player; does nothing for a device without one. */
    public static boolean open(Player player, DisplayBlockEntity device) {
        Kind kind = device.menuKind();
        if (kind == null) return false;
        if (player instanceof ServerPlayer sp) {
            BlockPos pos = device.getBlockPos();
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new DeviceMenu(id, inv, kind, device, pos),
                    device.getBlockState().getBlock().getName()), buf -> {
                buf.writeBlockPos(pos);
                buf.writeByte(kind.ordinal());
            });
        }
        return true;
    }

    private DeviceMenu(int id, Inventory inventory, Kind kind, @Nullable DisplayBlockEntity device, BlockPos pos) {
        super(TTKRegistry.DEVICE_MENU.get(), id);
        this.kind = kind;
        this.device = device;
        this.pos = pos;
        this.setting = addDataSlot(device == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return read(device);
            }

            @Override
            public void set(int value) {
            }
        });
        Container box = device == null ? new SimpleContainer(1) : new HeldContainer(device);
        addSlot(new Slot(box, 0, kind.slotX, kind.slotY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return kind.accepts(stack);
            }

            @Override
            public int getMaxStackSize() {
                return kind.limit;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    private static int read(DisplayBlockEntity device) {
        if (device instanceof AnimationTabletBlockEntity tablet) return tablet.mode().ordinal();
        if (device instanceof RemotePlacerBlockEntity placer) return placer.reach();
        if (device instanceof MagnetBlockEntity) return device.getBlockState().getValue(MagnetBlock.YOUNG) ? 1 : 0;
        return 0;
    }

    public Kind kind() {
        return kind;
    }

    /** Tablet: mode ordinal. Placer: distance. Mob magnet: 1 when it targets children. */
    public int setting() {
        return setting.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (device == null || !stillValid(player)) return false;
        switch (kind) {
            case ANIMATION_TABLET -> {
                if (id < 0 || id > 2 || !(device instanceof AnimationTabletBlockEntity tablet)) return false;
                AnimationTabletBlockEntity.Mode m = tablet.mode();
                boolean right = m.right(), redstone = m.redstoneOnly();
                if (id == 0) redstone = !redstone;
                else right = id == 2;
                tablet.setMode(right, redstone);
            }
            case REMOTE_PLACER -> {
                if (id < 0 || id > 3 || !(device instanceof RemotePlacerBlockEntity placer)) return false;
                placer.setReach(id + 1);
            }
            case MOB_MAGNET -> {
                if (id < 0 || id > 1 || device.getLevel() == null) return false;
                BlockState state = device.getBlockState();
                if (!state.hasProperty(MagnetBlock.YOUNG)) return false;
                device.getLevel().setBlockAndUpdate(pos, state.setValue(MagnetBlock.YOUNG, id == 1));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64
                && (device == null || !device.isRemoved() && device.getLevel() != null && device.getLevel().getBlockEntity(pos) == device);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    /** The device's one held stack as a one-slot container; every change goes through setHeld so it syncs and saves. */
    private static final class HeldContainer implements Container {
        private final DisplayBlockEntity device;

        HeldContainer(DisplayBlockEntity device) {
            this.device = device;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return device.held().isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? device.held() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || device.held().isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack rest = device.held().copy();
            ItemStack out = rest.split(amount);
            device.setHeld(rest.isEmpty() ? ItemStack.EMPTY : rest);
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack out = device.held();
            device.setHeld(ItemStack.EMPTY);
            return out;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot == 0) device.setHeld(stack);
        }

        @Override
        public void setChanged() {
            // A slot may have shrunk or grown the held stack in place: store it again so it syncs and saves.
            ItemStack held = device.held();
            device.setHeld(held.isEmpty() ? ItemStack.EMPTY : held);
        }

        @Override
        public boolean stillValid(Player player) {
            return !device.isRemoved();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return device.accepts(stack);
        }

        @Override
        public void clearContent() {
            device.setHeld(ItemStack.EMPTY);
        }
    }
}
