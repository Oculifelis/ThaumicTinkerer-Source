package com.thaumaturgictinkerer.kami;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The warp gate's one menu, in two modes (TT GuiWarpGate and GuiWarpGateDestinations). Opened by using the gate it
 * shows the ten pearl slots and the lock; opened by sneaking on top ({@code travel}) clicking a pearl takes you there.
 * Button ids: 0-9 travel to that pearl's gate, 10 toggles the lock.
 */
public class WarpGateMenu extends AbstractContainerMenu {
    public static final int LOCK_BUTTON = 10;

    private final Container pearls;
    private final @Nullable WarpGateBlockEntity gate;
    private final BlockPos pos;
    private final boolean travel;
    private final DataSlot locked;

    public static WarpGateMenu client(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new WarpGateMenu(id, inventory, new SimpleContainer(WarpGateBlockEntity.SLOTS), null, buf.readBlockPos(), buf.readBoolean());
    }

    public WarpGateMenu(int id, Inventory inventory, Container pearls, @Nullable WarpGateBlockEntity gate, BlockPos pos, boolean travel) {
        super(KamiGear.GATE_MENU.get(), id);
        this.pearls = pearls;
        this.gate = gate;
        this.pos = pos;
        this.travel = travel;
        this.locked = addDataSlot(gate == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return gate.locked() ? 1 : 0;
            }

            @Override
            public void set(int value) {
            }
        });
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 5; x++) {
                addSlot(new Slot(pearls, y * 5 + x, 30 + x * 25, 27 + y * 25) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !travel && WarpGateBlockEntity.isPearl(stack);
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return !travel;
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
        }
        addStandardInventorySlots(inventory, 8, 84);
    }

    public boolean travel() {
        return travel;
    }

    public boolean locked() {
        return locked.get() != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (gate == null || !(player instanceof ServerPlayer sp)) {
            return false;
        }
        if (id == LOCK_BUTTON && !travel) {
            gate.toggleLock();
            return true;
        }
        if (id < 0 || id >= WarpGateBlockEntity.SLOTS || !travel) {
            return false;
        }
        GlobalPos to = gate.destination(id);
        ServerLevel level = sp.level();
        if (to == null || !to.dimension().equals(level.dimension())) {
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.thaumaturgictinkerer.warp_gate.other_world"));
            return false;
        }
        if (!(level.getBlockEntity(to.pos()) instanceof WarpGateBlockEntity target) || target.locked()) {
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.thaumaturgictinkerer.warp_gate.refused"));
            return false;
        }
        Vec3 arrive = Vec3.atBottomCenterOf(to.pos().above());
        sp.closeContainer();
        level.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
        sp.teleportTo(arrive.x, arrive.y, arrive.z);
        level.playSound(null, to.pos(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64
                && (gate == null || !gate.isRemoved());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (travel) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int size = WarpGateBlockEntity.SLOTS;
        if (index < size ? !moveItemStackTo(stack, size, slots.size(), true) : !moveItemStackTo(stack, 0, size, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
